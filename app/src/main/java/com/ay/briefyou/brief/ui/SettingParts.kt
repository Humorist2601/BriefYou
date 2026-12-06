package com.ay.briefyou.brief.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Which tonal pair a setting's icon tile uses; it follows the section, not the title. */
enum class SettingTone { Primary, Secondary, Tertiary }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val TileShapes
    get() =
        listOf(
            MaterialShapes.Cookie4Sided,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Sunny,
            MaterialShapes.Cookie9Sided,
            MaterialShapes.SoftBurst,
        )

/** A setting's 40 dp icon tile: an Expressive shape picked by [index] (its place on the page) in the section's [tone]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingTile(icon: ImageVector, index: Int, tone: SettingTone, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) =
        when (tone) {
            SettingTone.Primary -> scheme.primaryContainer to scheme.onPrimaryContainer
            SettingTone.Secondary -> scheme.secondaryContainer to scheme.onSecondaryContainer
            SettingTone.Tertiary -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        }
    val shape = TileShapes[index.mod(TileShapes.size)].toShape()
    Box(
        modifier = modifier.size(40.dp).clip(shape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = content)
    }
}

/** A small round state chip at a row's end ("Active", "Succeeded", "Deprecated"); red when [problem]. */
@Composable
fun StateChip(text: String, modifier: Modifier = Modifier, problem: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(if (problem) scheme.errorContainer else scheme.surfaceContainerHighest)
                .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (problem) scheme.onErrorContainer else scheme.onSurface,
        )
    }
}

/**
 * The app's quiet destructive action (Remove model, Reset stats, Clear sync errors): a full-width
 * round outlined pill in the error colour, 48 dp high.
 */
@Composable
fun DangerPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val error = MaterialTheme.colorScheme.error
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .border(BorderStroke(1.5.dp, error), CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp), fontWeight = FontWeight.SemiBold, color = error)
    }
}

/**
 * Two round buttons side by side in one card (Clear articles / Delete group, Clear all articles /
 * Delete account): the first tonal, the second in the error container.
 */
@Composable
fun ManageButtons(
    firstText: String,
    onFirst: () -> Unit,
    secondText: String,
    onSecond: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier =
            modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(Group.Outer))
                .background(scheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PillButton(firstText, onFirst, scheme.secondaryContainer, scheme.onSecondaryContainer, Modifier.weight(1f))
        PillButton(secondText, onSecond, scheme.errorContainer, scheme.onErrorContainer, Modifier.weight(1f))
    }
}

@Composable
private fun PillButton(
    text: String,
    onClick: () -> Unit,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
) {
    Box(
        modifier = modifier.height(48.dp).clip(CircleShape).background(container).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), fontWeight = FontWeight.SemiBold, color = content)
    }
}
