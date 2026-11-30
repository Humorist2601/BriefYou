package com.ay.briefyou.brief.notifications

import com.ay.briefyou.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.PathParser
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.ay.briefyou.R
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.brief.filters.WatchedWords
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.feed.FeedWithArticle
import com.ay.briefyou.domain.repository.ArticleDao
import com.ay.briefyou.domain.repository.GroupDao
import com.ay.briefyou.brief.feeds.GroupIcons
import com.ay.briefyou.brief.feeds.SymbolIcons
import com.ay.briefyou.ui.component.EMOJI_PREFIX
import java.text.NumberFormat
import com.ay.briefyou.infrastructure.di.ApplicationScope
import com.ay.briefyou.ui.page.common.ExtraName
import com.ay.briefyou.ui.page.common.NotificationGroupName
import timber.log.Timber

/**
 * The new articles as ONE notification with a card of its own: the count in the hero's cookie, a chip
 * per group when collapsed; expanded, a row per group (its small icon and name, the feed and headline
 * of its newest article, its number; a tap opens that group) and, when a watched word matched, a
 * highlighted block on top. Buttons: Mark all read and Triage. The lock screen's version shows only
 * the count.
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

        // Groups: those with a watched word first, then the one with the newest article.
        val watched = entries.mapNotNull { e -> WatchedWords.match(e.title)?.let { e to it } }
        val watchedGroups = watched.map { it.first.groupId }.toSet()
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
                .sortedWith(compareByDescending<Bundle> { it.groupId in watchedGroups }.thenByDescending { it.newest.date })

        val watchedWords = watched.map { it.second }.distinctBy { it.lowercase() }
        val watchedLine =
            watched.takeIf { it.isNotEmpty() }?.let { w ->
                context.resources.getQuantityString(R.plurals.digest_watched, w.size, w.size, watchedWords.joinToString(", "))
            }
        val number = NumberFormat.getIntegerInstance().format(total)
        val title = context.resources.getQuantityString(R.plurals.digest_title, total, number)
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
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion(channel, title, null, total))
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
            // The card is about 220 dp tall at most: three group rows, two with the watched block.
            val rowsMax = if (watched.isNotEmpty()) MAX_ROWS_WATCHED else MAX_ROWS
            val rows = bundles.take(rowsMax)
            val groupIcons = loadGroupIcons(rows)
            val sentence = watchedLine ?: context.resources.getQuantityString(R.plurals.digest_label, total)
            val pkg = context.packageName

            val collapsed =
                RemoteViews(pkg, R.layout.notification_digest_collapsed).apply {
                    setCookie(this, number)
                    setTextViewText(R.id.digest_label, sentence)
                    fitChips(bundles).forEach { addChip(this, pkg, it) }
                }
            val more = if (bundles.size > rows.size) " · " + context.getString(R.string.digest_more_groups, bundles.size - rows.size) else ""
            val expanded =
                RemoteViews(pkg, R.layout.notification_digest_expanded).apply {
                    setCookie(this, number)
                    setTextViewText(R.id.digest_label, sentence + more)
                    val positions = rows.size + if (watched.isNotEmpty()) 1 else 0
                    var at = 0
                    if (watched.isNotEmpty()) {
                        addView(
                            R.id.digest_rows,
                            RemoteViews(pkg, R.layout.notification_digest_watch).apply {
                                setTextViewText(R.id.digest_watched_title, context.getString(R.string.digest_watched_label, watched.size).uppercase())
                                setTextViewText(R.id.digest_watched_text, watched.first().first.title)
                            },
                        )
                        at++
                    }
                    rows.forEach { b ->
                        addView(
                            R.id.digest_rows,
                            RemoteViews(pkg, R.layout.notification_digest_row).apply {
                                setInt(
                                    R.id.digest_row_root,
                                    "setBackgroundResource",
                                    when {
                                        positions == 1 -> R.drawable.bg_digest_row_single
                                        at == 0 -> R.drawable.bg_digest_row_first
                                        at == positions - 1 -> R.drawable.bg_digest_row_last
                                        else -> R.drawable.bg_digest_row_middle
                                    },
                                )
                                setTextViewText(R.id.digest_row_name, b.name.uppercase())
                                setTextViewText(R.id.digest_row_feed, " · " + b.newest.feed)
                                setTextViewText(R.id.digest_row_text, b.newest.title)
                                setTextViewText(R.id.digest_row_count, NumberFormat.getIntegerInstance().format(b.count))
                                groupIcons[b.groupId]?.let { setImageViewBitmap(R.id.digest_row_group_icon, it) }
                                    ?: setViewVisibility(R.id.digest_row_group_icon, View.GONE)
                                // A row opens its group's list (a single article opens that article).
                                setOnClickPendingIntent(R.id.digest_row_root, rowIntent(b.groupId, total == 1, openIntent))
                            },
                        )
                        at++
                    }
                }
            builder
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(collapsed)
                .setCustomBigContentView(expanded)
                .setPublicVersion(publicVersion(channel, title, number, total))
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

    /** The count in the cookie; four digits and more get a smaller size so they fit. */
    private fun setCookie(views: RemoteViews, number: String) {
        views.setTextViewText(R.id.digest_count, number)
        val size = when {
            number.length <= 2 -> 17f
            number.length <= 4 -> 13f
            else -> 11f
        }
        views.setTextViewTextSize(R.id.digest_count, TypedValue.COMPLEX_UNIT_SP, size)
    }

    private fun addChip(views: RemoteViews, pkg: String, text: String) {
        views.addView(
            R.id.digest_chips,
            RemoteViews(pkg, R.layout.notification_digest_chip).apply { setTextViewText(R.id.digest_chip_text, text) },
        )
    }

    /**
     * What the lock screen shows when notifications are hidden there: the cookie and "new articles",
     * never a title or a watched word. [number] null = plain text only (the card couldn't be built).
     */
    private fun publicVersion(channel: String, title: String, number: String?, total: Int) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .apply {
                if (number != null) {
                    val views =
                        RemoteViews(context.packageName, R.layout.notification_digest_collapsed).apply {
                            setCookie(this, number)
                            setTextViewText(R.id.digest_label, context.resources.getQuantityString(R.plurals.digest_label, total))
                            setViewVisibility(R.id.digest_chips, View.GONE)
                        }
                    setStyle(NotificationCompat.DecoratedCustomViewStyle()).setCustomContentView(views)
                }
            }
            .build()

    /** The tap on a group's row: its list in the app, or the one article when that is all there is. */
    private fun rowIntent(groupId: String, single: Boolean, openIntent: Intent): PendingIntent {
        val intent =
            if (single || groupId.isEmpty()) openIntent
            else
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ExtraName.GROUP_ID, groupId)
                }
        // One request code per group: the extras alone would not tell two rows apart.
        return PendingIntent.getActivity(
            context,
            ROW_REQUEST + (groupId.hashCode() and 0xFFF),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private val density get() = context.resources.displayMetrics.density

    /**
     * The collapsed card's chips: the biggest groups as "count name" and "+N" for the rest. The names
     * shrink with an ellipsis to fit the width this phone leaves for them (the count never does); on a
     * narrow phone there is one chip instead of two.
     */
    private fun fitChips(bundles: List<Bundle>): List<String> {
        val metrics = context.resources.displayMetrics
        val paint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11.5f, metrics)
            }
        val chrome = CHIP_CHROME_DP * density
        val room = ((context.resources.configuration.screenWidthDp - CHIP_RESERVED_DP) * density).coerceAtLeast(0f)
        val format = NumberFormat.getIntegerInstance()
        for (count in MAX_CHIPS downTo 1) {
            val shown = bundles.take(count)
            val plus = (bundles.size - shown.size).takeIf { it > 0 }?.let { "+$it" }
            val labels = shown.map { "${format.format(it.count)} ${it.name}" }
            val widths = labels.map { paint.measureText(it) }
            val budget = (room - (plus?.let { paint.measureText(it) + chrome } ?: 0f) - chrome * labels.size).coerceAtLeast(0f)
            // Short names keep their width; what they leave over goes to the long ones.
            val share = budget / labels.size
            val longOnes = widths.count { it > share }
            val leftover = widths.filter { it <= share }.sumOf { (share - it).toDouble() }.toFloat()
            val caps = widths.map { if (it <= share || longOnes == 0) it else share + leftover / longOnes }
            if (count == 1 || widths.sum() <= budget || caps.min() >= CHIP_MIN_TEXT_DP * density) {
                val fitted = labels.mapIndexed { i, l -> TextUtils.ellipsize(l, paint, caps[i], TextUtils.TruncateAt.END).toString() }
                return fitted + listOfNotNull(plus)
            }
        }
        return emptyList()
    }

    /** Each row's group icon as a small bitmap, as the app shows it: the drawing, emoji or picture chosen for the group, else the folder. */
    private suspend fun loadGroupIcons(rows: List<Bundle>): Map<String, Bitmap> =
        withContext(Dispatchers.IO) {
            val d = (GROUP_ICON_DP * density).toInt().coerceAtLeast(1)
            rows.mapNotNull { b ->
                val bmp = runCatching { groupIconBitmap(GroupIcons.peek(context, b.groupId), d) }.getOrNull()
                bmp?.let { b.groupId to it }
            }.toMap()
        }

    private fun groupIconBitmap(icon: String?, d: Int): Bitmap? {
        val accent = context.getColor(R.color.digest_accent)
        val out = Bitmap.createBitmap(d, d, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = SymbolIcons.pathData(icon)?.let { PathParser.createPathFromPathData(it) }
        val picture = GroupIcons.imageFile(icon)
        when {
            path != null -> {
                paint.color = accent
                path.transform(Matrix().apply { setScale(d / 960f, d / 960f) })
                canvas.drawPath(path, paint)
            }
            icon != null && icon.startsWith(EMOJI_PREFIX) -> {
                paint.textSize = d * 0.85f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(icon.removePrefix(EMOJI_PREFIX), d / 2f, d / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
            }
            picture != null -> {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                val src = BitmapFactory.decodeFile(picture.path, opts) ?: return null
                canvas.drawCircle(d / 2f, d / 2f, d / 2f, paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                val side = minOf(src.width, src.height)
                val from = android.graphics.Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
                canvas.drawBitmap(src, from, RectF(0f, 0f, d.toFloat(), d.toFloat()), paint)
            }
            else -> {
                val folder = ContextCompat.getDrawable(context, R.drawable.ic_digest_folder)?.mutate() ?: return null
                folder.setTint(accent)
                folder.setBounds(0, 0, d, d)
                folder.draw(canvas)
            }
        }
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
        const val KEY_LINES = "lines2"
        const val KEY_IDS = "ids"
        const val KEY_CHANNEL = "channel"
        const val KEY_POSTED = "posted"
        /** Article ids kept for Mark all read (a few thousand: a big first sync). */
        const val MAX_IDS = 5000
        const val MAX_STORED = 300
        /** Group chips in the collapsed card; the rest is "+N". */
        const val MAX_CHIPS = 2
        /** Group rows in the expanded card (the card is about 220 dp tall at most); 3 with the watched block. */
        const val MAX_ROWS = 3
        const val MAX_ROWS_WATCHED = 2
        /** The group icon beside a row's name. */
        const val GROUP_ICON_DP = 12f
        /** A chip's padding and gap; and what the collapsed card takes from the screen width before the chips (measured on a 412 dp phone, where about 209 dp is left). */
        const val CHIP_CHROME_DP = 21f
        const val CHIP_RESERVED_DP = 203
        /** Narrower than this a chip's name is not worth showing: one chip instead of two. */
        const val CHIP_MIN_TEXT_DP = 44f
        const val ROW_REQUEST = 0x6000
        const val POST_DELAY_MS = 2_000L
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
