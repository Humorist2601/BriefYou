package com.ay.briefyou.ui.component.base

import androidx.annotation.DrawableRes
import com.ay.briefyou.brief.reading.extractReferer // Brief You
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.rememberAsyncImagePainter // Brief You: Coil 3
import com.ay.briefyou.brief.ui.addHeader // Brief You: Coil 3
import coil3.request.crossfade // Brief You: Coil 3
import coil3.request.ImageRequest // Brief You: Coil 3
import coil3.request.placeholder // Brief You: Coil 3
import coil3.request.error // Brief You: Coil 3
import coil3.size.Precision // Brief You: Coil 3
import coil3.size.Scale // Brief You: Coil 3
import coil3.size.Size // Brief You: Coil 3
import com.ay.briefyou.ui.ext.extractDomain

val SIZE_1000 = Size(1000, 1000)

@Composable
fun BYAsyncImage(
    modifier: Modifier = Modifier,
    data: Any? = null,
    size: Size = Size.ORIGINAL,
    scale: Scale = Scale.FIT,
    precision: Precision = Precision.INEXACT, // Brief You: Coil 3 has no AUTOMATIC
    contentScale: ContentScale = ContentScale.Fit,
    contentDescription: String? = null,
    @DrawableRes placeholder: Int? = null,
    @DrawableRes error: Int? = null,
    imageLoader: coil3.ImageLoader? = null, // Brief You: a loader of its own (the feed icons' store)
    fallback: (@Composable () -> Unit)? = null, // Brief You: drawn until the picture has loaded (a feed's letter)
    pulseWhileLoading: Boolean = false, // Brief You: the empty slot breathes softly until the picture is there (Triage's cards)
) {
    val context = LocalContext.current // Brief You
    // Brief You: the request is made once per picture, not again on every recomposition of a row.
    val request =
        androidx.compose.runtime.remember(context, data, placeholder, error, scale, precision, size) { // Brief You
                ImageRequest.Builder(context) // Brief You
                    .apply {
                        // Brief You: a real address, not the bare host 
                        data.toString().extractReferer()?.let { addHeader("Referer", it) }
                    }
                    .data(data = data)
                    .apply {
                        if (placeholder != null) placeholder(placeholder)
                        if (error != null) error(error)
                        crossfade(true)
                        scale(scale)
                        precision(precision)
                        size(size)
                    }
                    .build()
        } // Brief You
    val painter = rememberAsyncImagePainter(model = request, imageLoader = imageLoader ?: coil3.SingletonImageLoader.get(context)) // Brief You
    val loaded by painter.state.collectAsStateWithLifecycle() // Brief You
    if (fallback != null && loaded !is coil3.compose.AsyncImagePainter.State.Success) { // Brief You: the letter circle until the icon is there
        fallback()
    } else {
        // Brief You: while it loads, soft colours bloom in and out of the slot like a photo developing; the picture then fades in over it.
        val resting = MaterialTheme.colorScheme.surfaceContainer
        val blooms = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary)
        val pulse =
            // Only while it is loading (a picture that failed stays still), and not with animations off or battery saver on.
            if (pulseWhileLoading && pulseMotionAllowed() &&
                (loaded is coil3.compose.AsyncImagePainter.State.Loading || loaded is coil3.compose.AsyncImagePainter.State.Empty)
            ) {
                androidx.compose.animation.core.rememberInfiniteTransition(label = "picture pulse").animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec =
                        androidx.compose.animation.core.infiniteRepeatable(
                            androidx.compose.animation.core.tween(2200, easing = androidx.compose.animation.core.LinearEasing),
                            androidx.compose.animation.core.RepeatMode.Restart,
                        ),
                    label = "picture pulse",
                )
            } else null
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier =
                if (pulse != null) {
                    modifier.developingBackground(resting, blooms, pulse)
                } else modifier.background(resting),
        )
    }

    //    coil.compose.AsyncImage(
    //        modifier = modifier,
    //        model = ImageRequest
    //            .Builder(LocalContext.current)
    //            .data(data)
    //            .crossfade(true)
    //            .scale(scale)
    //            .precision(precision)
    //            .size(size)
    //            .build(),
    //        contentDescription = contentDescription,
    //        contentScale = contentScale,
    //        imageLoader = LocalImageLoader.current,
    //        placeholder = placeholder?.run {
    //            forwardingPainter(
    //                painter = painterResource(this),
    //                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
    //                alpha = 0.1f,
    //            )
    //        },
    //        error = error?.run {
    //            forwardingPainter(
    //                painter = painterResource(this),
    //                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
    //                alpha = 0.1f,
    //            )
    //        },
    //    )
}

// From: https://gist.github.com/colinrtwhite/c2966e0b8584b4cdf0a5b05786b20ae1

/**
 * Create and return a new [Painter] that wraps [painter] with its [alpha], [colorFilter], or
 * [onDraw] overwritten.
 */
fun forwardingPainter(
    painter: Painter,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    onDraw: DrawScope.(ForwardingDrawInfo) -> Unit = DefaultOnDraw,
): Painter = ForwardingPainter(painter, alpha, colorFilter, onDraw)

@Immutable
data class ForwardingDrawInfo(
    val painter: Painter,
    val alpha: Float,
    val colorFilter: ColorFilter?,
)

@Immutable
private class ForwardingPainter(
    private val painter: Painter,
    private var alpha: Float,
    private var colorFilter: ColorFilter?,
    private val onDraw: DrawScope.(ForwardingDrawInfo) -> Unit,
) : Painter() {

    private var info = newInfo()

    override val intrinsicSize
        get() = painter.intrinsicSize

    override fun applyAlpha(alpha: Float): Boolean {
        if (alpha == DefaultAlpha) {
            this.alpha = alpha
            this.info = newInfo()
        }
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        if (colorFilter == null) {
            this.colorFilter = colorFilter
            this.info = newInfo()
        }
        return true
    }

    override fun DrawScope.onDraw() = onDraw(info)

    private fun newInfo() = ForwardingDrawInfo(painter, alpha, colorFilter)
}

private val DefaultOnDraw: DrawScope.(ForwardingDrawInfo) -> Unit = { info ->
    with(info.painter) {
        draw(
            androidx.compose.ui.geometry.Size(size.width, size.height),
            info.alpha,
            info.colorFilter,
        )
    }
}

/** False with animations switched off or battery saver on: the slot then stays a still colour. */
@Composable
private fun pulseMotionAllowed(): Boolean {
    val context = LocalContext.current
    return androidx.compose.runtime.remember {
        val scale = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val saving = (context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)?.isPowerSaveMode == true
        scale > 0f && !saving
    }
}

/**
 * The slot's [base] colour with soft [blooms] of colour that swell and fade in turn, a third of a
 * cycle apart, as [progress] (0..1, one cycle) moves. Read while drawing, so only the drawing is
 * redone, never the layout.
 */
private fun Modifier.developingBackground(
    base: androidx.compose.ui.graphics.Color,
    blooms: List<androidx.compose.ui.graphics.Color>,
    progress: androidx.compose.runtime.State<Float>,
): Modifier =
    this.then(
        Modifier.drawBehind {
            drawRect(base)
            // Where each bloom sits in the slot (share of width, height).
            val spots = listOf(0.30f to 0.40f, 0.72f to 0.62f, 0.55f to 0.25f)
            blooms.forEachIndexed { i, color ->
                val phase = (progress.value + i / 3f) % 1f
                val wave = 0.5f - 0.5f * kotlin.math.cos(2f * Math.PI.toFloat() * phase) // 0 → 1 → 0
                val radius = kotlin.math.hypot(size.width, size.height) * 0.4f * (0.8f + 0.35f * wave)
                val centre = androidx.compose.ui.geometry.Offset(size.width * spots[i].first, size.height * spots[i].second)
                drawCircle(
                    brush =
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(color.copy(alpha = 0.55f * wave), color.copy(alpha = 0f)),
                            center = centre,
                            radius = radius,
                        ),
                    radius = radius,
                    center = centre,
                )
            }
        }
    )
