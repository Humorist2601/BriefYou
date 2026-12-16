package com.ay.briefyou.ui.component.base

import androidx.annotation.DrawableRes
import com.ay.briefyou.brief.reading.extractReferer // Brief You
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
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
        // Brief You: while it loads, the app's shape-morphing loading indicator sits in the middle of the slot; the picture then fades in over it.
        val resting = MaterialTheme.colorScheme.surfaceContainer
        // Only while it is loading (a picture that failed stays still), and not with animations off or battery saver on.
        val waiting =
            pulseWhileLoading && pulseMotionAllowed() &&
                (loaded is coil3.compose.AsyncImagePainter.State.Loading || loaded is coil3.compose.AsyncImagePainter.State.Empty)
        // Nothing shows for the first 0.4 s, so a picture that arrives quickly never flashes the indicator; it fades away as the picture arrives.
        val visible =
            androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (waiting) 1f else 0f,
                animationSpec =
                    if (waiting) androidx.compose.animation.core.tween(400, delayMillis = 400)
                    else androidx.compose.animation.core.tween(250),
                label = "indicator visibility",
            )
        if (pulseWhileLoading) {
            androidx.compose.foundation.layout.Box(modifier.background(resting)) {
                Image(
                    painter = painter,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize(),
                )
                if (waiting || visible.value > 0.001f) {
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.matchParentSize()) {
                        // 46 dp, or less in a small slot.
                        val side = minOf(46.dp, minOf(maxWidth, maxHeight) * 0.6f)
                        androidx.compose.material3.LoadingIndicator(
                            modifier =
                                Modifier.align(Alignment.Center).size(side).graphicsLayer { alpha = visible.value },
                        )
                    }
                }
            }
        } else {
            Image(
                painter = painter,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier.background(resting),
            )
        }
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
