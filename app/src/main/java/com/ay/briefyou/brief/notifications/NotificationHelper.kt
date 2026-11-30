package com.ay.briefyou.brief.notifications

import com.ay.briefyou.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Dimension
import coil3.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import com.ay.briefyou.R
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.brief.filters.WatchedWords
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.feed.FeedWithArticle
import com.ay.briefyou.domain.repository.ArticleDao
import com.ay.briefyou.domain.repository.GroupDao
import com.ay.briefyou.infrastructure.di.ApplicationScope
import com.ay.briefyou.ui.page.common.ExtraName
import com.ay.briefyou.ui.page.common.NotificationGroupName
import timber.log.Timber

/**
 * The new articles as ONE notification with a card of its own: the count large, a chip per group
 * when collapsed; expanded, a row per group (its picture, newest headline and number) and, when a
 * watched word matched, a highlighted block on top. Buttons: Mark all read and Triage.
 *
 * Every sync calls [notify] once per feed. Each call merges its articles into what is waiting
 * (kept in SharedPreferences so it survives process death), and posting is held until the sync
 * has finished ([syncStarted], [syncFinished]) or, outside a sync, debounced ([POST_DELAY_MS]).
 * Opening the app clears it ([clearDigest]); reading articles in the app takes them out of it
 * ([articlesRead]). If the card can't be built the notification is posted as plain text.
 */
@Singleton
class NotificationHelper
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val coroutineScope: CoroutineScope,
    private val articleDao: ArticleDao,
    private val groupDao: GroupDao,
    private val imageLoader: ImageLoader,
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
                                it.img.orEmpty(),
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
        val img: String,
    )

    /** One group in the card: its count, newest headline and a picture (when one of its articles has one). */
    private class Bundle(val groupId: String, val name: String, val count: Int, val newest: Entry, val imageUrl: String)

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
                    img = f.getOrElse(6) { "" },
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

        // Groups: those with a watched word first, then the one with the newest article.
        val watched = entries.mapNotNull { e -> WatchedWords.match(e.title)?.let { e to it } }
        val watchedGroups = watched.map { it.first.groupId }.toSet()
        val bundles =
            entries
                .groupBy { it.groupId }
                .map { (gid, list) ->
                    val newest = list.maxBy { it.date }
                    Bundle(
                        groupId = gid,
                        name = list.firstNotNullOfOrNull { it.groupName.takeIf { n -> n.isNotBlank() } } ?: fallbackName,
                        count = (counts[gid] ?: list.size).coerceAtLeast(list.size),
                        newest = newest,
                        imageUrl = list.sortedByDescending { it.date }.firstOrNull { it.img.isNotBlank() }?.img.orEmpty(),
                    )
                }
                .sortedWith(compareByDescending<Bundle> { it.groupId in watchedGroups }.thenByDescending { it.newest.date })

        val watchedWords = watched.map { it.second }.distinctBy { it.lowercase() }
        val watchedLine =
            watched.takeIf { it.isNotEmpty() }?.let { w ->
                context.resources.getQuantityString(R.plurals.digest_watched, w.size, w.size, watchedWords.joinToString(", "))
            }
        val title = context.resources.getQuantityString(R.plurals.digest_title, total, total)
        val plain = listOfNotNull(watchedLine, bundles.joinToString(" · ") { "${it.name} ${it.count}" }).joinToString(" · ")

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

        try {
            val rowsMax = if (watched.isNotEmpty()) MAX_ROWS_WATCHED else MAX_ROWS
            val rows = bundles.take(rowsMax)
            val thumbs = loadThumbs(rows)
            val label = context.resources.getQuantityString(R.plurals.digest_label, total)
            val watchedShort = if (watched.isNotEmpty()) " · " + context.getString(R.string.digest_watched_short, watched.size) else ""
            val pkg = context.packageName

            val collapsed =
                RemoteViews(pkg, R.layout.notification_digest_collapsed).apply {
                    setTextViewText(R.id.digest_count, total.toString())
                    setTextViewText(R.id.digest_label, label + watchedShort)
                    bundles.take(MAX_CHIPS).forEach { b ->
                        addView(
                            R.id.digest_chips,
                            RemoteViews(pkg, R.layout.notification_digest_chip).apply {
                                setTextViewText(R.id.digest_chip_text, "${b.count} ${b.name}")
                            },
                        )
                    }
                    if (bundles.size > MAX_CHIPS) {
                        addView(
                            R.id.digest_chips,
                            RemoteViews(pkg, R.layout.notification_digest_chip).apply {
                                setTextViewText(R.id.digest_chip_text, "+${bundles.size - MAX_CHIPS}")
                            },
                        )
                    }
                }
            val more = if (bundles.size > rows.size) " · " + context.getString(R.string.digest_more_groups, bundles.size - rows.size) else ""
            val expanded =
                RemoteViews(pkg, R.layout.notification_digest_expanded).apply {
                    setTextViewText(R.id.digest_count, total.toString())
                    setTextViewText(R.id.digest_label, label + more)
                    if (watched.isNotEmpty()) {
                        setViewVisibility(R.id.digest_watched, View.VISIBLE)
                        setTextViewText(R.id.digest_watched_title, (watchedLine ?: "").uppercase())
                        setTextViewText(R.id.digest_watched_text, watched.first().first.title)
                    }
                    rows.forEach { b ->
                        addView(
                            R.id.digest_rows,
                            RemoteViews(pkg, R.layout.notification_digest_row).apply {
                                setTextViewText(R.id.digest_row_name, b.name)
                                setTextViewText(R.id.digest_row_text, b.newest.title)
                                setTextViewText(R.id.digest_row_count, b.count.toString())
                                setImageViewBitmap(R.id.digest_row_thumb, thumbs[b.groupId] ?: letterTile(b.name))
                            },
                        )
                    }
                }
            builder
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(collapsed)
                .setCustomBigContentView(expanded)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // The card couldn't be built: the plain title and text are posted instead.
            Timber.w(e, "digest card failed, posting plain text")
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

    /** Pictures for the group rows, all at once, for [IMAGE_TIMEOUT_MS] at most; a late one is left out (a letter tile shows). */
    private suspend fun loadThumbs(rows: List<Bundle>): Map<String, Bitmap> {
        val result = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()
        withTimeoutOrNull(IMAGE_TIMEOUT_MS) {
            coroutineScope {
                rows
                    .filter { it.imageUrl.isNotBlank() }
                    .map { b -> async { fetch(b.imageUrl)?.let { result[b.groupId] = roundedSquare(it) } } }
                    .awaitAll()
            }
        }
        return result
    }

    private suspend fun fetch(url: String): Bitmap? =
        runCatching {
                imageLoader
                    .execute(
                        ImageRequest.Builder(context)
                            .data(url)
                            .size(width = Dimension.Pixels(THUMB_PX), height = Dimension.Pixels(THUMB_PX))
                            .allowHardware(false)
                            .build()
                    )
                    .image
                    ?.toBitmap()
            }
            .getOrNull()

    /** [src] cropped to a square from the middle, with rounded corners. */
    private fun roundedSquare(src: Bitmap): Bitmap {
        val side = minOf(src.width, src.height)
        val out = Bitmap.createBitmap(THUMB_PX, THUMB_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val r = THUMB_PX * 0.28f
        canvas.drawRoundRect(RectF(0f, 0f, THUMB_PX.toFloat(), THUMB_PX.toFloat()), r, r, paint)
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        val from = android.graphics.Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
        canvas.drawBitmap(src, from, RectF(0f, 0f, THUMB_PX.toFloat(), THUMB_PX.toFloat()), paint)
        return out
    }

    /** A plain tile with the group's first letter, for a group with no picture. */
    private fun letterTile(name: String): Bitmap {
        val out = Bitmap.createBitmap(THUMB_PX, THUMB_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = THUMB_PX * 0.28f
        paint.color = TILE_COLORS[(name.hashCode() and 0x7FFFFFFF) % TILE_COLORS.size]
        canvas.drawRoundRect(RectF(0f, 0f, THUMB_PX.toFloat(), THUMB_PX.toFloat()), r, r, paint)
        paint.color = android.graphics.Color.WHITE
        paint.textSize = THUMB_PX * 0.5f
        paint.textAlign = Paint.Align.CENTER
        paint.isFakeBoldText = true
        val letter = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        canvas.drawText(letter, THUMB_PX / 2f, THUMB_PX / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
        return out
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
        const val KEY_LINES = "lines"
        const val KEY_IDS = "ids"
        const val KEY_CHANNEL = "channel"
        const val KEY_POSTED = "posted"
        /** Article ids kept for Mark all read (a few thousand: a big first sync). */
        const val MAX_IDS = 5000
        const val MAX_STORED = 300
        /** Group chips in the collapsed card; the rest is "+N". */
        const val MAX_CHIPS = 3
        /** Group rows in the expanded card (the card is about 220 dp tall at most); 3 with the watched block. */
        const val MAX_ROWS = 4
        const val MAX_ROWS_WATCHED = 3
        const val POST_DELAY_MS = 2_000L
        const val IMAGE_TIMEOUT_MS = 3_000L
        const val THUMB_PX = 128
        val TILE_COLORS = intArrayOf(0xFF6A8F5A.toInt(), 0xFF5A6FA8.toInt(), 0xFFB5724A.toInt(), 0xFF8A5AA8.toInt(), 0xFF3F7A78.toInt())
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
