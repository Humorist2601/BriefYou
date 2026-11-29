package com.ay.briefyou.ui.component.menu

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import kotlin.math.roundToInt
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

/**
 * <a href="https://m3.material.io/components/menus/overview" class="external" target="_blank">Material Design dropdown menu</a>.
 *
 * Menus display a list of choices on a temporary surface. They appear when users interact with a
 * button, action, or other control.
 *
 * ![Dropdown menu image](https://developer.android.com/images/reference/androidx/compose/material3/menu.png)
 *
 * A [DropdownMenu] behaves similarly to a [Popup], and will use the position of the parent layout
 * to position itself on screen. Commonly a [DropdownMenu] will be placed in a [Box] with a sibling
 * that will be used as the 'anchor'. Note that a [DropdownMenu] by itself will not take up any
 * space in a layout, as the menu is displayed in a separate window, on top of other content.
 *
 * The [content] of a [DropdownMenu] will typically be [DropdownMenuItem]s, as well as custom
 * content. Using [DropdownMenuItem]s will result in a menu that matches the Material
 * specification for menus. Also note that the [content] is placed inside a scrollable [Column],
 * so using a [LazyColumn] as the root layout inside [content] is unsupported.
 *
 * [onDismissRequest] will be called when the menu should close - for example when there is a
 * tap outside the menu, or when the back key is pressed.
 *
 * [DropdownMenu] changes its positioning depending on the available space, always trying to be
 * fully visible. Depending on layout direction, first it will try to align its start to the start
 * of its parent, then its end to the end of its parent, and then to the edge of the window.
 * Vertically, it will try to align its top to the bottom of its parent, then its bottom to top of
 * its parent, and then to the edge of the window.
 *
 * An [offset] can be provided to adjust the positioning of the menu for cases when the layout
 * bounds of its parent do not coincide with its visual bounds.
 *
 *
 * @param expanded whether the menu is expanded or not
 * @param onDismissRequest called when the user requests to dismiss the menu, such as by tapping
 * outside the menu's bounds
 * @param modifier [Modifier] to be applied to the menu's content
 * @param offset [DpOffset] from the original position of the menu. The offset respects the
 * [LayoutDirection], so the offset's x position will be added in LTR and subtracted in RTL.
 * @param scrollState a [ScrollState] to used by the menu's content for items vertical scrolling
 * @param properties [PopupProperties] for further customization of this popup's behavior
 * @param content the content of this dropdown menu, typically a [DropdownMenuItem]
 */
@Composable
fun AnimatedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
    scrollState: ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    /** Open under the anchor, lined up with its right edge (for a menu button). */ // Brief You
    alignToAnchorEnd: Boolean = false,
    /** Brief You: the content draws its own pieces, with no menu surface behind them. */
    bare: Boolean = false,
    /** Brief You: dim the screen behind the menu (a tap on the dim closes it); the image viewer turns it off. */
    dim: Boolean = bare,
    /**
     * Brief You: the row the menu belongs to, drawn again above the dim at [highlightBounds] (window
     * pixels), so it stays sharp and bright while the rest of the page blurs.
     */
    highlight: (@Composable () -> Unit)? = null,
    highlightBounds: androidx.compose.ui.geometry.Rect? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded
    androidx.compose.runtime.LaunchedEffect(expanded) { if (expanded) com.ay.briefyou.brief.perf.PerfLog.action("Open a menu") } // Nightly stutter log
    if (dim) MenuDim(expanded, onDismissRequest, highlight, highlightBounds)

    if (expandedState.currentState || expandedState.targetState) {
        val transformOriginState = remember { mutableStateOf(TransformOrigin.Center) }
        val density = LocalDensity.current
        val popupPositionProvider =
            remember(density, offset, alignToAnchorEnd) { // Brief You
                AnchorEndPopupPositionProvider(
                    density,
                    offset,
                    alignToAnchorEnd = alignToAnchorEnd,
                ) { transformOrigin ->
                    transformOriginState.value = transformOrigin
                }
            }

        Popup(
            onDismissRequest = onDismissRequest,
            popupPositionProvider = popupPositionProvider,
            properties = properties
        ) {
            DropdownMenuContent(
                expandedState = expandedState,
                transformOriginState = transformOriginState,
                scrollState = scrollState,
                modifier = modifier,
                bare = bare,
                content = content,
            )
        }
    }
}

/**
 * The dim behind a menu: a window of its own over the whole screen, under the menu's, that fades in
 * as the menu opens and out as it closes (on its own clock, so it outlasts the menu's exit). A tap
 * on it closes the menu.
 */
@Composable
private fun MenuDim(
    open: Boolean,
    onDismissRequest: () -> Unit,
    highlight: (@Composable () -> Unit)? = null,
    highlightBounds: androidx.compose.ui.geometry.Rect? = null,
) {
    // One lambda for the window's whole life: the popup re-applies its window flags whenever it gets a
    // new one, which would drop the blur below.
    val latestDismiss = androidx.compose.runtime.rememberUpdatedState(onDismissRequest)
    val dismiss = remember { { latestDismiss.value() } }
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(open) {
        alpha.animateTo(if (open) 0.32f else 0f, androidx.compose.animation.core.tween(if (open) 200 else 180))
    }
    if (open || alpha.value > 0f) {
        Popup(
            popupPositionProvider =
                remember {
                    object : androidx.compose.ui.window.PopupPositionProvider {
                        override fun calculatePosition(
                            anchorBounds: androidx.compose.ui.unit.IntRect,
                            windowSize: androidx.compose.ui.unit.IntSize,
                            layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                            popupContentSize: androidx.compose.ui.unit.IntSize,
                        ) = IntOffset.Zero
                    }
                },
            onDismissRequest = dismiss,
            properties = PopupProperties(focusable = false, clippingEnabled = false),
        ) {
            com.ay.briefyou.brief.ui.PageBlur((alpha.value / 0.32f).coerceIn(0f, 1f))
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = alpha.value))
                        .pointerInput(Unit) { detectTapGestures { dismiss() } }
                )
                // The menu's own row, sharp and bright above the dim (this window is not blurred); a tap on it closes the menu.
                if (highlight != null && highlightBounds != null) {
                    val density = LocalDensity.current
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .offset { IntOffset(highlightBounds.left.roundToInt(), highlightBounds.top.roundToInt()) }
                            .size(with(density) { highlightBounds.width.toDp() }, with(density) { highlightBounds.height.toDp() })
                    ) {
                        // The row's own card: 4 dp in from each side with the row's rounded corners, a step lighter than the page.
                        // It stays whole until the dim has gone (fading it would show the still-blurred row under it: a flicker).
                        Box(
                            Modifier.matchParentSize()
                                .padding(horizontal = 4.dp)
                                .clip(com.ay.briefyou.ui.theme.Shape20)
                                .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                        highlight()
                        androidx.compose.foundation.layout.Box(
                            Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { dismiss() } }
                        )
                    }
                }
            }
        }
    }
}
