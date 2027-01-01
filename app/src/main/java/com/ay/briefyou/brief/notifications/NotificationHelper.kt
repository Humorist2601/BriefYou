package com.ay.briefyou.brief.notifications

import com.ay.briefyou.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import com.ay.briefyou.ui.ext.dataStore
import com.ay.briefyou.infrastructure.preference.BriefSwitch
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.content.edit
import androidx.core.graphics.PathParser
import androidx.core.graphics.drawable.IconCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.ay.briefyou.R
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.brief.feeds.GroupIcons
import com.ay.briefyou.brief.feeds.SymbolIcons
import com.ay.briefyou.brief.filters.WatchedWords
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.feed.FeedWithArticle
import com.ay.briefyou.domain.repository.ArticleDao
import com.ay.briefyou.domain.repository.GroupDao
import java.text.NumberFormat
import com.ay.briefyou.infrastructure.di.ApplicationScope
import com.ay.briefyou.ui.component.EMOJI_PREFIX
import com.ay.briefyou.ui.page.common.ExtraName
import com.ay.briefyou.ui.page.common.NotificationGroupName
import timber.log.Timber

/**
 * The new articles as ONE notification in Android's own chat layout (no custom layout, so it looks
 * like every other app's): the count as the title and the biggest groups with their sizes when
 * collapsed; expanded, a "message" per group (its icon as the avatar, its name and count, a line per feed with its
 * count and newest headline) and, when a watched word matched, one for that on top. Buttons: Mark all read
 * and Triage. The lock screen's version shows only the count.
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

    /** One group in the card: its count, newest article and its feeds (count and newest article each, the biggest first). */
    private class Bundle(val groupId: String, val name: String, val count: Int, val newest: Entry, val feeds: List<Pair<Int, Entry>>)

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
        if (entries.isEmpty() || counts.values.sum() == 0) return
        val feedCounts =
            runCatching {
                storedIds().map { it.first }.chunked(500).flatMap { articleDao.queryCountPerFeedIn(it) }
                    .groupBy { it.groupId to it.name }.mapValues { (_, l) -> l.sumOf { it.c } }
            }.getOrDefault(emptyMap())
        post(entries, counts, feedCounts, quiet, test = false)
    }

    /**
     * Posts a digest built from the newest unread articles, silently and under its own id, so you
     * can see how it looks without waiting for new ones. It doesn't touch the waiting list.
     * False when there is nothing unread to show.
     */
    suspend fun sendTest(accountId: Int): Boolean {
        val rows = articleDao.queryLatestUnreadArticles(accountId, TEST_LIMIT).first()
        if (rows.isEmpty()) return false
        val names = HashMap<String, String>()
        val entries =
            rows.map { r ->
                val gid = r.feed.groupId
                Entry(
                    feed = r.feed.name,
                    title = r.article.title,
                    id = r.article.id,
                    date = r.article.date.time,
                    groupId = gid,
                    groupName = names.getOrPut(gid) { runCatching { groupDao.queryById(gid)?.name }.getOrNull().orEmpty() },
                )
            }
        // The shown headlines are the newest ones; the counts cover every unread article.
        val perFeed = runCatching { articleDao.queryUnreadCountPerFeed(accountId) }.getOrDefault(emptyList())
        val feedCounts = perFeed.associate { (it.groupId to it.name) to it.c }
        val counts = perFeed.groupBy { it.groupId }.mapValues { (_, l) -> l.sumOf { it.c } }.ifEmpty { entries.groupingBy { it.groupId }.eachCount() }
        mutex.withLock {
            // The test notification's Mark all read must work too: it marks the headlines it lists.
            prefs.edit { putString(KEY_IDS, entries.joinToString(LINE_SEP) { it.id.clean() + FIELD_SEP + it.groupId.clean() }) }
            post(entries, counts, feedCounts, quiet = true, test = true)
        }
        return true
    }

    private suspend fun post(entries: List<Entry>, counts: Map<String, Int>, feedCounts: Map<Pair<String, String>, Int>, quiet: Boolean, test: Boolean) {
        val total = counts.values.sum()
        WatchedWords.load(context)
        val fallbackName = context.getString(R.string.notification_channel_new_articles)
        val format = NumberFormat.getIntegerInstance()

        val watched = entries.mapNotNull { e -> WatchedWords.match(e.title)?.let { e to it } }

        // Groups by size, the biggest first (a watched word has its own block on top).
        val shownBundles =
            entries
                .groupBy { it.groupId }
                .map { (gid, list) ->
                    Bundle(
                        groupId = gid,
                        name = list.firstNotNullOfOrNull { it.groupName.takeIf { n -> n.isNotBlank() } } ?: fallbackName,
                        count = (counts[gid] ?: list.size).coerceAtLeast(list.size),
                        newest = list.maxBy { it.date },
                        feeds =
                            (list.groupBy { it.feed }
                                .map { (name, l) -> maxOf(l.size, feedCounts[gid to name] ?: 0) to l.maxBy { it.date } } +
                                // Feeds with unread articles but none among the kept headlines (the newest ones may all be from
                                // one feed): listed with their count and no headline, so every feed of the group shows.
                                feedCounts
                                    .filter { (k, c) -> k.first == gid && c > 0 && list.none { it.feed == k.second } }
                                    .map { (k, c) -> c to Entry(k.second, "", "", 0L, gid, "") })
                                .sortedWith(compareByDescending<Pair<Int, Entry>> { it.first }.thenByDescending { it.second.date }),
                    )
                }
                .sortedWith(compareByDescending<Bundle> { it.count }.thenByDescending { it.newest.date })
        // Groups whose articles are all older than the headlines kept (a big first sync): counted, listed last, without a headline.
        val extraBundles =
            counts.filter { (gid, c) -> c > 0 && shownBundles.none { it.groupId == gid } }
                .map { (gid, c) ->
                    val name = runCatching { groupDao.queryById(gid)?.name }.getOrNull().orEmpty().ifBlank { fallbackName }
                    Bundle(gid, name, c, Entry("", "", "", 0L, gid, name), emptyList())
                }
                .sortedByDescending { it.count }
        val bundles = shownBundles + extraBundles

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

        // A single new article opens directly; otherwise the Feeds page or the Flow page, as chosen in Feed settings.
        // Brief You: for a feed set to open In browser, the tap opens the article's page there (Feed settings can turn this off).
        val browserLink =
            if (total == 1 && context.dataStore.data.first().let { BriefSwitch.fromPreferences(it)[BriefSwitch.NotifyFollowsBrowser] != false }) {
                runCatching { articleDao.queryById(entries.first().id) }.getOrNull()
                    ?.takeIf { it.feed.isBrowser && it.article.link.isNotBlank() }
                    ?.article?.link
            } else null
        val openIntent =
            if (browserLink != null) {
                Intent(Intent.ACTION_VIEW, android.net.Uri.parse(browserLink)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else if (total == 1) {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ExtraName.ARTICLE_ID, entries.first().id)
                }
            } else {
                val toFlow = context.dataStore.data.first().let { BriefSwitch.fromPreferences(it)[BriefSwitch.NotifyOpensFlow] == true }
                BriefShortcuts.intent(context, if (toFlow) BriefShortcuts.Action.Unread else BriefShortcuts.Action.Home)
            }

        // A digest with a watched word comes on the louder channel; moving between channels re-posts it, so it alerts.
        val channel = if (watched.isNotEmpty()) NotificationGroupName.ARTICLE_WATCHED else NotificationGroupName.ARTICLE_UPDATE
        if (!test) {
            if (prefs.getString(KEY_CHANNEL, null) != channel && isShowing()) notificationManager.cancel(DIGEST_ID)
            prefs.edit { putString(KEY_CHANNEL, channel) }
        }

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
            builder.setStyle(messagingStyle(title, total, bundles, watched.map { it.first }, watchedLine, format))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // The chat layout couldn't be built: the collapsed line is posted as it is.
            Timber.w(e, "digest layout failed, posting the short one")
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(plain))
        }

        try {
            notificationManager.notify(if (test) TEST_ID else DIGEST_ID, builder.build())
        } catch (e: SecurityException) {
            Timber.w(e, "POST_NOTIFICATIONS not granted")
        }
        // Posted by the grouped version of this notification, now gone.
        if (!test) cancelGrouped()
    }

    /**
     * The expanded view, in Android's chat layout: a "message" per group, its icon as the avatar,
     * its name and count as the sender and its newest headline as the text; the watched words
     * first; what is left over last. Headlines are cut to one line (a long one would wrap and push
     * the rest out of the notification's limited height).
     */
    private suspend fun messagingStyle(
        title: String,
        total: Int,
        bundles: List<Bundle>,
        watchedEntries: List<Entry>,
        watchedLine: String?,
        format: NumberFormat,
    ): NotificationCompat.MessagingStyle {
        // Groups without a headline (only counted) never get a message of their own; they go into the "+N groups" one.
        val rows = bundles.filter { it.feeds.isNotEmpty() }.take(if (total == 1) 1 else if (watchedLine != null) MAX_ROWS_WATCHED else MAX_ROWS)
        val left = if (total == 1) emptyList() else bundles.filter { it !in rows }
        val icons =
            withContext(Dispatchers.IO) {
                val byGroup = rows.mapNotNull { b -> avatar(GroupIcons.peek(context, b.groupId), R.drawable.ic_digest_folder, null)?.let { b.groupId to it } }.toMap()
                Triple(
                    byGroup,
                    if (watchedLine != null) avatar(null, R.drawable.ic_digest_watch, null) else null,
                    if (left.isNotEmpty()) avatar(null, 0, "+${left.size}") else null,
                )
            }
        val paint = textPaint()
        // The messages' text starts where the title does (the avatar sits to its left), so it has the whole text column.
        val room = textRoom()
        // One line each: a line break or a run of spaces in a title or name would add lines the height has no room for.
        fun cut(text: String) = TextUtils.ellipsize(text.replace(Regex("\\s+"), " ").trim(), paint, room, TextUtils.TruncateAt.END).toString()

        val me = Person.Builder().setName(context.applicationInfo.loadLabel(context.packageManager).toString()).build()
        val style = NotificationCompat.MessagingStyle(me).setConversationTitle(title).setGroupConversation(true)
        // Oldest first, a second apart, so the order stays as it is added.
        var at = System.currentTimeMillis() - 60_000L
        fun add(name: String, key: String, icon: IconCompat?, text: String) {
            val person = Person.Builder().setName(name).setKey(key).apply { if (icon != null) setIcon(icon) }.build()
            style.addMessage(text, at, person)
            at += 1_000L
        }

        if (total == 1) {
            val b = rows.first()
            add("${b.newest.feed} · ${b.name}", b.groupId, icons.first[b.groupId], cut(b.newest.title))
            return style
        }
        // The feed's name comes before the headline, so you see where each one is from.
        fun headline(e: Entry) = cut("${e.feed} · ${e.title}")
        // Inside each message, one line per feed: "Feed (n) · newest headline". The notification has room for about
        // MAX_TEXT_LINES lines in all (a message's name counts as one): when it is too tall Android drops the OLDEST message,
        // which is the biggest group, so the lines are shared out before posting: each group gets one, then the biggest
        // groups get more (up to MAX_FEED_LINES, ending with "+N more: names" when a group has more feeds than that).
        val spare =
            MAX_TEXT_LINES -
                (if (watchedLine != null) 1 + minOf(2, watchedEntries.size) else 0) -
                (if (left.isNotEmpty()) 2 else 0) -
                rows.size * 2
        val lineCount = IntArray(rows.size) { 1 }
        var extra = spare
        var grew = true
        while (extra > 0 && grew) {
            grew = false
            for (i in rows.indices) {
                if (extra > 0 && lineCount[i] < minOf(rows[i].feeds.size, MAX_FEED_LINES)) {
                    lineCount[i]++
                    extra--
                    grew = true
                }
            }
        }
        fun feedLines(b: Bundle, maxLines: Int): String {
            // One line only: the biggest feed with its headline (a "+N more" line alone would hide it).
            val shown = if (b.feeds.size <= maxLines) b.feeds else b.feeds.take((maxLines - 1).coerceAtLeast(1))
            val lines = shown.map { (n, e) -> cut(if (e.title.isBlank()) "${e.feed} (${format.format(n)})" else "${e.feed} (${format.format(n)}) · ${e.title}") }.toMutableList()
            val rest = b.feeds.drop(shown.size)
            if (rest.isNotEmpty() && maxLines > 1) lines += cut(context.getString(R.string.digest_more_feeds, rest.size, rest.joinToString(", ") { it.second.feed }))
            return lines.joinToString("\n")
        }
        if (watchedLine != null) add(watchedLine, "watched", icons.second, watchedEntries.take(2).joinToString("\n") { headline(it) })
        rows.forEachIndexed { i, b -> add("${b.name} · ${format.format(b.count)}", b.groupId, icons.first[b.groupId], feedLines(b, lineCount[i])) }
        if (left.isNotEmpty()) {
            // "+4 groups · 15" over the names of those groups: this is the last message, so it is what the collapsed notification shows.
            add(
                context.resources.getQuantityString(R.plurals.digest_more_groups, left.size, left.size, format.format(left.sumOf { it.count })),
                "more",
                icons.third,
                cut(left.joinToString(", ") { it.name }),
            )
        }
        return style
    }

    /**
     * A round avatar for a group: its Material icon, emoji or picture, or the [fallback] drawing, or
     * [label] as text. Drawn in the colours of the theme it is posted in.
     */
    private fun avatar(icon: String?, fallback: Int, label: String?): IconCompat? =
        runCatching {
            val d = (AVATAR_DP * density).toInt().coerceAtLeast(1)
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val bg = if (night) 0xFF4A3F66.toInt() else 0xFFE9DDFF.toInt()
            val fg = if (night) 0xFFE9DDFF.toInt() else 0xFF23005C.toInt()
            val out = Bitmap.createBitmap(d, d, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val picture = GroupIcons.imageFile(icon)
            if (picture != null) {
                val src = BitmapFactory.decodeFile(picture.path, BitmapFactory.Options().apply { inSampleSize = 2 }) ?: return@runCatching null
                canvas.drawCircle(d / 2f, d / 2f, d / 2f, paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                val side = minOf(src.width, src.height)
                val from = Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
                canvas.drawBitmap(src, from, RectF(0f, 0f, d.toFloat(), d.toFloat()), paint)
            } else {
                paint.color = bg
                canvas.drawCircle(d / 2f, d / 2f, d / 2f, paint)
                paint.color = fg
                val inner = d * 0.56f
                val off = (d - inner) / 2f
                val path = SymbolIcons.pathData(icon)?.let { PathParser.createPathFromPathData(it) }
                when {
                    path != null -> {
                        path.transform(Matrix().apply { setScale(inner / 960f, inner / 960f); postTranslate(off, off) })
                        canvas.drawPath(path, paint)
                    }
                    icon != null && icon.startsWith(EMOJI_PREFIX) -> {
                        paint.textSize = inner * 0.9f
                        paint.textAlign = Paint.Align.CENTER
                        canvas.drawText(icon.removePrefix(EMOJI_PREFIX), d / 2f, d / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
                    }
                    label != null -> {
                        paint.textSize = d * 0.38f
                        // The app's own Google Sans Flex (a variable font), at bold; the system bold if it can't be loaded.
                        paint.typeface = runCatching { ResourcesCompat.getFont(context, R.font.google_sans_flex) }.getOrNull() ?: Typeface.DEFAULT_BOLD
                        paint.fontVariationSettings = "'wght' 700"
                        paint.textAlign = Paint.Align.CENTER
                        canvas.drawText(label, d / 2f, d / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
                    }
                    else -> {
                        val drawable = ContextCompat.getDrawable(context, fallback)?.mutate() ?: return@runCatching null
                        drawable.setTint(fg)
                        drawable.setBounds(off.toInt(), off.toInt(), (off + inner).toInt(), (off + inner).toInt())
                        drawable.draw(canvas)
                    }
                }
            }
            IconCompat.createWithBitmap(out)
        }.getOrNull()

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
        const val MAX_FEED_LINES = 3
        /** Lines of text the expanded notification shows in all, names included (9 fits; with 12 Android dropped the biggest group). */
        const val MAX_TEXT_LINES = 9
        /** The notification's text size, and what the text column loses from the screen width (measured on a 412 dp phone, where about 296 dp is left). */
        const val TEXT_SP = 14f
        const val TEXT_RESERVED_DP = 124
        /** The size of a group's avatar. */
        const val AVATAR_DP = 40f
        /** The test notification's id (apart from the real digest's) and how many unread articles it is built from. */
        const val TEST_ID = 0x5EAF
        const val TEST_LIMIT = 300
        const val POST_DELAY_MS = 2_000L
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
