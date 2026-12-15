package com.ay.briefyou.ui.component.base

import androidx.annotation.DrawableRes
import com.ay.briefyou.brief.reading.extractReferer // Brief You
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
        androidx.compose.runtime.remember(context, data, placeholder, error, scale, precision, size, pulseWhileLoading) { // Brief You
                ImageRequest.Builder(context) // Brief You
                    .apply {
                        // Brief You: a real address, not the bare host 
                        data.toString().extractReferer()?.let { addHeader("Referer", it) }
                    }
                    .data(data = data)
                    .apply {
                        if (placeholder != null) placeholder(placeholder)
                        if (error != null) error(error)
                        crossfade(if (pulseWhileLoading) 400 else 100)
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
        // Brief You: while it loads, soft glowing outlines ripple out from the middle of the slot; the picture then fades in over it.
        val resting = MaterialTheme.colorScheme.surfaceContainer
        val ringColours = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary)
        // Only while it is loading (a picture that failed stays still), and not with animations off or battery saver on.
        val waiting =
            pulseWhileLoading && pulseMotionAllowed() &&
                (loaded is coil3.compose.AsyncImagePainter.State.Loading || loaded is coil3.compose.AsyncImagePainter.State.Empty)
        // Nothing shows for the first 0.35 s, so a picture that arrives quickly never flashes the outlines; they fade away as it arrives.
        val visible =
            androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (waiting) 1f else 0f,
                animationSpec =
                    if (waiting) androidx.compose.animation.core.tween(500, delayMillis = 350)
                    else androidx.compose.animation.core.tween(300),
                label = "outline visibility",
            )
        val drawing = pulseWhileLoading && (waiting || visible.value > 0.001f)
        val clock = androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        if (drawing) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val start = androidx.compose.runtime.withFrameNanos { it }
                while (true) androidx.compose.runtime.withFrameNanos { clock.floatValue = (it - start) / 1_000_000_000f }
            }
        }
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier =
                if (drawing) {
                    modifier.rippleOutlines(resting, ringColours, clock, visible)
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

// The soft shapes the outlines morph between: a scalloped cookie, a clover, a pentagon and a circle (radius at an angle).
private val OutlineShapes: List<(Float) -> Float> =
    listOf(
        { a -> (1f + 0.045f * kotlin.math.cos(9f * a)) / 1.045f },
        { a -> (1f + 0.14f * kotlin.math.cos(4f * a)) / 1.14f },
        { a -> (1f + 0.07f * kotlin.math.cos(5f * a)) / 1.07f },
        { _ -> 1f },
    )

private fun smooth(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** The shape at [time] when morphing through [sequence], one shape every [per] seconds. */
private fun morphed(time: Float, per: Float, sequence: IntArray): (Float) -> Float {
    val u = time / per
    val i = kotlin.math.floor(u).toInt()
    val f = smooth(u - kotlin.math.floor(u))
    val from = OutlineShapes[sequence[i.mod(sequence.size)]]
    val to = OutlineShapes[sequence[(i + 1).mod(sequence.size)]]
    return { a -> from(a) * (1f - f) + to(a) * f }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.outline(
    shape: (Float) -> Float,
    radius: Float,
    turn: Float,
): androidx.compose.ui.graphics.Path {
    val path = androidx.compose.ui.graphics.Path()
    val steps = 72
    for (k in 0..steps) {
        val a = k.toFloat() / steps * 2f * Math.PI.toFloat()
        val r = shape(a) * radius
        val x = center.x + r * kotlin.math.cos(a + turn)
        val y = center.y + r * kotlin.math.sin(a + turn)
        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * The slot's [base] colour with three soft outlines that ripple out from the middle, each a slowly
 * morphing and turning shape with a faint glow, and a small morphing core. [seconds] is the clock
 * and [visible] (0..1) fades the whole thing in and out. Read while drawing, so only the drawing is
 * redone, never the layout.
 */
private fun Modifier.rippleOutlines(
    base: androidx.compose.ui.graphics.Color,
    colours: List<androidx.compose.ui.graphics.Color>,
    seconds: androidx.compose.runtime.State<Float>,
    visible: androidx.compose.runtime.State<Float>,
): Modifier =
    this.then(
        Modifier.clipToBounds().drawBehind {
            drawRect(base)
            val t = seconds.value
            val on = visible.value
            val unit = size.minDimension / 190f
            val round = androidx.compose.ui.graphics.StrokeJoin.Round
            fun stroke(width: Float) = androidx.compose.ui.graphics.drawscope.Stroke(width = width * unit, join = round, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            colours.forEachIndexed { k, colour ->
                val c = ((t / 2.6f) + k / 3f) % 1f
                val grow = 1f - (1f - c) * (1f - c) * (1f - c) // fast out, slow in
                val radius = (18f + 110f * grow) * unit
                val alpha = (1f - c) * (c / 0.15f).coerceAtMost(1f) * on
                val path = outline(morphed(t * 0.45f + k, 1.3f, intArrayOf(1, 0, 2, 1)), radius, t * 0.3f + k * 1.7f)
                // The glow: two wider, fainter strokes under the crisp line.
                drawPath(path, colour.copy(alpha = alpha * 0.16f), style = stroke(8.5f - 5f * c))
                drawPath(path, colour.copy(alpha = alpha * 0.28f), style = stroke(5f - 2.8f * c))
                drawPath(path, colour.copy(alpha = alpha * 0.9f), style = stroke(2.4f - 1f * c))
            }
            val core = morphed(t, 1f, intArrayOf(0, 1, 2, 3))
            drawPath(outline(core, 13f * unit * (1f + 0.06f * kotlin.math.sin(5f * t)), t * 1.1f), colours[0].copy(alpha = on))
        }
    )
