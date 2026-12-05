package com.ay.briefyou.brief.notifications

import com.ay.briefyou.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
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
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.brief.filters.WatchedWords
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.feed.FeedWithArticle
import com.ay.briefyou.domain.repository.ArticleDao
import com.ay.briefyou.domain.repository.GroupDao
import java.text.NumberFormat
import com.ay.briefyou.infrastructure.di.ApplicationScope
import com.ay.briefyou.ui.page.common.ExtraName
import com.ay.briefyou.ui.page.common.NotificationGroupName
import timber.log.Timber

/**
 * The new articles as ONE notification in Android's own style (no custom layout, so it looks like
 * every other app's): the count as the title, the biggest groups on one line when collapsed;
 * expanded, a block per group (a line with its count, name and feed, then "└" and its newest
 * headline) and, when a watched word matched, a block for that on top. Buttons: Mark
 * all read and Triage. The lock screen's version shows only the count.
 *
 * Every sync calls [notify] once per feed. Each call merges its articles into what is waiting
 * (kept in SharedPreferences so it survives process death), and posting is held until the sync
 * has finished ([syncStarted], [syncFinished]) or, outside a sync, debounced ([POST_DELAY_MS]).
 * Opening the app clears it ([clearDigest]); reading articles in the app takes them out of it
 * ([articlesRead]).
 */
@Singleton
class NotificationHelper
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val coroutineScope: CoroutineScope,
    private val articleDao: ArticleDao,
    private val groupDao: GroupDao,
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
            createNotificationChannel(
                NotificationChannel(
                    NotificationGroupName.ARTICLE_WATCHED,
                    context.getString(R.string.notification_channel_watched),
                    NotificationManager.IMPORTANCE_HIGH,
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
            val groupName = runCatching { groupDao.queryById(feed.groupId)?.name }.getOrNull().orEmpty()
            mutex.withLock {
                Timber.d("notify: +${articles.size} from ${feed.name}")
                // Start fresh only if everything was swiped away AND no post is pending.
                if (postJob?.isActive != true && !pendingPost && !isShowing()) resetStored()

                val newLines =
                    articles.map {
                        listOf(
                                feed.name,
                                it.title,
                                it.id,
                                it.date.time,
                                feed.groupId,
                                groupName,
                            )
                            .joinToString(FIELD_SEP) { f -> f.toString().clean() }
                    }
                val lines = (newLines + prefs.getString(KEY_LINES, null).splitLines()).take(MAX_STORED)

                // Every article's id (with its group), not only the lines kept for showing, so
                // Mark all read and the counts cover a big first sync too.
                val idLines = articles.map { it.id.clean() + FIELD_SEP + feed.groupId.clean() }
                val known = prefs.getString(KEY_IDS, null).splitLines()
                val knownIds = known.map { it.substringBefore(FIELD_SEP) }.toHashSet()
                val ids = (idLines.filter { it.substringBefore(FIELD_SEP) !in knownIds } + known).take(MAX_IDS)
                prefs.edit {
                    putString(KEY_LINES, lines.joinToString(LINE_SEP))
                    putString(KEY_IDS, ids.joinToString(LINE_SEP))
                }

                if (runningSyncs > 0) {
                    pendingPost = true
                } else {
                    postJob?.cancel()
                    postJob =
                        coroutineScope.launch {
                            delay(POST_DELAY_MS)
                            mutex.withLock { postStored(quiet = false) }
                        }
                }
            }
        }
    }

    fun notify(feedWithArticle: FeedWithArticle) {
        notify(feedWithArticle.feed, feedWithArticle.articles)
    }

    /** A sync is starting: hold any notification until it has finished. */
    suspend fun syncStarted() {
        mutex.withLock {
            runningSyncs++
            postJob?.cancel()
        }
    }

    /** A sync (and everything after it, like the filters) has finished: post what it found, once. */
    suspend fun syncFinished() {
        mutex.withLock {
            runningSyncs = (runningSyncs - 1).coerceAtLeast(0)
            if (runningSyncs == 0 && pendingPost) {
                pendingPost = false
                postStored(quiet = false)
            }
        }
    }

    /** Called when the app comes to the foreground: the user is now reading, so drop everything. */
    fun clearDigest() {
        coroutineScope.launch {
            mutex.withLock {
                postJob?.cancel()
                pendingPost = false
                cancelAll()
                resetStored()
            }
        }
    }

    /** Articles were read in the app (Mark all as read and the like): they leave the notification. */
    fun articlesRead(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val read = ids.toSet()
        coroutineScope.launch { mutex.withLock { dropFromStored { it in read } } }
    }

    /** Like [articlesRead], for articles marked read in the database: only those still unread stay. */
    fun dropReadFromDigest() {
        coroutineScope.launch {
            mutex.withLock {
                val stored = storedIds().map { it.first }
                if (stored.isEmpty()) return@withLock
                val unread = stored.chunked(500).flatMap { articleDao.queryUnreadIdsIn(it) }.toSet()
                dropFromStored { it !in unread }
            }
        }
    }

    /** The ids of the waiting articles (for Mark all read). */
    suspend fun articleIds(): Set<String> = mutex.withLock { storedIds().map { it.first }.toSet() }

    private fun storedIds(): List<Pair<String, String>> =
        prefs.getString(KEY_IDS, null).splitLines().map {
            it.substringBefore(FIELD_SEP) to it.substringAfter(FIELD_SEP, "")
        }

    /** Removes the articles for which [gone] is true and updates the notifications (quietly) or cancels them. */
    private suspend fun dropFromStored(gone: (String) -> Boolean) {
        val before = storedIds()
        val kept = before.filterNot { gone(it.first) }
        if (kept.size == before.size) return
        if (kept.isEmpty()) {
            postJob?.cancel()
            pendingPost = false
            cancelAll()
            resetStored()
            return
        }
        val keptLines =
            prefs.getString(KEY_LINES, null).splitLines().filterNot { line ->
                line.split(FIELD_SEP).getOrNull(2)?.let(gone) == true
            }
        prefs.edit {
            putString(KEY_LINES, keptLines.joinToString(LINE_SEP))
            putString(KEY_IDS, kept.joinToString(LINE_SEP) { it.first + FIELD_SEP + it.second })
        }
        // Quietly, and only if something is on show.
        if (isShowing()) postStored(quiet = true)
    }

    private class Entry(
        val feed: String,
        val title: String,
        val id: String,
        val date: Long,
        val groupId: String,
        val groupName: String,
    )

    /** One group in the card: its count and newest article. */
    private class Bundle(val groupId: String, val name: String, val count: Int, val newest: Entry)

    private fun entries(): List<Entry> =
        prefs.getString(KEY_LINES, null).splitLines().mapNotNull { line ->
            val f = line.split(FIELD_SEP)
            if (f.size < 4) {
                null
            } else {
                Entry(
                    feed = f[0],
                    title = f[1],
                    id = f[2],
                    date = f[3].toLongOrNull() ?: 0L,
                    groupId = f.getOrElse(4) { "" },
                    groupName = f.getOrElse(5) { "" },
                )
            }
        }

    private suspend fun postStored(quiet: Boolean) {
        val entries = entries()
        val counts = storedIds().groupingBy { it.second }.eachCount()
        val total = counts.values.sum()
        if (entries.isEmpty() || total == 0) return
        WatchedWords.load(context)
        val fallbackName = context.getString(R.string.notification_channel_new_articles)
        val format = NumberFormat.getIntegerInstance()

        val watched = entries.mapNotNull { e -> WatchedWords.match(e.title)?.let { e to it } }

        // Groups by size, the biggest first (a watched word has its own block on top).
        val bundles =
            entries
                .groupBy { it.groupId }
                .map { (gid, list) ->
                    Bundle(
                        groupId = gid,
                        name = list.firstNotNullOfOrNull { it.groupName.takeIf { n -> n.isNotBlank() } } ?: fallbackName,
                        count = (counts[gid] ?: list.size).coerceAtLeast(list.size),
                        newest = list.maxBy { it.date },
                    )
                }
                .sortedWith(compareByDescending<Bundle> { it.count }.thenByDescending { it.newest.date })

        val watchedWords = watched.map { it.second }.distinctBy { it.lowercase() }
        val watchedLine =
            watched.takeIf { it.isNotEmpty() }?.let { w ->
                context.resources.getQuantityString(R.plurals.digest_watched, w.size, w.size, watchedWords.joinToString(", "))
            }
        val number = format.format(total)
        val title = context.resources.getQuantityString(R.plurals.digest_title, total, number)
        // The collapsed line: the watched words, else the biggest groups.
        val plain =
            when {
                watchedLine != null -> watchedLine
                total == 1 -> "${entries.first().feed} · ${bundles.first().name}"
                else -> countsLine(bundles)
            }

        // A single new article opens directly; otherwise the Unread list of everything.
        val openIntent =
            if (total == 1) {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ExtraName.ARTICLE_ID, entries.first().id)
                }
            } else {
                BriefShortcuts.intent(context, BriefShortcuts.Action.Unread)
            }

        // A digest with a watched word comes on the louder channel; moving between channels re-posts it, so it alerts.
        val channel = if (watched.isNotEmpty()) NotificationGroupName.ARTICLE_WATCHED else NotificationGroupName.ARTICLE_UPDATE
        if (prefs.getString(KEY_CHANNEL, null) != channel && isShowing()) notificationManager.cancel(DIGEST_ID)
        prefs.edit { putString(KEY_CHANNEL, channel) }

        val builder =
            NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(plain)
                .setNumber(total)
                .setOnlyAlertOnce(true)
                .setSilent(quiet)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion(channel, title))
                .addAction(
                    R.drawable.ic_notification,
                    context.getString(R.string.digest_mark_all_read),
                    PendingIntent.getBroadcast(
                        context,
                        DIGEST_ID,
                        Intent(context, DigestActionReceiver::class.java).setAction(DigestActionReceiver.ACTION_MARK_ALL_READ),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .addAction(
                    R.drawable.ic_shortcut_triage,
                    context.getString(R.string.shortcut_triage),
                    PendingIntent.getActivity(
                        context,
                        DIGEST_ID + 1,
                        BriefShortcuts.intent(context, BriefShortcuts.Action.Triage),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .setContentIntent(PendingIntent.getActivity(context, DIGEST_ID, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        if (bundles.size > 1) {
            builder.setSubText(context.resources.getQuantityString(R.plurals.digest_groups, bundles.size, bundles.size))
        }

        try {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(expandedText(total, entries, bundles, watched.map { it.first }, watchedLine, format)))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // The text couldn't be built: the collapsed line is posted as it is.
            Timber.w(e, "digest text failed, posting the short one")
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(plain))
        }

        try {
            notificationManager.notify(DIGEST_ID, builder.build())
        } catch (e: SecurityException) {
            Timber.w(e, "POST_NOTIFICATIONS not granted")
        }
        // Posted by the grouped version of this notification, now gone.
        cancelGrouped()
    }

    /**
     * The expanded text, in Android's own style, as plain text (Android strips bold and sizes from
     * notification text, so nothing here relies on them): for each group a line with its count, name
     * and feed, then "└ " and its newest headline; the watched words first; what is left over last.
     * Lines are cut to fit the width (a long line would wrap and push the rest out of the
     * notification's limited height).
     */
    private fun expandedText(
        total: Int,
        entries: List<Entry>,
        bundles: List<Bundle>,
        watchedEntries: List<Entry>,
        watchedLine: String?,
        format: NumberFormat,
    ): CharSequence {
        val text = StringBuilder()
        val paint = textPaint()
        val room = textRoom()

        fun cut(line: String) = TextUtils.ellipsize(line, paint, room, TextUtils.TruncateAt.END)

        /** A [head] line, then [body] under it with a branch mark. */
        fun block(head: String, body: String) {
            if (text.isNotEmpty()) text.append("\n")
            text.append(cut(head)).append("\n").append(cut(BRANCH + body))
        }

        if (total == 1) {
            val e = entries.first()
            block("${e.feed} · ${bundles.first().name}", e.title)
            return text
        }
        if (watchedLine != null) block(watchedLine, watchedEntries.first().title)
        val rows = bundles.take(if (watchedLine != null) MAX_ROWS_WATCHED else MAX_ROWS)
        rows.forEach { b -> block("${format.format(b.count)} ${b.name} · ${b.newest.feed}", b.newest.title) }
        val left = bundles.drop(rows.size)
        if (left.isNotEmpty()) {
            val articles = left.sumOf { it.count }
            text.append("\n").append(
                cut(
                    context.resources.getQuantityString(R.plurals.digest_more_groups, left.size, left.size) +
                        " · " + context.resources.getQuantityString(R.plurals.digest_more_articles, articles, format.format(articles))
                )
            )
        }
        return text
    }

    /** What the lock screen shows when notifications are hidden there: the count, never a title or a watched word. */
    private fun publicVersion(channel: String, title: String) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .build()

    private val density get() = context.resources.displayMetrics.density

    private fun textPaint() =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SP, context.resources.displayMetrics)
        }

    /** The width a line of the notification has on this phone (the text column; measured on a 412 dp phone, where about 296 dp is left). */
    private fun textRoom() = ((context.resources.configuration.screenWidthDp - TEXT_RESERVED_DP) * density).coerceAtLeast(0f)

    /** The collapsed line: "70 News · 27 Linux · 4 Daily briefs · +3", with as many groups as fit and "+N" for the rest. */
    private fun countsLine(bundles: List<Bundle>): String {
        val paint = textPaint()
        val room = textRoom()
        val format = NumberFormat.getIntegerInstance()
        val parts = bundles.map { "${format.format(it.count)} ${it.name}" }
        for (n in parts.size downTo 1) {
            val rest = parts.size - n
            val line = parts.take(n).joinToString(" · ") + if (rest > 0) " · +$rest" else ""
            if (n == 1 || paint.measureText(line) <= room) return line
        }
        return ""
    }

    private fun cancelAll() {
        notificationManager.cancel(DIGEST_ID)
        cancelGrouped()
    }

    /** The cards and headers of the grouped version of the notification (one build only), if any are still on show. */
    private fun cancelGrouped() {
        val old = prefs.getString(KEY_POSTED, null).splitLines().mapNotNull { it.toIntOrNull() }
        if (old.isEmpty()) return
        old.forEach { notificationManager.cancel(it) }
        prefs.edit { remove(KEY_POSTED) }
    }

    private fun isShowing(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.activeNotifications.any { it.id == DIGEST_ID }
    }

    private fun resetStored() {
        prefs.edit { clear() }
    }

    private fun String.clean(): String = replace(LINE_SEP, " ").replace(FIELD_SEP, " ").replace('\n', ' ').trim()

    private fun String?.splitLines(): List<String> =
        if (isNullOrEmpty()) emptyList() else split(LINE_SEP)

    private companion object {
        const val DIGEST_ID = 0x5EAD
        const val PREFS = "notification_digest"
        const val KEY_LINES = "lines2"
        const val KEY_IDS = "ids"
        const val KEY_CHANNEL = "channel"
        const val KEY_POSTED = "posted"
        /** Article ids kept for Mark all read (a few thousand: a big first sync). */
        const val MAX_IDS = 5000
        const val MAX_STORED = 300
        /** Group blocks in the expanded text; fewer with a watched-word block on top (the notification has a limited height). */
        const val MAX_ROWS = 3
        const val MAX_ROWS_WATCHED = 2
        /** The notification's text size, and what the text column loses from the screen width (measured on a 412 dp phone, where about 296 dp is left). */
        const val TEXT_SP = 14f
        const val TEXT_RESERVED_DP = 130
        /** Leads the headline under its group (a plain character every font has). */
        const val BRANCH = "\u2514 "
        const val POST_DELAY_MS = 2_000L
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
