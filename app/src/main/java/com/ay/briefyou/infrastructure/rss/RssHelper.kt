package com.ay.briefyou.infrastructure.rss

import com.ay.briefyou.brief.feeds.IconLookups // Brief You
import com.ay.briefyou.brief.reading.FeedContent // Brief You

import android.content.Context
import android.util.Log
import com.rometools.modules.mediarss.MediaEntryModule
import com.rometools.modules.mediarss.MediaModule
import com.rometools.modules.mediarss.types.UrlReference
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndImageImpl
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import java.io.ByteArrayInputStream
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.charset.Charset
import java.util.*
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.repository.FeedDao
import com.ay.briefyou.infrastructure.di.IODispatcher
import com.ay.briefyou.infrastructure.html.Readability
import com.ay.briefyou.ui.ext.currentAccountId
import com.ay.briefyou.ui.ext.decodeHTML
import com.ay.briefyou.ui.ext.extractDomain
import com.ay.briefyou.ui.ext.isFuture
import com.ay.briefyou.ui.ext.spacerDollar
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync // Brief You: its package in OkHttp 5
import okio.IOException
import org.jsoup.Jsoup

val enclosureRegex = """<enclosure\s+url="([^"]+)"\s+type=".*"\s*/>""".toRegex()
val imgRegex = """img.*?src=(["'])((?!data).*?)\1""".toRegex(RegexOption.DOT_MATCHES_ALL)

/** Some operations on RSS. */
class RssHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val okHttpClient: OkHttpClient,
) {

    data class SearchFeedResult(
        val feed: SyndFeed,
        val feedLink: String,
    )

    @Throws(Exception::class)
    suspend fun searchFeed(feedLink: String): SearchFeedResult {
        return withContext(ioDispatcher) {
            val directResponse = response(okHttpClient, feedLink)
            if (!directResponse.isSuccessful) throw IOException(directResponse.message) // Brief You
            val directBody = directResponse.body.bytes()
            val directHttpContentType = toHttpContentType(directResponse.header("Content-Type"))

            val parsedDirectFeed = runCatching { parseFeed(directBody, directHttpContentType) }.getOrNull()

            val resolvedFeedLink =
                if (parsedDirectFeed != null) feedLink
                else discoverFeedLink(feedLink, directBody)
                    ?: throw IOException("Unable to detect RSS feed URL")


            val feed = parsedDirectFeed ?: run {
                val discoveredResponse = response(okHttpClient, resolvedFeedLink)
                if (!discoveredResponse.isSuccessful) { // Brief You
                    throw IOException(discoveredResponse.message)
                }
                parseFeed(
                    discoveredResponse.body.bytes(),
                    toHttpContentType(discoveredResponse.header("Content-Type")),
                )
            }

            feed.also {
                com.ay.briefyou.brief.feeds.FeedPictures.foundForAdding(resolvedFeedLink, it) // Brief You: its own picture, before the website's icon replaces it (kept on subscribe)
                it.icon = SyndImageImpl()
                it.icon.link = queryRssIconLink(resolvedFeedLink)
                it.icon.url = it.icon.link
            }

            SearchFeedResult(feed = feed, feedLink = resolvedFeedLink)
        }
    }

    private fun toHttpContentType(contentType: String?): String =
        contentType?.let {
            if (it.contains("charset=", ignoreCase = true)) it else "$it; charset=UTF-8"
        } ?: "text/xml; charset=UTF-8"

    private fun parseFeed(body: ByteArray, httpContentType: String): SyndFeed =
        ByteArrayInputStream(body).use { inputStream ->
            SyndFeedInput().build(XmlReader(inputStream, httpContentType))
        }

    private fun discoverFeedLink(pageUrl: String, body: ByteArray): String? {
        val document = Jsoup.parse(String(body, Charsets.UTF_8), pageUrl)
        val links = document.select("head link[rel~=(?i)alternate][href]")
        val preferred =
            links.firstOrNull {
                val type = it.attr("type").lowercase(Locale.ROOT)
                type == "application/rss+xml" ||
                    type == "application/atom+xml" ||
                    type == "application/rdf+xml"
            }
        val fallback = links.firstOrNull()
        return (preferred ?: fallback)?.absUrl("href")?.takeIf { it.isNotBlank() }
    }

    @Throws(Exception::class)
    suspend fun parseFullContent(link: String, title: String): String {
        return withContext(ioDispatcher) {
            val response = response(okHttpClient, link)
            if (response.isSuccessful) { // Brief You
                val responseBody = response.body
                val charset = responseBody.contentType()?.charset()
                val content =
                    responseBody.source().use {
                        if (charset != null) {
                            return@use it.readString(charset)
                        }

                        val peekContent = it.peek().readString(Charsets.UTF_8)

                        val charsetFromMeta =
                            runCatching {
                                    val element =
                                        Jsoup.parse(peekContent, link)
                                            .selectFirst("meta[http-equiv=content-type]")
                                    return@runCatching if (element == null) Charsets.UTF_8
                                    else {
                                        element
                                            .attr("content")
                                            .substringAfter("charset=")
                                            .removeSurrounding("\"")
                                            .lowercase()
                                            .let { Charset.forName(it) }
                                    }
                                }
                                .getOrDefault(Charsets.UTF_8)

                        if (charsetFromMeta == Charsets.UTF_8) {
                            peekContent
                        } else {
                            it.readString(charsetFromMeta)
                        }
                    }

                val articleContent = Readability.parseToElement(content, link)
                articleContent?.let {
                    val h1Element = articleContent.selectFirst("h1")
                    if (h1Element != null && h1Element.hasText() && h1Element.text() == title) {
                        h1Element.remove()
                    }
                    articleContent.toString()
                } ?: throw IOException("articleContent is null")
            } else throw IOException(response.message)
        }
    }

    suspend fun queryRssXml(
        feed: Feed,
        latestLink: String?,
        preDate: Date = Date(),
    ): List<Article> {
        var status = 0 // Brief You: what the site answered, to say why a feed failed
        return try {
            val accountId = context.currentAccountId
            val response = response(okHttpClient, feed.url)
            status = response.code
            val contentType = response.header("Content-Type")

            val httpContentType =
                contentType?.let {
                    if (it.contains("charset=", ignoreCase = true)) it
                    else "$it; charset=UTF-8"
                } ?: "text/xml; charset=UTF-8"

            response.body.byteStream().use { inputStream ->
                SyndFeedInput()
                    .apply { isPreserveWireFeed = true }
                    .build(XmlReader(inputStream, httpContentType))
                    .also { com.ay.briefyou.brief.feeds.FeedPictures.found(context, feed.url, it) } // Brief You: its own picture
                    .entries
                    .asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            }.also { com.ay.briefyou.brief.feeds.FeedFailures.succeeded(context, feed.id) } // Brief You: no problem any more
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e("RLog", "queryRssXml[${feed.name}]: ${e.message}")
            com.ay.briefyou.brief.app.SyncStatus.feedFailed(feed.name) // Brief You: the hero card names it
            val (reason, code) = com.ay.briefyou.brief.feeds.FeedFailures.classify(e, status)
            com.ay.briefyou.brief.feeds.FeedFailures.failed(context, feed.id, reason, code) // Brief You: remembered per feed
            listOf()
        }
    }

    fun buildArticleFromSyndEntry(
        feed: Feed,
        accountId: Int,
        syndEntry: SyndEntry,
        preDate: Date = Date(),
    ): Article {
        val desc = syndEntry.description?.value
        // Brief You: some feeds (Chandra's) give the item link and files as paths with no domain;
        // they are completed with the feed's own address.
        val itemLink = FeedContent.absoluteUrl(syndEntry.link, feed.url) ?: syndEntry.link
        val content =
            syndEntry.contents
                .takeIf { it.isNotEmpty() }
                ?.let { it.joinToString("\n") { it.value } }
        //        Log.i(
        //            "RLog",
        //            "request rss:\n" +
        //                    "name: ${feed.name}\n" +
        //                    "feedUrl: ${feed.url}\n" +
        //                    "url: ${syndEntry.link}\n" +
        //                    "title: ${syndEntry.title}\n" +
        //                    "desc: ${desc}\n" +
        //                    "content: ${content}\n"
        //        )
        return Article(
            id = accountId.spacerDollar(UUID.randomUUID().toString()),
            accountId = accountId,
            feedId = feed.id,
            date =
                (syndEntry.publishedDate ?: syndEntry.updatedDate)?.takeIf { !it.isFuture(preDate) }
                    ?: preDate,
            title = syndEntry.title.decodeHTML() ?: feed.name,
            author = syndEntry.author,
            rawDescription = content ?: desc ?: "",
            shortDescription = Readability.parseToText(desc ?: content, itemLink).take(280),
            img = // Brief You
                FeedContent.listImage(
                    findThumbnail(syndEntry) ?: findThumbnail(content ?: desc),
                    itemLink,
                ),
            link = itemLink ?: "",
            updateAt = preDate,
        ).let { com.ay.briefyou.brief.reading.EmailContent.adjust(it) } // Brief You: newsletters read as feeds
            .also { com.ay.briefyou.brief.media.ArticleMedia.found(listOf(com.ay.briefyou.brief.media.FeedMedia.fromSyndEntry(it.id, syndEntry, itemLink))) } // Brief You: its episode, video and comments
    }

    fun findThumbnail(syndEntry: SyndEntry): String? {
        // Brief You: only a picture attachment; a podcast's MP3 (or a video) was taken as the
        // list's picture, which then failed to load.
        syndEntry.enclosures?.firstOrNull { it.url != null && com.ay.briefyou.brief.media.MediaFiles.kindOf(it.url, it.type) == null }?.let { // Brief You
            return it.url // Brief You
        } // Brief You

        val mediaModule = syndEntry.getModule(MediaModule.URI) as? MediaEntryModule
        if (mediaModule != null) {
            return findThumbnail(mediaModule)
        }

        return null
    }

    private fun findThumbnail(mediaModule: MediaEntryModule): String? {
        val candidates =
            buildList {
                    add(mediaModule.metadata)
                    addAll(mediaModule.mediaGroups.map { mediaGroup -> mediaGroup.metadata })
                    addAll(mediaModule.mediaContents.map { content -> content.metadata })
                }
                .flatMap { it.thumbnail.toList() }

        val thumbnail = candidates.firstOrNull()

        if (thumbnail != null) {
            return thumbnail.url.toString()
        } else {
            val imageMedia = mediaModule.mediaContents.firstOrNull { it.medium == "image" }
            if (imageMedia != null) {
                return (imageMedia.reference as? UrlReference)?.url.toString()
            }
        }
        return null
    }

    fun findThumbnail(text: String?): String? {
        text ?: return null
        val enclosure = enclosureRegex.find(text)?.groupValues?.get(1)
        if (enclosure?.isNotBlank() == true && !com.ay.briefyou.brief.media.MediaFiles.isMedia(enclosure)) { // Brief You: pictures only
            return enclosure
        }
        // From https://gitlab.com/spacecowboy/Feeder
        // Using negative lookahead to skip data: urls, being inline base64
        // And capturing original quote to use as ending quote
        // Base64 encoded images can be quite large - and crash database cursors
        return imgRegex.find(text)?.groupValues?.get(2)?.takeIf { !it.startsWith("data:") }
    }

    suspend fun queryRssIconLink(feedLink: String?, force: Boolean = false): String? { // Brief You: force
        if (feedLink.isNullOrEmpty()) return null
        val iconFinder = com.ay.briefyou.brief.feeds.SiteIconFinder(okHttpClient) // Brief You: the sharpest square icon (was BestIconFinder)
        val domain = feedLink.extractDomain()
        // Brief You: a site whose icon wasn't found is searched again once a week, not every sync
        val site = domain ?: feedLink
        if (!force && !IconLookups.shouldTry(context, site)) return null
        return iconFinder.find(domain ?: feedLink).also { // Brief You
            Log.i("RLog", "queryRssIconByLink: get $it from $domain")
            IconLookups.record(context, site, found = !it.isNullOrEmpty()) // Brief You
        }
    }

    /** Brief You: a Kagi News topic's articles with their full stories (any other feed's as they are). */
    suspend fun fullKagiStories(feed: Feed, articles: List<Article>): List<Article> =
        com.ay.briefyou.brief.kagi.KagiStories.fill(context, okHttpClient, feed, articles)

    suspend fun saveRssIcon(feedDao: FeedDao, feed: Feed, iconLink: String) {
        feedDao.update(feed.copy(icon = iconLink))
    }

    private suspend fun response(client: OkHttpClient, url: String): okhttp3.Response =
        client.newCall(Request.Builder().url(url).build()).executeAsync()
}
