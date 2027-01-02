package com.ay.briefyou.brief.kagi

import android.content.Context
import android.util.Log
import com.ay.briefyou.brief.media.ArticleMedia
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import java.io.IOException
import java.net.URLDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import org.json.JSONObject

/**
 * Kagi News's full stories for its feeds. When a topic's feed has a new edition, that topic's
 * stories are fetched once from Kagi's public data (free to use with credit, not for profit: CC
 * BY-NC 4.0) and become the articles' text (see [KagiStory]). An edition is never fetched again once
 * it has been read, and is given up after [TRIES] failed syncs: the articles then keep the
 * feed's own text. Brief You.
 *
 * A feed item's link names its story: `/world/2027010212/…` is topic "world", 2 January 2027,
 * edition 1, story 2.
 */
object KagiStories {
    private const val TAG = "KagiStories"
    private const val API = "https://news.kagi.com/api/batches"
    private const val TRIES = 3
    private val LINK = Regex("""^https?://(?:news|kite)\.kagi\.com/([^/]+)/(\d{4})(\d{2})(\d{2})(\d)(\d+)(?:/|$)""")

    internal class Place(val topic: String, val edition: String, val story: Int)

    internal fun place(link: String?): Place? {
        val m = LINK.find(link ?: return null) ?: return null
        val (topic, y, mo, d, n, story) = m.destructured
        return Place(
            topic = runCatching { URLDecoder.decode(topic, "UTF-8") }.getOrDefault(topic),
            edition = "$y-$mo-$d.$n",
            story = story.toIntOrNull() ?: return null,
        )
    }

    /** A few topics at a time, kindly to Kagi. */
    private val permits = Semaphore(3)
    private val topicsLock = Mutex()

    /** The last edition's topic ids: asked once, used by every Kagi feed of a sync. */
    private var topics: Pair<String, Map<String, String>>? = null

    /**
     * [articles] as [feed] lists them now, those of a Kagi topic with their full story. Articles saved
     * earlier with the feed's own text (Kagi couldn't be reached then, or before this existed) get
     * theirs too. Any other feed's articles come back as they are.
     */
    suspend fun fill(context: Context, client: OkHttpClient, feed: Feed, articles: List<Article>): List<Article> {
        val places = articles.associate { it.link to place(it.link) }
        val newest = places.values.filterNotNull().maxByOrNull { it.edition } ?: return articles
        val dao = ArticleMedia.articles ?: return articles
        return try {
            val of = articles.filter { places[it.link]?.edition == newest.edition }
            val saved = of.map { it.link }.chunked(500).flatMap { dao.storyRows(feed.id, it) }
            val savedLinks = saved.mapTo(HashSet()) { it.link }
            val plain = saved.filterNot { it.hasStory }
            if (plain.isEmpty() && of.all { it.link in savedLinks }) return articles

            val prefs = context.getSharedPreferences("brief_kagi", Context.MODE_PRIVATE)
            val note = prefs.getString(feed.id, null)?.split('|')
            val tries = if (note?.getOrNull(0) == newest.edition) note.getOrNull(1)?.toIntOrNull() ?: 0 else 0
            if (tries >= TRIES) return articles
            val stories =
                try {
                    permits.withPermit { stories(client, newest) }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.w(TAG, "${feed.name}: ${e.message}")
                    prefs.edit().putString(feed.id, "${newest.edition}|${tries + 1}").apply()
                    return articles
                }
            fun full(link: String, title: String): KagiStory.Saved? {
                val story = stories[places[link]?.story] ?: return null
                // The same story: its headline is the feed's (or stands in for one that spoils).
                if (story.optString("title").trim() != title.trim() && story.optJSONObject("spoiler") == null) return null
                return runCatching { KagiStory.build(story, link) }.getOrNull()
            }
            for (row in plain) {
                val story = full(row.link, row.title) ?: continue
                dao.putStory(row.id, story.title.ifBlank { row.title }, story.html, story.short, story.image)
            }
            val filled =
                articles.map { article ->
                    if (article.link in savedLinks || places[article.link]?.edition != newest.edition) return@map article
                    val story = full(article.link, article.title) ?: return@map article
                    article.copy(
                        title = story.title.ifBlank { article.title },
                        rawDescription = story.html,
                        shortDescription = story.short,
                        img = story.image,
                    )
                }
            prefs.edit().putString(feed.id, "${newest.edition}|$TRIES").apply()
            filled
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "${feed.name}: ${e.message}")
            articles
        }
    }

    /** "Show the story" was tapped: the article is saved as the story itself, and stays open. */
    suspend fun reveal(link: String?, html: String) {
        val story = KagiStory.reveal(html) ?: return
        runCatching { ArticleMedia.articles?.showStory(link ?: return, story.html, story.short, story.image) }
    }

    /** The topic's stories of an edition, by number. */
    private suspend fun stories(client: OkHttpClient, place: Place): Map<Int, JSONObject> {
        val id =
            topicsLock.withLock {
                topics?.takeIf { it.first == place.edition }?.second
                    ?: items(client, "$API/${place.edition}/categories", "categories")
                        .associate { it.optString("categoryId") to it.optString("id") }
                        .also { topics = place.edition to it }
            }[place.topic] ?: throw IOException("no topic ${place.topic} in ${place.edition}")
        return items(client, "$API/${place.edition}/categories/$id/stories?limit=50", "stories")
            .associateBy { it.optInt("cluster_number") }
    }

    private suspend fun items(client: OkHttpClient, url: String, key: String): List<JSONObject> =
        client.newCall(Request.Builder().url(url).build()).executeAsync().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val list = JSONObject(response.body.string()).getJSONArray(key)
            (0 until list.length()).mapNotNull { list.optJSONObject(it) }
        }
}

/** A saved article of a Kagi feed: [hasStory] once it has its full story. */
data class KagiStoryRow(val id: String, val link: String, val title: String, val hasStory: Boolean)
