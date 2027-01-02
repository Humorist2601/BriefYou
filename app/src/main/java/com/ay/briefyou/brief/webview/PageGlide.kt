package com.ay.briefyou.brief.webview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The height the article takes on the reading page while something in it opens or closes. The page
 * itself changes its height once (at the start when it opens, at the end when it closes) and only
 * slides its content meanwhile (see KagiStyle); this eases the height the rest of the reading page
 * sees, in step with it, so the next article's card glides along instead of jumping. Brief You.
 */
class PageGlide(private val scope: CoroutineScope) {
    /** The web view's own height, as last measured. */
    var real = 0

    /** The height to take while it glides; null otherwise (the web view's own). Read while laying out. */
    var height: Float? by mutableStateOf(null)
        private set

    private var target = 0f
    private var job: Job? = null

    /** [by] pixels taller (or shorter), from wherever it is now. */
    fun start(by: Float) {
        val from = height ?: real.toFloat()
        target = (if (height == null) real.toFloat() else target) + by
        height = from
        job?.cancel()
        job =
            scope.launch {
                Animatable(from).animateTo(target, tween(300, easing = Curve)) { height = value }
                // Until the web view has the height too (it follows a moment later).
                var waited = 0
                while (abs(real - target) > 4f && waited < 500) {
                    delay(16)
                    waited += 16
                }
                height = null
            }
    }

    private companion object {
        val Curve = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    }
}
