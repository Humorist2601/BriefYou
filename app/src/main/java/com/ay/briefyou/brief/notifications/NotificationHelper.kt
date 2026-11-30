package com.ay.briefyou.brief.notifications

import com.ay.briefyou.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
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
 * New articles as grouped notifications: one Android notification group per Brief You group
 * (Games, Entertainment, ...), each article its own card inside it (a big picture when it has one,
 * a small one beside the text, or just text), all posted together in one burst with one sound.
 *
 * Every sync calls [notify] once per feed. Each call merges its articles into what is waiting
 * (kept in SharedPreferences so it survives process death), and posting is held until the sync
 * has finished ([syncStarted], [syncFinished]) or, outside a sync, debounced ([POST_DELAY_MS]).
 * Only the lead group's header makes a sound (the group with a watched word, else the newest);
 * every card and the other headers are silent. The cards a group shows are limited (see
 * [cardsPerGroup]) and its header counts the rest. Opening the app clears everything
 * ([clearDigest]); reading articles in the app takes their cards away ([articlesRead]).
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
                                it.shortDescription,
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
                cancelPosted()
                resetStored()
            }
        }
    }

    /** Articles were read in the app (Mark all as read and the like): their cards go away. */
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

    /** The ids of the waiting articles, all of them or those of one group (for Mark all read). */
    suspend fun articleIds(groupId: String? = null): Set<String> =
        mutex.withLock {
            storedIds().filter { groupId == null || it.second == groupId }.map { it.first }.toSet()
        }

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
            cancelPosted()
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
        val snippet: String,
    )

    private class Bundle(
        val groupId: String,
        val name: String,
        val count: Int,
        val cards: List<Entry>,
        val watchedWords: List<String>,
        val newest: Long,
    )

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
                    snippet = f.getOrElse(7) { "" },
                )
            }
        }

    /** Cards a group may show: 5, fewer when many groups share the budget of [MAX_POSTS] notifications. */
    private fun cardsPerGroup(groups: Int): Int =
        ((MAX_POSTS - groups) / groups.coerceAtLeast(1)).coerceIn(1, MAX_CARDS)

    private suspend fun postStored(quiet: Boolean) {
        val entries = entries()
        val counts = storedIds().groupingBy { it.second }.eachCount()
        if (entries.isEmpty() || counts.isEmpty()) return
        WatchedWords.load(context)
        val fallbackName = context.getString(R.string.notification_channel_new_articles)

        // Groups, the one with the newest article first; at most MAX_GROUPS get a bundle.
        val all =
            entries.groupBy { it.groupId }.map { (gid, list) ->
                val sorted = WatchedWords.watchedFirst(list.sortedByDescending { it.date }) { it.title }
                Bundle(
                    groupId = gid,
                    name = list.firstNotNullOfOrNull { it.groupName.takeIf { n -> n.isNotBlank() } } ?: fallbackName,
                    count = (counts[gid] ?: list.size).coerceAtLeast(list.size),
                    cards = sorted,
                    watchedWords = list.mapNotNull { WatchedWords.match(it.title) }.distinctBy { it.lowercase() },
                    newest = list.maxOf { it.date },
                )
            }
        val ordered = all.sortedWith(compareByDescending<Bundle> { it.watchedWords.isNotEmpty() }.thenByDescending { it.newest })
        val shown = ordered.take(MAX_GROUPS)
        val folded = ordered.drop(MAX_GROUPS)
        val perGroup = cardsPerGroup(shown.size)
        val bundles = shown.map { Bundle(it.groupId, it.name, it.count, it.cards.take(perGroup), it.watchedWords, it.newest) }

        val images = loadImages(bundles.flatMap { it.cards })

        val posted = mutableSetOf<Int>()
        val oldPosted = prefs.getString(KEY_POSTED, null).splitLines().mapNotNull { it.toIntOrNull() }.toSet()
        try {
            bundles.forEachIndexed { index, b ->
                val lead = index == 0
                val key = groupKey(b.groupId)
                val summaryId = summaryId(b.groupId)
                posted += summaryId
                notificationManager.notify(
                    summaryId,
                    summary(b, key, lead, quiet, if (lead) folded else emptyList()),
                )
                paced()
                b.cards.forEach { e ->
                    val id = cardId(e.id)
                    posted += id
                    notificationManager.notify(id, card(e, key, b.watchedWords.isNotEmpty(), quiet, images[e.id]))
                    paced()
                }
            }
        } catch (e: SecurityException) {
            Timber.w(e, "POST_NOTIFICATIONS not granted")
        }
        // What an earlier post showed and this one does not (read, or pushed out) goes away; so does the old single digest.
        (oldPosted - posted).forEach { notificationManager.cancel(it) }
        notificationManager.cancel(LEGACY_DIGEST_ID)
        prefs.edit { putString(KEY_POSTED, posted.joinToString(LINE_SEP)) }
    }

    /** Android drops notifications posted faster than 5 a second, so a burst is spaced out a little. */
    private suspend fun paced() = delay(POST_GAP_MS)

    /** Pictures for the cards, all at once, for [IMAGE_TIMEOUT_MS] at most; one that is late is left out. */
    private suspend fun loadImages(cards: List<Entry>): Map<String, Bitmap> {
        val withImage = cards.filter { it.img.isNotBlank() }
        if (withImage.isEmpty()) return emptyMap()
        val result = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()
        withTimeoutOrNull(IMAGE_TIMEOUT_MS) {
            coroutineScope {
                withImage
                    .map { e ->
                        async {
                            fetch(e.img, BIG_W, BIG_H)?.let { result[e.id] = it }
                        }
                    }
                    .awaitAll()
            }
        }
        return result
    }

    private suspend fun fetch(url: String, w: Int, h: Int): Bitmap? =
        runCatching {
                imageLoader
                    .execute(
                        ImageRequest.Builder(context)
                            .data(url)
                            .size(width = Dimension.Pixels(w), height = Dimension.Pixels(h))
                            .allowHardware(false)
                            .build()
                    )
                    .image
                    ?.toBitmap()
            }
            .getOrNull()

    private fun summary(
        b: Bundle,
        key: String,
        lead: Boolean,
        quiet: Boolean,
        folded: List<Bundle>,
    ): android.app.Notification {
        val title = context.resources.getQuantityString(R.plurals.digest_title, b.count, b.count)
        val watchedLine =
            b.watchedWords.takeIf { it.isNotEmpty() }?.let { words ->
                val n = b.cards.count { WatchedWords.match(it.title) != null }.coerceAtLeast(1)
                context.resources.getQuantityString(R.plurals.digest_watched, n, n, words.joinToString(", "))
            }
        val more =
            folded
                .takeIf { it.isNotEmpty() }
                ?.let { context.getString(R.string.digest_more_feeds, it.size, it.joinToString(", ") { g -> g.name }) }
        val text = listOfNotNull(watchedLine, title, more).joinToString(" · ")
        val inbox = NotificationCompat.InboxStyle().setBigContentTitle(b.name)
        b.cards.take(MAX_SUMMARY_LINES).forEach { inbox.addLine(it.feed + " · " + it.title) }
        inbox.setSummaryText(text)
        val code = summaryId(b.groupId)
        return NotificationCompat.Builder(context, channelFor(b.watchedWords.isNotEmpty()))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(b.name)
            .setContentText(text)
            .setNumber(b.count)
            .setStyle(inbox)
            .setGroup(key)
            .setGroupSummary(true)
            .setGroupAlertBehavior(
                if (lead && !quiet) NotificationCompat.GROUP_ALERT_ALL else NotificationCompat.GROUP_ALERT_CHILDREN
            )
            // The lead header sounds on every new post, even while an older one is still showing.
            .setOnlyAlertOnce(quiet || !lead)
            .setSilent(quiet || !lead)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setWhen(b.newest)
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.digest_mark_all_read),
                broadcast(code, DigestActionReceiver.ACTION_MARK_ALL_READ, "group/${b.groupId}", ExtraName.GROUP_ID to b.groupId),
            )
            .addAction(
                R.drawable.ic_shortcut_triage,
                context.getString(R.string.shortcut_triage),
                PendingIntent.getActivity(
                    context,
                    code + 1,
                    BriefShortcuts.intent(context, BriefShortcuts.Action.Triage),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    code,
                    BriefShortcuts.intent(context, BriefShortcuts.Action.Unread),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            )
            .build()
    }

    private fun card(
        e: Entry,
        key: String,
        watchedGroup: Boolean,
        quiet: Boolean,
        big: Bitmap?,
    ): android.app.Notification {
        val id = cardId(e.id)
        val builder =
            NotificationCompat.Builder(context, channelFor(watchedGroup))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(e.title)
                .setContentText(e.snippet.ifBlank { e.feed })
                .setSubText(e.feed)
                .setGroup(key)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .setWhen(e.date)
                .setShowWhen(true)
        if (big != null) {
            builder.setLargeIcon(big).setStyle(
                NotificationCompat.BigPictureStyle().bigPicture(big).bigLargeIcon(null as Bitmap?).setBigContentTitle(e.title)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(e.snippet.ifBlank { e.feed }).setBigContentTitle(e.title))
        }
        builder
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.digest_mark_read),
                broadcast(id, DigestActionReceiver.ACTION_MARK_READ, "read/${e.id}", ExtraName.ARTICLE_ID to e.id),
            )
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.digest_star),
                broadcast(id, DigestActionReceiver.ACTION_STAR, "star/${e.id}", ExtraName.ARTICLE_ID to e.id),
            )
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    id,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(ExtraName.ARTICLE_ID, e.id)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            )
        return builder.build()
    }

    /** A broadcast to [DigestActionReceiver]; the [path] in its address keeps each card's buttons apart. */
    private fun broadcast(code: Int, action: String, path: String, extra: Pair<String, String>): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            code,
            Intent(context, DigestActionReceiver::class.java)
                .setAction(action)
                .setData(Uri.fromParts("briefyou", "notification/$path", null))
                .putExtra(extra.first, extra.second),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun channelFor(watched: Boolean) =
        if (watched) NotificationGroupName.ARTICLE_WATCHED else NotificationGroupName.ARTICLE_UPDATE

    private fun groupKey(groupId: String) = "briefyou.group.$groupId"

    private fun summaryId(groupId: String) = ID_BASE + ("s" + groupId).hashCode().mod(ID_RANGE)

    private fun cardId(articleId: String) = ID_BASE + ("c" + articleId).hashCode().mod(ID_RANGE)

    private fun cancelPosted() {
        prefs.getString(KEY_POSTED, null).splitLines().mapNotNull { it.toIntOrNull() }.forEach { notificationManager.cancel(it) }
        notificationManager.cancel(LEGACY_DIGEST_ID)
    }

    private fun isShowing(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        val mine = prefs.getString(KEY_POSTED, null).splitLines().mapNotNull { it.toIntOrNull() }.toSet()
        return nm.activeNotifications.any { it.id in mine || it.id == LEGACY_DIGEST_ID }
    }

    private fun resetStored() {
        prefs.edit { clear() }
    }

    private fun String.clean(): String = replace(LINE_SEP, " ").replace(FIELD_SEP, " ").replace('\n', ' ').trim()

    private fun String?.splitLines(): List<String> =
        if (isNullOrEmpty()) emptyList() else split(LINE_SEP)

    private companion object {
        /** The single digest of earlier versions, taken away when the grouped ones are posted. */
        const val LEGACY_DIGEST_ID = 0x5EAD
        const val ID_BASE = 0x10000
        const val ID_RANGE = 0x3FFFFFFF - 0x10000
        const val PREFS = "notification_digest"
        const val KEY_LINES = "lines"
        const val KEY_IDS = "ids"
        const val KEY_POSTED = "posted"
        /** Article ids kept for Mark all read (a few thousand: a big first sync). */
        const val MAX_IDS = 5000
        const val MAX_STORED = 300
        /** Groups with their own bundle; more are named in the lead header. */
        const val MAX_GROUPS = 6
        /** Cards in a group, at most. */
        const val MAX_CARDS = 5
        /** Notifications in all, headers and cards (Android allows 50 per app, some phones 25). */
        const val MAX_POSTS = 24
        const val MAX_SUMMARY_LINES = 5
        const val POST_DELAY_MS = 2_000L
        const val POST_GAP_MS = 220L
        const val IMAGE_TIMEOUT_MS = 3_000L
        const val BIG_W = 480
        const val BIG_H = 240
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
