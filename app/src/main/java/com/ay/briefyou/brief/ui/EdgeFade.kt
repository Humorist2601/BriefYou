package com.ay.briefyou.brief.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FadePositions = floatArrayOf(0f, 0.15f, 0.3f, 0.45f, 0.6f, 0.75f, 0.88f, 1f)
private val FadeAlphas = floatArrayOf(0f, 0.04f, 0.15f, 0.35f, 0.6f, 0.82f, 0.95f, 1f)

/**
 * The fade of the list into the bars at the screen's edges. A straight line from clear to solid
 * shows where it starts and stops; this one eases in and out (an S curve), so it has no visible
 * edge. [solidAtBottom]: the bottom bar's fade (solid next to the bar); otherwise the top bar's
 * (solid next to the bar above).
 */
fun edgeFadeBrush(color: Color, solidAtBottom: Boolean, height: Float = Float.POSITIVE_INFINITY): Brush {
    val n = FadePositions.size
    val stops =
        Array(n) { i ->
            if (solidAtBottom) FadePositions[i] to color.copy(alpha = FadeAlphas[i])
            else (1f - FadePositions[n - 1 - i]) to color.copy(alpha = FadeAlphas[n - 1 - i])
        }
    // [height]: when it is drawn into a shape smaller than its scope (drawRect), the fade must be told how tall it is, or it stops part-way and shows an edge.
    return Brush.verticalGradient(colorStops = stops, startY = 0f, endY = height)
}

/**
 * Fades a text field's text out at an edge while more of it is hidden that way (sideways for one
 * line, up and down for a tall editor), with the same S curve as the lists. [cursor] is the cursor's
 * place in the whole text, null when the field isn't focused: the fade backs off as the cursor
 * nears an edge, so the cursor never fades away.
 */
fun Modifier.fadingText(scroll: ScrollState, vertical: Boolean, cursor: () -> Rect?): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (scroll.maxValue == 0 || scroll.maxValue == Int.MAX_VALUE) return@drawWithContent
            val length = if (vertical) size.height else size.width
            val edge = 28.dp.toPx().coerceAtMost(length / 3f)
            if (edge <= 0f) return@drawWithContent
            val reversed = !vertical && layoutDirection == LayoutDirection.Rtl
            // How much text is hidden before the left (top) edge and after the right (bottom) one.
            val before = (if (reversed) scroll.maxValue - scroll.value else scroll.value).toFloat()
            val after = scroll.maxValue - before
            val at = cursor()
            val cursorStart = at?.let { (if (vertical) it.top else it.left) - before }
            val cursorEnd = at?.let { length - ((if (vertical) it.bottom else it.right) - before) }

            fun strength(hidden: Float, toCursor: Float?) =
                minOf(hidden / edge, if (toCursor == null) 1f else toCursor / edge).coerceIn(0f, 1f)

            fun fade(strength: Float, atStart: Boolean) {
                if (strength == 0f) return
                val n = FadePositions.size
                val stops =
                    Array(n) { i ->
                        val k = if (atStart) i else n - 1 - i
                        val place = if (atStart) FadePositions[k] else 1f - FadePositions[k]
                        place to Color.Black.copy(alpha = 1f - strength * (1f - FadeAlphas[k]))
                    }
                val from = if (atStart) 0f else length - edge
                drawRect(
                    brush =
                        if (vertical) Brush.verticalGradient(colorStops = stops, startY = from, endY = from + edge)
                        else Brush.horizontalGradient(colorStops = stops, startX = from, endX = from + edge),
                    topLeft = if (vertical) Offset(0f, from) else Offset(from, 0f),
                    size = if (vertical) Size(size.width, edge) else Size(edge, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            fade(strength(before, cursorStart), atStart = true)
            fade(strength(after, cursorEnd), atStart = false)
        }

/** Where [state]'s cursor is in its laid-out text. */
fun cursorIn(state: TextFieldState, layout: TextLayoutResult?): Rect? =
    layout?.getCursorRect(state.selection.end.coerceIn(0, layout.layoutInput.text.length))
