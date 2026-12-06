/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 */

package com.ay.briefyou.ui.page.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow // Brief You
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.ay.briefyou.ui.theme.palette.LocalTonalPalettes
import com.ay.briefyou.ui.theme.palette.onDark

val LocalInteractionSources = compositionLocalOf<MutableInteractionSource?> { null }

@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    title: String,
    desc: String? = null,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    separatedActions: Boolean = false,
    /** The title's color; the usual one when unspecified. */ // Brief You
    titleColor: Color = Color.Unspecified,
    /** Brief You: part of the title to mark (a search match), in the primary color. */
    highlight: String = "",
    /** How many lines the description may take before it ends with "…". */
    descMaxLines: Int = 1,
    onClick: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    val tonalPalettes = LocalTonalPalettes.current
    val interactionSource = remember { MutableInteractionSource() }
    val inGroup = com.ay.briefyou.brief.ui.LocalInSettingGroup.current // Brief You: in a joined card

    Surface(
        modifier = modifier
            .clickable(enabled = enabled, interactionSource = interactionSource) { onClick() }
            .alpha(if (enabled) 1f else 0.5f),
        color = Color.Unspecified
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (inGroup) 20.dp else 24.dp, if (inGroup) 14.dp else 16.dp, 16.dp, if (inGroup) 14.dp else 16.dp), // Brief You: the card's padding
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    modifier = Modifier.padding(end = if (inGroup) 16.dp else 24.dp), // Brief You
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                iconPainter?.let {
                    Icon(
                        modifier = Modifier
                            .padding(end = if (inGroup) 16.dp else 24.dp) // Brief You
                            .size(24.dp),
                        painter = it,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                val primary = MaterialTheme.colorScheme.primary
                Text(
                    text = if (highlight.isBlank()) androidx.compose.ui.text.AnnotatedString(title) else androidx.compose.ui.text.buildAnnotatedString {
                        val at = title.indexOf(highlight.trim(), ignoreCase = true)
                        if (at < 0) append(title) else {
                            append(title.substring(0, at))
                            withStyle(androidx.compose.ui.text.SpanStyle(color = primary, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) {
                                append(title.substring(at, at + highlight.trim().length))
                            }
                            append(title.substring(at + highlight.trim().length))
                        }
                    },
                    color = titleColor, // Brief You
                    maxLines = if (desc == null) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp) // Brief You: 16 sp, like every row
                )
                desc?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = descMaxLines, // Brief You
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            action?.let {
                if (separatedActions) {
                    VerticalDivider(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .size(1.dp, 32.dp),
                        color = tonalPalettes neutralVariant 80 onDark (tonalPalettes neutralVariant 30)
                    )
                }
                CompositionLocalProvider(LocalInteractionSources provides if (separatedActions) null else interactionSource) {
                    Box(Modifier.padding(start = 16.dp)) {
                        it()
                    }
                }
            }
        }
    }
}
