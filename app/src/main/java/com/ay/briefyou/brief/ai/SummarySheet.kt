package com.ay.briefyou.brief.ai

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.focus.onFocusChanged
import com.ay.briefyou.brief.ui.fadingText
import com.ay.briefyou.brief.ui.cursorIn
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.withStyle
import com.ay.briefyou.brief.ui.sheetScrollFade
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import com.ay.briefyou.brief.readaloud.ReadAloudSpeedSheet // Brief You
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.clickable
import com.ay.briefyou.brief.readaloud.openTtsSettings // Brief You
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import com.ay.briefyou.brief.readaloud.readProgress // Brief You
import com.ay.briefyou.brief.readaloud.ReadAloudRing // Brief You
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import com.ay.briefyou.brief.ui.ModalBottomSheet // Brief You: blurs the page behind
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ay.briefyou.R
import com.ay.briefyou.brief.ai.GemmaSummarizer
import com.ay.briefyou.brief.readaloud.TextToSpeechManager // Brief You
import com.ay.briefyou.infrastructure.preference.LocalReadingTextHorizontalPadding
import com.ay.briefyou.ui.component.scrollbar.drawVerticalScrollIndicator
import com.ay.briefyou.ui.ext.collectAsStateValue

/**
 * Bottom sheet that streams an on-device summary of one article, or a gist of a whole list.
 *
 * It looks like the app's other sheets (the sort sheet): a drag handle, a large title with a line
 * under it, then the content. The key points are a group of rounded tonal cards (Material 3
 * Expressive's connected list) that slide in one by one as they are written, and "Why it matters"
 * stands out in its own accent card. The actions sit at the bottom as a connected pair of buttons.
 *
 * The sheet opens at 70% of the screen height and keeps that size while the text is written; the
 * content scrolls inside it. Drag it down, press Back or tap outside to close it.
 *
 * @param requestKey changes when the thing being summarized changes (article id, filter).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SummarySheet(
    requestKey: Any,
    request: SummaryRequest,
    heading: String,
    onDismissRequest: () -> Unit,
    viewModel: SummaryViewModel = hiltViewModel(key = "ai-summary"),
) {
    val context = LocalContext.current
    val state = viewModel.state.collectAsStateValue()
    val gistMarkedRead = viewModel.gistMarkedRead.collectAsStateValue()
    // Only this summary's reading: an article being read from its page shows as not reading here.
    val ttsAny = viewModel.textToSpeechManager.stateFlow.collectAsStateValue()
    val ttsState =
        if (
            ttsAny is TextToSpeechManager.State.Error ||
                viewModel.textToSpeechManager.sourceKey == viewModel.readKey
        ) ttsAny
        else TextToSpeechManager.State.Idle
    val sheetState = com.ay.briefyou.brief.ui.rememberFullSheetState()
    val isArticle = request is SummaryRequest.Article
    val asks = viewModel.asks.collectAsStateValue()
    val question =
        rememberSaveable(requestKey, saver = androidx.compose.foundation.text.input.TextFieldState.Saver) {
            androidx.compose.foundation.text.input.TextFieldState()
        }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var askOpen by rememberSaveable(requestKey) { mutableStateOf(false) }
    // The media notification takes the colour of the page the sheet is on (the article's, from its
    // picture, on the reading page; the accent colour elsewhere).
    val pageAccent = MaterialTheme.colorScheme.primary.toArgb()
    if (showSpeedSheet) {
        val speed = viewModel.textToSpeechManager.speed.collectAsStateValue()
        ReadAloudSpeedSheet(
            speed = speed,
            onSpeed = { viewModel.textToSpeechManager.setSpeed(it) },
            onDismiss = { showSpeedSheet = false },
        )
    }

    LaunchedEffect(requestKey) { viewModel.start(request) }
    DisposableEffect(Unit) { onDispose { viewModel.stop() } }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let(viewModel::importModel)
        }

    // The same side padding as the reading page, so the summary lines up with the article text.
    val horizontalPadding = LocalReadingTextHorizontalPadding.current.dp.coerceAtLeast(16.dp)

    ModalBottomSheet(shape = com.ay.briefyou.brief.ui.SheetShape, onDismissRequest = onDismissRequest, sheetState = sheetState) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    // Always 70% of the screen, so the sheet never jumps while the text is written.
                    .height((LocalConfiguration.current.screenHeightDp * 0.7f).dp)
                    .padding(horizontal = horizontalPadding)
                    .navigationBarsPadding()
                    // Room for the keyboard while asking a question.
                    .imePadding()
        ) {
            // Header: the shared sheet head, with a line about where it comes from.
            val count =
                when (state) {
                    is SummaryUiState.Streaming -> state.articleCount
                    is SummaryUiState.Thinking -> state.articleCount
                    else -> null
                }
            com.ay.briefyou.brief.ui.SheetTitle(
                title = heading,
                hint =
                    if (count != null) pluralStringResource(R.plurals.ai_gist_based_on, count, count)
                    else stringResource(R.string.ai_summary_on_device),
                icon = Icons.Rounded.AutoAwesome,
            )

            val scrollState = rememberScrollState()
            val bounceScope = rememberCoroutineScope()
            val bounce = remember { GistBounce(bounceScope) }
            // Keep the newest question and answer in view while it's written.
            LaunchedEffect(asks.size, asks.lastOrNull()?.answer?.length) {
                if (asks.isNotEmpty()) scrollState.animateScrollTo(scrollState.maxValue)
            }
            // While text is written the view follows the newest line, unless you scrolled up.
            val writing = (state as? SummaryUiState.Streaming)?.done == false
            var lastMax by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            LaunchedEffect(writing) {
                androidx.compose.runtime.snapshotFlow { scrollState.maxValue }.collectLatest { max ->
                    if (writing && scrollState.value >= lastMax - 48) scrollState.scrollTo(max)
                    lastMax = max
                }
            }
            Column(
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        // Scrolling the points never moves the sheet, even at the top or bottom of
                        // the list: only the handle and title above the divider drag it.
                        .nestedScroll(bounce)
                        .onSizeChanged { bounce.height = it.height.toFloat() }
                        // The same scroll thumb as the reading page, also shown while text streams in.
                        .drawVerticalScrollIndicator(scrollState, showWhenContentChanges = true)
                        // The same edge fade as the other sheets when the points scroll.
                        .sheetScrollFade(scrollState)
                        .verticalScroll(scrollState)
                        // Like Android's own stretch: the points stretch away from the edge being pulled.
                        .graphicsLayer {
                            scaleY = 1f + bounce.stretch
                            transformOrigin =
                                androidx.compose.ui.graphics.TransformOrigin(0.5f, if (bounce.offset > 0f) 0f else 1f)
                        }
            ) {
                // The states cross-fade; a state that only changes its text (the streaming one)
                // updates in place without animating.
                androidx.compose.animation.AnimatedContent(
                    targetState = state,
                    contentKey = { s ->
                        when (s) {
                            SummaryUiState.NeedsModel -> 0
                            is SummaryUiState.Importing -> 1
                            is SummaryUiState.Thinking -> 2
                            is SummaryUiState.Streaming -> 3
                            is SummaryUiState.Error -> 4
                        }
                    },
                    transitionSpec = {
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(240, delayMillis = 60)) togetherWith
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                    },
                    label = "summaryState",
                ) { shown ->
                // AnimatedContent stacks its children: each state is one Column, so its lines sit one under another.
                Column(Modifier.fillMaxWidth()) {
                when (shown) {
                    SummaryUiState.NeedsModel -> {
                        Text(
                            stringResource(R.string.ai_summary_needs_model),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            GemmaSummarizer.MODEL_PAGE.toUri(),
                                        )
                                    )
                                },
                            ) {
                                Text(stringResource(R.string.ai_summary_get_model))
                            }
                            Button(
                                shapes = ButtonDefaults.shapes(),
                                onClick = { picker.launch(arrayOf("*/*")) },
                            ) {
                                Text(stringResource(R.string.ai_summary_choose_file))
                            }
                        }
                    }

                    is SummaryUiState.Importing -> {
                        Text(
                            stringResource(R.string.ai_summary_importing),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(16.dp))
                        val progress = shown.progress
                        if (progress != null) {
                            LinearWavyProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    // Loading: a card where the first point will appear, with the Expressive
                    // shape-morphing indicator in it, so the first words replace it in place.
                    is SummaryUiState.Thinking -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = groupShape(0, 1),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LoadingIndicator(modifier = Modifier.size(40.dp))
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    stringResource(R.string.ai_summary_thinking),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    is SummaryUiState.Streaming -> {
                        SummaryCards(text = shown.text, streaming = !shown.done, themes = !isArticle)
                        // Ask this article: the questions and answers, under the summary.
                        if (asks.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            AskConversation(asks)
                        }
                    }

                    // An error looks like the loading state: centred, a 56 dp mark, a line under it,
                    // then Try again.
                    is SummaryUiState.Error -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(56.dp)
                                        .background(MaterialTheme.colorScheme.errorContainer, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                shown.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(shapes = ButtonDefaults.shapes(), onClick = viewModel::retry) {
                                Text(stringResource(R.string.ai_summary_retry))
                            }
                        }
                    }
                }
                } // Column
                } // AnimatedContent
                Spacer(Modifier.height(16.dp))
            }

            // Actions at the bottom, always in reach. They appear (disabled) as soon as the
            // summary starts, so nothing shifts when it is finished.
            val streaming = state as? SummaryUiState.Streaming
            val done = streaming?.done == true
            val actionCount =
                streaming?.articleCount ?: (state as? SummaryUiState.Thinking)?.articleCount
            // The buttons don't drag the sheet either (only the handle and title above the divider).
            if (streaming != null || state is SummaryUiState.Thinking) Column(
                modifier =
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures { change, _ -> change.consume() }
                    }
            ) {
                // A small gap between the points and the buttons, so the points don't run
                // straight into them as they scroll.
                Spacer(Modifier.height(12.dp))
                // Ask: the middle button slides the box up from behind the buttons.
                AnimatedVisibility(
                    visible = askOpen && done,
                    enter =
                        expandVertically(expandFrom = Alignment.Bottom) +
                            slideInVertically(initialOffsetY = { it }) +
                            fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
                ) { Column {
                    val asking = asks.lastOrNull()?.done == false
                    val send = {
                        if (question.text.isNotBlank() && !asking) {
                            viewModel.ask(question.text.toString())
                            question.setTextAndPlaceCursorAtEnd("")
                        }
                    }
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    AskField(
                        state = question,
                        hint =
                            stringResource(if (isArticle) R.string.ai_ask_hint else R.string.ai_ask_hint_gist),
                        canSend = question.text.isNotBlank() && !asking,
                        onSend = { send() },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                    Spacer(Modifier.height(10.dp))
                } }
                if (!isArticle && actionCount != null) {
                    val marked = gistMarkedRead
                    Button(
                        shapes = ButtonDefaults.shapes(),
                        onClick = viewModel::markGistAsRead,
                        enabled = done && marked == null,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(
                            if (marked == null)
                                pluralStringResource(
                                    R.plurals.ai_gist_mark_read,
                                    actionCount,
                                    actionCount,
                                )
                            else pluralStringResource(R.plurals.ai_gist_marked_read, marked, marked)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                // Three connected buttons, round on the outside: Regenerate, Ask, Read aloud. Like
                // the main page's top-right group, the one you press widens and the others make
                // room.
                val reading =
                    ttsState !is TextToSpeechManager.State.Idle &&
                        ttsState !is TextToSpeechManager.State.Error
                val paused = ttsState is TextToSpeechManager.State.Paused
                val haptic = LocalHapticFeedback.current
                val interactions = remember { List(3) { MutableInteractionSource() } }
                val pressedIndex = interactions.map { it.collectIsPressedAsState().value }.indexOf(true)
                val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    @Composable
                    fun weightOf(index: Int): Float =
                        animateFloatAsState(
                            when {
                                pressedIndex < 0 -> 1f
                                index == pressedIndex -> 1f + PressedGrow
                                else -> 1f - PressedGrow / 2f
                            },
                            spatial,
                            label = "segment",
                        ).value
                    SheetSegment(
                        modifier = Modifier.weight(weightOf(0)),
                        shape = RoundedCornerShape(50, 8, 8, 50),
                        enabled = done,
                        interaction = interactions[0],
                        onClick = viewModel::regenerate,
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(6.dp))
                        SegmentLabel(stringResource(R.string.ai_summary_regenerate))
                    }
                    SheetSegment(
                        modifier = Modifier.weight(weightOf(1)),
                        shape = RoundedCornerShape(8, 8, 8, 8),
                        enabled = done,
                        selected = askOpen,
                        interaction = interactions[1],
                        onClick = { askOpen = !askOpen },
                    ) {
                        Icon(
                            Icons.Outlined.QuestionAnswer,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(6.dp))
                        SegmentLabel(stringResource(R.string.ai_ask_send))
                    }
                    // Read aloud: tap to start, then tap to pause or play. Long press: the speech
                    // settings before it starts, the speed while reading, stop while paused.
                    // While reading, a wavy ring shows how far it has got (like the reading bar).
                    SheetSegment(
                        modifier = Modifier.weight(weightOf(2)),
                        shape = RoundedCornerShape(8, 50, 50, 8),
                        enabled = done,
                        interaction = interactions[2],
                        onClick = {
                            streaming?.let { viewModel.readAloud(it.text, heading, pageAccent) }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            when {
                                !reading -> context.openTtsSettings()
                                paused -> viewModel.stopReading()
                                else -> showSpeedSheet = true
                            }
                        },
                    ) {
                        if (reading) {
                            Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                ReadAloudRing(
                                    progress = ttsState.readProgress(),
                                    playing = !paused,
                                    modifier = Modifier.size(28.dp),
                                )
                                Icon(
                                    if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            Icon(
                                Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        SegmentLabel(
                            stringResource(
                                when {
                                    !reading -> R.string.ai_read_aloud
                                    paused -> R.string.read_aloud_play
                                    else -> R.string.read_aloud_pause
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Takes whatever scrolling the points have left over (at the top or bottom of the list, or when
 * they all fit), so it never reaches the sheet and moves it. Because it takes that leftover, the
 * system's own stretch never sees it, so this does the stretch itself with Android's numbers
 * (EdgeEffect): the pull is the finger's distance over the height, the strength is Android's
 * damped curve (at most about 3%), and it eases back with Android's spring (damping 0.98,
 * frequency 24.657). A fling that reaches the end is absorbed at 13 times its speed.
 */
private class GistBounce(private val scope: kotlinx.coroutines.CoroutineScope) : NestedScrollConnection {
    /** Height of the visible list, in pixels. */
    var height = 1f

    /** Pixels pulled past the end: positive past the top, negative past the bottom. */
    var offset by mutableFloatStateOf(0f)
        private set

    private var velocity = 0f
    private var settling: kotlinx.coroutines.Job? = null

    /** How much bigger the points are drawn right now (0.03 = 3%), Android's damped curve. */
    val stretch: Float
        get() {
            val d = (kotlin.math.abs(offset) / height).coerceIn(0f, 1f)
            return LINEAR * d + EXP * (1f - kotlin.math.exp(-d * (Math.E.toFloat() / REACH)))
        }

    private fun release(initialVelocity: Float = 0f) {
        settling?.cancel()
        velocity = initialVelocity
        val side = if (initialVelocity != 0f) kotlin.math.sign(initialVelocity) else kotlin.math.sign(offset)
        if (side == 0f) return
        settling =
            scope.launch {
                var last = androidx.compose.runtime.withFrameNanos { it }
                while (true) {
                    val now = androidx.compose.runtime.withFrameNanos { it }
                    val dt = (now - last) / 1_000_000_000f
                    last = now
                    if (dt < 0.001f) continue
                    if (!step(dt, side)) break
                }
                offset = 0f
                velocity = 0f
            }
    }

    /** One step of Android's stretch spring. Returns false when it has come to rest. */
    private fun step(dt: Float, side: Float): Boolean {
        val x0 = offset.toDouble()
        // Close to the end: Android finishes in a straight line so it arrives sooner.
        if (kotlin.math.abs(velocity) <= TAKE_OVER_SPEED && kotlin.math.abs(x0) < TAKE_OVER_DISTANCE &&
            kotlin.math.sign(velocity) == -kotlin.math.sign(offset) && offset != 0f
        ) {
            velocity = kotlin.math.sign(velocity) * TAKE_OVER_SPEED
            val next = offset + velocity * dt
            if (kotlin.math.sign(next) != kotlin.math.sign(offset)) return false
            offset = next
            return true
        }
        val damped = FREQUENCY * kotlin.math.sqrt(1.0 - DAMPING * DAMPING)
        val cos = x0
        val sin = (1.0 / damped) * (DAMPING * FREQUENCY * x0 + velocity)
        val decay = kotlin.math.exp(-DAMPING * FREQUENCY * dt)
        val x = decay * (cos * kotlin.math.cos(damped * dt) + sin * kotlin.math.sin(damped * dt))
        val v =
            x * -FREQUENCY * DAMPING +
                decay * (-damped * cos * kotlin.math.sin(damped * dt) + damped * sin * kotlin.math.cos(damped * dt))
        offset = x.toFloat().coerceIn(-height, height)
        velocity = v.toFloat()
        // Never stretches the other way, and stops when it is close enough.
        if (offset * side < 0f) return false
        return !(kotlin.math.abs(velocity) < 0.01f && kotlin.math.abs(offset) < 0.001f)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // Pulled out and now moving back: take that first (four times as fast while flinging).
        if (offset > 0f && available.y < 0f || offset < 0f && available.y > 0f) {
            settling?.cancel()
            val factor = if (source == NestedScrollSource.SideEffect) 4f else 1f
            val wanted = available.y * factor
            val used = if (offset > 0f) maxOf(wanted, -offset) else minOf(wanted, -offset)
            offset += used
            if (offset == 0f) velocity = 0f
            return Offset(0f, used / factor)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) {
            settling?.cancel()
            velocity = 0f
            offset = (offset + available.y).coerceIn(-height, height)
        }
        return available
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset != 0f) release()
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        when {
            // A fling that reaches the end is absorbed.
            offset == 0f && available.y != 0f -> release(available.y * ABSORB)
            offset != 0f -> release()
        }
        return available
    }

    private companion object {
        const val LINEAR = 0.016f
        const val EXP = 0.016f
        const val REACH = 0.33f
        const val FREQUENCY = 24.657
        const val DAMPING = 0.98
        const val ABSORB = 13f
        const val TAKE_OVER_SPEED = 200f
        const val TAKE_OVER_DISTANCE = 8.0
    }
}

private val BulletLine = Regex("""^([•\-–*]|\d{1,2}[.)])\s+(.*)$""")
private val ThemeLine = Regex("""^([^:.]{2,40}):\s+(.+)$""")
private val WhyItMatters = Regex("""^\**\s*why it matters\s*\**\s*:\s*\**\s*(.*)$""", RegexOption.IGNORE_CASE)

/** One piece of a summary: a key point or a gist's theme, a closing line, or a plain paragraph. */
private sealed interface SummaryPart {
    data class Point(val text: String) : SummaryPart

    data class Theme(val name: String, val text: String) : SummaryPart

    data class Also(val text: String) : SummaryPart

    data class Why(val text: String) : SummaryPart

    data class Paragraph(val text: String) : SummaryPart
}

/** [themes]: a gist, whose paragraphs each start with a theme and a colon. */
private fun parseSummary(text: String, streaming: Boolean, themes: Boolean): List<SummaryPart> =
    text.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        // "Al…": wait for the rest, or the closing card would start out as a theme's.
        .filterNot { streaming && themes && it.length < 4 && "Also".startsWith(it) }
        .map { line ->
            WhyItMatters.matchEntire(line)?.let { SummaryPart.Why(it.groupValues[1]) }
                ?: BulletLine.matchEntire(line)?.let { SummaryPart.Point(it.groupValues[2]) }
                ?: (if (themes) themePart(line, streaming) else null)
                ?: SummaryPart.Paragraph(line)
        }

private fun themePart(line: String, streaming: Boolean): SummaryPart? {
    val written = ThemeLine.matchEntire(line)
    val name = written?.groupValues?.get(1)?.trim() ?: line.trimEnd(':', ' ')
    // Its first words, before the colon is written: already a heading.
    if (written == null && !(streaming && name.length in 1..40 && '.' !in name)) return null
    val text = written?.groupValues?.get(2).orEmpty()
    return if (name == "Also") SummaryPart.Also(text) else SummaryPart.Theme(name, text)
}

/**
 * The summary as cards. Key points in a row form one group of tonal cards (big outer corners, small
 * gaps between them); "Why it matters" is its own accent card with a light bulb. Each new piece
 * slides in as it is written; a cursor marks the end while text is still coming.
 */
@Composable
private fun SummaryCards(text: String, streaming: Boolean, themes: Boolean) {
    val parts = remember(text, streaming, themes) { parseSummary(text, streaming, themes) }
    // Split into runs, so a run of points becomes one connected group.
    val runs =
        remember(parts) {
            buildList<List<Pair<Int, SummaryPart>>> {
                var current = mutableListOf<Pair<Int, SummaryPart>>()
                parts.forEachIndexed { index, part ->
                    val joinsRun =
                        (part is SummaryPart.Point && current.lastOrNull()?.second is SummaryPart.Point) ||
                            (part is SummaryPart.Theme && current.lastOrNull()?.second is SummaryPart.Theme)
                    if (!joinsRun && current.isNotEmpty()) {
                        add(current)
                        current = mutableListOf()
                    }
                    current += index to part
                }
                if (current.isNotEmpty()) add(current)
            }
        }
    val style = MaterialTheme.typography.bodyLarge
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        runs.forEach { run ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                run.forEachIndexed { position, (index, part) ->
                    val writing = streaming && index == parts.lastIndex
                    key(index) {
                        SlideIn {
                            when (part) {
                                is SummaryPart.Point ->
                                    PointCard(
                                        text = writingText(part.text, writing, MaterialTheme.colorScheme.onSurface),
                                        shape = groupShape(position, run.size),
                                    )
                                is SummaryPart.Theme ->
                                    PointCard(
                                        heading = part.name,
                                        text = writingText(part.text, writing, MaterialTheme.colorScheme.onSurface),
                                        shape = groupShape(position, run.size),
                                    )
                                is SummaryPart.Also ->
                                    ClosingCard(
                                        heading = stringResource(R.string.ai_gist_also),
                                        icon = Icons.Outlined.Newspaper,
                                        text = writingText(part.text, writing, MaterialTheme.colorScheme.onSecondaryContainer),
                                    )
                                is SummaryPart.Why ->
                                    ClosingCard(
                                        heading = stringResource(R.string.ai_why_it_matters),
                                        icon = Icons.Outlined.Lightbulb,
                                        text = writingText(part.text, writing, MaterialTheme.colorScheme.onSecondaryContainer),
                                    )
                                is SummaryPart.Paragraph ->
                                    Text(
                                        text = writingText(part.text, writing, MaterialTheme.colorScheme.onSurface),
                                        style = style,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Each card rises a little and fades in once, when it first appears (no clipping, no jump). */
@Composable
internal fun SlideIn(content: @Composable () -> Unit) {
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 300f))
    }
    Box(
        Modifier.riseIn(progress)
    ) {
        content()
    }
}

private fun Modifier.riseIn(progress: androidx.compose.animation.core.Animatable<Float, *>): Modifier =
    this.then(
        Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1f - progress.value) * 14.dp.toPx()
        }
    )

/**
 * The text as it is written: while [writing], the newest characters fade in from faint, so the
 * text appears like ink instead of a cursor jumping along (a cursor glyph also made lines wrap early).
 */
internal fun writingText(
    text: String,
    writing: Boolean,
    base: androidx.compose.ui.graphics.Color,
): androidx.compose.ui.text.AnnotatedString {
    if (!writing || text.isEmpty()) return androidx.compose.ui.text.AnnotatedString(text)
    val tail = minOf(18, text.length)
    return androidx.compose.ui.text.buildAnnotatedString {
        append(text.substring(0, text.length - tail))
        for (i in 0 until tail) {
            val alpha = 1f - 0.8f * ((i + 1f) / tail)
            withStyle(androidx.compose.ui.text.SpanStyle(color = base.copy(alpha = alpha))) {
                append(text[text.length - tail + i])
            }
        }
    }
}

/** Big corners on the outside of a group, small ones between its cards. */
private fun groupShape(position: Int, size: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    val top = if (position == 0) outer else inner
    val bottom = if (position == size - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** A key point, or a gist's theme under its [heading]. */
@Composable
private fun PointCard(
    text: androidx.compose.ui.text.AnnotatedString,
    shape: RoundedCornerShape,
    heading: String? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        // The growth is animated inside the card, so its rounded shape grows with it (animating
        // the card itself clipped it to a square box while a paragraph was written).
        Column(modifier = Modifier.animateContentSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
            if (heading != null) {
                // The same heading as the closing card's and a Triage card's summary.
                Text(
                    text = heading,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** The last card of a summary: an accent of its own, with its icon on a cookie beside the heading. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClosingCard(
    heading: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: androidx.compose.ui.text.AnnotatedString,
) {
    Surface(
        // The colour of the buttons below: apart from the key points, without shouting.
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.animateContentSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier.size(24.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = heading,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** The box a question is typed in: a long one fades at its edges, like every text field. */
@Composable
private fun AskField(
    state: androidx.compose.foundation.text.input.TextFieldState,
    hint: String,
    canSend: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val textStyle = MaterialTheme.typography.bodyLarge
    val scroll = rememberScrollState()
    val textLayout = remember { arrayOfNulls<() -> androidx.compose.ui.text.TextLayoutResult?>(1) }
    var focused by remember { mutableStateOf(false) }
    androidx.compose.foundation.text.BasicTextField(
        state = state,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        textStyle = textStyle.copy(color = scheme.onSurface),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        onKeyboardAction = { onSend() },
        lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
        scrollState = scroll,
        onTextLayout = { textLayout[0] = it },
        decorator = { innerTextField ->
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(scheme.surfaceContainerHighest, RoundedCornerShape(28.dp))
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).padding(end = 4.dp), contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) {
                        Text(
                            hint,
                            style = textStyle,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        Modifier.fillMaxWidth()
                            .fadingText(scroll, vertical = false) {
                                cursorIn(state, textLayout[0]?.invoke()).takeIf { focused }
                            },
                        propagateMinConstraints = true,
                    ) {
                        innerTextField()
                    }
                }
                IconButton(onClick = onSend, enabled = canSend) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.ai_ask_send),
                        // As in the field before: quiet, fainter while there is nothing to send.
                        tint = scheme.onSurfaceVariant.copy(alpha = if (canSend) 1f else 0.38f),
                    )
                }
            }
        },
    )
}

/** Ask this article: each question on the right, its answer on the left as it is written. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AskConversation(asks: List<AskTurn>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        asks.forEach { turn ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                    modifier = Modifier.widthIn(max = 300.dp),
                ) {
                    Text(
                        turn.question,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                modifier = Modifier.widthIn(max = 340.dp),
            ) {
                Box(modifier = Modifier.animateContentSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    when {
                        turn.error != null ->
                            Text(
                                turn.error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        turn.answer.isEmpty() && !turn.done ->
                            LoadingIndicator(modifier = Modifier.size(28.dp))
                        else ->
                            Text(
                                writingText(turn.answer, !turn.done, MaterialTheme.colorScheme.onSurface),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                    }
                }
            }
        }
    }
}

/** How much wider the pressed button gets (the other two share the room it takes). */
private const val PressedGrow = 0.22f

/** One of the sheet's three connected buttons (tonal; [selected] shows it's on, like Ask open). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SheetSegment(
    modifier: Modifier,
    shape: Shape,
    enabled: Boolean,
    interaction: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val container =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondaryContainer
        }
    val contentColor =
        when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            selected -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        }
    Surface(
        shape = shape,
        color = container,
        contentColor = contentColor,
        modifier =
            modifier
                .height(52.dp)
                .clip(shape)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun SegmentLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

