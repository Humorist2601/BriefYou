package com.ay.briefyou.brief.list

import androidx.lifecycle.ViewModel
import androidx.paging.PagingSource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.ay.briefyou.brief.triage.TriageBatch
import com.ay.briefyou.brief.triage.TriageLeft
import com.ay.briefyou.brief.triage.TriageNext
import com.ay.briefyou.brief.triage.TriageSession
import com.ay.briefyou.domain.data.DiffMapHolder
import com.ay.briefyou.domain.data.FilterStateUseCase
import com.ay.briefyou.domain.data.GroupWithFeedsListUseCase
import com.ay.briefyou.domain.model.article.ArticleWithFeed
import com.ay.briefyou.domain.service.RssService
import com.ay.briefyou.infrastructure.android.AndroidStringsHelper
import com.ay.briefyou.infrastructure.di.IODispatcher
import com.ay.briefyou.infrastructure.preference.SettingsProvider

/**
 * Brief You's state and data for the article list and reading screen (kept apart from the original
 * ArticleListReaderViewModel): the Triage run and what it continues with, and article previews
 * for the next article card. It lives as long as the list and reading screen do, so Triage
 * survives reading an article opened from it.
 */
@HiltViewModel
class BriefListViewModel
@Inject
constructor(
    private val rssService: RssService,
    private val diffMapHolder: DiffMapHolder,
    private val filterStateUseCase: FilterStateUseCase,
    private val groupWithFeedsListUseCase: GroupWithFeedsListUseCase,
    private val settingsProvider: SettingsProvider,
    private val androidStringsHelper: AndroidStringsHelper,
    accountService: com.ay.briefyou.domain.service.AccountService, // Brief You: when it last synced
    private val briefArticles: com.ay.briefyou.brief.data.BriefArticleDao, // Brief You: the batch card
    @param:IODispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    /** When the account last synced (epoch millis), for the end screen. */
    val syncedAt: kotlinx.coroutines.flow.Flow<Long?> =
        accountService.currentAccountFlow.map { it?.updateAt?.time }

    /** The current triage run, kept here so it survives reading an article opened from triage. */
    var triageSession: TriageSession? = null

    /** Set when triage opened an article: triage reappears once the article is closed. */
    var triageResume: Boolean = false

    /**
     * What triage can continue with, in the Feeds page order, that still has unread articles and
     * was not triaged yet in this session.
     * - Started from a feed: the next feed, one group after the other.
     * - Started from a group: the next group.
     * Both look after the current one first, then wrap round to the ones before it. Null when
     * triage was opened on everything (nothing is left to move on to).
     */
    fun nextTriage(groupId: String?, feedId: String?, visited: Set<String>): TriageNext? {
        if (groupId == null && feedId == null) return null
        // The counts are unread counts only while the Unread filter is on.
        if (!filterStateUseCase.filterStateFlow.value.filter.isUnread()) return null
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value

        if (feedId != null) {
            val feeds = groups.flatMap { it.feeds }
            val start = feeds.indexOfFirst { it.id == feedId }
            val ordered = if (start < 0) feeds else feeds.drop(start + 1) + feeds.take(start)
            return ordered
                .firstOrNull { it.id !in visited && it.important > 0 }
                ?.let { TriageNext(it.id, it.name, it.important, isFeed = true, icon = it.icon) }
        }

        val start = groups.indexOfFirst { it.group.id == groupId }
        val ordered = if (start < 0) groups else groups.drop(start + 1) + groups.take(start)
        for (item in ordered) {
            if (item.group.id in visited) continue
            val unread = item.feeds.sumOf { it.important }
            if (unread > 0) return TriageNext(item.group.id, item.group.name, unread)
        }
        return null
    }

    /**
     * Every group (or, for a run started from a feed, every feed) with unread articles, in the
     * Feeds page order, for Triage's header sheet and the end screen's choices. The current one
     * and those already done are included too, so the sheet can show where you are.
     */
    fun triagePlaces(feeds: Boolean, visited: Set<String>): List<TriageNext> {
        if (!filterStateUseCase.filterStateFlow.value.filter.isUnread()) return emptyList()
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        return if (feeds) {
            // Brief You: a feed cleared in this run is no longer in the live list (empty feeds are
            // hidden), so it comes from what was seen earlier with 0 unread, like a cleared group;
            // otherwise it vanished from the queue bar and the sheet as soon as it was done.
            noteSeen(groups)
            val live = groups.flatMap { it.feeds }.associateBy { it.id }
            // Every feed seen with unread articles in this Triage stays, cleared or not: a feed
            // with nothing unread any more is "cleared" (whichever way it was cleared: in a run of
            // feeds, inside a group's run, or part-way through a group you jumped away from).
            seenGroups.values
                .flatMap { it.feeds.values }
                .distinctBy { it.id }
                .map { f -> f.copy(unread = live[f.id]?.important ?: 0) }
        } else {
            // Brief You: groups (and, below, feeds) done in this run are no longer in the live list
            // (empty ones are hidden), so they come from what was seen earlier, with 0 unread.
            noteSeen(groups)
            val live = groups.associateBy { it.group.id }
            fun unreadOf(id: String) = live[id]?.feeds?.sumOf { it.important } ?: 0
            val result = mutableListOf<TriageNext>()
            for (g in groups) {
                val unread = unreadOf(g.group.id)
                if (unread > 0 || g.group.id in seenGroups) // seen here: cleared or not, it stays
                    result += TriageNext(g.group.id, g.group.name, unread)
            }
            var before: String? = null
            for ((id, seen) in seenGroups) {
                if (id !in live) {
                    val at = before?.let { b -> result.indexOfFirst { it.id == b } + 1 } ?: 0
                    result.add(at, TriageNext(id, seen.name, 0))
                }
                before = id
            }
            result
        }
    }

    /** What was seen of a group while triaging: its name and its feeds, kept after they empty out. */
    private class SeenGroup(var name: String, val feeds: LinkedHashMap<String, TriageNext>)

    private val seenGroups = LinkedHashMap<String, SeenGroup>()

    /** Unread per feed and per group right now, what Triage's progress is measured against: (feeds, groups). */
    fun triageStarts(): Pair<Map<String, Int>, Map<String, Int>> {
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        val feeds = groups.flatMap { it.feeds }.associate { it.id to it.important }
        val sums = groups.associate { g -> g.group.id to g.feeds.sumOf { it.important } }
        return feeds to sums
    }

    /** A new Triage starts: forget what the last one saw, then note everything unread now. */
    fun startTriageSeen() {
        seenGroups.clear()
        noteSeen(groupWithFeedsListUseCase.groupWithFeedListFlow.value)
    }

    private fun noteSeen(groups: List<com.ay.briefyou.domain.model.group.GroupWithFeed>) {
        for (g in groups) {
            // Only what has unread articles is noted (a list that shows empty ones would otherwise
            // fill the run with places that were never there to clear).
            if (g.group.id !in seenGroups && g.feeds.sumOf { it.important } == 0) continue
            val seen = seenGroups.getOrPut(g.group.id) { SeenGroup(g.group.name, LinkedHashMap()) }
            seen.name = g.group.name
            for (f in g.feeds) {
                if (f.important > 0 || f.id in seen.feeds)
                    seen.feeds[f.id] = TriageNext(f.id, f.name, f.important, isFeed = true, icon = f.icon)
            }
        }
    }

    /** A group's feeds with unread articles, in the Feeds page order, for Triage's groups sheet. */
    fun triageFeedsOf(groupId: String, visited: Set<String> = emptySet()): List<TriageNext> { // Brief You: finished feeds stay, ticked
        if (!filterStateUseCase.filterStateFlow.value.filter.isUnread()) return emptyList()
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        noteSeen(groups) // Brief You
        val live = groups.firstOrNull { it.group.id == groupId }?.feeds.orEmpty().associateBy { it.id }
        return seenGroups[groupId]?.feeds?.values.orEmpty().mapNotNull { f -> // Brief You
            val unread = live[f.id]?.important ?: 0
            f.copy(unread = unread) // cleared ones stay, shown as cleared
        }
    }

    /**
     * What the Up next card says about the place it leads to ("the batch"): how long its unread
     * articles take to read and how that is spread (quick, medium, long), how old they are, how many
     * have a picture, and, for a feed, how much of everything unread it is. The reading times are the
     * list's own ([ListReadingTime]); a feed that only sends teasers has none, and then the reading
     * time is left out. Null when there is nothing to say.
     */
    suspend fun triageBatch(next: TriageNext): TriageBatch? =
        withContext(ioDispatcher) {
            val rows = if (next.isFeed) briefArticles.queryBatchOfFeed(next.id) else briefArticles.queryBatchOfGroup(next.id)
            if (rows.isEmpty()) return@withContext null
            // A few hundred unread at most are looked at; the rest scale from them.
            val sample = rows.take(BATCH_SAMPLE)
            sample.forEach { com.ay.briefyou.brief.reading.ListReadingTime.ensure(it.id) }
            val minutes = sample.mapNotNull { com.ay.briefyou.brief.reading.ListReadingTime.of(it.id) }
            val known = minutes.size * 2 >= sample.size
            val scale = rows.size.toFloat() / sample.size
            val all = groupWithFeedsListUseCase.groupWithFeedListFlow.value.sumOf { g -> g.feeds.sumOf { it.important } }
            TriageBatch(
                total = rows.size,
                minutes = if (known) Math.round(minutes.sum() * scale).coerceAtLeast(1) else null,
                quick = if (known) Math.round(minutes.count { it < QUICK_BELOW } * scale) else 0,
                medium = if (known) Math.round(minutes.count { it in QUICK_BELOW until LONG_FROM } * scale) else 0,
                long = if (known) Math.round(minutes.count { it >= LONG_FROM } * scale) else 0,
                dates = rows.map { it.date.time },
                pictures = rows.count { it.hasPicture },
                shareOfAll = if (next.isFeed && all > 0) (next.unread.toFloat() / all).coerceIn(0f, 1f) else null,
            )
        }

    /**
     * Everything unread when a Triage run starts, for its progress ring: the unread articles in all
     * groups (or, for a run started from a feed, all feeds), and how many of them have any.
     */
    fun triageTotals(feeds: Boolean): Pair<Int, Int> {
        if (!filterStateUseCase.filterStateFlow.value.filter.isUnread()) return 0 to 0
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        val counts =
            if (feeds) groups.flatMap { it.feeds }.map { it.important }
            else groups.map { g -> g.feeds.sumOf { it.important } }
        return counts.sum() to counts.count { it > 0 }
    }

    /**
     * Unread articles outside the feed or group the list shows ([feedId] wins over [groupId]), for
     * inbox zero: the celebration only plays when nothing is unread anywhere. 0 for the list of
     * everything.
     */
    fun unreadOutside(feedId: String?, groupId: String?): Int {
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        return when {
            feedId != null -> groups.flatMap { it.feeds }.filter { it.id != feedId }.sumOf { it.important }
            groupId != null -> groups.filter { it.group.id != groupId }.sumOf { g -> g.feeds.sumOf { it.important } }
            else -> 0
        }
    }

    /**
     * The unread articles left outside the groups (or feeds) triaged in this session, and in how
     * many groups (or feeds) they are, for Triage's end screen. Null when that isn't known (triage
     * opened on everything, or the list isn't showing unread articles).
     */
    fun triageLeft(groupId: String?, feedId: String?, visited: Set<String>): TriageLeft? {
        if (groupId == null && feedId == null) return null
        if (!filterStateUseCase.filterStateFlow.value.filter.isUnread()) return null
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        return if (feedId != null) {
            val left = groups.flatMap { it.feeds }.filter { it.id !in visited && it.important > 0 }
            TriageLeft(unread = left.sumOf { it.important }, places = left.size, isFeeds = true)
        } else {
            val left =
                groups
                    .filter { it.group.id !in visited }
                    .map { it.feeds.sumOf { feed -> feed.important } }
                    .filter { it > 0 }
            TriageLeft(unread = left.sum(), places = left.size, isFeeds = false)
        }
    }

    /**
     * The unread articles of a group or feed, newest first like the list, for triage to continue:
     * up to 200, starting [from] that many in (where the last load ended). The cards leave the
     * article's text out, like the list's rows, so a load is small.
     */
    suspend fun loadTriage(next: TriageNext, from: Int = 0): com.ay.briefyou.brief.triage.TriageLoad =
        withContext(ioDispatcher) {
            val unsaved = diffMapHolder.unsavedNow() // before the database is read
            val source =
                rssService
                    .get()
                    .pullArticles(
                        groupId = if (next.isFeed) null else next.id,
                        feedId = if (next.isFeed) next.id else null,
                        isStarred = false,
                        isUnread = true,
                        sortAscending = settingsProvider.settings.flowSortUnreadArticles.value,
                    )
            val result =
                source.load(
                    if (from <= 0)
                        PagingSource.LoadParams.Refresh(key = null, loadSize = 200, placeholdersEnabled = false)
                    else PagingSource.LoadParams.Append(key = from, loadSize = 200, placeholdersEnabled = false)
                )
            val rows = (result as? PagingSource.LoadResult.Page)?.data.orEmpty()
            val cards = rows
                .filter { diffMapHolder.checkIfUnread(it, unsaved) }
                .distinctBy { it.article.id }
                .let { list -> com.ay.briefyou.brief.filters.WatchedWords.watchedFirst(list) { it.article.title } } // watched first
                .onEach {
                    it.article.dateString =
                        androidStringsHelper.formatAsString(
                            date = it.article.date,
                            onlyHourMinute = true,
                        )
                    // The card's reading time (cards leave the text out; see ListReadingTime).
                    com.ay.briefyou.brief.reading.ListReadingTime.ensure(it.article.id, it.article.rawDescription)
                }
            com.ay.briefyou.brief.triage.TriageLoad(cards, rows.size)
        }

    /** An article's title, feed and picture, for the next article card at the end of an article. */
    suspend fun previewArticle(id: String): ArticleWithFeed? =
        runCatching { rssService.get().findArticleById(id) }.getOrNull()
}

/** The batch card: unread articles looked at for the reading time, and where quick and long begin (minutes). */
private const val BATCH_SAMPLE = 150
private const val QUICK_BELOW = 3
private const val LONG_FROM = 8
