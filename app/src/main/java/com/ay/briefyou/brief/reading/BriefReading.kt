package com.ay.briefyou.brief.reading

import com.ay.briefyou.infrastructure.preference.isOn
import kotlinx.coroutines.flow.first
import com.ay.briefyou.brief.stats.ReadingStats
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import kotlin.math.ceil
import com.ay.briefyou.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ay.briefyou.brief.list.BriefListViewModel
import com.ay.briefyou.brief.ai.SummaryRequest
import com.ay.briefyou.brief.ai.SummarySheet
import com.ay.briefyou.brief.feeds.FeedAccent
import com.ay.briefyou.brief.readaloud.ReadAloudSpeedSheet
import com.ay.briefyou.brief.readaloud.TextToSpeechManager
import com.ay.briefyou.brief.readaloud.TtsButton
import com.ay.briefyou.brief.ui.LocalWebViewColorScheme
import com.ay.briefyou.brief.ui.animateColorScheme
import com.ay.briefyou.brief.ui.pictureColorScheme
import com.ay.briefyou.infrastructure.preference.LocalAmoledDarkTheme
import com.ay.briefyou.infrastructure.preference.LocalDarkTheme
import com.ay.briefyou.infrastructure.preference.LocalReadingBoldCharacters
import com.ay.briefyou.infrastructure.preference.not
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.showToast
import com.ay.briefyou.ui.page.adaptive.ArticleListReaderViewModel
import com.ay.briefyou.ui.page.adaptive.NavigationAction
import com.ay.briefyou.ui.page.home.reading.ReadingPage
import com.ay.briefyou.ui.page.adaptive.ReaderState
import com.ay.briefyou.ui.page.adaptive.ReadingUiState

/*
 * Brief You's additions to the reading page (ReadingPage), kept here so the original file
 * only needs a few calls: the picture's colours, reading progress and time left, the quick text
 * sheet, the AI summary, read aloud (with pause, speed and the media notification), the next
 * article card and Brief You's reading bar.
 */

/**
 * The reading page in colours from the article's picture (like music apps with album art): the
 * whole page, bars and sheets included, uses a Material scheme made from the picture's main
 * colour. Articles without a picture (or with a grey one) keep the app's colours. The page opens
 * in the app's colours and fades into the picture's as soon as they're known; the article's web
 * view takes them straight away.
 */
@Composable
fun BriefReadingTheme(viewModel: ArticleListReaderViewModel, content: @Composable () -> Unit) {
    val context = LocalContext.current
    // Read on the main thread (collectAsStateValue reads on a background thread, so a new article
    // reached the colours a frame or more after the page).
    val readingUiState by viewModel.readingUiState.collectAsStateWithLifecycle()
    val readerState by viewModel.readerStateStateFlow.collectAsStateWithLifecycle()
    val article = readingUiState.articleWithFeed?.article
    val html = readerState.content.text
    val pictureUrl =
        remember(article?.id, article?.img, html) {
            FeedContent.listImage(article?.img, article?.link)?.takeIf { it.isNotBlank() }
                ?: html?.let { FeedContent.prepared(it).hero }
        }
    // Known already (worked out when the row was pressed, or earlier): used from the first frame,
    // without fading to it. Only a colour that is still being worked out fades in when it arrives.
    val known = remember(pictureUrl) { pictureUrl?.let { FeedAccent.knownPictureColor(it) } }
    val instant = known?.first == true
    var seed by remember(pictureUrl) { mutableStateOf(known?.second?.let { Color(it) }) }
    LaunchedEffect(pictureUrl) {
        com.ay.briefyou.brief.perf.PerfLog.note( // Nightly stutter log
            when {
                pictureUrl == null -> "reading colours: no picture (app colours; article ${if (article == null) "not there yet" else "there"}, text ${html?.length ?: "not there yet"})"
                instant -> "reading colours: picture colour known, used at once"
                else -> "reading colours: picture colour not known yet, will fade in"
            }
        )
        if (pictureUrl == null || instant) return@LaunchedEffect
        seed = FeedAccent.pictureColor(context, pictureUrl)?.let { Color(it) }
    }
    // The picture colours of the next and the previous article, worked out while this one is read:
    // a swipe or "Up next" then opens with them at once. (Only a row press did this before, so an
    // article reached by swiping got its colours late, and its text, handed to the web view
    // before that, kept the app's colours while the bars faded into the picture's.)
    val neighbours = hiltViewModel<BriefListViewModel>()
    val nextId = readerState.nextArticle?.articleId
    val previousId = readerState.previousArticle?.articleId
    LaunchedEffect(nextId, previousId) {
        for (id in listOfNotNull(nextId, previousId)) {
            val found = neighbours.previewArticle(id)?.article ?: continue
            val url = FeedContent.listImage(found.img, found.link)?.takeIf { it.isNotBlank() } ?: continue
            if (!FeedAccent.knownPictureColor(url).first) FeedAccent.pictureColor(context, url)
        }
    }
    val isDark = LocalDarkTheme.current.isDarkTheme()
    val isAmoled = isDark && LocalAmoledDarkTheme.current.value
    val pictureSeed = seed
    val scheme =
        remember(pictureSeed, isDark, isAmoled) {
            pictureSeed?.let { pictureColorScheme(it, isDark, isAmoled) }
        }
    val target = scheme ?: MaterialTheme.colorScheme
    // A picture colour arriving after the article was handed to its web view: the screen around
    // the article still fades into it, but the article itself keeps the colours it opened with.
    // Restyling it made the web view repaint the whole article (100-240 ms frames on long ones).
    val pageScheme = remember(article?.id, pictureUrl, isDark, isAmoled) { arrayOfNulls<androidx.compose.material3.ColorScheme>(1) }
    if (pageScheme[0] == null && html != null && pictureUrl != null && !instant && pictureSeed == null) {
        pageScheme[0] = target
        com.ay.briefyou.brief.perf.PerfLog.note("reading colours: article keeps the colours it opened with") // Nightly stutter log
    }
    CompositionLocalProvider(LocalWebViewColorScheme provides (pageScheme[0] ?: target)) {
        MaterialTheme(colorScheme = if (instant) target else animateColorScheme(target), content = content)
    }
}

/** Brief You's state on the reading page. */
@Stable
class BriefReadingState internal constructor() {
    /** How far the article is scrolled, 0 to 1. */
    var progress by mutableFloatStateOf(0f)
        internal set

    /** The open article's episode, video and comments link, once loaded. */
    var extras by mutableStateOf<com.ay.briefyou.brief.media.ArticleExtras?>(null)
        internal set

    var showSummary by mutableStateOf(false)
    var showTextSheet by mutableStateOf(false)
    var showTranslateSheet by mutableStateOf(false)

    /** Translating the article being read (see [TranslationState]). */
    val translation = com.ay.briefyou.brief.ai.TranslationState()
    internal var showSpeedSheet by mutableStateOf(false)
}

/**
 * Brief You's state for the article being read. Read aloud carries on when the article is closed
 * (the now playing pill and the notification stop it). A new article starts unscrolled.
 */
@Composable
fun rememberBriefReadingState(
    viewModel: ArticleListReaderViewModel,
    readerState: ReaderState,
): BriefReadingState {
    // Kept in the view model: coming back from the reading style pages (which close this screen)
    // the progress, translation and episode card are still there.
    val state = viewModel.briefReading
    val articleId = readerState.articleId
    // Brief You: read aloud carries on after the article is closed (the now playing pill and the
    // notification control it; swiping the pill stops it).
    // Full content on or off changes the text under a translation: start over from the original.
    LaunchedEffect(readerState.content.text) {
        val made = state.translation.source
        if (made != null && made != readerState.content.text) state.translation.reset()
    }
    LaunchedEffect(articleId) {
        if (viewModel.briefReadingArticleId != articleId) {
            // A different article starts unscrolled, in its own language.
            viewModel.briefReadingArticleId = articleId
            state.progress = 0f
            state.translation.reset()
            state.extras = null
        } else if (state.translation.status == com.ay.briefyou.brief.ai.TranslationState.Status.Running) {
            // The same article after the screen was closed mid-translation: that run is gone.
            state.translation.reset()
        }
    }
    // The article's podcast episode, video and comments link (see ArticleMedia).
    LaunchedEffect(articleId) {
        if (articleId == null || state.extras != null) return@LaunchedEffect
        val picture =
            kotlinx.coroutines.withTimeoutOrNull(2_000) {
                viewModel.readingUiState.first { it.articleWithFeed?.article?.id == articleId }
            }?.articleWithFeed?.article?.img
        state.extras = com.ay.briefyou.brief.media.ArticleMedia.of(articleId, picture)
    }
    TrackReadingStats(articleId, readerState.feedName)
    return state
}

/**
 * Reading stats: the article counts as read once it's opened, and the time it's on screen (with
 * the app in front) is added up, written every few seconds and when the article closes.
 */
@Composable
private fun TrackReadingStats(articleId: String?, feedName: String) {
    if (articleId == null) return
    val context = LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(articleId) {
        ReadingStats.articleOpened(context, articleId, feedName)
        var pending = 0L
        try {
            while (true) {
                kotlinx.coroutines.delay(1_000)
                if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                    pending++
                }
                if (pending >= ReadingStats.FLUSH_SECONDS) {
                    ReadingStats.addReadingTime(context, pending)
                    pending = 0
                }
            }
        } finally {
            // The article closed (or another one opened): keep the last few seconds too.
            ReadingStats.addReadingTime(context, pending)
        }
    }
}

/** "4 min left" (or "Almost done") once the article is scrolled, for the top bar. */
@Composable
fun briefTimeLeft(state: BriefReadingState, readerState: ReaderState): String? {
    val totalMinutes =
        remember(readerState.content.text) {
            readerState.content.text?.let { FeedContent.prepared(it).minutes } ?: 1
        }
    val progress = state.progress
    if (progress < 0.01f) return null
    val left = ceil(totalMinutes * (1f - progress)).toInt()
    return if (left <= 0) stringResource(R.string.reading_almost_done)
    else stringResource(R.string.reading_time_left, left)
}

/** Follows how far the article is scrolled (exactly, unlike read aloud's position). */
@Composable
fun BriefTrackReadingProgress(
    state: BriefReadingState,
    scrollState: ScrollState,
    listState: LazyListState,
) {
    // Settings → Reading page → Keep screen on while reading.
    val keepScreenOn = com.ay.briefyou.infrastructure.preference.BriefSwitch.KeepScreenOn.isOn()
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(keepScreenOn, view) {
        if (keepScreenOn) view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(scrollState, listState) {
        snapshotFlow {
                val max = scrollState.maxValue
                if (max in 1 until Int.MAX_VALUE) {
                    scrollState.value.toFloat() / max
                } else {
                    val info = listState.layoutInfo
                    val total = info.totalItemsCount
                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                    if (
                        total <= 1 ||
                            listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset == 0
                    )
                        0f
                    else (last + 1).toFloat() / total
                }
            }
            .collect { state.progress = it.coerceIn(0f, 1f) }
    }
}

/**
 * At the end of an article: the next one in a card (tap it to go there), or "You're all caught
 * up". [next] is this article's own next one (not the page's, which changes while it slides away).
 */
@Composable
fun BriefNextArticle(
    next: ReaderState.PrefetchResult?,
    @Suppress("UNUSED_PARAMETER") viewModel: ArticleListReaderViewModel,
    onLoadArticle: (String, Int) -> Unit,
    briefViewModel: BriefListViewModel = hiltViewModel(),
) {
    NextArticleCard(
        nextId = next?.articleId,
        load = briefViewModel::previewArticle,
        onNext = { next?.let { (id, index) -> onLoadArticle(id, index) } },
    )
}

/** Brief You's reading bar, in place of the original bottom bar. */
@Composable
fun BriefReadingBar(
    state: BriefReadingState,
    viewModel: ArticleListReaderViewModel,
    readingUiState: ReadingUiState,
    readerState: ReaderState,
    isShow: Boolean,
    onLoadArticle: (String, Int) -> Unit,
    onNavigateToAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // Opens links the way chosen in the settings ("open links in").
    val uriHandler = LocalUriHandler.current
    val boldCharacters = LocalReadingBoldCharacters.current
    val tts = viewModel.textToSpeechManager
    // The media notification takes the page's colour (from the article's picture when it has one).
    val pageAccent = (LocalWebViewColorScheme.current ?: MaterialTheme.colorScheme).primary.toArgb()
    val startReadAloud: () -> Unit = {
        readerState.content.text?.let { html ->
            tts.readHtml(
                com.ay.briefyou.brief.kagi.KagiStory.current(html), // a story shown from behind the spoiler guard readerState.title, readerState.articleId, pageAccent,
                feedName = readerState.feedName.takeIf { it.isNotBlank() },
                feedIcon = readingUiState.articleWithFeed?.feed?.icon,
            )
        }
    }
    BottomBar(
        isShow = isShow,
        isUnread = readingUiState.isUnread,
        isStarred = readingUiState.isStarred,
        isNextArticleAvailable = readerState.nextArticle != null,
        isPreviousArticleAvailable = readerState.previousArticle != null,
        isFullContent =
            readerState.content is ReaderState.FullContent ||
                readerState.content is ReaderState.Error,
        isBoldCharacters = boldCharacters.value,
        onUnread = {
            viewModel.updateReadStatus(it)
            // The long press on the star has no visible result, so say what it did.
            context.showToast(
                context.getString(
                    if (it) R.string.reading_marked_unread else R.string.reading_marked_read
                )
            )
        },
        onStarred = { viewModel.updateStarredStatus(it) },
        onNextArticle = { readerState.nextArticle?.let { (id, index) -> onLoadArticle(id, index) } },
        onPreviousArticle = {
            readerState.previousArticle?.let { (id, index) -> onLoadArticle(id, index) }
        },
        onOpenAiSettings = onNavigateToAiSettings,
        // Long press on full content: the article on its website, in the browser chosen in settings.
        onOpenInBrowser = {
            readerState.link
                ?.takeIf { it.isNotBlank() }
                ?.let { uriHandler.openUri(it) }
        },
        onFullContent = {
            if (it) viewModel.renderFullContent() else viewModel.renderDescriptionContent()
        },
        onBoldCharacters = { (!boldCharacters).put(context, coroutineScope) },
        onSummarize = { state.showSummary = true },
        onReadAloud = startReadAloud,
        ttsButton = {
            // Only this article's reading: a summary being read aloud shows as not reading here,
            // and tapping starts the article instead.
            val ttsAny = tts.stateFlow.collectAsStateValue()
            val ttsState =
                if (ttsAny is TextToSpeechManager.State.Error || tts.sourceKey == readerState.articleId)
                    ttsAny
                else TextToSpeechManager.State.Idle
            TtsButton(
                onClick = {
                    when (it) {
                        TextToSpeechManager.State.Error ->
                            context.showToast("TextToSpeech initialization failed")
                        TextToSpeechManager.State.Idle -> startReadAloud()
                        is TextToSpeechManager.State.Reading -> tts.pause()
                        is TextToSpeechManager.State.Paused -> tts.resume()
                        TextToSpeechManager.State.Preparing -> {
                            /* no-op */
                        }
                    }
                },
                state = ttsState,
                onStop = { tts.stop() },
                onSpeed = { state.showSpeedSheet = true },
            )
        },
    )
}

/** The reading page's sheets: AI summary, read aloud speed and the quick text settings. */
@Composable
fun BriefReadingSheets(
    state: BriefReadingState,
    viewModel: ArticleListReaderViewModel,
    readerState: ReaderState,
    onNavigateToStylePage: () -> Unit,
) {
    val summaryArticleId = readerState.articleId
    if (state.showSummary && summaryArticleId != null) {
        SummarySheet(
            requestKey = summaryArticleId,
            request =
                SummaryRequest.Article(
                    articleId = summaryArticleId,
                    title = readerState.title,
                    html = readerState.content.text ?: "",
                ),
            heading = stringResource(R.string.ai_summary),
            onDismissRequest = { state.showSummary = false },
        )
    }
    if (state.showTranslateSheet) {
        val translate =
            com.ay.briefyou.brief.ai.rememberTranslateController(state.translation, { readerState.title }, { readerState.content.text?.let { com.ay.briefyou.brief.kagi.KagiStory.current(it) } })
        com.ay.briefyou.brief.ai.TranslateLanguageSheet(translate) { state.showTranslateSheet = false }
    }
    if (state.showSpeedSheet) {
        val speed = viewModel.textToSpeechManager.speed.collectAsStateValue()
        ReadAloudSpeedSheet(
            speed = speed,
            onSpeed = { viewModel.textToSpeechManager.setSpeed(it) },
            onDismiss = { state.showSpeedSheet = false },
        )
    }
    if (state.showTextSheet) {
        TextSettingsSheet(
            onDismiss = { state.showTextSheet = false },
            onAllSettings = {
                state.showTextSheet = false
                onNavigateToStylePage()
            },
        )
    }
}

/**
 * The original reading page in the picture's colours ([BriefReadingTheme]); same arguments as
 * ReadingPage, so the call in the original code only changes its name.
 */
@Composable
fun BriefReadingPage(
    viewModel: ArticleListReaderViewModel,
    navigationAction: NavigationAction,
    onLoadArticle: (String, Int) -> Unit,
    onNavAction: (NavigationAction) -> Unit,
    onNavigateToStylePage: () -> Unit,
    onNavigateToAiSettings: () -> Unit = {},
) {
    BriefReadingTheme(viewModel) {
        ReadingPage(
            viewModel = viewModel,
            navigationAction = navigationAction,
            onLoadArticle = onLoadArticle,
            onNavAction = onNavAction,
            onNavigateToStylePage = onNavigateToStylePage,
            onNavigateToAiSettings = onNavigateToAiSettings,
        )
    }
}

/** Share's long press on the reading page: the article (as shown) as a newspaper. */
@Composable
fun briefNewspaper(
    item: com.ay.briefyou.domain.model.article.ArticleWithFeed?,
    html: String?,
): (() -> Unit)? {
    val maker = com.ay.briefyou.brief.share.LocalNewspaperMaker.current ?: return null
    if (item == null) return null
    return { maker.make(item, html) }
}
