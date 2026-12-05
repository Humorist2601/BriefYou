package com.ay.briefyou.brief.triage

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.ay.briefyou.R
import com.ay.briefyou.brief.ai.GemmaSummarizer
import com.ay.briefyou.domain.model.article.ArticleWithFeed

/*
 * Long-press a Triage card for a short AI summary on the card itself: the on-device model writes
 * 3 key points while a turning blue–purple–pink–gold line glows around the card (the "AI is
 * working" look of Gemini and Apple Intelligence). Once written, the line fades to a faint glow
 * and the card stays paused until you swipe it. Summaries are kept for the session, so Undo
 * brings a card back with its summary.
 */

/** A card's summary: the text so far, and whether it's complete or why it isn't there. */
@Stable
data class CardSummary(
    val text: String = "",
    val done: Boolean = false,
    val noModel: Boolean = false,
    val failed: Boolean = false,
) {
    /** The key points written so far, one per bullet. */
    val points: List<String>
        get() =
            text.lines()
                .map { it.trim().removePrefix("•").removePrefix("*").removePrefix("-").trim() }
                .filter { it.isNotEmpty() }

    val working: Boolean
        get() = !done && !noModel && !failed
}

/** How often the card shows the summary text that has arrived so far, while it is written. */
private const val TEXT_EVERY_MS = 120L

/** The summaries of this Triage run, by article. */
@Stable
class CardSummaries internal constructor(
    private val summarizer: GemmaSummarizer,
    private val articleText: com.ay.briefyou.brief.ai.ArticleText,
) {
    private val summaries = mutableStateMapOf<String, CardSummary>()
    /** Cards switched back to their own description with a tap (the summary is kept). */
    private val hidden = mutableStateMapOf<String, Boolean>()
    private var job: Job? = null

    operator fun get(articleId: String): CardSummary? = summaries[articleId]

    /** The summary to show on the card: none while it's switched back to the description. */
    fun shown(articleId: String): CardSummary? =
        summaries[articleId]?.takeIf { hidden[articleId] != true }

    /** A tap: between the summary and the card's own description. False when there's no summary. */
    fun toggle(articleId: String): Boolean {
        if (summaries[articleId] == null) return false
        hidden[articleId] = hidden[articleId] != true
        return true
    }

    /** Starts summarising [article] (once: a summary already there or underway is kept). */
    fun request(article: ArticleWithFeed, scope: CoroutineScope) {
        val id = article.article.id
        if (summaries[id]?.let { it.working || it.done } == true) return
        if (!summarizer.hasModel()) {
            summaries[id] = CardSummary(noModel = true)
            return
        }
        // One at a time: the model writes one thing at once.
        job?.cancel()
        summaries.entries.filter { it.value.working }.forEach { summaries.remove(it.key) }
        summaries[id] = CardSummary()
        job =
            scope.launch {
                try {
                    // The model sends many small pieces a second; showing each one redraws the whole
                    // card and makes the glow stutter. So the text is shown at most every
                    // [TEXT_EVERY_MS], and the last piece once it's done.
                    var shownAt = 0L
                    var latest: String? = null
                    // A teaser is swapped for the full article first (then kept for opening it).
                    val body = articleText.best(article.article)
                    summarizer
                        .summarizeForCard(article.article.title, body)
                        .collect { text ->
                            latest = text
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - shownAt >= TEXT_EVERY_MS) {
                                summaries[id] = CardSummary(text = text)
                                shownAt = now
                            }
                        }
                    latest?.let { summaries[id] = CardSummary(text = it) }
                    summaries[id] = (summaries[id] ?: CardSummary()).copy(done = true)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    // Swiped away (or another card asked): forget the half-written summary.
                    if (summaries[id]?.done != true) summaries.remove(id)
                    throw e
                } catch (e: Exception) {
                    summaries[id] = CardSummary(failed = true)
                }
            }
    }

    /** Stops a summary still being written (the card left the screen). */
    fun stop(articleId: String) {
        if (summaries[articleId]?.working == true) job?.cancel()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface TriageSummaryDependencies {
    fun summarizer(): GemmaSummarizer

    fun articleText(): com.ay.briefyou.brief.ai.ArticleText
}

@Composable
fun rememberCardSummaries(): CardSummaries {
    val context = LocalContext.current
    return remember {
        val deps =
            EntryPointAccessors.fromApplication(context.applicationContext, TriageSummaryDependencies::class.java)
        CardSummaries(deps.summarizer(), deps.articleText())
    }
}

/** The colours of the AI glow: Google's blue, purple, pink and gold, as in Gemini. */
private val GlowColors =
    intArrayOf(
        Color(0xFF4285F4).toArgb(),
        Color(0xFF9B72CB).toArgb(),
        Color(0xFFD96570).toArgb(),
        Color(0xFFF4B400).toArgb(),
        Color(0xFF4285F4).toArgb(),
    )

/**
 * The glowing border: a line of turning colour around the card while [summary] is being written,
 * fading to a faint glow once it's done. While a finger holds the card it starts to show
 * ([charge], 0 to 1 over the long press), so the press visibly builds up to the summary.
 */
@Composable
fun Modifier.aiGlow(
    summary: CardSummary?,
    corner: Dp,
    charging: Boolean = false,
    charge: () -> Float = { 0f },
): Modifier {
    val target =
        when {
            summary == null || summary.noModel || summary.failed -> 0f
            summary.working -> 1f
            else -> 0.3f
        }
    val strength by animateFloatAsState(target, tween(500), label = "glow")
    // The colours turn only while the long press charges and while the summary is being written.
    // Once it's done the faint glow stays still where it stopped: a glow turning for as long as
    // the summary is shown redrew the whole card every frame, which made going back lag.
    val working = summary?.working == true
    val spinning = charging || working
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        while (spinning) {
            angle.animateTo(angle.value + 360f, tween(2_400, easing = LinearEasing))
            angle.snapTo(angle.value % 360f)
        }
    }
    if (!spinning && target <= 0f && strength <= 0.001f && charge() <= 0.001f) return this
    return drawWithContent {
        drawContent()
        // While a finger holds the card, the colours start to show (the long press "charging").
        val alpha = maxOf(strength, charge() * 0.7f)
        if (alpha <= 0.001f) return@drawWithContent
        val width = 3.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val shader =
            SweepGradient(cx, cy, GlowColors, null).apply {
                setLocalMatrix(Matrix().apply { setRotate(angle.value, cx, cy) })
            }
        val r = corner.toPx() - width / 2f
        drawRoundRect(
            brush = ShaderBrush(shader),
            topLeft = Offset(width / 2f, width / 2f),
            size = Size(size.width - width, size.height - width),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width),
            alpha = alpha,
        )
    }
}

/** What the card shows instead of its description once a summary was asked for. */
@Composable
fun CardSummaryContent(summary: CardSummary, onOpenAiSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text =
                    stringResource(
                        when {
                            summary.noModel -> R.string.triage_summary_no_model_title
                            summary.failed -> R.string.triage_summary_failed
                            summary.working -> R.string.triage_summary_working
                            else -> R.string.triage_summary_done
                        }
                    ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        when {
            summary.noModel -> {
                Text(
                    text = stringResource(R.string.triage_summary_no_model),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = onOpenAiSettings) {
                    Text(stringResource(R.string.triage_summary_open_settings))
                }
            }
            summary.failed -> {}
            else ->
                // The same way the AI summary sheet writes: the shimmer gives way to the points, each point rises
                // and fades in once when it first appears, and the newest characters fade in from faint.
                androidx.compose.animation.Crossfade(
                    targetState = summary.points.isEmpty(),
                    animationSpec = tween(240),
                    label = "summary shimmer",
                ) { empty ->
                    if (empty) {
                        ShimmerLines()
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val points = summary.points.take(4)
                            points.forEachIndexed { index, point ->
                                key(index) {
                                    com.ay.briefyou.brief.ai.SlideIn {
                                        Row {
                                            Box(
                                                modifier =
                                                    Modifier.padding(top = 9.dp)
                                                        .size(7.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(Color(0xFF4285F4), Color(0xFFD96570))
                                                            )
                                                        )
                                            )
                                            Text(
                                                text =
                                                    com.ay.briefyou.brief.ai.writingText(
                                                        point,
                                                        writing = summary.working && index == points.lastIndex,
                                                        base = MaterialTheme.colorScheme.onSurface,
                                                    ),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 4,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 10.dp),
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
}

/** Placeholder lines with a light sweeping across, while the model starts writing. */
@Composable
private fun ShimmerLines() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by
        transition.animateFloat(
            -1f,
            2f,
            infiniteRepeatable(tween(1_400, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmer shift",
        )
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val light = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    // Three full lines and a shorter last one, like a paragraph. The shine is measured against
    // the full width on every line, so it sweeps across all of them together at one speed.
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        listOf(1f, 1f, 1f, 0.6f).forEach { fraction ->
            Box(
                modifier =
                    Modifier.fillMaxWidth(fraction)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .graphicsLayer {}
                        .drawWithContent {
                            val w = size.width / fraction
                            drawRect(
                                Brush.linearGradient(
                                    colors = listOf(base, light, base),
                                    start = Offset(w * shift - w * 0.4f, 0f),
                                    end = Offset(w * shift + w * 0.4f, 0f),
                                )
                            )
                        }
                )
        }
    }
}

/** On a card switched back to its description: a reminder that a tap shows the summary again. */
@Composable
fun SummaryHint() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.triage_summary_tap_for_summary),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
