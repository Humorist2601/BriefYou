package com.ay.briefyou.brief.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.scrollByOffset
import androidx.compose.ui.semantics.semantics

/**
 * Lets Android's long screenshot ("Capture more") scroll this list or page by itself. Compose
 * scrolls it as if a finger did, so at the top the pull to switch article, the pull to refresh or a
 * sheet took the rest as their own; that was counted as scrolled, and the picture repeated the
 * top. Scrolled directly, nothing around it takes part. Goes before the `verticalScroll` (or in
 * the lazy list's modifier) of the same element, whose own action it replaces. Brief You.
 */
fun Modifier.longScreenshot(
    state: ScrollableState,
    /** Waited after each step, for what is drawn a moment later: a web page, pictures in a list. */
    settleMs: Long = 50,
): Modifier =
    semantics {
        scrollByOffset { offset ->
            val moved = state.scrollBy(offset.y)
            kotlinx.coroutines.delay(settleMs)
            Offset(0f, moved)
        }
    }
