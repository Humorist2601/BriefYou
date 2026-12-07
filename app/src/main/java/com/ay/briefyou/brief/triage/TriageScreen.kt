@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.ay.briefyou.brief.triage

import androidx.compose.foundation.lazy.itemsIndexed
import com.ay.briefyou.brief.tour.rememberHasModel
import com.ay.briefyou.brief.tour.hintText
import com.ay.briefyou.brief.tour.HintPlacement
import com.ay.briefyou.brief.tour.BriefHints
import com.ay.briefyou.brief.tour.BriefHint
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import com.ay.briefyou.brief.stats.ReadingStats
import com.ay.briefyou.brief.list.CelebrationBurst
import com.ay.briefyou.brief.reading.estimateReadingMinutes

import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import com.ay.briefyou.brief.reading.FeedContent
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.togetherWith
import androidx.compose.ui.zIndex
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import com.ay.briefyou.brief.ui.onFingerDown
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.edit
import coil3.size.Precision
import coil3.size.Scale
import dagger.hilt.android.EntryPointAccessors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.ay.briefyou.R
import com.ay.briefyou.brief.ui.LocalBackStack
import com.ay.briefyou.ui.page.nav3.key.Route
import com.ay.briefyou.domain.model.article.ArticleWithFeed
import com.ay.briefyou.ui.component.FeedIcon
import com.ay.briefyou.ui.component.base.BYAsyncImage
import com.ay.briefyou.ui.component.base.SIZE_1000
import com.ay.briefyou.ui.component.menu.AnimatedDropdownMenu
import com.ay.briefyou.brief.feeds.rememberFeedAccent
import com.ay.briefyou.brief.ui.GoogleSansWideFontFamily // Brief You
import com.ay.briefyou.brief.ui.TonalCircleButton
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.ay.briefyou.brief.ui.TopBarButtonGroup
import com.ay.briefyou.brief.ui.TopBarAction
import androidx.compose.material.icons.outlined.Share
import com.ay.briefyou.infrastructure.preference.LocalSharedContent
import androidx.compose.foundation.Canvas
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
/** How long a finger must stay still on a card before the long-press glow starts. */
private const val CHARGE_DELAY_MS = 180L

/** What a card can be swiped to. */
internal enum class TriageAction {
    /** Mark as read and move on. */
    Read,
    /** Star it and mark it as read. */
    Save,
    /** Leave it unread and move on. */
    Skip,
    /** Close triage and open the article. */
    Open,
}

/** Accepting a card (read, save) feels firmer than moving it along (skip, open). */
private fun HapticFeedback.commit(action: TriageAction) =
    performHapticFeedback(
        when (action) {
            TriageAction.Read,
            TriageAction.Save -> HapticFeedbackType.Confirm
            TriageAction.Skip,
            TriageAction.Open -> HapticFeedbackType.ContextClick
        }
    )

private const val LOAD_SIZE = 200 // Brief You: the cards one load brings (see BriefListViewModel.loadTriage)

/** How long cards loaded ahead (a place pressed in the sheet) are used before being loaded again. */
private const val AHEAD_FRESH_MS = 5_000L

/**
 * One load of a group's (or feed's) cards: [cards] still unread, and [rows], how many articles the
 * database gave from where the load started (read ones included), so the next load carries on
 * from there.
 */
class TriageLoad(val cards: List<ArticleWithFeed>, val rows: Int) {
    companion object {
        val EMPTY = TriageLoad(emptyList(), 0)
    }
}

internal data class TriageStep(val article: ArticleWithFeed, val action: TriageAction)

/** What triage can continue with once the current group or feed is done. */
data class TriageNext(
    val id: String,
    val name: String,
    val unread: Int,
    /** True for a feed (when triage was started from a feed), false for a group. */
    val isFeed: Boolean = false,
    /** The feed's icon, shown instead of a generic one (feeds only). */
    val icon: String? = null,
)

/**
 * What the Up next card says about the place it leads to. [minutes] and the quick/medium/long split
 * are null/0 when the reading times are not known (a feed that only sends teasers); [dates] are the
 * unread articles' times in milliseconds; [shareOfAll] is for a feed only (its part of everything unread).
 */
/** What the end page can do once everything is read: read what you saved, sync, open Reading stats. */
data class TriageEnd(
    val onReadSaved: () -> Unit = {},
    val onSync: () -> Unit = {},
    val onStats: () -> Unit = {},
    val syncing: Boolean = false,
)

data class TriageBatch(
    val total: Int,
    val minutes: Int?,
    val quick: Int,
    val medium: Int,
    val long: Int,
    val dates: List<Long>,
    val pictures: Int,
    val shareOfAll: Float?,
)

/** The unread articles left elsewhere once a group or feed is done, and in how many places. */
data class TriageLeft(val unread: Int, val places: Int, val isFeeds: Boolean)

/** The end screen's ring: how much of everything unread is cleared, and how many places are clear. */
internal data class TriageProgress(
    val fraction: Float,
    val clear: Int,
    val total: Int,
    val remaining: Int,
    val isFeeds: Boolean,
)

/**
 * One triage run: the cards, where you are, and what you did (for Undo). It lives outside the
 * screen, so opening an article from triage and coming back continues exactly where you were. When
 * a group or feed is finished, [startNext] carries on with the next one in the same session.
 */
class TriageSession(
    articles: List<ArticleWithFeed>,
    groupId: String? = null,
    feedId: String? = null,
    title: String? = null,
) {
    var articles by mutableStateOf(articles)
        private set

    /** The group being triaged, or null when it is a single feed or everything. */
    var groupId by mutableStateOf(groupId)
        private set

    /** The feed being triaged, or null when it is a group or everything. */
    var feedId by mutableStateOf(feedId)
        private set

    /** The name of the group or feed, shown in the header. */
    var title by mutableStateOf(title)
        private set

    /** Groups and feeds already triaged in this session, so "next" never goes round in circles. */
    var visited by mutableStateOf(setOfNotNull(groupId, feedId))
        private set

    /** How many cards each group (or feed) of the run had when it was started, for the run's bar. */
    var placeSizes by mutableStateOf(listOfNotNull(feedId ?: groupId).associateWith { articles.size })
        private set

    /**
     * Every group (or feed) this run has included, in the Feeds page order. The Feeds page drops a
     * group once nothing in it is unread, so without this the groups you finish would vanish from
     * the run bar and the groups sheet.
     */
    internal var knownPlaces: List<TriageNext> = emptyList()

    /** [live] (the Feeds page's groups with unread now) merged into [knownPlaces], order kept. */
    internal fun mergePlaces(live: List<TriageNext>): List<TriageNext> {
        val byId = live.associateBy { it.id }
        val known = knownPlaces.map { byId[it.id] ?: it.copy(unread = 0) }
        val added = live.filter { l -> knownPlaces.none { it.id == l.id } }
        knownPlaces = known + added
        return knownPlaces
    }

    /**
     * Groups (or feeds) whose cards were all loaded (a load that comes back with fewer than a full
     * page has nothing more behind it), so they aren't loaded again at their first card and near
     * their end just to look for more. Brief You.
     */
    internal var fullyLoaded: Set<String> = emptySet()

    /**
     * How many of each place's unread articles (in the database's order) its loads have gone
     * through, so its next load carries on after them. Without it every load started again at the
     * top, so a group with more than [LOAD_SIZE] unread could end early.
     */
    internal var rowsUsed: Map<String, Int> = emptyMap()

    /** The place whose first cards came from the list (only it loads more at its first card). */
    internal var listPlace: String? = null

    /** A load of [id] went through [rows] more articles ([fromStart]: a load from the top). */
    internal fun noteRows(id: String, rows: Int, fromStart: Boolean) {
        rowsUsed = rowsUsed + (id to (if (fromStart) 0 else rowsUsed[id] ?: 0) + rows)
        fullyLoaded = if (rows < LOAD_SIZE) fullyLoaded + id else fullyLoaded - id
    }

    var index by mutableIntStateOf(0)
    internal val history = mutableStateListOf<TriageStep>()

    /** Auto-advance is running: cards are skipped on their own after a few seconds. */
    var autoRunning by mutableStateOf(false)

    /** Everything unread when the run started (all groups, or all feeds), and in how many. */
    var startUnread = 0
        private set
    var startPlaces = 0
        private set

    /** Cards skipped in the groups (or feeds) done before this one, and in how many of them. */
    var skippedBefore = 0
        private set

    /** Cards read (or opened) and saved in the groups (or feeds) done before this one. */
    var readBefore = 0
        private set
    var savedBefore = 0
        private set
    var placesWithSkips = 0
        private set

    /**
     * Cards skipped with a swipe in the groups before this one, for the totals. Cards not reached
     * because you jumped to another group aren't skipped, just not reached. It counts what you did,
     * so it isn't taken back when you return to a group and read the cards you skipped there.
     */
    var swipedSkipsBefore = 0
        private set

    /** Cards not reached in each group you jumped away from (its bar piece fills only as far as you got). */
    var notReachedIn by mutableStateOf(mapOf<String, Int>())
        private set

    /** Cards already dealt with in a group you came back to, so its bar piece starts from there. */
    var doneBeforeIn by mutableStateOf(mapOf<String, Int>())
        private set

    /**
     * Cards read, saved or opened in this Triage, per feed and per group, whichever kind of run they
     * were dealt with in: reading a feed moves its group's progress too, and the other way round
     * (a card knows its feed and the feed's group). The group's and feed's unread count when Triage
     * started is the whole they are measured against.
     */
    var readInFeed by mutableStateOf(mapOf<String, Int>())
        private set
    var readInGroup by mutableStateOf(mapOf<String, Int>())
        private set
    private var feedStart: Map<String, Int> = emptyMap()
    private var groupStart: Map<String, Int> = emptyMap()

    fun setStarts(feeds: Map<String, Int>, groups: Map<String, Int>) {
        feedStart = feeds
        groupStart = groups
    }

    /** A card was read (or saved, or opened), or taken back ([by] = -1). */
    fun noteRead(article: ArticleWithFeed, by: Int) {
        val f = article.feed.id
        val g = article.feed.groupId
        readInFeed = readInFeed + (f to ((readInFeed[f] ?: 0) + by).coerceAtLeast(0))
        readInGroup = readInGroup + (g to ((readInGroup[g] ?: 0) + by).coerceAtLeast(0))
    }

    /** How much of a group or feed has been read in this Triage (0..1). */
    fun progressOf(place: TriageNext): Float {
        val read = (if (place.isFeed) readInFeed else readInGroup)[place.id] ?: 0
        val start = maxOf((if (place.isFeed) feedStart else groupStart)[place.id] ?: (read + place.unread), read)
        return if (start > 0) (read.toFloat() / start).coerceIn(0f, 1f) else 0f
    }

    fun setStart(unread: Int, places: Int) {
        startUnread = unread
        startPlaces = places
    }

    /**
     * Cards left unread in each group (or feed) you moved on from: skipped, or not reached yet when
     * you jumped away from the header. Those groups can be opened again from the header's sheet.
     */
    var leftIn by mutableStateOf(mapOf<String, Int>())
        private set

    /** Everything about the group (or feed) you just left, so Undo can step back into it. */
    private class Saved(
        val articles: List<ArticleWithFeed>,
        val groupId: String?,
        val feedId: String?,
        val title: String?,
        val visited: Set<String>,
        val placeSizes: Map<String, Int>,
        val index: Int,
        val history: List<TriageStep>,
        val skippedBefore: Int,
        val readBefore: Int,
        val savedBefore: Int,
        val placesWithSkips: Int,
        val leftIn: Map<String, Int>,
        val swipedSkipsBefore: Int,
        val notReachedIn: Map<String, Int>,
        val doneBeforeIn: Map<String, Int>,
        val knownPlaces: List<TriageNext>, // Brief You: a run of groups can turn into a run of feeds
        val startUnread: Int,
        val startPlaces: Int,
        val finishedEarlier: Set<String> = emptySet(), // Brief You
        val openedBefore: Int = 0,
        val readOnlyBefore: Int = 0,
        val givenBackBefore: Int = 0,
        val knownReadsBefore: Int = 0,
    )

    // Brief You: what the end page says about the run. Cards swiped as read (not opened or saved) give
    // their reading time back; the "before" values are the places already left.
    var openedBefore = 0
        private set
    var readOnlyBefore = 0
        private set
    var givenBackBefore = 0
        private set
    var knownReadsBefore = 0
        private set

    /** Time spent deciding: the gap between swipes, each at most 30 s, so reading an article or leaving the app doesn't count. */
    var activeMs = 0L
    internal var lastDecisionAt = 0L

    private fun minutesOf(step: TriageStep): Int? =
        com.ay.briefyou.brief.reading.ListReadingTime.of(step.article.article.id)

    val readOnly: Int get() = readOnlyBefore + history.count { it.action == TriageAction.Read }
    val opened: Int get() = openedBefore + history.count { it.action == TriageAction.Open }
    val givenBackMinutes: Int
        get() = givenBackBefore + history.filter { it.action == TriageAction.Read }.sumOf { minutesOf(it) ?: 0 }
    val knownReads: Int
        get() = knownReadsBefore + history.count { it.action == TriageAction.Read && minutesOf(it) != null }

    private fun carryCounts() {
        openedBefore = opened
        givenBackBefore = givenBackMinutes
        knownReadsBefore = knownReads
        readOnlyBefore = readOnly
    }

    /** Places finished in an earlier run of the other kind (groups before a feed run, and back): still shown as done. Brief You. */
    var finishedEarlier: Set<String> by mutableStateOf(emptySet())
        private set

    private val previous = ArrayDeque<Saved>()

    /** Kept as state, so Undo greys out as soon as there's no group left to step back into. */
    private var previousCount by mutableIntStateOf(0)

    /** Undo on the first card of a group (or feed) can go back into the one before it. */
    val canGoBack: Boolean
        get() = previousCount > 0

    /**
     * Steps back into the group (or feed) you were in before this one, exactly as you left it, so
     * Undo can then take back its last card. Only when nothing was done here yet.
     */
    fun goBack(): Boolean {
        if (history.isNotEmpty()) return false
        val saved = previous.removeLastOrNull() ?: return false
        articles = saved.articles
        groupId = saved.groupId
        feedId = saved.feedId
        title = saved.title
        visited = saved.visited
        placeSizes = saved.placeSizes
        index = saved.index
        history.clear()
        history.addAll(saved.history)
        skippedBefore = saved.skippedBefore
        readBefore = saved.readBefore
        savedBefore = saved.savedBefore
        placesWithSkips = saved.placesWithSkips
        leftIn = saved.leftIn
        swipedSkipsBefore = saved.swipedSkipsBefore
        notReachedIn = saved.notReachedIn
        doneBeforeIn = saved.doneBeforeIn
        knownPlaces = saved.knownPlaces
        finishedEarlier = saved.finishedEarlier
        startUnread = saved.startUnread
        startPlaces = saved.startPlaces
        openedBefore = saved.openedBefore
        readOnlyBefore = saved.readOnlyBefore
        givenBackBefore = saved.givenBackBefore
        knownReadsBefore = saved.knownReadsBefore
        previousCount = previous.size
        return true
    }

    /**
     * More cards of the group (or feed) you're in, added behind the ones left: the first group
     * starts from what the list had loaded, and a group loads at most 200 cards at a time.
     */
    fun appendCards(more: List<ArticleWithFeed>) {
        if (more.isEmpty()) return
        articles = articles + more
        (feedId ?: groupId)?.let { here -> placeSizes = placeSizes + (here to ((placeSizes[here] ?: 0) + more.size)) }
    }

    /**
     * From a run of groups to one feed's Triage (picked in the groups sheet), or from a run of
     * feeds back to a group: a new run of that kind starts here, carrying on with the next one when
     * this is done. What you came from is kept for Undo on its first card, and its unread cards
     * stay unread.
     */
    fun startFeedRun(feed: TriageNext, cards: List<ArticleWithFeed>, unread: Int, places: Int) { // Brief You
        previous.addLast(
            Saved(
                articles, groupId, feedId, title, visited, placeSizes, index, history.toList(),
                skippedBefore, readBefore, savedBefore, placesWithSkips, leftIn,
                swipedSkipsBefore, notReachedIn, doneBeforeIn,
                knownPlaces, startUnread, startPlaces, finishedEarlier,
                openedBefore, readOnlyBefore, givenBackBefore, knownReadsBefore,
            )
        )
        previousCount = previous.size
        // What was finished so far stays shown as done in the new kind of run (the sheet and the queue bar).
        run {
            val here = feedId ?: groupId
            val hereDone = here != null && index >= articles.size && history.none { it.action == TriageAction.Skip }
            finishedEarlier = finishedEarlier + visited.filter { id ->
                if (id == here) hereDone else (leftIn[id] ?: 0) == 0
            }
        }
        skippedBefore = 0
        readBefore = 0
        savedBefore = 0
        openedBefore = 0
        readOnlyBefore = 0
        givenBackBefore = 0
        knownReadsBefore = 0
        placesWithSkips = 0
        swipedSkipsBefore = 0
        // How far each place got is kept across the two kinds of run (their ids never meet): the place
        // left now is noted as startNext does, and one you come back to starts from where it was.
        (feedId ?: groupId)?.let { here ->
            val swiped = history.count { it.action == TriageAction.Skip }
            val notReached = (articles.size - index).coerceAtLeast(0)
            leftIn = leftIn + (here to (swiped + notReached))
            notReachedIn = if (notReached > 0) notReachedIn + (here to notReached) else notReachedIn - here
            doneBeforeIn = doneBeforeIn - here
        }
        leftIn = leftIn - feed.id
        notReachedIn[feed.id]?.let { notReached ->
            val size = placeSizes[feed.id] ?: 0
            doneBeforeIn = doneBeforeIn + (feed.id to (size - notReached).coerceAtLeast(0))
        }
        notReachedIn = notReachedIn - feed.id
        knownPlaces = emptyList()
        setStart(unread, places)
        visited = setOf(feed.id)
        if (feed.id !in placeSizes) placeSizes = placeSizes + (feed.id to cards.size)
        groupId = if (feed.isFeed) null else feed.id // Brief You
        feedId = if (feed.isFeed) feed.id else null // Brief You
        title = feed.name
        articles = cards
        index = 0
        history.clear()
    }

    fun startNext(next: TriageNext, cards: List<ArticleWithFeed>) {
        previous.addLast(
            Saved(
                articles, groupId, feedId, title, visited, placeSizes, index, history.toList(),
                skippedBefore, readBefore, savedBefore, placesWithSkips, leftIn,
                swipedSkipsBefore, notReachedIn, doneBeforeIn,
                knownPlaces, startUnread, startPlaces, finishedEarlier,
                openedBefore, readOnlyBefore, givenBackBefore, knownReadsBefore,
            )
        )
        previousCount = previous.size
        // Skipped cards stay unread: they still count as left when the ring is worked out. So do
        // the cards not reached yet when you jump to another group (or feed) from the header.
        val swiped = history.count { it.action == TriageAction.Skip }
        val notReached = (articles.size - index).coerceAtLeast(0)
        val skipped = swiped + notReached
        skippedBefore += skipped
        if (skipped > 0) placesWithSkips++
        swipedSkipsBefore += swiped
        (feedId ?: groupId)?.let { here ->
            leftIn = leftIn + (here to skipped)
            notReachedIn = if (notReached > 0) notReachedIn + (here to notReached) else notReachedIn - here
            // Leaving again: what's left is counted from this visit (notReachedIn) from now on.
            doneBeforeIn = doneBeforeIn - here
        }
        // Going back to a group left with cards unread: they're dealt with again here, so they no
        // longer count as skipped before.
        leftIn[next.id]?.let { before ->
            skippedBefore -= before
            if (before > 0) placesWithSkips--
            leftIn = leftIn - next.id
        }
        // Back in a group you jumped away from: its piece starts from what you'd already done
        // there and fills on as you go.
        notReachedIn[next.id]?.let { notReached ->
            val size = placeSizes[next.id] ?: 0
            doneBeforeIn = doneBeforeIn + (next.id to (size - notReached).coerceAtLeast(0))
        }
        notReachedIn = notReachedIn - next.id
        readBefore += history.count { it.action == TriageAction.Read || it.action == TriageAction.Open }
        savedBefore += history.count { it.action == TriageAction.Save }
        carryCounts() // Brief You
        visited = visited + next.id
        if (next.id !in placeSizes) placeSizes = placeSizes + (next.id to cards.size)
        groupId = if (next.isFeed) null else next.id
        feedId = if (next.isFeed) next.id else null
        title = next.name
        articles = cards
        index = 0
        history.clear()
    }

    /**
     * Brief You: the next group (or feed) is passed over from the end page, left unread ([left] cards of
     * it, or fewer when some were marked read). It can be opened again from the groups sheet.
     */
    fun skipPlace(place: TriageNext, left: Int) {
        visited = visited + place.id
        if (left > 0) {
            leftIn = leftIn + (place.id to left)
            skippedBefore += left
            placesWithSkips++
        }
    }

    /** Takes [skipPlace] back (Undo after "Mark all read"). */
    fun unskipPlace(place: TriageNext, left: Int) {
        visited = visited - place.id
        if (left > 0 && leftIn.containsKey(place.id)) {
            leftIn = leftIn - place.id
            skippedBefore -= left
            placesWithSkips--
        }
    }
}

/** Brief You: what "Mark all read" on the end page did, so it can be taken back. */
private class BulkNote(val place: TriageNext, val cards: List<ArticleWithFeed>, val left: Int)

/**
 * Triage mode: a full-screen stack of cards for clearing a backlog quickly. Swipe right to mark
 * as read, left to save (star), up to open, down to skip; the buttons do the same thing.
 */
@Composable
fun TriageScreen(
    session: TriageSession,
    onRead: (ArticleWithFeed) -> Unit,
    onUnread: (ArticleWithFeed) -> Unit,
    onStar: (ArticleWithFeed, Boolean) -> Unit,
    onOpen: (ArticleWithFeed) -> Unit,
    onClose: () -> Unit,
    findNext: (groupId: String?, feedId: String?, visited: Set<String>) -> TriageNext?,
    findLeft: (groupId: String?, feedId: String?, visited: Set<String>) -> TriageLeft?,
    /** Loads a place's cards from the given row (see [TriageLoad]). */
    loadNext: suspend (next: TriageNext, from: Int) -> TriageLoad,
    listPlaces: (feeds: Boolean, visited: Set<String>) -> List<TriageNext> = { _, _ -> emptyList() },
    /** The feeds of a group with unread articles, for the groups sheet to open a group to its feeds. */
    feedsOf: (groupId: String, visited: Set<String>) -> List<TriageNext> = { _, _ -> emptyList() }, // Brief You
    /** What the Up next card says about its place (see [TriageBatch]). */
    batchOf: suspend (TriageNext) -> TriageBatch? = { null }, // Brief You
    /** What the end screen offers once everything is read (see [TriageEnd]). */
    end: TriageEnd = TriageEnd(), // Brief You
) {
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var exit by remember { mutableFloatStateOf(0f) }
    var closing by remember { mutableStateOf(false) }
    // Which way the screen is thrown while closing: towards the edge the back gesture started from.
    // Closing with a button (or the back key) has no edge, so it stays 0 and the screen just shrinks
    // and fades towards its center.
    var slideDirection by remember { mutableFloatStateOf(0f) }
    // During a back gesture the screen follows your finger up and down, like one of its cards.
    var touchDy by remember { mutableFloatStateOf(0f) }
    var touchStartY by remember { mutableFloatStateOf(Float.NaN) }
    val maxFollowY = with(LocalDensity.current) { 72.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    // Material 3 Expressive springs: a lively one for the way back, a softer one for throwing away.
    val settleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val tossSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        com.ay.briefyou.brief.perf.PerfLog.action("Triage: open") // Nightly stutter log
        enter.animateTo(1f, tween(220))
    }

    // Finishes the exit and only then removes Triage, so it never vanishes in a single frame.
    suspend fun playExit() {
        if (closing) return
        closing = true
        com.ay.briefyou.brief.perf.PerfLog.action(
            if (slideDirection != 0f) "Triage: close (back gesture)" else "Triage: close (button)"
        ) // Nightly stutter log
        // Always tells the list Triage is gone, even if the animation is cut short: otherwise
        // Triage would stay open but invisible, hiding the bottom bar and swallowing back gestures.
        try {
        if (slideDirection != 0f) {
            // A back gesture: throw the whole screen off to the side, springing like the cards do.
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            coroutineScope {
                launch { animate(backProgress, 1f, animationSpec = tossSpec) { v, _ -> backProgress = v } }
                launch { animate(0f, 1f, animationSpec = tossSpec) { v, _ -> exit = v } }
            }
        } else {
            val spec = tween<Float>(durationMillis = 240, easing = FastOutLinearInEasing)
            coroutineScope {
                launch { animate(backProgress, 1f, animationSpec = spec) { v, _ -> backProgress = v } }
                launch { animate(0f, 1f, animationSpec = spec) { v, _ -> exit = v } }
            }
        }
        } finally {
            com.ay.briefyou.brief.perf.PerfLog.note("Triage: exit animation done") // Nightly stutter log
            onClose()
        }
    }

    // Predictive back: while you swipe, the screen shrinks and its corners morph into a rounded
    // card, it tilts a little and follows your finger. Let go to throw it away; drag back to cancel
    // and it springs back.
    // Off once Triage is closing: a second quick back gesture then goes to the list instead of
    // cutting Triage's exit short.
    PredictiveBackHandler(enabled = !closing) { progress ->
        try {
            progress.collect { event ->
                if (touchStartY.isNaN()) touchStartY = event.touchY
                backProgress = event.progress
                slideDirection = if (event.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                touchDy = ((event.touchY - touchStartY) * 0.4f).coerceIn(-maxFollowY, maxFollowY)
            }
            // Its own coroutine: a new gesture can't cancel the exit halfway.
            scope.launch { playExit() }
        } catch (e: CancellationException) {
            if (!closing) {
                scope.launch {
                    coroutineScope {
                        launch { animate(backProgress, 0f, animationSpec = settleSpec) { v, _ -> backProgress = v } }
                        launch { animate(touchDy, 0f, animationSpec = settleSpec) { v, _ -> touchDy = v } }
                    }
                    touchStartY = Float.NaN
                    slideDirection = 0f
                }
            }
        }
    }

    // The card is drawn on two layers. The outer one moves (scale, slide, tilt, fade) and draws a
    // soft shadow around the card; the surface inside is clipped to the rounded shape. Without the
    // shadow the card melts into the list behind it, as both have the same color.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Box(
        modifier =
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val e = enter.value
                    val p = backProgress.coerceIn(0f, 1f)
                    if (slideDirection != 0f) {
                        // The screen becomes a rounded card (the corners morph in quickly), shrinks,
                        // tilts and follows your finger; once released it is thrown off the side it
                        // came from (`exit` runs from 0 to 1 on a spring).
                        val s = (0.94f + 0.06f * e) * (1f - 0.14f * p)
                        scaleX = s
                        scaleY = s
                        translationX = slideDirection * (p * 28.dp.toPx() + exit * size.width)
                        translationY = touchDy
                        rotationZ = slideDirection * (p * 3f + exit * 8f)
                        alpha = e * (1f - exit.coerceIn(0f, 1f))
                    } else {
                        // A button (or the back key): shrink and fade towards the center.
                        val scale =
                            (0.94f + 0.06f * e) * (1f - 0.12f * backProgress) * (1f - 0.06f * exit) *
                                (1f - 0.1f * exit)
                        scaleX = scale
                        scaleY = scale
                        alpha = e * (1f - 0.3f * backProgress) * (1f - exit)
                    }
                }
                .drawBehind {
                    val p = backProgress.coerceIn(0f, 1f)
                    drawSoftShadow(
                        // Fades in quickly as the pull starts, so the card is set apart from the list.
                        strength = (p * 3f).coerceIn(0f, 1f),
                        corner = closingCorner(slideDirection != 0f, p, backProgress),
                        alpha = if (darkTheme) 0.55f else 0.30f,
                    )
                }
    ) {
    Surface(
        modifier =
            Modifier.fillMaxSize().graphicsLayer {
                val p = backProgress.coerceIn(0f, 1f)
                shape = RoundedCornerShape(closingCorner(slideDirection != 0f, p, backProgress))
                clip = backProgress > 0f
            },
        color = MaterialTheme.colorScheme.surface,
    ) {
        TriageContent(
            session,
            onRead,
            onUnread,
            onStar,
            onOpen,
            onClose = { scope.launch { playExit() } },
            findNext,
            findLeft,
            loadNext,
            listPlaces,
            feedsOf, // Brief You
            batchOf, // Brief You
            end,
        )
    }
    }
}

/** The corner radius of the screen while it is being closed: it morphs from square to a card. */
private fun androidx.compose.ui.unit.Density.closingCorner(
    gesture: Boolean,
    p: Float,
    backProgress: Float,
): Float =
    if (gesture) 44.dp.toPx() * (p * 2.5f).coerceIn(0f, 1f) else backProgress * 40.dp.toPx()

/**
 * A soft shadow around the whole shape, a little lower than the shape itself: a few filled rounded
 * rectangles, each a little bigger and fainter, stacked so the darkness builds up towards the
 * shape's edge (a smooth curve from [alpha] at the edge down to nothing). Filled shapes are drawn
 * by the GPU at once; the 56 outlined rings used before had to be worked out by the phone on every
 * frame while the size changed, which made the first frame of the throw-away take ~300 ms.
 */
private fun DrawScope.drawSoftShadow(strength: Float, corner: Float, alpha: Float) {
    if (strength <= 0.01f) return
    val rings = 16
    val spread = 44.dp.toPx() * strength
    val drop = 10.dp.toPx() * strength
    // From the outermost (and faintest) inwards; each adds its share of the curve (1 - t)².
    for (i in rings downTo 1) {
        val t = i / rings.toFloat()
        val inner = (i - 1) / rings.toFloat()
        val share = (1f - inner) * (1f - inner) - (1f - t) * (1f - t)
        val distance = spread * t
        drawRoundRect(
            color = Color.Black.copy(alpha = (alpha * strength * share).coerceIn(0f, 1f)),
            topLeft = Offset(-distance, drop - distance),
            size = Size(size.width + 2 * distance, size.height + 2 * distance),
            cornerRadius = CornerRadius(corner + distance),
        )
    }
}

@Composable
private fun TriageContent(
    session: TriageSession,
    onRead: (ArticleWithFeed) -> Unit,
    onUnread: (ArticleWithFeed) -> Unit,
    onStar: (ArticleWithFeed, Boolean) -> Unit,
    onOpen: (ArticleWithFeed) -> Unit,
    onClose: () -> Unit,
    findNext: (groupId: String?, feedId: String?, visited: Set<String>) -> TriageNext?,
    findLeft: (groupId: String?, feedId: String?, visited: Set<String>) -> TriageLeft?,
    /** Loads a place's cards from the given row (see [TriageLoad]). */
    loadNext: suspend (next: TriageNext, from: Int) -> TriageLoad,
    listPlaces: (feeds: Boolean, visited: Set<String>) -> List<TriageNext>,
    feedsOf: (groupId: String, visited: Set<String>) -> List<TriageNext>, // Brief You
    batchOf: suspend (TriageNext) -> TriageBatch?, // Brief You
    end: TriageEnd, // Brief You
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var loadingNext by remember { mutableStateOf(false) }
    // Going to the next group or feed: the "All caught up" screen floats up and away, then the new
    // stack of cards swipes up from the bottom of the screen (on a spring that settles without overshoot).
    val doneExit = remember { Animatable(0f) }
    val stackRise = remember { Animatable(0f) }
    // Changing group or feed is springy both ways: the old screen is pushed out on a quick, barely
    // bouncing spring, and the new stack rises on a softer one that overshoots a little and settles.
    val riseSpec = spring<Float>(dampingRatio = 0.62f, stiffness = 300f)
    val exitSpec = spring<Float>(dampingRatio = 0.9f, stiffness = 450f)

    // Auto-advance: the delay is remembered between sessions; changing it is a long-press on the
    // play button.
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("triage", android.content.Context.MODE_PRIVATE) }
    var autoSeconds by remember { mutableIntStateOf(prefs.getInt("auto_seconds", 5)) }
    // What auto-advance does when the time is up (Usage settings): skip, mark as read or save.
    val autoAction = remember { TriageAuto.action(context) }
    val autoProgress = remember { mutableFloatStateOf(0f) }
    // A finger on the card pauses auto-advance; the button at the top shows it.
    var autoHeld by remember { mutableStateOf(false) }
    val articles = session.articles
    val history = session.history
    val index = session.index
    val total = articles.size
    val current = articles.getOrNull(index)

    // When this group or feed is finished: the next one (in the Feeds page order) with unread
    // articles. After a group it is the next group; after a feed, the next feed.
    val done = current == null
    val nextNew =
        remember(session.groupId, session.feedId, session.visited, done) {
            if (done) findNext(session.groupId, session.feedId, session.visited) else null
        }
    val left =
        remember(session.groupId, session.feedId, session.visited, done) {
            if (done) findLeft(session.groupId, session.feedId, session.visited) else null
        }
    val skippedCount = history.count { it.action == TriageAction.Skip }
    // "All caught up" (and an inbox zero in Reading stats) only when nothing is unread anywhere:
    // nothing left in other groups or feeds, and no card skipped here.
    // Also nothing left behind in the groups of this run: cards skipped by swiping and cards not
    // reached when you jumped to another group are still unread.
    val allRead =
        // (A group you came back to may turn out empty, read in the list meanwhile: that's still
        // the end of the run, not "nothing to do".)
        done && (total > 0 || session.canGoBack) && nextNew == null && (left?.unread ?: 0) == 0 &&
            skippedCount == 0 && session.skippedBefore == 0
    // The last card's countdown doesn't stay in the ring on the end screen.
    LaunchedEffect(done) { if (done) autoProgress.floatValue = 0f }
    // The ring: how much of everything unread at the start is cleared now (what's left: the
    // unread in groups not done yet, and the cards skipped along the way), and how many groups
    // (or feeds) are clear. Null when it isn't known (Triage on everything).
    val progress =
        if (done && left != null && session.startUnread > 0) {
            val remaining = left.unread + session.skippedBefore + skippedCount
            TriageProgress(
                fraction = (1f - remaining.toFloat() / session.startUnread).coerceIn(0f, 1f),
                clear =
                    (session.startPlaces - left.places - session.placesWithSkips -
                            (if (skippedCount > 0) 1 else 0))
                        .coerceIn(0, session.startPlaces),
                total = session.startPlaces,
                remaining = remaining,
                isFeeds = left.isFeeds,
            )
        } else null

    // When a card was last read, saved, opened or taken back: cards loaded ahead before that may be out of date.
    var lastChangeAt by remember { mutableLongStateOf(0L) }

    fun decide(action: TriageAction) {
        val article = current ?: return
        lastChangeAt = android.os.SystemClock.uptimeMillis()
        // Brief You: time spent deciding, for the end page.
        run {
            val at = android.os.SystemClock.elapsedRealtime()
            session.activeMs += if (session.lastDecisionAt == 0L) 4_000L else minOf(at - session.lastDecisionAt, 30_000L)
            session.lastDecisionAt = at
        }
        if (action != TriageAction.Skip) ReadingStats.triaged(context, 1) // Reading stats
        when (action) {
            TriageAction.Read -> { session.noteRead(article, 1); onRead(article) }
            TriageAction.Save -> {
                session.noteRead(article, 1)
                onStar(article, true)
                onRead(article)
            }
            TriageAction.Skip -> {}
            // Opening marks it read. The step is recorded first, so the session is already
            // up to date if the screen is hidden while you read the article.
            TriageAction.Open -> {
                session.noteRead(article, 1)
                history += TriageStep(article, action)
                session.index++
                onOpen(article)
                return
            }
        }
        history += TriageStep(article, action)
        session.index++
    }

    // Undo: the card comes back from where it went (see TriageStack), so this remembers which card
    // and which way it left.
    var returning by remember { mutableStateOf<TriageStep?>(null) }

    // Takes back the last card. [flyBack]: it comes back from where it went (not when the whole
    // group is coming back, which swipes up as one).
    fun undoCard(flyBack: Boolean) {
        val step = history.removeLastOrNull() ?: return
        lastChangeAt = android.os.SystemClock.uptimeMillis()
        if (step.action != TriageAction.Skip) { ReadingStats.triaged(context, -1); session.noteRead(step.article, -1) } // Reading stats
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        if (flyBack) returning = step
        when (step.action) {
            TriageAction.Read,
            TriageAction.Open -> onUnread(step.article)
            TriageAction.Save -> {
                onStar(step.article, false)
                onUnread(step.article)
            }
            else -> {}
        }
        session.index = (session.index - 1).coerceAtLeast(0)
    }

    fun undo() {
        if (history.isNotEmpty()) {
            undoCard(flyBack = true)
            return
        }
        // On the first card of a group (or feed): back into the one before, then take back its last
        // card as usual. The group you came from swipes up from the bottom, as going to a group does.
        if (!session.canGoBack || loadingNext) return
        loadingNext = true
        scope.launch {
            if (done) doneExit.animateTo(1f, exitSpec)
            else stackRise.animateTo(1f, exitSpec)
            session.goBack()
            undoCard(flyBack = false)
            doneExit.snapTo(0f)
            stackRise.snapTo(1f)
            stackRise.animateTo(0f, riseSpec)
            loadingNext = false
        }
    }

    // The run's groups (or feeds), for the header's sheet and the end screen's choices. Only for a
    // run started from a group or a feed (Triage on everything has nowhere else to go).
    val isFeeds = session.feedId != null
    val hasPlaces = session.groupId != null || session.feedId != null
    var sheetOpen by remember { mutableStateOf(false) }
    val hereId = session.feedId ?: session.groupId
    // Finished in this run, and in an earlier run of the other kind (they stay shown as done).
    val doneSet = remember(session.visited, session.finishedEarlier) { session.visited + session.finishedEarlier }
    val runPlaces =
        remember(doneSet, hereId, done) {
            if (hasPlaces) session.mergePlaces(listPlaces(isFeeds, doneSet)) else emptyList()
        }
    // Where this group (or feed) is in the run, in the Feeds page order: "2 of 5".
    val position = runPlaces.indexOfFirst { it.id == hereId } + 1
    // As a group starts, and a few cards before its end, check it for more unread cards than the
    // stack holds
    // (the first group starts from what the list had loaded; a group loads at most 200 at a time)
    // and add them behind, so a big group is never taken as finished early. Cards already in the
    // stack (read, skipped or still to come) are left out.
    // Brief You: only the place that started from the list's cards loads more at its first card;
    // a place switched to has just loaded a full batch, so it looks for more near its end.
    val wantMore = current != null && ((index == 0 && hereId == session.listPlace) || total - index <= 3)
    LaunchedEffect(hereId, wantMore, total) {
        val here = hereId
        if (!wantMore || !hasPlaces || here == null || here in session.fullyLoaded) return@LaunchedEffect // Brief You: nothing more to load
        val seen = session.articles.mapTo(HashSet()) { it.article.id }
        // Carries on after the rows already gone through; a batch of only cards already in the stack
        // (or already read) moves on to the one after it.
        repeat(5) {
            val load =
                runCatching { loadNext(TriageNext(here, session.title.orEmpty(), 0, isFeed = isFeeds), session.rowsUsed[here] ?: 0) }
                    .getOrNull() ?: return@LaunchedEffect
            // Still in the same group (not moved on while loading).
            if ((session.feedId ?: session.groupId) != here) return@LaunchedEffect
            session.noteRows(here, load.rows, fromStart = false)
            val more = load.cards.filter { it.article.id !in seen }
            if (more.isNotEmpty() || here in session.fullyLoaded) {
                session.appendCards(more)
                return@LaunchedEffect
            }
        }
    }
    // When no group of the run is still untouched: back to one you left cards in (jumped away
    // from, or skipped some), in the Feeds order, with how many are left there.
    val backTo =
        if (done && nextNew == null && hasPlaces)
            // What is left there is what was left behind or what is unread there now, whichever is less: a place whose
            // cards were read in the list (or from the notification) meanwhile has nothing to go back to.
            runPlaces
                .firstOrNull { it.id != hereId && minOf(session.leftIn[it.id] ?: 0, it.unread) > 0 }
                ?.let { it.copy(unread = minOf(session.leftIn.getValue(it.id), it.unread)) }
        else null
    val next = nextNew ?: backTo
    // Cards loaded ahead: a place pressed in the sheet starts loading as the finger goes down, so
    // they are usually there by the time the sheet has closed. Used only while fresh.
    val ahead = remember { mutableMapOf<String, Pair<Long, kotlinx.coroutines.Deferred<TriageLoad>>>() }
    fun loadAhead(target: TriageNext) {
        val now = android.os.SystemClock.uptimeMillis()
        ahead[target.id]?.let { (at, _) -> if (now - at < AHEAD_FRESH_MS) return }
        ahead[target.id] = now to scope.async { runCatching { loadNext(target, 0) }.getOrDefault(TriageLoad.EMPTY) }
    }
    fun takeAhead(target: TriageNext): kotlinx.coroutines.Deferred<TriageLoad>? =
        // Only if nothing was read, saved or taken back since it loaded: it would list a card again that was dealt with.
        ahead.remove(target.id)?.takeIf { android.os.SystemClock.uptimeMillis() - it.first < AHEAD_FRESH_MS && it.first > lastChangeAt }?.second
    // Carries on with [target]: the end screen floats away (or the cards drop out of the way when
    // jumping from the middle of a group), then the new stack swipes up from the bottom.
    fun goTo(target: TriageNext) {
        if (loadingNext) return
        loadingNext = true
        com.ay.briefyou.brief.perf.PerfLog.action("Triage: go to another place") // Nightly stutter log
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        scope.launch {
            // Load the cards while the current screen moves out of the way (already started when the
            // place was pressed in the sheet).
            val loading = takeAhead(target) ?: async { runCatching { loadNext(target, 0) }.getOrDefault(TriageLoad.EMPTY) }
            if (done) doneExit.animateTo(1f, exitSpec)
            else stackRise.animateTo(1f, exitSpec)
            val load = loading.await()
            val cards = load.cards
            session.noteRows(target.id, load.rows, fromStart = true)
            stackRise.snapTo(1f)
            if (hasPlaces && target.isFeed != isFeeds) {
                // Brief You: a feed picked in a group's run (or a group picked in a feed's run): the run turns into the other kind.
                val all = listPlaces(target.isFeed, setOf(target.id))
                session.startFeedRun(target, cards, all.sumOf { it.unread }, all.count { it.unread > 0 })
            } else {
                session.startNext(target, cards)
            }
            doneExit.snapTo(0f)
            stackRise.animateTo(0f, riseSpec)
            loadingNext = false
        }
    }

    // The cards left in this group (or feed) are marked as read, then on to the next one. Each is a
    // step in the history, so Undo takes them back one by one.
    fun markRestRead() {
        val rest = articles.drop(index)
        if (rest.isEmpty()) return
        ReadingStats.triaged(context, rest.size)
        lastChangeAt = android.os.SystemClock.uptimeMillis()
        session.activeMs += 2_000L // Brief You
        rest.forEach {
            session.noteRead(it, 1)
            onRead(it)
            history += TriageStep(it, TriageAction.Read)
        }
        session.index = total
        findNext(session.groupId, session.feedId, session.visited)?.let { goTo(it) }
    }

    // Brief You: from the end page, the next group (or feed) is passed over or marked read as a whole.
    var bulk by remember { mutableStateOf<BulkNote?>(null) }
    fun skipNext() {
        val n = nextNew ?: return
        if (loadingNext) return
        bulk = null
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        session.skipPlace(n, n.unread)
    }
    fun markNextRead() {
        val n = nextNew ?: return
        if (loadingNext) return
        loadingNext = true
        scope.launch {
            val cards = runCatching { loadNext(n, 0).cards }.getOrDefault(emptyList())
            if (cards.isNotEmpty()) {
                lastChangeAt = android.os.SystemClock.uptimeMillis()
                // Not seen, so not counted as read in the run (nor in the time given back): only the group's ring fills.
                cards.forEach {
                    onRead(it)
                    session.noteRead(it, 1)
                }
                val left = (n.unread - cards.size).coerceAtLeast(0)
                session.skipPlace(n, left)
                bulk = BulkNote(n, cards, left)
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            loadingNext = false
        }
    }
    fun undoBulk() {
        val b = bulk ?: return
        bulk = null
        lastChangeAt = android.os.SystemClock.uptimeMillis()
        b.cards.forEach {
            onUnread(it)
            session.noteRead(it, -1)
        }
        session.unskipPlace(b.place, b.left)
    }

    // A confirming tap when the last card is dealt with.
    LaunchedEffect(current == null) {
        if (current == null && history.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            if (allRead) ReadingStats.inboxZero(context) // Reading stats
        }
    }

    // The queue bar at the bottom: shown when the run has other places to go to, not on an inbox zero or
    // an empty run. Up next on a card (the end screen names the next place itself); how many are clear.
    val showQueue = hasPlaces && runPlaces.size > 1 && !allRead && !(done && total == 0 && !session.canGoBack)
    val upNext =
        remember(session.groupId, session.feedId, session.visited) {
            if (hasPlaces) findNext(session.groupId, session.feedId, session.visited) else null
        }
    // The next group's feeds, for the pictures on its card.
    val nextFeeds = remember(next) { if (next != null && !next.isFeed) feedsOf(next.id, emptySet()) else emptyList() }
    // What the next place's card says about it (reading time, spread, age, pictures); loads in the background.
    val nextBatch by produceState<TriageBatch?>(null, next?.id, next?.unread) {
        value = null
        value = next?.let { runCatching { batchOf(it) }.getOrNull() }
    }
    // A place is clear once it's finished: the one you're in counts when its end screen is up.
    val isClear = { p: TriageNext ->
        val isHere = p.id == hereId
        // A place of the run with nothing unread is finished (a group whose feeds were all done in a run of feeds, too).
        // The one you're in is clear only if nothing was skipped in it (skipped cards stay unread).
        (if (isHere) done && history.none { it.action == TriageAction.Skip } else (p.id in doneSet || p.unread == 0)) && (session.leftIn[p.id] ?: 0) == 0
    }
    val clearCount = runPlaces.count(isClear)
    // Each place of the run, how much of it has been read (0..1): the queue bar and the sheet fill the piece of each
    // place. Groups and feeds share it: reading a feed moves its group's piece too, and a group's cards its feeds'.
    val runFills =
        runPlaces.map { p ->
            when {
                // The real share read, also on the place's own end screen: it doesn't change when you move on.
                p.id == hereId -> if (isClear(p)) 1f else session.progressOf(p)
                isClear(p) -> 1f
                else -> session.progressOf(p)
            }
        }
    val runUnreadLeft =
        runPlaces.sumOf { p ->
            when {
                p.id == hereId -> (total - index).coerceAtLeast(0)
                isClear(p) -> 0
                (session.leftIn[p.id] ?: 0) > 0 -> session.leftIn.getValue(p.id)
                else -> p.unread
            }
        }
    // The end screen comes in (fades and rises) when the last card is gone.
    val doneEnter = remember(current == null) { Animatable(if (current == null) 0f else 1f) }
    LaunchedEffect(current == null) { if (current == null) doneEnter.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
    // The name and count in the top bar and the wavy line under it fade out softly when the end screen comes,
    // and fade back in (a little slower) when the next place starts.
    // Also while you move from one place to another from the middle of one (the sheet, Undo): the old place's
    // line and count fade out as its cards leave, and the new place's fade in as its cards arrive, so
    // neither jumps to the other's value.
    val leavingId = remember(loadingNext) { hereId }
    val headerHidden = current == null || (loadingNext && hereId == leavingId)
    val headerAlpha by androidx.compose.animation.core.animateFloatAsState(
        if (headerHidden) 0f else 1f,
        tween(if (headerHidden) 220 else 420, easing = FastOutSlowInEasing),
        label = "header alpha",
    )

    // The bars' space is kept even while a bar is hidden for a moment: pulling the notification
    // shade hides the navigation bar, and with plain systemBarsPadding the whole screen dropped
    // by the bar's height for a frame or two when it came back.
    Column(
        modifier =
            Modifier.fillMaxSize()
                // The bottom inset is left to the queue bar (or a spacer), so the bar can reach the screen's edge.
                .windowInsetsPadding(
                    androidx.compose.foundation.layout.WindowInsets.systemBarsIgnoringVisibility
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 16.dp)
    ) {
        // Top bar: close, title and counter, the buttons. 12dp wider on each side than the cards,
        // so the buttons sit exactly where the other screens' top-bar buttons do (12dp from the
        // screen edges, like a top app bar's 4dp inset plus the buttons' own 8dp).
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .layout { measurable, constraints ->
                        val extra = 24.dp.roundToPx()
                        val placeable =
                            measurable.measure(
                                constraints.copy(
                                    minWidth = constraints.minWidth + extra,
                                    maxWidth = constraints.maxWidth + extra,
                                )
                            )
                        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
                    }
                    .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The same tonal circle as the article list's back button.
            TonalCircleButton(
                icon = Icons.Rounded.Close,
                description = stringResource(R.string.close),
                onClick = onClose,
            )
            // The group (or feed) you're in and the cards left in it, between the close button and the
            // buttons: a small label with its icon, the count big under it (the card's own header says
            // nothing about it). The groups sheet opens from the bar at the bottom. A gap before the
            // buttons, so a long name shortens instead of pushing against them.
            val title = session.title?.takeIf { it.isNotBlank() }
            run {
                // Kept (invisible) on the end screen too, so the bar doesn't change height and the page below doesn't jump.
                Column(modifier = Modifier.weight(1f).padding(start = 4.dp, end = 12.dp).graphicsLayer { alpha = headerAlpha }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // A feed's own picture is on the card already: the top bar keeps the RSS symbol for feeds.
                        if (isFeeds) {
                            Icon(Icons.Rounded.RssFeed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        } else {
                            PlaceIcon(
                                isFeed = false,
                                id = hereId,
                                name = title.orEmpty(),
                                feedIcon = null,
                                size = 16.dp,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = (title ?: stringResource(R.string.triage_all_articles)).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        // The count rolls digit by digit like the hero card's; "left" glides to the left when it loses a digit.
                        RollingCount(value = (total - index).coerceAtLeast(0), maxDigits = total.toString().length)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.triage_left_word),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
            }
            // The same quiet joined pill as the other screens: Auto-advance, Share, Undo. While
            // auto-advance runs it leaves the pill as its own circle with the countdown ring, and
            // goes back in when it's turned off. Long press it (either way) to choose the delay.
            val toggleAuto = {
                session.autoRunning = !session.autoRunning
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
            var delayMenuOpen by remember { mutableStateOf(false) }
            Box {
                TriageTopButtons(
                    running = session.autoRunning,
                    // The same pause for a finger on the card, a card showing its summary, and
                    // the groups sheet open.
                    // Also on an end screen offering "Back to", which never starts by itself.
                    paused = (autoHeld && current != null) || sheetOpen || (done && backTo != null),
                    // On a card: the countdown to the next card. On the end screen: the countdown
                    // to the next group (none on "All caught up").
                    progress = { autoProgress.floatValue },
                    onToggle = toggleAuto,
                    onLongPress = { delayMenuOpen = true },
                    // Share is on the card itself, so the top keeps just Play and Undo.
                    others =
                        listOf(
                            TopBarAction(
                                Icons.AutoMirrored.Rounded.Undo,
                                stringResource(R.string.triage_undo),
                                enabled = history.isNotEmpty() || session.canGoBack,
                            ) {
                                undo()
                            },
                        ),
                )
                AutoDelayMenu(
                    expanded = delayMenuOpen,
                    action = autoAction,
                    seconds = autoSeconds,
                    onSeconds = {
                        autoSeconds = it
                        prefs.edit { putInt("auto_seconds", it) }
                    },
                    onDismiss = { delayMenuOpen = false },
                )
            }
        }

        // This group's cards; slides to the next step instead of jumping.
        val targetProgress = if (total == 0) 1f else index.toFloat() / total
        // A new group starts from where it is (empty), it doesn't slide down from the last one.
        val progressAnim = remember(hereId) { Animatable(targetProgress) }
        LaunchedEffect(progressAnim, targetProgress) {
            progressAnim.animateTo(targetProgress, tween(durationMillis = 450))
        }
        // While swiping: this group's wavy bar. Once it's done: the whole run, one piece per
        // group, and the bar turns into one into the other (see TriageBar).
        // The wavy line is this group's progress; the end screen has its own card instead.
        // Kept on the end screen too (fading out), so nothing below it moves.
        Box(Modifier.graphicsLayer { alpha = headerAlpha }) {
            TriageBar(
                groupProgress = { progressAnim.value },
                showRun = false, // the run's progress is in the queue bar at the bottom
                runPlaces = runPlaces,
                sizes = session.placeSizes,
                visited = session.visited,
                notReached = session.notReachedIn,
                doneBefore = session.doneBeforeIn,
                hereId = hereId,
            )
        }

        if (current == null) {
            TriageDone(
                modifier =
                    Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                        // It comes in (fades, rises and settles) when the last card is gone, and floats away when you carry on.
                        alpha = (1f - doneExit.value) * doneEnter.value
                        translationY = -doneExit.value * 56.dp.toPx() + (1f - doneEnter.value) * 40.dp.toPx()
                        val settle = 0.94f + 0.06f * doneEnter.value
                        scaleX = settle
                        scaleY = settle
                    },
                // All caught up: the whole run, every group (or feed) of it; otherwise this one.
                read =
                    history.count { it.action == TriageAction.Read || it.action == TriageAction.Open } +
                        (if (allRead) session.readBefore else 0),
                saved =
                    history.count { it.action == TriageAction.Save } +
                        (if (allRead) session.savedBefore else 0),
                // Only cards skipped with a swipe: those left behind by jumping to another group
                // aren't skipped, just not reached.
                skipped = skippedCount + (if (allRead) session.swipedSkipsBefore else 0),
                // Only a run that started empty; a group you came back to that turned out empty
                // shows the run's end screen instead.
                nothingToDo = total == 0 && !session.canGoBack,
                returning = backTo != null,
                allRead = allRead,
                progress = progress,
                // With auto-advance running, the next group starts by itself after the delay; the
                // countdown shows in the play button's ring at the top, as on the cards.
                // Paused while the groups sheet is open.
                // "Back to" a group you left cards in never starts by itself: auto-advance would
                // skip the same cards again and go round in circles.
                autoSeconds = if (session.autoRunning && backTo == null) autoSeconds else 0,
                paused = sheetOpen,
                onCountdown = { autoProgress.floatValue = it },
                title = session.title,
                left = left,
                next = next,
                loadingNext = loadingNext,
                onNext = { bulk = null; next?.let { goTo(it) } },
                onClose = onClose,
                // Brief You: Skip group / Mark all read on the Up next card (not on "Back to", a group you left cards in).
                onSkipNext = if (backTo == null && nextNew != null && findNext(session.groupId, session.feedId, session.visited + nextNew.id) != null) ({ skipNext() }) else null,
                onMarkNextRead = if (backTo == null && nextNew != null) ({ markNextRead() }) else null,
                bulkText = bulk?.let { pluralStringResource(R.plurals.triage_bulk_marked, it.cards.size, it.cards.size, it.place.name) },
                onBulkUndo = { undoBulk() },
                nextFeeds = nextFeeds,
                nextBatch = nextBatch,
                end = end,
                run =
                    if (allRead) {
                        val reads = session.readOnly
                        val known = session.knownReads
                        TriageRun(
                            cleared = reads,
                            opened = session.opened,
                            // Only said when most reading times are known; then what is known is scaled up to every card.
                            givenBackMinutes =
                                if (reads >= 10 && known * 2 >= reads) session.givenBackMinutes * reads / known else null,
                            spentMinutes = maxOf(1, Math.round(session.activeMs / 60_000f)),
                        )
                    } else null,
            )
        } else {
            TriageStack(
                modifier =
                    Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                        translationY = stackRise.value * size.height
                    },
                current = current,
                next = articles.getOrNull(index + 1),
                autoSeconds = if (session.autoRunning && !loadingNext) autoSeconds else 0,
                autoAction = autoAction,
                paused = sheetOpen,
                onAutoProgress = { autoProgress.floatValue = it },
                onDecide = { decide(it) },
                onHeldChange = { autoHeld = it },
                returnFrom = returning?.takeIf { it.article.article.id == current.article.id }?.action,
                onReturned = { returning = null },
            )
        }

        // The groups sheet, closed, at the bottom like a queue: what comes next, how many places of the
        // run are clear, one piece each. Tap it or drag it up to open the sheet. It reaches under the
        // navigation bar; without it the bar's space is kept by a spacer.
        if (showQueue) {
            LaunchedEffect(Unit) { com.ay.briefyou.brief.feeds.GroupIcons.load(context) }
            // What comes next (not on the end screen, which has its own card for it).
            val shownNext: TriageNext? = if (done) null else upNext
            val showNext = shownNext != null
            val queueSymbol = com.ay.briefyou.brief.feeds.SymbolIcons.of(shownNext?.let { com.ay.briefyou.brief.feeds.GroupIcons.icons[it.id] })
            val nextIsFeed = shownNext?.isFeed == true
            TriageQueueBar(
                top = stringResource(if (showNext) R.string.triage_queue_up_next else R.string.triage_queue_groups),
                sub =
                    if (shownNext != null) stringResource(R.string.triage_queue_next_unread, shownNext.name, shownNext.unread)
                    else stringResource(R.string.triage_queue_jump),
                icon = if (showNext) queueSymbol ?: Icons.Rounded.Folder else Icons.Rounded.Folder,
                feedName = if (nextIsFeed) shownNext?.name else null,
                feedIcon = if (nextIsFeed) shownNext?.icon else null,
                clear = clearCount,
                fills = runFills,
                current = if (done) -1 else runPlaces.indexOfFirst { it.id == hereId },
                key = isFeeds, // fades in only when the run turns from groups to feeds or back
                onOpen = {
                    if (!loadingNext) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        sheetOpen = true
                    }
                },
                modifier = Modifier.bleed(32.dp),
            )
        } else {
            Spacer(Modifier.windowInsetsBottomHeight(androidx.compose.foundation.layout.WindowInsets.systemBarsIgnoringVisibility))
        }
    }

    // Brief You: the groups with unread articles, listed in a run of feeds so you can go back to a group.
    val sheetGroups = remember(sheetOpen, isFeeds) { if (sheetOpen && isFeeds) listPlaces(false, doneSet) else emptyList() }
    if (sheetOpen) {
        TriagePlacesSheet(
            // The run's groups, finished ones included (ticked "Done").
            // Brief You: in a run of feeds the sheet lists the groups too, with this feed open in its group.
            places = if (isFeeds) sheetGroups else runPlaces,
            currentId = if (isFeeds) null else session.feedId ?: session.groupId,
            currentFeedId = if (isFeeds) session.feedId else null,
            currentLeft = (total - index).coerceAtLeast(0),
            visited = doneSet,
            runFills = runFills,
            runClear = clearCount,
            runUnreadLeft = runUnreadLeft,
            runIsFeeds = isFeeds,
            progressOf = { session.progressOf(it) },
            inFeedRun = isFeeds, // Brief You
            leftIn = session.leftIn, // Brief You: kept across group and feed runs
            isFeeds = false,
            title = session.title,
            skipTarget = remember(session.visited) { findNext(session.groupId, session.feedId, session.visited) },
            onPick = {
                sheetOpen = false
                goTo(it)
            },
            onPressStart = { loadAhead(it) },
            onMarkRead = if (total - index > 0) ({ sheetOpen = false; markRestRead() }) else null, // Brief You
            feedsOf = feedsOf, // Brief You
            onPickFeed = { // Brief You: one feed of a group, from the sheet
                sheetOpen = false
                goTo(it)
            },
            onDismiss = { sheetOpen = false },
        )
    }
}

@Composable
private fun TriageStack(
    modifier: Modifier,
    current: ArticleWithFeed,
    next: ArticleWithFeed?,
    autoSeconds: Int,
    /** What happens to a card when its countdown ends. */
    autoAction: TriageAction = TriageAction.Skip,
    /** Paused from outside the card (the groups sheet is open): the countdown stops where it is. */
    paused: Boolean = false,
    onAutoProgress: (Float) -> Unit,
    onDecide: (TriageAction) -> Unit,
    onHeldChange: (Boolean) -> Unit = {},
    returnFrom: TriageAction? = null,
    onReturned: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val returnSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    // Long-press summaries (see TriageSummary.kt), kept for the whole run so Undo keeps them.
    val summaries = rememberCardSummaries()
    val currentSummary = summaries[current.article.id]
    // Holding the card builds up to the summary: it sinks a little and its border starts to
    // glow over the long-press time, then springs back as the summary starts.
    val charge = remember(current.article.id) { Animatable(0f) }
    // A summary still being written stops when its card leaves.
    DisposableEffect(current.article.id) {
        val id = current.article.id
        onDispose { summaries.stop(id) }
    }
    val backStack = LocalBackStack.current
    val openAiSettings = {
        @Suppress("UNCHECKED_CAST")
        (backStack as? MutableList<Any>)?.add(Route.AiModel)
        Unit
    }
    // Where a card that was dealt with went: off the side, the top or the bottom of the screen.
    // A card brought back with Undo starts there, so it never shows up in the middle first.
    val screen = LocalConfiguration.current
    val screenW = with(LocalDensity.current) { screen.screenWidthDp.dp.toPx() }
    val screenH = with(LocalDensity.current) { screen.screenHeightDp.dp.toPx() }
    fun exitPoint(action: TriageAction): Pair<Float, Float> =
        when (action) {
            TriageAction.Read -> screenW * 1.4f to 0f
            TriageAction.Save -> -screenW * 1.4f to 0f
            TriageAction.Open -> 0f to -screenH * 1.2f
            TriageAction.Skip -> 0f to screenH * 1.2f
        }
    // A fresh drag state for every card.
    val start = returnFrom?.let { exitPoint(it) } ?: (0f to 0f)
    val dragX = remember(current.article.id) { Animatable(start.first) }
    val dragY = remember(current.article.id) { Animatable(start.second) }
    var busy by remember(current.article.id) { mutableStateOf(false) }
    // Touching the card: being dragged, or held with a finger. Pauses auto-advance.
    var dragging by remember(current.article.id) { mutableStateOf(false) }
    var held by remember(current.article.id) { mutableStateOf(false) }
    // How far the auto-advance countdown has run on this card (0 to 1); kept while it is paused.
    val countdown = remember(current.article.id) { Animatable(0f) }

    // Undo: the card flies back in from where it went, springing into place, and the card behind
    // shrinks back as it lands. Nothing can be done with it until it is back.
    LaunchedEffect(current.article.id, returnFrom) {
        if (returnFrom == null) return@LaunchedEffect
        busy = true
        coroutineScope {
            launch { dragX.animateTo(0f, returnSpec) }
            launch { dragY.animateTo(0f, returnSpec) }
        }
        busy = false
        onReturned()
    }

    Column(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val thresholdX = widthPx * 0.28f
            val thresholdY = heightPx * 0.18f

            fun actionFor(x: Float, y: Float): TriageAction? {
                val fx = abs(x) / thresholdX
                val fy = abs(y) / thresholdY
                return when {
                    fx < 1f && fy < 1f -> null
                    fx >= fy -> if (x > 0) TriageAction.Read else TriageAction.Save
                    else -> if (y < 0) TriageAction.Open else TriageAction.Skip
                }
            }

            suspend fun settle(action: TriageAction?, feedback: Boolean = true) {
                if (action == null) {
                    val spec = spring<Float>(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)
                    coroutineScope {
                        launch { dragX.animateTo(0f, spec) }
                        launch { dragY.animateTo(0f, spec) }
                    }
                } else {
                    // A swipe gives its feedback as the card is let go; buttons already gave theirs.
                    if (feedback) haptic.commit(action)
                    val (tx, ty) =
                        when (action) {
                            TriageAction.Read -> widthPx * 1.4f to dragY.value
                            TriageAction.Save -> -widthPx * 1.4f to dragY.value
                            TriageAction.Open -> dragX.value to -heightPx * 1.2f
                            TriageAction.Skip -> dragX.value to heightPx * 1.2f
                        }
                    coroutineScope {
                        launch { dragX.animateTo(tx, tween(220)) }
                        launch { dragY.animateTo(ty, tween(220)) }
                    }
                    onDecide(action)
                }
            }

            // Buttons share the same fly-out animation as a swipe.
            val trigger: (TriageAction) -> Unit = { action ->
                if (!busy) {
                    busy = true
                    haptic.commit(action)
                    scope.launch {
                        val (px, py) =
                            when (action) {
                                TriageAction.Read -> thresholdX to 0f
                                TriageAction.Save -> -thresholdX to 0f
                                TriageAction.Open -> 0f to -thresholdY
                                TriageAction.Skip -> 0f to thresholdY
                            }
                        // A short nudge so the overlay shows what is about to happen.
                        coroutineScope {
                            launch { dragX.animateTo(px, tween(120)) }
                            launch { dragY.animateTo(py, tween(120)) }
                        }
                        settle(action, feedback = false)
                    }
                }
            }

            // Auto-advance: when the time is up the card is skipped (left unread). Touching the card
            // pauses the countdown where it is, and letting go carries on from there; every new
            // card starts from the beginning. A card showing its summary stays paused.
            // (A card switched back to its description with a tap carries on counting down.)
            val touching = dragging || held || summaries.shown(current.article.id) != null || paused
            val longPressMs = LocalViewConfiguration.current.longPressTimeoutMillis.toInt()
            LaunchedEffect(held, dragging, currentSummary == null) {
                if (held && !dragging && currentSummary == null) {
                    // Only once the finger has stayed still for a moment: a swipe starts moving
                    // well before this, so swiping a card never shows the glow or the sink.
                    kotlinx.coroutines.delay(CHARGE_DELAY_MS)
                    charge.animateTo(
                        1f,
                        tween((longPressMs - CHARGE_DELAY_MS.toInt()).coerceAtLeast(120), easing = LinearEasing),
                    )
                } else {
                    charge.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                }
            }
            LaunchedEffect(touching, autoSeconds) { onHeldChange(touching && autoSeconds > 0) }
            LaunchedEffect(autoSeconds, current.article.id, touching, busy) {
                if (autoSeconds <= 0) {
                    countdown.snapTo(0f)
                    onAutoProgress(0f)
                } else if (!touching && !busy) {
                    onAutoProgress(countdown.value)
                    val remaining =
                        ((1f - countdown.value) * autoSeconds * 1000).toInt().coerceAtLeast(1)
                    countdown.animateTo(1f, tween(remaining, easing = LinearEasing)) {
                        onAutoProgress(value)
                    }
                    trigger(autoAction)
                }
            }

            val progress =
                (hypot(dragX.value / thresholdX, dragY.value / thresholdY)).coerceIn(0f, 1f)
            val pending = actionFor(dragX.value, dragY.value)

            // The colored hint follows the drag from the very first pixel: the direction is the
            // dominant axis, and the strength is how far along it you are, eased (smoothstep) so it
            // fades in gently instead of jumping in when you move slowly.
            val fx = abs(dragX.value) / thresholdX
            val fy = abs(dragY.value) / thresholdY
            val strength = maxOf(fx, fy).coerceIn(0f, 1f)
            val hintAction: TriageAction? =
                when {
                    strength < 0.01f -> null
                    fx >= fy -> if (dragX.value > 0) TriageAction.Read else TriageAction.Save
                    else -> if (dragY.value < 0) TriageAction.Open else TriageAction.Skip
                }
            val hintAlpha = strength * strength * (3f - 2f * strength)

            // A light tick as the drag passes the point where letting go would act.
            LaunchedEffect(pending) {
                if (pending != null && !busy) {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Above the buttons below it, so a card dragged down passes over them, not under.
                Box(modifier = Modifier.weight(1f).fillMaxWidth().zIndex(1f)) {
                    val backModifier =
                        Modifier.fillMaxSize().graphicsLayer {
                            // The next card waits behind and grows as you drag.
                            val s = 0.93f + 0.07f * progress
                            scaleX = s
                            scaleY = s
                            translationY = (1f - progress) * 16.dp.toPx()
                        }
                    val frontModifier =
                        Modifier.fillMaxSize()
                            .graphicsLayer {
                                translationX = dragX.value
                                translationY = dragY.value
                                rotationZ = (dragX.value / widthPx) * 12f
                                // Sinks a little while held for a summary.
                                val press = 1f - 0.04f * charge.value
                                scaleX = press
                                scaleY = press
                            }
                            // Holding the card (without moving it) pauses auto-advance.
                            .pointerInput(current.article.id + "hold") {
                                detectTapGestures(
                                    onPress = {
                                        held = true
                                        tryAwaitRelease()
                                        held = false
                                    },
                                    // Holding still for a moment: a short AI summary on the card.
                                    onLongPress = {
                                        if (!busy && summaries[current.article.id] == null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            summaries.request(current, scope)
                                        }
                                    },
                                    // A tap on a summarised card: back to its own description,
                                    // and another tap shows the summary again.
                                    onTap = {
                                        if (summaries.toggle(current.article.id)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        }
                                    },
                                )
                            }
                            .pointerInput(current.article.id) {
                                detectDragGestures(
                                    onDragStart = { dragging = true },
                                    onDragEnd = {
                                        dragging = false
                                        if (!busy) {
                                            busy = true
                                            scope.launch {
                                                settle(actionFor(dragX.value, dragY.value))
                                                busy = false
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        dragging = false
                                        scope.launch { settle(null) }
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (!busy) {
                                            scope.launch {
                                                dragX.snapTo(dragX.value + amount.x)
                                                dragY.snapTo(dragY.value + amount.y)
                                            }
                                        }
                                    },
                                )
                            }

                    // Back to front, each card keyed by its article. When the next card becomes the
                    // front card it keeps its composition, so its image is already loaded and the
                    // previous card's image can't flash on it.
                    listOfNotNull(next, current).forEach { card ->
                        val isFront = card.article.id == current.article.id
                        key(card.article.id) {
                            TriageCard(
                                article = card,
                                overlay = if (isFront) hintAction else null,
                                overlayAlpha = if (isFront) hintAlpha else 0f,
                                summary = summaries.shown(card.article.id),
                                hasHiddenSummary =
                                    summaries[card.article.id] != null &&
                                        summaries.shown(card.article.id) == null,
                                onOpenAiSettings = openAiSettings,
                                modifier =
                                    if (isFront) {
                                        frontModifier.aiGlow(
                                            summaries.shown(card.article.id),
                                            CARD_CORNER,
                                            charging = held && !dragging && currentSummary == null,
                                            charge = { charge.value },
                                        )
                                    } else backModifier,
                            )
                        }
                    }
                    // The first Triage with the AI ready: hold a card for its summary (once).
                    BriefHint(
                        key = BriefHints.TRIAGE_HOLD,
                        text = hintText(stringResource(R.string.hint_triage_hold_bold), stringResource(R.string.hint_triage_hold)),
                        enabled = rememberHasModel(),
                        placement = HintPlacement.InsideBottom,
                    )
                }

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                    // The buttons sit together in the middle, level with each other (Read is the biggest).
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionButton(
                        icon = Icons.Rounded.Star,
                        label = stringResource(R.string.triage_save),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                    ) {
                        trigger(TriageAction.Save)
                    }
                    ActionButton(
                        icon = Icons.Rounded.SkipNext,
                        label = stringResource(R.string.triage_skip),
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        trigger(TriageAction.Skip)
                    }
                    ActionButton(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        label = stringResource(R.string.triage_open),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        trigger(TriageAction.Open)
                    }
                    ActionButton(
                        icon = Icons.Rounded.Check,
                        label = stringResource(R.string.triage_read),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        big = true,
                    ) {
                        trigger(TriageAction.Read)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    big: Boolean = false,
    onClick: () -> Unit,
) {
    // Pressed, the circle squeezes into a rounded square and springs back, a little past round,
    // when let go: the same Expressive press as the back and top-bar buttons.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val size = if (big) 84.dp else 60.dp
    val bounce = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
    val roundness by animateFloatAsState(if (pressed) 0.55f else 1f, bounce, label = "press shape")
    val squeeze by animateFloatAsState(if (pressed) 0.94f else 1f, bounce, label = "press size")
    // No label under the button: hold it to see what it does, in the app's small hint bubble.
    val haptic = LocalHapticFeedback.current
    var hint by remember { mutableStateOf(false) }
    Box(contentAlignment = Alignment.Center) {
        Surface(
            // Corner as a share of half the size: 1 is a circle, lower is a squarer shape. The
            // spring lets it overshoot a little on the way back.
            shape = RoundedCornerShape(size / 2 * roundness.coerceIn(0.3f, 1f)),
            color = container,
            contentColor = content,
            modifier =
                Modifier.size(size)
                    .graphicsLayer {
                        scaleX = squeeze
                        scaleY = squeeze
                    }
                    .clip(RoundedCornerShape(size / 2 * roundness.coerceIn(0.3f, 1f)))
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(),
                        role = androidx.compose.ui.semantics.Role.Button,
                        onClick = onClick,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hint = true
                        },
                    ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, modifier = Modifier.size(if (big) 34.dp else 26.dp))
            }
        }
        if (hint) com.ay.briefyou.brief.tour.TransientHint(label) { hint = false }
    }
}

@Composable
private fun TriageCard(
    article: ArticleWithFeed,
    overlay: TriageAction?,
    overlayAlpha: Float,
    summary: CardSummary? = null,
    hasHiddenSummary: Boolean = false,
    onOpenAiSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val feed = article.feed
    val item = article.article
    val minutes = remember(item.id) { com.ay.briefyou.brief.reading.ListReadingTime.of(item.id) } // worked out as the cards loaded
    // Hold Share to share the card as a picture: a card drawn just for sharing (see SharePicture),
    // off screen at this card's width, then taken as an image.
    val context = LocalContext.current
    val shareLayer = rememberGraphicsLayer()
    var capturing by remember { mutableStateOf(false) }
    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
        // A moment for its picture to load (usually already in memory), then take it.
        withFrameNanos {}
        kotlinx.coroutines.delay(350)
        withFrameNanos {}
        val picture = runCatching { shareLayer.toImageBitmap() }.getOrNull()
        capturing = false
        if (picture != null) com.ay.briefyou.brief.ui.sharePicture(context, picture, "triage-card", item.link)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CARD_CORNER),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 24.dp)
                    Text(
                        // A gap before the time, so a long feed name ends in "…" instead of
                        // running into it.
                        modifier = Modifier.weight(1f).padding(start = 10.dp, end = 10.dp),
                        text = feed.name,
                        style = MaterialTheme.typography.labelLarge,
                        // The same per-website accent the article list uses.
                        color = rememberFeedAccent(feed.icon) ?: MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // A watched word in the title, like in the lists.
                    com.ay.briefyou.brief.filters.WatchedChip(item.title, unread = true, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        text =
                            listOfNotNull(
                                    minutes?.let { stringResource(R.string.reading_time_min, it) },
                                    item.dateString?.takeIf { it.isNotBlank() },
                                )
                                .joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    // Share this article, right on its card: tap for the link (the app's setting:
                    // the link only, or the title and link), hold for the card as a picture. A
                    // tonal button, so it stands out from the card like the buttons below.
                    val sharedContent = LocalSharedContent.current
                    val haptic = LocalHapticFeedback.current
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier =
                            Modifier.size(34.dp)
                                .clip(CircleShape)
                                // Between the neutral grey of Skip (too faint on the card) and the
                                // tonal colour (too strong): a step and a bit up, in both themes.
                                .background(
                                    androidx.compose.ui.graphics.lerp(
                                        MaterialTheme.colorScheme.surfaceContainerHighest,
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        0.4f,
                                    )
                                )
                                .combinedClickable(
                                    onClickLabel = stringResource(R.string.share),
                                    onLongClickLabel = stringResource(R.string.triage_share_picture),
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        capturing = true
                                    },
                                    onClick = { sharedContent.share(context, item.title, item.link) },
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.share),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // The picture folds away to make room for a summary.
                val imageHeight by
                    animateDpAsState(
                        if (summary == null) 150.dp else 0.dp,
                        // Brief You: no spring here, it overshot and squashed the picture against the header.
                        androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        label = "picture",
                    )
                if (FeedContent.listImage(item.img, item.link) != null && imageHeight > 0.5.dp) {
                    Spacer(Modifier.height(16.dp * (imageHeight / 150.dp)))
                    BYAsyncImage(
                        modifier =
                            Modifier.fillMaxWidth().height(imageHeight).clip(RoundedCornerShape(24.dp)),
                        data = FeedContent.listImage(item.img, item.link),
                        scale = Scale.FILL,
                        precision = Precision.INEXACT,
                        size = SIZE_1000,
                        contentScale = ContentScale.Crop,
                        pulseWhileLoading = true,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(12.dp))
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasHiddenSummary,
                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                ) {
                    Column {
                        SummaryHint()
                        Spacer(Modifier.height(8.dp))
                    }
                }
                // The points and the description trade places with a fade and a fold, like the picture
                // above them folds away (not a cut).
                androidx.compose.animation.AnimatedContent(
                    modifier = Modifier.fillMaxWidth(), // as wide as both, so only the height animates (top to bottom)
                    targetState = summary,
                    contentKey = { it != null },
                    transitionSpec = {
                        // Brief You: the old text fades out first, then the new one fades in as the height
                        // eases to it, so the two never overlap (they were drawn on top of each other).
                        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 110)))
                            .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(100)))
                            .using(
                                androidx.compose.animation.SizeTransform(clip = true) { _, _ ->
                                    androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                }
                            )
                    },
                    label = "points",
                ) { shown ->
                    if (shown != null) {
                        CardSummaryContent(shown, onOpenAiSettings)
                    } else if (item.shortDescription.isNotBlank()) {
                        Text(
                            text = item.shortDescription,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // While sharing as a picture: the picture card, laid out at this card's width but
            // taking no space and drawn only into [shareLayer], never on screen.
            if (capturing) {
                val shared = summary?.takeIf { it.done && it.points.isNotEmpty() }
                Layout(
                    content = {
                        SharePicture(
                            article = article,
                            summary = shared,
                            modifier = Modifier.drawWithContent { shareLayer.record { this@drawWithContent.drawContent() } },
                        )
                    }
                ) { measurables, constraints ->
                    val placeable =
                        measurables.first().measure(
                            androidx.compose.ui.unit.Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth)
                        )
                    layout(0, 0) { placeable.place(0, 0) }
                }
            }

            // Colored hint that fades in while you drag.
            if (overlay != null && overlayAlpha > 0.005f) {
                val (color, icon, label) = overlayStyle(overlay)
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .background(hintColor(color).copy(alpha = HINT_ALPHA * overlayAlpha)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = overlayAlpha
                                // The icon and label also grow in, instead of just appearing.
                                val grow = 0.7f + 0.3f * overlayAlpha
                                scaleX = grow
                                scaleY = grow
                            },
                    ) {
                        Box(
                            modifier =
                                Modifier.size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = GoogleSansWideFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** The cards' corner radius. */
private val CARD_CORNER = 36.dp

/** How strongly the drag hints cover a card at most. */
private const val HINT_ALPHA = 0.88f

/**
 * A hint colour no brighter than the read hint, so a lighter colour (the star's, in dark theme)
 * doesn't glare next to the others. It is deepened (mixed with a little black) rather than made
 * see-through, so it keeps its full colour instead of looking washed out.
 */
@Composable
private fun hintColor(color: Color): Color {
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    val reference = MaterialTheme.colorScheme.primaryContainer
    return remember(color, card, reference) {
        fun shade(amount: Float) = lerp(color, Color.Black, amount)
        fun brightness(c: Color) = c.copy(alpha = HINT_ALPHA).compositeOver(card).luminance()
        val target = brightness(reference)
        if (brightness(color) <= target) {
            color
        } else {
            var low = 0f
            var high = 0.6f
            repeat(12) {
                val mid = (low + high) / 2
                if (brightness(shade(mid)) > target) low = mid else high = mid
            }
            shade(high)
        }
    }
}

@Composable
private fun overlayStyle(action: TriageAction): Triple<Color, ImageVector, String> =
    when (action) {
        TriageAction.Read ->
            Triple(
                MaterialTheme.colorScheme.primaryContainer,
                Icons.Rounded.Check,
                stringResource(R.string.triage_read),
            )
        TriageAction.Save ->
            Triple(
                MaterialTheme.colorScheme.tertiaryContainer,
                Icons.Rounded.Star,
                stringResource(R.string.triage_save),
            )
        TriageAction.Skip ->
            Triple(
                MaterialTheme.colorScheme.surfaceContainerHighest,
                Icons.Rounded.SkipNext,
                stringResource(R.string.triage_skip),
            )
        TriageAction.Open ->
            Triple(
                MaterialTheme.colorScheme.secondaryContainer,
                Icons.AutoMirrored.Rounded.OpenInNew,
                stringResource(R.string.triage_open),
            )
    }

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TriageDone(
    modifier: Modifier,
    read: Int,
    saved: Int,
    skipped: Int,
    nothingToDo: Boolean,
    /** [next] is a group of this run you left cards in ("Back to"), not a new one. */
    returning: Boolean = false,
    allRead: Boolean,
    progress: TriageProgress?,
    autoSeconds: Int,
    /** The groups sheet is open: the countdown to the next group stops where it is. */
    paused: Boolean = false,
    onCountdown: (Float) -> Unit,
    title: String?,
    left: TriageLeft?,
    next: TriageNext?,
    loadingNext: Boolean,
    onNext: () -> Unit,
    onClose: () -> Unit,
    /** Brief You: pass the next group over / mark all of it read (null: not offered). */
    onSkipNext: (() -> Unit)? = null,
    onMarkNextRead: (() -> Unit)? = null,
    /** What "Mark all read" just did, with its Undo. */
    bulkText: String? = null,
    onBulkUndo: () -> Unit = {},
    /** The next group's feeds (their pictures show on its card). */
    nextFeeds: List<TriageNext> = emptyList(),
    /** What the next place's card says about it (the batch). */
    nextBatch: TriageBatch? = null,
    end: TriageEnd = TriageEnd(),
    run: TriageRun? = null, // Brief You
) {
    Column(
        modifier = modifier.padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        // Inbox zero, like the Unread list: when nothing is unread anywhere any more, the check pops
        // in on its cookie and small shapes burst around it (once, with a tick). A group or feed done
        // while more is unread elsewhere: a calm check.
        val celebrate = allRead
        val context = LocalContext.current
        // The check's cookie pops in on every end screen (turning a little), as Home's cookie does.
        val pop = remember { Animatable(0f) }
        val burst = remember { Animatable(if (celebrate) 0f else 1f) }
        val haptic = LocalHapticFeedback.current
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(120) // after the card has started to come in
            if (celebrate) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            launch { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f)) }
            if (celebrate) burst.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
        // Which group (or feed) is clear, and what's left: how much is still unread elsewhere, or
        // the cards skipped here.
        val clearText = title?.let { stringResource(R.string.triage_group_clear, it) }
        val remainText =
            when {
                left != null && left.unread > 0 ->
                    pluralStringResource(
                        if (left.isFeeds) R.plurals.triage_left_feeds else R.plurals.triage_left_groups,
                        left.places,
                        left.unread,
                        left.places,
                    )
                skipped > 0 -> pluralStringResource(R.plurals.triage_skipped_left, skipped, skipped)
                else -> null
            }
        // With progress known: what's still unread, and where (by name when it's one group).
        val placesLeft = progress?.let { it.total - it.clear } ?: 0
        val ringText =
            when {
                progress == null || progress.remaining <= 0 -> null
                placesLeft == 1 && next != null && (left?.places ?: 0) == 1 ->
                    stringResource(R.string.triage_left_in_name, progress.remaining, next.name)
                else ->
                    pluralStringResource(
                        if (progress.isFeeds) R.plurals.triage_left_feeds else R.plurals.triage_left_groups,
                        placesLeft,
                        progress.remaining,
                        placesLeft,
                    )
            }
        val leftText =
            when {
                nothingToDo -> null
                allRead -> {
                    val days = remember { triageStreak(context) }
                    if (days >= 2) pluralStringResource(R.plurals.triage_inbox_streak, days, days) else stringResource(R.string.triage_everything_read)
                }
                // (the group's name is already the card's label)
                progress != null -> ringText
                else -> listOfNotNull(clearText, remainText).joinToString(" · ").ifEmpty { null }
            }
        // Progress through the run is said once, in the queue bar at the bottom; this card says what is
        // clear and what is left.
        TriageHero(
            animateBackground = !paused,
            label = title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.triage_all_articles),
            labelIcon = if (progress?.isFeeds == true) Icons.Rounded.RssFeed else Icons.Rounded.Folder,
            icon = if (allRead) Icons.Rounded.DoneAll else Icons.Rounded.Check,
            title =
                when {
                    nothingToDo -> stringResource(R.string.triage_nothing)
                    allRead -> stringResource(R.string.triage_all_done)
                    progress != null -> stringResource(R.string.triage_hero_clear)
                    // Triage on everything: every card dealt with.
                    else -> {
                        val cleared = read + saved + skipped
                        pluralStringResource(R.plurals.triage_cards_cleared, cleared, cleared)
                    }
                },
            sentence = leftText,
            cookieModifier =
                Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    rotationZ = (1f - pop.value) * -45f
                },
            behind = { if (celebrate) CelebrationBurst(progress = { burst.value }) },
        )
        if (!nothingToDo) {
            Spacer(Modifier.height(12.dp))
            // This session at a glance, in the same order as the swipes: saved (left), skipped
            // (down), read (right), each in its button's colour.
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SessionTile(
                    Modifier.weight(1f).fillMaxHeight(),
                    Icons.Rounded.Star,
                    saved,
                    stringResource(R.string.triage_tile_saved),
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
                SessionTile(
                    Modifier.weight(1f).fillMaxHeight(),
                    Icons.Rounded.SkipNext,
                    skipped,
                    stringResource(R.string.triage_tile_skipped),
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.onSurface,
                )
                SessionTile(
                    Modifier.weight(1f).fillMaxHeight(),
                    Icons.Rounded.Check,
                    read,
                    stringResource(R.string.triage_tile_read),
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (bulkText != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                ) {
                    Text(bulkText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                    TextButton(onClick = onBulkUndo) { Text(stringResource(R.string.triage_undo)) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (next != null) {
            // Auto-advance: counts down (in the play button's ring at the top), then carries on.
            val countdown = remember(next) { Animatable(0f) }
            val continueNow by rememberUpdatedState(onNext)
            val showCountdown by rememberUpdatedState(onCountdown)
            LaunchedEffect(next, autoSeconds, loadingNext, paused) {
                if (autoSeconds <= 0 || loadingNext) {
                    countdown.snapTo(0f)
                    showCountdown(0f)
                    return@LaunchedEffect
                }
                // Paused: stays where it is, and carries on from there afterwards.
                showCountdown(countdown.value)
                if (paused) return@LaunchedEffect
                val remaining = ((1f - countdown.value) * autoSeconds * 1000).toInt().coerceAtLeast(1)
                countdown.animateTo(1f, tween(remaining, easing = LinearEasing)) {
                    showCountdown(value)
                }
                showCountdown(0f)
                continueNow()
            }
            NextCard(next = next, feeds = nextFeeds, batch = nextBatch, loading = loadingNext, returning = returning, onClick = onNext, onSkip = onSkipNext, onMarkRead = onMarkNextRead)
            Spacer(Modifier.weight(1f))
            FilledTonalButton(onClick = onClose) { Text(stringResource(R.string.triage_back_to_list)) }
        } else {
            // Nothing is left to start: say what you can do instead, in the Up next card's place.
            if (run != null && allRead && !nothingToDo) RunCard(run = run, saved = saved, end = end)
            Spacer(Modifier.weight(1f))
            Button(onClick = onClose) { Text(stringResource(R.string.triage_back_to_list)) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** One number of the finished session (read, saved or skipped) on a small tonal tile. */
@Composable
private fun SessionTile(
    modifier: Modifier,
    icon: ImageVector,
    count: Int,
    label: String,
    container: Color,
    content: Color,
) {
    // Like Home's group cards: the label with its icon on top, the number big under it.
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(24.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = GoogleSansWideFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * The next group (or feed) with unread articles, as a big card: tap to carry on with it. Shows a
 * loading indicator while its cards are fetched.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NextCard(
    next: TriageNext,
    feeds: List<TriageNext> = emptyList(),
    batch: TriageBatch? = null,
    loading: Boolean,
    returning: Boolean = false,
    onClick: () -> Unit,
    onSkip: (() -> Unit)? = null,
    onMarkRead: (() -> Unit)? = null,
) {
    // The same press as the four buttons: the card squeezes a little, its corners tighten, and it
    // springs back a little past its size when let go.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bounce = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
    val squeeze by animateFloatAsState(if (pressed) 0.96f else 1f, bounce, label = "next press size")
    val corner by animateDpAsState(if (pressed) 18.dp else 24.dp, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "next press corner")
    // The arrow's cookie swirls while pressed: two of its nine sides round, and it winds back with a little overshoot.
    val swirl by animateFloatAsState(if (pressed) 80f else 0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "next press swirl")
    // The group's own icon (what you chose on the Feeds page), else a folder; a feed gets the feed symbol.
    val iconContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { com.ay.briefyou.brief.feeds.GroupIcons.load(iconContext) }
    val symbol = com.ay.briefyou.brief.feeds.SymbolIcons.of(com.ay.briefyou.brief.feeds.GroupIcons.icons[next.id])
    val labelIcon = if (next.isFeed) Icons.Rounded.RssFeed else symbol ?: Icons.Rounded.Folder
    // Like Home's group cards: the label with its icon, the count big under it, the arrow at the end.
    Surface(
        onClick = onClick,
        enabled = !loading,
        interactionSource = interaction,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(corner),
        modifier =
            Modifier.fillMaxWidth().graphicsLayer {
                scaleX = squeeze
                scaleY = squeeze
            },
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(labelIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = (stringResource(if (returning) R.string.triage_back_to else R.string.triage_next_up) + " · " + next.name).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = next.unread.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = GoogleSansWideFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                // The pictures of its feeds (the feed's own, when the next place is a feed), overlapping.
                // The Feeds page order: the counts under "feeds" in the batch follow the same order.
                val shown = if (next.isFeed) listOf(next) else feeds.filter { it.unread > 0 }.take(4)
                if (shown.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp), modifier = Modifier.padding(end = 12.dp)) {
                        shown.forEach { f ->
                            Box(
                                Modifier.size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) { FeedIcon(feedName = f.name, iconUrl = f.icon, size = 22.dp) }
                        }
                    }
                }
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    // Home's nine-sided cookie behind the arrow; only the cookie turns, the arrow stays upright.
                    Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer { rotationZ = swirl }
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    )
                    // While the next place loads the arrow breathes. (The Expressive loading indicator was
                    // dropped here: composing it the first time took 14-17 ms at the moment of the tap,
                    // the stutter log's "go to another place" spike.)
                    val breath =
                        if (loading) {
                            androidx.compose.animation.core.rememberInfiniteTransition(label = "next loading").animateFloat(
                                initialValue = 1f,
                                targetValue = 0.35f,
                                animationSpec =
                                    androidx.compose.animation.core.infiniteRepeatable(
                                        tween(600, easing = FastOutSlowInEasing),
                                        androidx.compose.animation.core.RepeatMode.Reverse,
                                    ),
                                label = "next loading",
                            )
                        } else null
                    Icon(
                        // Up: the next place glides in from below.
                        Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp).graphicsLayer { alpha = breath?.value ?: 1f },
                    )
                }
            }
            // The batch: what is waiting there, with a small graph in each tile.
            if (batch != null) {
                Spacer(Modifier.height(8.dp))
                BatchTiles(batch = batch, feeds = if (next.isFeed) emptyList() else feeds)
            }
            // Brief You: pass the group over, or mark all of it read without opening it.
            if (onSkip != null || onMarkRead != null) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (onSkip != null) {
                        NextChip(
                            Icons.Rounded.SkipNext,
                            stringResource(if (next.isFeed) R.string.triage_skip_feed else R.string.triage_skip_group),
                            enabled = !loading,
                            onClick = onSkip,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (onMarkRead != null) {
                        NextChip(
                            Icons.Rounded.DoneAll,
                            stringResource(R.string.triage_mark_all_read),
                            enabled = !loading,
                            onClick = onMarkRead,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** A full-round chip on the Up next card (Skip group, Mark all read). */
@Composable
private fun NextChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * "The batch" on the Up next card: up to four tiles, each with a small graph: the reading time and
 * how it splits into quick, medium and long reads, the oldest and newest article with a dot for
 * each, how many have a picture, and (groups) the feeds it is made of or (feeds) its share of
 * everything unread. A tile with nothing to say is left out.
 */
@Composable
private fun BatchTiles(batch: TriageBatch, feeds: List<TriageNext>) {
    val colors = MaterialTheme.colorScheme
    val strong = colors.primary
    val mid = colors.primary.copy(alpha = 0.6f)
    val soft = colors.primary.copy(alpha = 0.3f)
    val track = colors.surfaceContainerHighest
    val tiles = mutableListOf<@Composable () -> Unit>()
    val now = remember(batch) { System.currentTimeMillis() }
    val oldest = batch.dates.minOrNull() ?: now
    val newest = batch.dates.maxOrNull() ?: now

    if (batch.minutes != null) {
        tiles.add {
            BatchTile(
                big =
                    when {
                        batch.minutes < 60 -> stringResource(R.string.triage_batch_minutes, batch.minutes)
                        batch.minutes % 60 == 0 -> stringResource(R.string.triage_batch_hours_only, batch.minutes / 60)
                        else -> stringResource(R.string.triage_batch_hours, batch.minutes / 60, batch.minutes % 60)
                    },
                label = stringResource(R.string.triage_batch_read),
            ) {
                BatchBar(listOf(batch.quick to strong, batch.medium to mid, batch.long to soft), track)
                // Only the kinds there are ("0 long" is left out), small enough to stay on one line.
                val mix =
                    listOfNotNull(
                        batch.quick.takeIf { it > 0 }?.let { stringResource(R.string.triage_batch_quick, it) },
                        batch.medium.takeIf { it > 0 }?.let { stringResource(R.string.triage_batch_medium, it) },
                        batch.long.takeIf { it > 0 }?.let { stringResource(R.string.triage_batch_long, it) },
                    )
                Text(
                    mix.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    tiles.add {
        BatchTile(
            big = batchAge(now - oldest),
            label = stringResource(R.string.triage_batch_oldest),
        ) {
            BatchDots(batch.dates, oldest, newest, strong, colors.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(batchAge(now - newest), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(batchAge(now - oldest), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
    if (batch.pictures > 0) {
        tiles.add {
            BatchRingTile(
                count = batch.pictures,
                total = batch.total,
                color = strong,
                track = track,
            )
        }
    }
    if (batch.shareOfAll != null) {
        tiles.add {
            BatchTile(
                big = "${Math.round(batch.shareOfAll * 100)}%",
                label = stringResource(R.string.triage_batch_share),
            ) { BatchBar(listOf(batch.shareOfAll to strong, (1f - batch.shareOfAll) to track), track) }
        }
    } else if (feeds.size > 1) {
        val counts = feeds.map { it.unread }.filter { it > 0 } // Feeds page order, like the pictures on the card
        if (counts.size > 1) {
            tiles.add {
                BatchTile(
                    big = pluralStringResource(R.plurals.triage_batch_feeds, counts.size, counts.size),
                    label = counts.take(5).joinToString(" · "),
                ) {
                    val shades = listOf(strong, mid, soft, colors.primary.copy(alpha = 0.15f), track)
                    BatchBar(counts.take(5).mapIndexed { i, c -> c to shades[i] }, track)
                }
            }
        }
    }

    JoinedTiles(tiles)
}

/** Tiles in a joined grid, two to a row (an odd last one is wide): big corners outside, small between, 3 dp gaps. */
@Composable
private fun JoinedTiles(tiles: List<@Composable () -> Unit>) {
    val colors = MaterialTheme.colorScheme
    val rows = tiles.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                row.forEachIndexed { c, tile ->
                    val big = 20.dp
                    val small = 6.dp
                    val last = r == rows.lastIndex
                    val wide = row.size == 1
                    val shape =
                        RoundedCornerShape(
                            topStart = if (r == 0 && c == 0) big else small,
                            topEnd = if (r == 0 && (c == 1 || wide)) big else small,
                            bottomStart = if (last && c == 0) big else small,
                            bottomEnd = if (last && (c == 1 || wide)) big else small,
                        )
                    Surface(
                        color = colors.surfaceContainerHigh,
                        shape = shape,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) { Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) { tile() } }
                }
            }
        }
    }
}

/** One tile: the big figure, its label, then the graph ([content]). */
@Composable
private fun BatchTile(big: String, label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column {
            Text(
                text = big,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = GoogleSansWideFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        content()
    }
}

/** A bar split into parts by their sizes (parts of size 0 are left out); [track] shows if all are 0. */
@Composable
private fun BatchBar(parts: List<Pair<Number, Color>>, track: Color) {
    val shown = parts.filter { it.first.toFloat() > 0f }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().height(9.dp)) {
        if (shown.isEmpty()) Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(track))
        shown.forEach { (size, color) ->
            Box(Modifier.weight(size.toFloat()).fillMaxHeight().clip(CircleShape).background(color))
        }
    }
}

/** A dot for each article along a line from the newest (left) to the oldest (right). */
@Composable
private fun BatchDots(dates: List<Long>, oldest: Long, newest: Long, dot: Color, line: Color) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val span = (newest - oldest).coerceAtLeast(1L).toFloat()
        val r = 4.dp.toPx()
        val y = size.height / 2
        drawLine(line, androidx.compose.ui.geometry.Offset(r, y), androidx.compose.ui.geometry.Offset(size.width - r, y), strokeWidth = 2.dp.toPx())
        // Past 24 articles the dots are an even sample, so a long wait doesn't smear into one blur.
        val shown = if (dates.size <= 24) dates else dates.sorted().let { sorted -> List(24) { i -> sorted[i * (sorted.size - 1) / 23] } }
        shown.forEach { d ->
            val f = if (newest == oldest) 0f else (newest - d) / span
            drawCircle(dot.copy(alpha = 0.55f), r, // see-through: articles close together darken, so a cluster reads as a crowd, not one dot
                 androidx.compose.ui.geometry.Offset(r + f * (size.width - 2 * r), y))
        }
    }
}

/**
 * The pictures tile: the count and what it counts on the left, a thick ring on the right that fills
 * the tile and holds the percentage. The count stays short ("98") and the long part ("of 142 have
 * pictures") goes in the label, so a big batch fits as well as a small one.
 */
@Composable
private fun BatchRingTile(count: Int, total: Int, color: Color, track: Color) {
    val fraction = if (total > 0) count.toFloat() / total else 0f
    val percent = Math.round(fraction * 100)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = GoogleSansWideFontFamily,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                text = if (count == total) stringResource(R.string.triage_batch_pictures_all) else stringResource(R.string.triage_batch_pictures_of, total),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val stroke = 8.dp.toPx()
                val inset = stroke / 2
                val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                drawArc(track, 0f, 360f, false, topLeft, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, topLeft, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = if (percent >= 100) 11.sp else 13.sp),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

/** Days in a row you read, triaged or reached inbox zero, up to today (or yesterday, if nothing yet today). */
private fun triageStreak(context: android.content.Context): Int {
    val data = com.ay.briefyou.brief.stats.ReadingStats.load(context)
    fun active(d: java.time.LocalDate): Boolean {
        val day = data.days[d.toString()] ?: return false
        return day.articles > 0 || day.triaged > 0 || day.inboxZero > 0
    }
    var d = java.time.LocalDate.now()
    if (!active(d)) d = d.minusDays(1)
    var n = 0
    while (active(d)) { n++; d = d.minusDays(1) }
    return n
}

/** What the end page says about the run (see [RunCard]). [givenBackMinutes] is null when too few reading times are known to say. */
data class TriageRun(val cleared: Int, val opened: Int, val givenBackMinutes: Int?, val spentMinutes: Int)

@Composable
private fun minutesLabel(m: Int): String =
    when {
        m < 60 -> stringResource(R.string.triage_batch_minutes, m)
        m % 60 == 0 -> stringResource(R.string.triage_batch_hours_only, m / 60)
        else -> stringResource(R.string.triage_batch_hours, m / 60, m % 60)
    }

@Composable
private fun plainMinutes(m: Int): String =
    if (m < 60) stringResource(R.string.triage_run_min, m) else stringResource(R.string.triage_run_hours, m / 60, m % 60)

/**
 * The end page's card, built like the Up next card: a label, the big figure with the cookie button at
 * its end (it checks for new articles), joined tiles, and two chips (your saved, Reading stats).
 */
@Composable
private fun RunCard(run: TriageRun, saved: Int, end: TriageEnd) {
    val colors = MaterialTheme.colorScheme
    val strong = colors.primary
    val track = colors.surfaceContainerHighest
    val given = run.givenBackMinutes
    Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.triage_this_run).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                    color = colors.primary,
                    maxLines = 1,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (given != null) minutesLabel(given) else run.cleared.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = GoogleSansWideFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (given != null) R.string.triage_given_back else R.string.triage_cleared),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                RunSyncButton(end)
            }
            Spacer(Modifier.height(8.dp))
            val tiles = mutableListOf<@Composable () -> Unit>()
            if (given != null) {
                tiles.add {
                    BatchTile(big = run.cleared.toString(), label = stringResource(R.string.triage_cleared)) {
                        // Nothing opened: the bar would be full and say nothing.
                        if (run.opened > 0) BatchBar(listOf(run.cleared to strong, run.opened to colors.primary.copy(alpha = 0.3f)), track)
                    }
                }
            }
            if (run.opened > 0) {
                tiles.add {
                    BatchTile(big = run.opened.toString(), label = stringResource(R.string.triage_opened)) {
                        BatchBar(listOf(run.opened to strong, run.cleared to track), track)
                    }
                }
            }
            tiles.add {
                BatchTile(
                    big = plainMinutes(run.spentMinutes),
                    label = if (given != null) stringResource(R.string.triage_you_spent_of, minutesLabel(given)) else stringResource(R.string.triage_you_spent),
                ) {
                    if (given != null && given > 0) {
                        val share = (run.spentMinutes.toFloat() / given).coerceIn(0.03f, 1f)
                        BatchBar(listOf(share to strong, (1f - share) to track), track)
                    }
                }
            }
            JoinedTiles(tiles)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (saved > 0) RunChip(Icons.Rounded.Star, stringResource(R.string.triage_read_saved), Modifier.weight(1f), end.onReadSaved)
                RunChip(Icons.Rounded.Insights, stringResource(R.string.triage_reading_stats), Modifier.weight(1f), end.onStats)
            }
        }
    }
}

/** The cookie at the end of the figure: it checks for new articles, swirls while pressed and turns while it syncs. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RunSyncButton(end: TriageEnd) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val swirl by animateFloatAsState(if (pressed) 80f else 0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "run swirl")
    val spin =
        if (end.syncing) {
            androidx.compose.animation.core.rememberInfiniteTransition(label = "run sync").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(tween(1000, easing = androidx.compose.animation.core.LinearEasing)),
                label = "run sync turn",
            )
        } else null
    val description = stringResource(R.string.triage_check_new)
    Box(
        modifier =
            Modifier.size(44.dp)
                .semantics { contentDescription = description }
                .clickable(interactionSource = interaction, indication = null, enabled = !end.syncing, onClick = end.onSync),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.matchParentSize()
                .graphicsLayer { rotationZ = swirl }
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer)
        )
        Icon(
            Icons.Rounded.Sync,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = spin?.value ?: 0f },
        )
    }
}

@Composable
private fun RunChip(icon: ImageVector, text: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.height(40.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** How long ago: minutes, hours or days. */
@Composable
private fun batchAge(millis: Long): String {
    val minutes = (millis / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 60 -> stringResource(R.string.triage_batch_age_min, minutes.toInt().coerceAtLeast(1))
        minutes < 24 * 60 -> stringResource(R.string.triage_batch_age_h, (minutes / 60).toInt())
        else -> pluralStringResource(R.plurals.triage_batch_age_days, (minutes / (24 * 60)).toInt(), (minutes / (24 * 60)).toInt())
    }
}

/**
 * Starts and stops auto-advance. While it runs, a ring around the button counts down to the next
 * skip. A long press opens the delay picker.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
/**
 * Auto-advance joined to the quiet pill of Share and Undo, like the buttons on the other screens.
 * Turned on, its segment moves away from the pill and becomes a circle with the countdown ring
 * (the pill's first edge rounding off at the same time); turned off, it goes back. One shape that
 * moves, so the row never jumps.
 */
@Composable
private fun TriageTopButtons(
    running: Boolean,
    paused: Boolean,
    progress: () -> Float,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    others: List<TopBarAction>,
) {
    val haptic = LocalHapticFeedback.current
    // 0: a segment of the pill, 1: its own circle.
    val detach by animateFloatAsState(
        if (running) 1f else 0f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "auto detach",
    )
    val t = detach.coerceIn(0f, 1f)
    // While running it looks and moves like read aloud's button: the same wavy ring (still while
    // paused) with the pause sign inside, no filled button. Off, it's a segment of the pill.
    val ringColor = if (paused) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
    val container = lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0f), t)
    val content = lerp(MaterialTheme.colorScheme.onSurface, ringColor, t)
    // Pressing one of the two squeezes the other, as in the main screen's button groups: the
    // pressed one widens by 12 dp and its neighbour narrows by the same, so the pill keeps its
    // length. Once apart (auto-advance running) they are single circles, and Undo turns into a
    // squircle while pressed.
    val autoSource = remember { MutableInteractionSource() }
    val autoPressed by autoSource.collectIsPressedAsState()
    var undoPressed by remember { mutableStateOf(false) }
    val squeeze = 12.dp * (1f - t)
    val autoDelta by animateDpAsState(
        when {
            autoPressed -> squeeze
            undoPressed -> -squeeze
            else -> 0.dp
        },
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "auto width",
    )
    // Both buttons shrink where they stand: each keeps its 48 dp slot and the circle forms inside
    // it, so the row's width never changes and nothing slides sideways while the shapes change
    // (before, the narrower circles pulled the left one to the right, while the press squeeze was
    // still settling: the two moves together looked like a wobble).
    Row(verticalAlignment = Alignment.CenterVertically) {
        // From a pill segment (48 x 40, round outer edge, flat inner one) to a 40dp circle.
        val lead = androidx.compose.ui.unit.lerp(20.dp, 20.dp, t)
        val trail = androidx.compose.ui.unit.lerp(6.dp, 20.dp, t)
        Box(
            modifier = Modifier.size(width = 48.dp + autoDelta, height = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier.size(width = androidx.compose.ui.unit.lerp(48.dp, 40.dp, t) + autoDelta, height = 40.dp)
                        .clip(RoundedCornerShape(topStart = lead, bottomStart = lead, topEnd = trail, bottomEnd = trail))
                        .background(container)
                        .combinedClickable(
                            interactionSource = autoSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onToggle,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress()
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (t > 0.01f) {
                    CompositionLocalProvider(LocalContentColor provides ringColor) {
                        AutoRing(progress = progress, playing = running && !paused, alpha = { t })
                    }
                }
                Icon(
                    if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription =
                        stringResource(
                            when {
                                paused -> R.string.triage_auto_paused
                                running -> R.string.triage_auto_stop
                                else -> R.string.triage_auto_start
                            }
                        ),
                    tint = content,
                    modifier = Modifier.size(androidx.compose.ui.unit.lerp(22.dp, 20.dp, t)),
                )
            }
        }
        Spacer(Modifier.width(2.dp))
        // Undo stays a segment the whole way (so it keeps its greyed-out look when there's
        // nothing to undo): its inner edge rounds off and it narrows into a 40dp circle, centred in
        // its own 48 dp slot (the padding makes up the difference; the press squeeze still narrows the
        // slot, as before).
        val undoWidth =
            if (others.size == 1) androidx.compose.ui.unit.lerp(48.dp, 40.dp, t) - (if (autoPressed) squeeze else 0.dp)
            else 48.dp
        TopBarButtonGroup(
            others,
            modifier = Modifier.padding(horizontal = (48.dp - androidx.compose.ui.unit.lerp(48.dp, 40.dp, t)) / 2),
            leadingCorner = androidx.compose.ui.unit.lerp(6.dp, 20.dp, t),
            buttonWidth = undoWidth,
            onPressedChange = { undoPressed = it },
            pressedGrow = squeeze,
            pressedSquircle = t,
        )
    }
}

/**
 * Read aloud's ring for auto-advance. Its own small composable, so the countdown (read here, every
 * frame) redraws only the ring, not the whole top bar.
 */
@Composable
private fun AutoRing(progress: () -> Float, playing: Boolean, alpha: () -> Float) {
    com.ay.briefyou.brief.readaloud.ReadAloudRing(
        progress = progress(),
        playing = playing,
        modifier = Modifier.size(40.dp).graphicsLayer { this.alpha = alpha() },
    )
}

/** The auto-advance delay, from a long press on its button: the same popup as an article's long-press. */
@Composable
private fun AutoDelayMenu(
    expanded: Boolean,
    action: TriageAction,
    seconds: Int,
    onSeconds: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedDropdownMenu(
        modifier = Modifier.padding(horizontal = 12.dp),
        expanded = expanded,
        onDismissRequest = onDismiss,
        // Under the buttons, lined up with their right edge.
        alignToAnchorEnd = true,
        bare = true,
    ) {
        // One card: the title, then the six delays as chips (the chosen one is round and primary).
        Surface(
            shape = RoundedCornerShape(28.dp),
            // The same as every menu: the screen behind is dimmed, so it stands out without an outline or a deep shadow.
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 1.dp,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text =
                        stringResource(
                            when (action) {
                                TriageAction.Read -> R.string.triage_auto_delay_read
                                TriageAction.Save -> R.string.triage_auto_delay_save
                                else -> R.string.triage_auto_delay
                            }
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
                listOf(3, 5, 8, 10, 15, 30).chunked(3).forEachIndexed { rowIndex, rowOptions ->
                    if (rowIndex > 0) Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowOptions.forEach { option ->
                            val selected = option == seconds
                            Surface(
                                onClick = {
                                    onSeconds(option)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(if (selected) 28.dp else 16.dp),
                                color =
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor =
                                    if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(72.dp).height(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.triage_auto_seconds_short, option),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The groups (or feeds) of this Triage run, opened from the header: done ones are ticked, the one
 * you're in is highlighted with the cards left, the rest show their unread count. Tap one to go
 * there now (the cards left here stay unread), or skip to the next.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TriagePlacesSheet(
    places: List<TriageNext>,
    currentId: String?,
    currentLeft: Int,
    visited: Set<String>,
    leftIn: Map<String, Int>,
    /** The whole run (groups, or feeds in a run of feeds): where each place stands, how many are clear, what is unread. */
    runFills: List<Float> = emptyList(),
    runClear: Int = 0,
    runUnreadLeft: Int = 0,
    runIsFeeds: Boolean = false,
    /** How much of a place (group or feed) has been read (0..1), for "33% done" under its name. */
    progressOf: (TriageNext) -> Float = { 0f },
    isFeeds: Boolean,
    title: String?,
    currentFeedId: String? = null, // Brief You: the feed being triaged, shown inside its group
    skipTarget: TriageNext?,
    onPick: (TriageNext) -> Unit,
    /** A place (or one of its feeds) is pressed: its cards can start loading before the tap ends. */
    onPressStart: (TriageNext) -> Unit = {},
    /** Marks the cards left here as read and carries on (null when none are left). */
    onMarkRead: (() -> Unit)? = null,
    /** A group's feeds with unread articles (groups only), to open a group to them. */
    feedsOf: (groupId: String, visited: Set<String>) -> List<TriageNext> = { _, _ -> emptyList() },
    /** A run of feeds: the groups are listed with their feeds, finished ones ticked. */
    inFeedRun: Boolean = false, // Brief You
    onPickFeed: (TriageNext) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val sheetState = com.ay.briefyou.brief.ui.rememberFullSheetState()
    val sheetScope = rememberCoroutineScope()
    val iconContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { com.ay.briefyou.brief.feeds.GroupIcons.load(iconContext) } // groups' chosen icons
    // Buttons slide the sheet down first, like a swipe down does, instead of it vanishing.
    fun close(then: () -> Unit) {
        sheetScope.launch { sheetState.hide() }.invokeOnCompletion { then() }
    }
    com.ay.briefyou.brief.ui.ModalBottomSheet(shape = com.ay.briefyou.brief.ui.SheetShape, onDismissRequest = onDismiss, sheetState = sheetState) {
        // The app's sheet design: title, muted subtitle, divider, 24 dp sides, a connected list.
        val feedsByGroup = remember(places, isFeeds, visited) { if (isFeeds) emptyMap() else places.associate { it.id to feedsOf(it.id, if (inFeedRun) visited else emptySet()) } } // Brief You
        val screenDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        // The tallest it gets is the AI sheet's height (70% of the screen). Below that it is as tall
        // as what it shows: opening a group's feeds makes it grow with them, closing shrinks it back.
        val maxSheet = (screenDp * 0.7f).dp
        Column(
            modifier =
                Modifier.heightIn(max = maxSheet)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
        ) {
            // The app's sheet head: the cookie, the title and a muted line. No divider.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                Box(
                    modifier =
                        Modifier.size(44.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        // The same sheet in both kinds of run: groups with their feeds, so a tree icon stands for both.
                        Icons.Rounded.AccountTree,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.triage_places_both),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.triage_jump_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            // How far the run is (the same as the queue bar at the bottom: in a run of feeds it counts feeds):
            // places clear, what is unread, one piece per place where that place stands.
            run {
                Column(Modifier.padding(horizontal = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = pluralStringResource(
                                if (runIsFeeds) R.plurals.triage_feeds_clear else R.plurals.triage_groups_clear,
                                runFills.size, runClear, runFills.size,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.triage_places_unread_left, runUnreadLeft),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (runFills.size in 2..40) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (runFills.size > 14) 2.dp else 4.dp)) {
                            runFills.forEach { f ->
                                Box(
                                    Modifier.weight(1f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                ) {
                                    Box(Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            // The groups as on the Feeds page (one joined list; a group's row with its icon tile,
            // count pill and arrow, its feeds under it lined up with the row), and the feeds
            // of a group open in place to start Triage on just that feed.
            var openGroups by remember {
                mutableStateOf(
                    // Brief You: the group of the feed you're in starts open.
                    if (currentFeedId == null) setOf()
                    else places.filter { g -> feedsByGroup[g.id].orEmpty().any { it.id == currentFeedId } }.map { it.id }.toSet()
                )
            }
            // Brief You: the sheet grows as a group's feeds open (up to the AI sheet's height, then the
            // list scrolls to them) and shrinks back when they close.
            val density = LocalDensity.current
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            // Opening a group makes its feeds slide in below it. If they would end below the visible
            // part of the list, the list follows them as they grow, only as far as needed (and never
            // past the group's own row), instead of jumping the group to the top.
            LaunchedEffect(openGroups) {
                val last = openGroups.lastOrNull() ?: return@LaunchedEffect
                val at = places.indexOfFirst { it.id == last }
                if (at < 0) return@LaunchedEffect
                kotlinx.coroutines.withTimeoutOrNull(700) {
                    snapshotFlow { listState.layoutInfo }
                        .collect { info ->
                            val item = info.visibleItemsInfo.firstOrNull { it.index == at } ?: return@collect
                            val over = item.offset + item.size - info.viewportEndOffset
                            if (over > 0 && item.offset > 0) listState.dispatchRawDelta(minOf(over, item.offset).toFloat())
                        }
                }
            }
            LazyColumn(
                state = listState,
                modifier =
                    Modifier.fillMaxWidth().weight(1f, fill = false)
                    // The rows fade out at the top and bottom edge instead of being cut off.
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Only where the list goes on: no fade at an edge it hasn't scrolled away from.
                        val fade = 20.dp.toPx().coerceAtMost(size.height / 2)
                        val f = fade / size.height
                        val top = if (listState.canScrollBackward) Color.Transparent else Color.Black
                        val bottom = if (listState.canScrollForward) Color.Transparent else Color.Black
                        drawRect(
                            Brush.verticalGradient(
                                0f to top, f to Color.Black, 1f - f to Color.Black, 1f to bottom,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
                verticalArrangement = Arrangement.spacedBy(com.ay.briefyou.brief.ui.Group.Gap),
            ) {
                itemsIndexed(places, key = { _, it -> it.id }) { index, place ->
                    val here = place.id == currentId
                    // A group you moved on from with cards still unread can be opened again.
                    val leftBehind = if (here) 0 else leftIn[place.id] ?: 0
                    val doneHere = !here && (place.id in visited || place.unread == 0) && leftBehind == 0 // Brief You
                    val feeds = feedsByGroup[place.id].orEmpty()
                    val open = place.id in openGroups && feeds.isNotEmpty()
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(com.ay.briefyou.brief.ui.groupShape(index, places.size))
                                .graphicsLayer { alpha = if (doneHere) 0.72f else 1f }
                                // The one you're in is filled with the accent; the rest are one shade up from the sheet.
                                .background(
                                    if (here) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                    ) {
                        val nameColor =
                            if (here) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        val softColor =
                            if (here) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .then(
                                        if (!here && !doneHere)
                                            Modifier.onFingerDown(place.id) { onPressStart(place) }
                                                .clickable { close { onPick(place) } }
                                        else Modifier
                                    )
                                    .heightIn(min = 62.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // The group's icon tile: the chosen icon, a folder, or a tick once cleared; lit for the one you're in.
                            val chosen = if (!isFeeds) com.ay.briefyou.brief.feeds.GroupIcons.icons[place.id] else null
                            val symbol = com.ay.briefyou.brief.feeds.SymbolIcons.of(chosen)
                            val lit = here || doneHere
                            Box(
                                modifier =
                                    Modifier.size(40.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (lit) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val tint =
                                    if (lit) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSecondaryContainer
                                when {
                                    doneHere -> Icon(Icons.Rounded.Check, null, tint = tint, modifier = Modifier.size(22.dp))
                                    isFeeds -> FeedIcon(feedName = place.name, iconUrl = place.icon, size = 28.dp)
                                    chosen != null && symbol == null ->
                                        FeedIcon(feedName = place.name, iconUrl = chosen, size = 24.dp)
                                    else ->
                                        Icon(
                                            symbol ?: Icons.Rounded.Folder,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                }
                            }
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(
                                    text = place.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (here) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (doneHere) MaterialTheme.colorScheme.onSurfaceVariant else nameColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                // Where it stands: the cards left here, cleared, or how many are unread.
                                Text(
                                    text =
                                        when {
                                            here ->
                                                stringResource(
                                                    R.string.triage_place_here,
                                                    pluralStringResource(R.plurals.triage_left, currentLeft, currentLeft),
                                                )
                                            doneHere -> stringResource(R.string.triage_place_cleared)
                                            progressOf(place) in 0.01f..0.99f ->
                                                stringResource(
                                                    R.string.triage_place_progress,
                                                    if (leftBehind > 0) leftBehind else place.unread,
                                                    (progressOf(place) * 100).toInt(),
                                                )
                                            leftBehind > 0 -> stringResource(R.string.triage_place_unread, leftBehind)
                                            else -> stringResource(R.string.triage_place_unread, place.unread)
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = softColor,
                                    maxLines = 1,
                                )
                            }
                            if (!isFeeds && (!doneHere || inFeedRun) && feeds.isNotEmpty()) { // Brief You
                                // The arrow button, as on the Feeds page: opens the group's feeds.
                                Box(
                                    modifier =
                                        Modifier.size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (here) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.13f)
                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                            .clickable {
                                                openGroups = if (place.id in openGroups) openGroups - place.id else openGroups + place.id
                                            },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, label = "group arrow")
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = nameColor,
                                        modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn },
                                    )
                                }
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = open,
                            // Down from the group's row (not growing in from the corner, which slid the feeds in from the left).
                            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                        ) {
                            // The group's feeds, inset like Home's open group: darker rows with the feed's icon and count.
                            Column(
                                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                feeds.forEach { feed ->
                                    val hereFeed = feed.id == currentFeedId // Brief You
                                    val feedDone = !hereFeed && feed.unread == 0 // Brief You: cleared (kept in the list)
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    if (hereFeed) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                                .then(if (!hereFeed && !feedDone) Modifier.onFingerDown(feed.id) { onPressStart(feed) } else Modifier)
                                                .clickable(enabled = !hereFeed && !feedDone) { close { onPickFeed(feed) } } // Brief You
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                            if (feedDone) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) // Brief You
                                            else FeedIcon(feedName = feed.name, iconUrl = feed.icon)
                                        }
                                        Text(
                                            text = feed.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                        )
                                        Text(
                                            text = if (feedDone) stringResource(R.string.triage_place_done) else if (hereFeed) currentLeft.toString() else feed.unread.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier =
                                                Modifier.clip(RoundedCornerShape(50))
                                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Skip (the cards stay unread) and Mark as read, side by side like the feed sheet's actions.
            val skip = skipTarget?.let { stringResource(R.string.triage_skip_place, title ?: "") to { close { onPick(it) } } }
            val mark = onMarkRead?.let { stringResource(R.string.triage_mark_place_read) to { close { it() } } }
            val first = skip ?: mark
            val second = if (skip != null) mark else null
            if (first != null) com.ay.briefyou.brief.ui.SheetActions(first, second, dangerSecond = false) // Brief You
        }
    }
}

/**
 * The bar under the header. While you swipe it is this group's wavy bar. When the group is done it
 * becomes the whole run, one piece per group in the Feeds page order (as wide as the cards it had,
 * or has left for those still to come; done ones filled): the bar, by then full and straight,
 * shrinks into this group's piece while the others fade in around it. Starting the next group does
 * the reverse: its empty piece grows to the full width while the others fade out, and the wave
 * comes back as you swipe.
 */
@Composable
private fun TriageBar(
    groupProgress: () -> Float,
    showRun: Boolean,
    runPlaces: List<TriageNext>,
    sizes: Map<String, Int>,
    visited: Set<String>,
    notReached: Map<String, Int> = emptyMap(),
    doneBefore: Map<String, Int> = emptyMap(),
    hereId: String?,
) {
    // 0: this group's bar, 1: the whole run.
    val morph = remember { Animatable(if (showRun) 1f else 0f) }
    // The piece the bar shrinks into (or grows out of) is always the group you're in. It used to be
    // updated a moment late, so for a frame or two the group you just finished took the new
    // group's (empty) progress and its piece flashed empty.
    val focusId = hereId
    // Linear here: each of the two steps below gets its own smooth in-and-out curve.
    val spec = tween<Float>(durationMillis = 800, easing = LinearEasing)
    // The wave calms down before the bar turns into the run (and comes back after the reverse),
    // so it never jumps from wavy to straight.
    var calm by remember { mutableStateOf(showRun) }
    LaunchedEffect(showRun) {
        if (showRun) {
            calm = true
            // The group's bar fills up and its wave flattens out first.
            kotlinx.coroutines.delay(550)
            morph.animateTo(1f, spec)
        } else {
            morph.animateTo(0f, spec)
            calm = false
        }
    }
    val doneColor = WavyProgressIndicatorDefaults.indicatorColor
    val todoColor = WavyProgressIndicatorDefaults.trackColor
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
    // In a group you came back to, the bar starts from what you'd already done there (as its
    // piece of the run does), not from empty: it used to drop to empty once the run had turned
    // back into this group's bar.
    val here = runPlaces.firstOrNull { it.id == focusId }
    val hereSize = here?.let { (sizes[it.id] ?: it.unread).coerceAtLeast(1) } ?: 1
    val hereBefore = here?.let { (doneBefore[it.id] ?: 0).coerceIn(0, hereSize) } ?: 0
    val barProgress = {
        ((hereBefore + groupProgress().coerceIn(0f, 1f) * (hereSize - hereBefore)) / hereSize).coerceIn(0f, 1f)
    }
    if (morph.value == 0f || runPlaces.size < 2) {
        LinearWavyProgressIndicator(
            progress = barProgress,
            modifier = modifier.padding(vertical = 12.dp),
            // Flat while calm: the indicator eases its wave in and out by itself.
            // Material's own wave, which calms down near the start and the end on purpose (the
            // bar eases into a straight line as it finishes); flat while the run is shown.
            amplitude = { p -> if (calm) 0f else WavyProgressIndicatorDefaults.indicatorAmplitude(p) },
        )
        return
    }
    Canvas(modifier = modifier.height(34.dp)) {
        val t = morph.value
        // The other groups' pieces never fade: this group's bar moves over them. Finishing a
        // group, the full bar shrinks into its piece and uncovers the run, done ones filled.
        // Starting the next one, its piece grows over the others until it fills the width, so
        // the finished groups stay in view until they're covered.
        val shrink = FastOutSlowInEasing.transform(t)
        val others = 1f
        val gap = 4.dp.toPx()
        // As thick as the wavy bar's line, so the pieces don't look heavier than it.
        val thickness = 4.dp.toPx()
        val y = (size.height - thickness) / 2
        val radius = CornerRadius(thickness / 2)
        val weights = runPlaces.map { (sizes[it.id] ?: it.unread).coerceAtLeast(1).toFloat() }
        val available = size.width - gap * (runPlaces.size - 1)
        val sum = weights.sum()
        val focus = runPlaces.indexOfFirst { it.id == focusId }
        // Where each piece sits in the run.
        val starts = FloatArray(runPlaces.size)
        val widths = FloatArray(runPlaces.size)
        var x = 0f
        runPlaces.indices.forEach { k ->
            starts[k] = x
            widths[k] = available * weights[k] / sum
            x += widths[k] + gap
        }
        // The other groups first, fading in (or out) at their places...
        runPlaces.forEachIndexed { k, place ->
            if (k == focus) return@forEachIndexed
            // Filled as far as you got: all of a finished group, part of one you jumped away from
            // (its cards not reached stay unread), none of one still to come.
            val size = (sizes[place.id] ?: place.unread).coerceAtLeast(1)
            val got =
                if (place.id !in visited) 0f
                else (1f - (notReached[place.id] ?: 0).toFloat() / size).coerceIn(0f, 1f)
            drawRoundRect(todoColor.copy(alpha = todoColor.alpha * others), Offset(starts[k], y), Size(widths[k], thickness), radius)
            if (got > 0f) {
                drawRoundRect(doneColor.copy(alpha = doneColor.alpha * others), Offset(starts[k], y), Size(widths[k] * got, thickness), radius)
            }
        }
        // ...then this group's own bar on top: from the full width to its piece, filled as far as
        // it got. Drawn last, so the others never show through it while it moves.
        if (focus >= 0) {
            val left = lerp(0f, starts[focus], shrink)
            val width = lerp(size.width, widths[focus], shrink)
            drawRoundRect(todoColor, Offset(left, y), Size(width, thickness), radius)
            // A group you came back to starts from what you'd already done there.
            val size = (sizes[runPlaces[focus].id] ?: runPlaces[focus].unread).coerceAtLeast(1)
            val before = (doneBefore[runPlaces[focus].id] ?: 0).coerceIn(0, size)
            val fill = ((before + groupProgress().coerceIn(0f, 1f) * (size - before)) / size).coerceIn(0f, 1f)
            if (fill > 0f) drawRoundRect(doneColor, Offset(left, y), Size(width * fill, thickness), radius)
        }
        // No piece for this group (it isn't in the run's list): the run just fades in.
        if (focus < 0) {
            drawRoundRect(todoColor.copy(alpha = todoColor.alpha * (1f - others)), Offset(0f, y), Size(size.width, thickness), radius)
        }
    }
}

/**
 * The picture shared from a Triage card: drawn just for sharing, as tall as its content, on a soft
 * backdrop in the theme's colours. The feed with its icon and the date (no reading time), then
 * the picture (whenever the article has one), the title and a few lines of the article, or the
 * summary's points when the card shows its summary. A footer with the site it's from and a small Brief You mark.
 */
@Composable
private fun SharePicture(article: ArticleWithFeed, summary: CardSummary?, modifier: Modifier = Modifier) {
    val feed = article.feed
    val item = article.article
    val scheme = MaterialTheme.colorScheme
    val site = remember(item.link) { runCatching { android.net.Uri.parse(item.link).host?.removePrefix("www.") }.getOrNull() }
    Box(
        modifier =
            modifier
                .background(
                    Brush.linearGradient(
                        listOf(scheme.primaryContainer.copy(alpha = 0.75f), scheme.surface, scheme.surface)
                    )
                )
                .padding(22.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 22.dp)
                    Text(
                        text = feed.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = rememberFeedAccent(feed.icon) ?: scheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    item.dateString?.takeIf { it.isNotBlank() }?.let {
                        Text(text = it, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                // The article's picture whenever it has one, with the summary too.
                val picture = remember(item.img, item.link) { FeedContent.listImage(item.img, item.link) }
                if (picture != null) {
                    Spacer(Modifier.height(14.dp))
                    BYAsyncImage(
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(20.dp)),
                        data = picture,
                        scale = Scale.FILL,
                        precision = Precision.INEXACT,
                        size = SIZE_1000,
                        contentScale = ContentScale.Crop,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            // Just "Summary": nothing can be tapped in a picture.
                            text = stringResource(R.string.triage_summary_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    summary.points.take(4).forEach { point ->
                        Row(modifier = Modifier.padding(top = 8.dp)) {
                            Box(
                                modifier =
                                    Modifier.padding(top = 9.dp)
                                        .size(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFFD96570))))
                            )
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurface,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                    }
                } else if (item.shortDescription.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = item.shortDescription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = site.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    com.ay.briefyou.brief.ui.BriefYouMark(scheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Wider than the space it is given by [extra] in all (half on each side): for a bar that reaches the screen's edges. */
private fun Modifier.bleed(extra: androidx.compose.ui.unit.Dp): Modifier = layout { measurable, constraints ->
    val e = extra.roundToPx()
    val placeable =
        measurable.measure(constraints.copy(minWidth = constraints.minWidth + e, maxWidth = constraints.maxWidth + e))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-e / 2, 0) }
}
