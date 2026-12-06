package com.ay.briefyou.ui.component.base

import androidx.compose.foundation.layout.Box // Brief You
import androidx.compose.runtime.CompositionLocalProvider // Brief You
import androidx.compose.runtime.remember // Brief You
import com.ay.briefyou.brief.ui.CollapsedTitle // Brief You
import com.ay.briefyou.brief.ui.CollapsingTitle // Brief You
import com.ay.briefyou.brief.ui.LocalCollapsingTitle // Brief You
import com.ay.briefyou.brief.ui.measuresTitleBar // Brief You
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ay.briefyou.ui.ext.surfaceColorAtElevation
import com.ay.briefyou.ui.theme.palette.onDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BYScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    topBarTonalElevation: Dp = 0.dp,
    containerTonalElevation: Dp = 0.dp,
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    // Brief You: the page's big title moves into the top bar as you scroll (like the article list).
    val collapsingTitle = remember { CollapsingTitle() } // Brief You
    CompositionLocalProvider(LocalCollapsingTitle provides collapsingTitle) { // Brief You
    Scaffold(
        modifier =
            modifier.background(
                MaterialTheme.colorScheme.surfaceColorAtElevation(
                    topBarTonalElevation,
                    color = containerColor,
                )
            ),
        containerColor =
            MaterialTheme.colorScheme.surfaceColorAtElevation(
                containerTonalElevation,
                color = containerColor,
            ) onDark MaterialTheme.colorScheme.surface,
        topBar = {
            // Brief You: a page with the plain top bar (Settings and its pages) fades in under it, as the article list does,
            // with the same S-curve (28 dp). Pages with their own top bar (Home, the reading page) draw their own.
            val fadeColor =
                MaterialTheme.colorScheme.surfaceColorAtElevation(containerTonalElevation, color = containerColor) onDark
                    MaterialTheme.colorScheme.surface
            Box(
                Modifier.measuresTitleBar(collapsingTitle).then(
                    if (topBar == null && (navigationIcon != null || actions != null)) Modifier.drawBehind {
                        val fade = 28.dp.toPx()
                        translate(top = size.height) {
                            drawRect(
                                brush = com.ay.briefyou.brief.ui.edgeFadeBrush(fadeColor, solidAtBottom = false, height = fade),
                                size = Size(size.width, fade),
                            )
                        }
                    } else Modifier
                )
            ) { // Brief You
            if (topBar != null) topBar()
            else if (navigationIcon != null || actions != null) {
                TopAppBar(
                    title = { CollapsedTitle() }, // Brief You
                    navigationIcon = { navigationIcon?.invoke() },
                    actions = { actions?.invoke(this) },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor =
                                MaterialTheme.colorScheme.surfaceColorAtElevation(
                                    topBarTonalElevation
                                )
                        ),
                )
            }
            } // Brief You
        },
        content = {
            val layoutDirection = LocalLayoutDirection.current
            // Brief You: no bottom bar on these pages, so the list fades into the system navigation bar instead
            // (its height + 14 dp, the same S-curve as Home's bottom).
            val plain = topBar == null && bottomBar == null
            val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val fadeBottom =
                MaterialTheme.colorScheme.surfaceColorAtElevation(containerTonalElevation, color = containerColor) onDark
                    MaterialTheme.colorScheme.surface
            Box {
            Column(
                modifier =
                    Modifier.padding(
                        start = it.calculateStartPadding(layoutDirection),
                        end = it.calculateEndPadding(layoutDirection),
                    )
            ) {
                Spacer(modifier = Modifier.height(it.calculateTopPadding()))
                content()
            }
            if (plain) {
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navBar + 14.dp)
                        .background(com.ay.briefyou.brief.ui.edgeFadeBrush(fadeBottom, solidAtBottom = true))
                )
            }
            }
        },
        bottomBar = { bottomBar?.invoke() },
        floatingActionButton = { floatingActionButton?.invoke() },
        floatingActionButtonPosition = floatingActionButtonPosition,
    )
    } // Brief You
}
