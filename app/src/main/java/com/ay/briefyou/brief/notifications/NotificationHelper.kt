package com.ay.briefyou.brief.notifications

import com.ay.briefyou.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.ay.briefyou.R
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.feed.FeedWithArticle
import com.ay.briefyou.infrastructure.di.ApplicationScope
import com.ay.briefyou.ui.page.common.ExtraName
import com.ay.briefyou.ui.page.common.NotificationGroupName
import timber.log.Timber

/**
 * Posts ONE digest notification for all new articles, instead of one notification per article
 * grouped by feed.
 *
 * Every sync calls [notify] once per feed. Each call merges its articles into a running digest
 * (persisted in SharedPreferences so it survives process death) and re-posts the same
 * notification id. Posting is debounced ([POST_DELAY_MS]) so a whole sync shows up as ONE complete
 * notification instead of a growing series of updates (Android also drops updates posted too
 * quickly). The digest shows one line per feed so no feed gets pushed out by busier ones. It resets
 * when the user dismisses it or opens the app ([clearDigest]).
 */
@Singleton
class NotificationHelper
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val coroutineScope: CoroutineScope,
    private val articleDao: com.ay.briefyou.domain.repository.ArticleDao,
) {

    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context).apply {
            createNotificationChannel(
                NotificationChannel(
                    NotificationGroupName.ARTICLE_UPDATE,
                    context.getString(R.string.notification_channel_new_articles),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            )
        }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private var postJob: Job? = null

    /** Syncs running now; while any runs, new articles are collected but nothing is posted. */
    private var runningSyncs = 0

    /** Articles were collected during a sync and are waiting for it to finish. */
    private var pendingPost = false

    fun notify(feed: Feed, articles: List<Article>) {
        if (!notificationManager.areNotificationsEnabled()) return
        if (articles.isEmpty()) return
        if (!feed.isNotification) return
        coroutineScope.launch {
            mutex.withLock {
                Timber.d("digest: +${articles.size} from ${feed.name}")
                // Start fresh only if the user swiped the digest away AND no post is pending.
                if (postJob?.isActive != true && !pendingPost && !isDigestShowing()) {
                    resetStoredDigest()
                }

                val total = prefs.getInt(KEY_COUNT, 0) + articles.size
                val newLines =
                    articles.map {
                        listOf(feed.name, it.title, it.id, it.date.time).joinToString(FIELD_SEP)
                    }
                val lines =
                    (newLines + prefs.getString(KEY_LINES, null).splitLines()).take(MAX_STORED)

                // Every article's id, not only the lines kept for showing, so Mark all read covers
                // a big first sync too.
                val ids =
                    (articles.map { it.id } + prefs.getString(KEY_IDS, null).splitLines()).distinct().take(MAX_IDS)
                prefs.edit {
                    putInt(KEY_COUNT, total)
                    putString(KEY_LINES, lines.joinToString(LINE_SEP))
                    putString(KEY_IDS, ids.joinToString(LINE_SEP))
                }

                if (runningSyncs > 0) {
                    // Brief You: during a sync, post only once it has finished (syncFinished).
                    pendingPost = true
                } else {
                    // Outside a sync: wait for any other feeds, then post once.
                    postJob?.cancel()
                    postJob =
                        coroutineScope.launch {
                            delay(POST_DELAY_MS)
                            mutex.withLock { postStored() }
                        }
                }
            }
        }
    }

    /** A sync is starting: hold any notification until it has finished. */
    suspend fun syncStarted() {
        mutex.withLock {
            runningSyncs++
            postJob?.cancel()
        }
    }

    /**
     * A sync (and everything after it, like the filters) has finished: post what it found, once.
     * Articles reported a moment later still get posted, shortly after.
     */
    suspend fun syncFinished() {
        mutex.withLock {
            runningSyncs = (runningSyncs - 1).coerceAtLeast(0)
            if (runningSyncs == 0 && pendingPost) {
                pendingPost = false
                postStored()
            }
        }
    }

    fun notify(feedWithArticle: FeedWithArticle) {
        notify(feedWithArticle.feed, feedWithArticle.articles)
    }

    /** Called when the app comes to the foreground: the user is now reading, so drop the digest. */
    fun clearDigest() {
        coroutineScope.launch {
            mutex.withLock {
                postJob?.cancel()
                notificationManager.cancel(DIGEST_ID)
                resetStoredDigest()
            }
        }
    }

    /**
     * Articles were read in the app (Mark all as read and the like): they leave the digest. When none
     * are left the notification goes away; otherwise it is updated quietly with what remains.
     */
    fun articlesRead(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val read = ids.toSet()
        coroutineScope.launch { mutex.withLock { dropFromDigest { it in read } } }
    }

    /** Like [articlesRead], for articles marked read in the database: the digest keeps only those still unread. */
    fun dropReadFromDigest() {
        coroutineScope.launch {
            mutex.withLock {
                val stored = prefs.getString(KEY_IDS, null).splitLines()
                if (stored.isEmpty()) return@withLock
                val unread = stored.chunked(500).flatMap { articleDao.queryUnreadIdsIn(it) }.toSet()
                dropFromDigest { it !in unread }
            }
        }
    }

    /** Removes the articles for which [gone] is true from the stored digest and updates or cancels the notification. */
    private fun dropFromDigest(gone: (String) -> Boolean) {
        val storedIds = prefs.getString(KEY_IDS, null).splitLines()
        val keptIds = storedIds.filterNot(gone)
        val removed = storedIds.size - keptIds.size
        if (removed == 0) return
        val keptLines =
            prefs.getString(KEY_LINES, null).splitLines().filterNot { line ->
                line.split(FIELD_SEP).getOrNull(2)?.let(gone) == true
            }
        if (keptIds.isEmpty()) {
            postJob?.cancel()
            pendingPost = false
            notificationManager.cancel(DIGEST_ID)
            resetStoredDigest()
            return
        }
        prefs.edit {
            putInt(KEY_COUNT, (prefs.getInt(KEY_COUNT, 0) - removed).coerceAtLeast(keptIds.size))
            putString(KEY_LINES, keptLines.joinToString(LINE_SEP))
            putString(KEY_IDS, keptIds.joinToString(LINE_SEP))
        }
        // Quietly (the notification is posted with "only alert once"), and only if it is on show.
        if (isDigestShowing()) postStored()
    }

    private class Entry(val feed: String, val title: String, val id: String, val date: Long)

    /** The ids of the articles in the digest (for Mark all read). */
    suspend fun digestArticleIds(): Set<String> =
        mutex.withLock {
            (prefs.getString(KEY_IDS, null).splitLines() +
                    prefs.getString(KEY_LINES, null).splitLines().mapNotNull { line ->
                        line.split(FIELD_SEP).getOrNull(2)
                    })
                .toSet()
        }

    private fun postStored() {
        val total = prefs.getInt(KEY_COUNT, 0)
        val entries =
            prefs.getString(KEY_LINES, null).splitLines().mapNotNull { line ->
                val f = line.split(FIELD_SEP)
                if (f.size < 4) null else Entry(f[0], f[1], f[2], f[3].toLongOrNull() ?: 0L)
            }
        if (total == 0 || entries.isEmpty()) return
        post(total, entries)
    }

    private fun post(total: Int, entries: List<Entry>) {
        // One line per feed, most recently updated feed first.
        val groups =
            entries.groupBy { it.feed }.values.sortedByDescending { g -> g.maxOf { it.date } }
        val feedNames = groups.map { it.first().feed }
        val title = context.resources.getQuantityString(R.plurals.digest_title, total, total)
        // Articles with a watched word: named first ("2 about Pixel, Gemma") and listed first.
        com.ay.briefyou.brief.filters.WatchedWords.load(context)
        val watched = entries.mapNotNull { e -> com.ay.briefyou.brief.filters.WatchedWords.match(e.title)?.let { e to it } }
        val watchedLine =
            watched.takeIf { it.isNotEmpty() }?.let { w ->
                context.resources.getQuantityString(
                    R.plurals.digest_watched,
                    w.size,
                    w.size,
                    w.map { it.second }.distinctBy { it.lowercase() }.joinToString(", "),
                )
            }
        // Collapsed: which feeds, not just how many.
        val collapsed =
            listOfNotNull(
                    watchedLine,
                    feedNames.take(COLLAPSED_FEEDS).joinToString(", ") +
                        if (feedNames.size > COLLAPSED_FEEDS) " +${feedNames.size - COLLAPSED_FEEDS}" else "",
                )
                .joinToString(" · ")

        val style = listStyle(title, groups, feedNames, watched.map { it.first }, watchedLine)

        // A single new article opens directly; otherwise open the app's article list.
        val openIntent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                if (total == 1) putExtra(ExtraName.ARTICLE_ID, entries.first().id)
            }

        val notification =
            NotificationCompat.Builder(context, NotificationGroupName.ARTICLE_UPDATE)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(collapsed)
                .setNumber(total)
                .setStyle(style)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .addAction(
                    R.drawable.ic_notification,
                    context.getString(R.string.digest_mark_all_read),
                    PendingIntent.getBroadcast(
                        context,
                        DIGEST_ID,
                        Intent(context, DigestActionReceiver::class.java)
                            .setAction(DigestActionReceiver.ACTION_MARK_ALL_READ),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .addAction(
                    R.drawable.ic_shortcut_triage,
                    context.getString(R.string.shortcut_triage),
                    PendingIntent.getActivity(
                        context,
                        DIGEST_ID + 1,
                        com.ay.briefyou.brief.app.BriefShortcuts.intent(
                            context,
                            com.ay.briefyou.brief.app.BriefShortcuts.Action.Triage,
                        ),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        DIGEST_ID,
                        openIntent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                )
                .build()

        try {
            notificationManager.notify(DIGEST_ID, notification)
        } catch (e: SecurityException) {
            Timber.w(e, "POST_NOTIFICATIONS not granted")
        }
    }

    /**
     * The list: one line per feed, "Variety (5) · newest title". Android 16 shows at most 6 lines
     * here (and draws them all in the same weight, so names can't be bold), so with more than 6
     * feeds it's 5 feeds and a 6th line naming the rest; no feed is silently left out.
     */
    private fun listStyle(
        title: String,
        groups: List<List<Entry>>,
        feedNames: List<String>,
        watched: List<Entry> = emptyList(),
        watchedLine: String? = null,
    ): NotificationCompat.Style {
        val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
        // Watched articles first (two at most), each with its feed; the feeds take the rest.
        val watchedShown = watched.take(MAX_WATCHED_LINES)
        watchedShown.forEach { inbox.addLine(it.feed + " · " + it.title) }
        watchedLine?.let { inbox.setSummaryText(it) }
        val lines = MAX_LINES - watchedShown.size
        val shown = if (groups.size > lines) groups.take(lines - 1) else groups
        shown.forEach { g ->
            val latest = g.maxBy { it.date }
            inbox.addLine(
                (if (g.size > 1) "${latest.feed} (${g.size})" else latest.feed) + " · " + latest.title
            )
        }
        if (groups.size > shown.size) {
            val rest = feedNames.drop(shown.size)
            inbox.addLine(
                context.getString(R.string.digest_more_feeds, rest.size, rest.joinToString(", "))
            )
        }

        return inbox
    }

    private fun isDigestShowing(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.activeNotifications.any { it.id == DIGEST_ID }
    }

    private fun resetStoredDigest() {
        prefs.edit { clear() }
    }

    private fun String?.splitLines(): List<String> =
        if (isNullOrEmpty()) emptyList() else split(LINE_SEP)

    private companion object {
        const val DIGEST_ID = 0x5EAD
        const val PREFS = "notification_digest"
        const val KEY_COUNT = "count"
        const val KEY_LINES = "lines"
        const val KEY_IDS = "ids"
        /** Article ids kept for Mark all read (a few thousand: a big first sync). */
        const val MAX_IDS = 5000
        /** Lines in the expanded digest: Android 16 shows 6 at most (feeds, or 5 and "+N more"). */
        const val MAX_LINES = 6
        /** Watched articles listed by name at the top of the digest. */
        const val MAX_WATCHED_LINES = 2
        /** Feeds named in the collapsed digest. */
        const val COLLAPSED_FEEDS = 4
        const val MAX_STORED = 300
        const val POST_DELAY_MS = 2_000L
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
