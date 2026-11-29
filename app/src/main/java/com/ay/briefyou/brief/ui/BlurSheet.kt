@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.ay.briefyou.brief.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/**
 * Material's modal bottom sheet, with the page behind it blurred as well as dimmed (as behind a dialog or a menu,
 * see [PageBlur]): the same call, the same look. Brief You.
 */
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    content: @Composable ColumnScope.() -> Unit,
) {
    // The blur comes in as the sheet opens and goes as it closes, following where the sheet is heading.
    val open = sheetState.targetValue != SheetValue.Hidden
    val blur = androidx.compose.runtime.remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) com.ay.briefyou.brief.perf.PerfLog.action("Open a sheet") // Nightly stutter log
        blur.animateTo(if (open) 1f else 0f, tween(220))
    }
    PageBlur(blur.value)
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}
