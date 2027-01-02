package com.ay.briefyou.ui.page.home.reading

// Brief You
import com.ay.briefyou.brief.reading.BriefNextArticle
import com.ay.briefyou.brief.reading.BriefReadingBar
import com.ay.briefyou.brief.reading.BriefReadingSheets
import com.ay.briefyou.brief.reading.BriefTopBar
import com.ay.briefyou.brief.reading.BriefTrackReadingProgress
import com.ay.briefyou.brief.reading.ImageData
import com.ay.briefyou.brief.reading.ReaderImageViewer
import com.ay.briefyou.brief.reading.briefNewspaper // Brief You
import com.ay.briefyou.brief.reading.briefTimeLeft
import com.ay.briefyou.brief.reading.rememberBriefReadingState

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.launch
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.preference.LocalPullToSwitchArticle
import com.ay.briefyou.infrastructure.preference.LocalReadingAutoHideToolbar
import com.ay.briefyou.infrastructure.preference.LocalReadingBoldCharacters
import com.ay.briefyou.infrastructure.preference.LocalReadingTextLineHeight
import com.ay.briefyou.infrastructure.preference.not
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.showToast
import com.ay.briefyou.ui.page.adaptive.ArticleListReaderViewModel
import com.ay.briefyou.ui.page.adaptive.NavigationAction
import com.ay.briefyou.ui.page.adaptive.ReaderState

private const val UPWARD = 1
private const val DOWNWARD = -1

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun ReadingPage(
    //    navController: NavHostController,
    viewModel: ArticleListReaderViewModel,
    navigationAction: NavigationAction,
    onLoadArticle: (String, Int) -> Unit,
    onNavAction: (NavigationAction) -> Unit,
    onNavigateToStylePage: () -> Unit,
    onNavigateToAiSettings: () -> Unit = {}, // Brief You
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val isPullToSwitchArticleEnabled = LocalPullToSwitchArticle.current.value
    // Brief You: read on the main thread, so a new article is on the page in the frame it is set
    // (collectAsStateValue reads on a background thread: a frame or more later).
    val readingUiState = viewModel.readingUiState.collectAsStateWithLifecycle().value // Brief You
    val readerState = viewModel.readerStateStateFlow.collectAsStateWithLifecycle().value // Brief You
    val boldCharacters = LocalReadingBoldCharacters.current
    val coroutineScope = rememberCoroutineScope()

    var isReaderScrollingDown by remember { mutableStateOf(false) }
    var showFullScreenImageViewer by remember { mutableStateOf(false) }
    val brief = rememberBriefReadingState(viewModel, readerState) // Brief You
    val translate = com.ay.briefyou.brief.ai.rememberTranslateController(brief.translation, { readerState.title }, { readerState.content.text?.let { com.ay.briefyou.brief.kagi.KagiStory.current(it) } }) // Brief You

    var currentImageData by remember { mutableStateOf(ImageData()) }

    // Brief You: the bars are left out of a long screenshot at once (sliding away, they were caught half-way).
    val capturing = androidx.compose.ui.platform.LocalScrollCaptureInProgress.current
    val isShowToolBar =
        if (LocalReadingAutoHideToolbar.current.value) {
            readerState.articleId != null && !isReaderScrollingDown
        } else {
            true
        }

    var showTopDivider by remember { mutableStateOf(false) }

    var bringToTop by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        content = { paddings ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (readerState.articleId != null && !capturing) {
                    BriefTopBar( // Brief You: its own top bar
                        isShow = isShowToolBar,
                        isScrolled = showTopDivider,
                        title = readerState.title,
                        progress = { brief.progress }, // Brief You
                        timeLeft = briefTimeLeft(brief, readerState), // Brief You
                        link = readerState.link,
                        onClick = { bringToTop = true },
                        navigationAction = navigationAction,
                        onNavButtonClick = onNavAction,
                        onNavigateToStylePage = { brief.showTextSheet = true }, // Brief You: quick text sheet
                        onSummarize = null, // Brief You: the AI button is in the reading bar
                        onTranslate = translate::tap, // Brief You
                        onTranslateLong = { brief.showTranslateSheet = true }, // Brief You
                        translateSelected = brief.translation.status != com.ay.briefyou.brief.ai.TranslationState.Status.Idle && brief.translation.showing, // Brief You
                        onShareNewspaper = briefNewspaper(readingUiState.articleWithFeed, readerState.content.text), // Brief You
                    )
                }

                val isNextArticleAvailable = readerState.nextArticle != null
                val isPreviousArticleAvailable = readerState.previousArticle != null

                if (readerState.articleId != null) {
                    // Content
                    AnimatedContent(
                        targetState = readerState,
                        transitionSpec = {
                            val direction =
                                when {
                                    initialState.nextArticle?.articleId == targetState.articleId ->
                                        UPWARD
                                    initialState.previousArticle?.articleId ==
                                        targetState.articleId -> DOWNWARD
                                    initialState.articleId == targetState.articleId -> {
                                        when (targetState.content) {
                                            is ReaderState.Description -> DOWNWARD
                                            else -> UPWARD
                                        }
                                    }

                                    else -> UPWARD
                                }
                            val exit = 100
                            val enter = exit * 2
                            (slideInVertically(
                                initialOffsetY = { (it * 0.2f * direction).toInt() },
                                animationSpec =
                                    spring(
                                        dampingRatio = .9f,
                                        stiffness = Spring.StiffnessLow,
                                        visibilityThreshold = IntOffset.VisibilityThreshold,
                                    ),
                            ) +
                                fadeIn(
                                    tween(
                                        delayMillis = exit,
                                        durationMillis = enter,
                                        easing = LinearOutSlowInEasing,
                                    )
                                )) togetherWith
                                (slideOutVertically(
                                    targetOffsetY = { (it * -0.2f * direction).toInt() },
                                    animationSpec =
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessLow,
                                            visibilityThreshold = IntOffset.VisibilityThreshold,
                                        ),
                                ) +
                                    fadeOut(
                                        tween(durationMillis = exit, easing = FastOutLinearInEasing)
                                    ))
                        },
                        label = "",
                    ) {
                        remember { it }
                            .run {
                                val state =
                                    rememberPullToLoadState(
                                        key = content,
                                        onLoadNext =
                                            if (isNextArticleAvailable) {
                                                {
                                                    val (id, index) = readerState.nextArticle
                                                    onLoadArticle(id, index)
                                                }
                                            } else null,
                                        onLoadPrevious =
                                            if (isPreviousArticleAvailable) {
                                                {
                                                    val (id, index) = readerState.previousArticle
                                                    onLoadArticle(id, index)
                                                }
                                            } else null,
                                    )

                                val listState =
                                    rememberSaveable(
                                        inputs = arrayOf(content),
                                        saver = LazyListState.Saver,
                                    ) {
                                        LazyListState()
                                    }

                                val scrollState = rememberScrollState()

                                val scope = rememberCoroutineScope()

                                LaunchedEffect(bringToTop) {
                                    if (bringToTop) {
                                        scope
                                            .launch {
                                                if (scrollState.value != 0) {
                                                    scrollState.animateScrollTo(0)
                                                } else if (listState.firstVisibleItemIndex != 0) {
                                                    listState.animateScrollToItem(0)
                                                }
                                            }
                                            .invokeOnCompletion { bringToTop = false }
                                    }
                                }

                                showTopDivider =
                                    snapshotFlow {
                                            scrollState.value >= 120 ||
                                                listState.firstVisibleItemIndex != 0
                                        }
                                        .collectAsStateValue(initial = false)

                                BriefTrackReadingProgress(brief, scrollState, listState) // Brief You

                                val kagiUriHandler = androidx.compose.ui.platform.LocalUriHandler.current // Brief You
                                CompositionLocalProvider(
                                    com.ay.briefyou.brief.ai.LocalTranslation provides brief.translation, // Brief You
                                    com.ay.briefyou.brief.kagi.LocalOpenKagiStory provides { url -> // Brief You
                                        scope.launch {
                                            val id = com.ay.briefyou.brief.kagi.KagiStories.articleAt(url)
                                            if (id != null && id != articleId) onLoadArticle(id, -1) else kagiUriHandler.openUri(url)
                                        }
                                    },
                                    com.ay.briefyou.brief.player.LocalArticleExtras provides brief.extras, // Brief You: its episode, video and comments link
                                    LocalTextStyle provides
                                        LocalTextStyle.current.run {
                                            merge(
                                                lineHeight =
                                                    if (lineHeight.isSpecified)
                                                        (lineHeight.value *
                                                                LocalReadingTextLineHeight.current)
                                                            .sp
                                                    else TextUnit.Unspecified
                                            )
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Content(
                                            modifier =
                                                Modifier.pullToLoad(
                                                    state = state,
                                                    onScroll = { f ->
                                                        if (abs(f) > 2f)
                                                            isReaderScrollingDown = f < 0f
                                                    },
                                                    enabled = isPullToSwitchArticleEnabled,
                                                ),
                                            contentPadding = paddings,
                                            content = (if (brief.translation.showing) brief.translation.shownHtml else null) ?: content.text ?: "", // Brief You: the translation
                                            feedName = feedName,
                                            feedIconUrl = readingUiState.articleWithFeed?.feed?.icon, // Brief You
                                            isStarred = readingUiState.isStarred, // Brief You
                                            title = ((if (brief.translation.showing) brief.translation.title else null) ?: title).toString(), // Brief You
                                            author = author,
                                            link = link,
                                            publishedDate = publishedDate,
                                            isLoading = content is ReaderState.Loading,
                                            scrollState = scrollState,
                                            onImageClick = { imgUrl, altText ->
                                                currentImageData = ImageData(imgUrl, altText)
                                                showFullScreenImageViewer = true
                                            },
                                            afterArticle = { BriefNextArticle(nextArticle, viewModel, onLoadArticle) }, // Brief You
                                            afterHeadline = { // Brief You
                                                com.ay.briefyou.brief.ai.TranslationBanner(translate) // Brief You
                                                com.ay.briefyou.brief.player.ArticleMediaCard(title.orEmpty(), feedName, com.ay.briefyou.brief.reading.FeedContent.listImage(readingUiState.articleWithFeed?.article?.img, link), feedIcon = readingUiState.articleWithFeed?.feed?.icon) // Brief You: its episode or video
                                            }, // Brief You
                                        )
                                        PullToLoadIndicator(
                                            state = state,
                                            canLoadPrevious = isPreviousArticleAvailable,
                                            canLoadNext = isNextArticleAvailable,
                                        )
                                    }
                                }
                            }
                    }
                }
                // Bottom Bar
                if (readerState.articleId != null && !capturing) {
                    // Brief You: Brief You's reading bar (star, AI, next, read aloud, full content).
                    BriefReadingBar(brief, viewModel, readingUiState, readerState, isShowToolBar, onLoadArticle, onNavigateToAiSettings)
                }
            }
        },
    )
    BriefReadingSheets(brief, viewModel, readerState, onNavigateToStylePage) // Brief You
    if (showFullScreenImageViewer) {

        ReaderImageViewer(
            imageData = currentImageData,
            onDownloadImage = {
                viewModel.downloadImage(
                    it,
                    onSuccess = { context.showToast(context.getString(R.string.image_saved)) },
                    onFailure = {
                        context.showToast(context.getString(R.string.image_save_failed))
                    },
                )
            },
            onDismissRequest = { showFullScreenImageViewer = false },
        )
    }
}
