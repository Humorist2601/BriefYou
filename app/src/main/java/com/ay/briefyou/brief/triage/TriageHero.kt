@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.ay.briefyou.brief.triage

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ay.briefyou.R
import com.ay.briefyou.brief.feeds.FaintCookies
import com.ay.briefyou.brief.ui.GoogleSansWideFontFamily
import com.ay.briefyou.brief.ui.bannerContainer
import com.ay.briefyou.infrastructure.preference.LocalDarkTheme

/**
 * Triage's end-of-group card, in the look of Home's hero: the accent colour running diagonally into
 * a deeper tone, faint shapes behind, a label with its icon on top, and the cookie with its icon
 * beside the title and one line of text. [cookieModifier] and [behind] are for the inbox-zero pop
 * and burst.
 */
@Composable
internal fun TriageHero(
    label: String,
    labelIcon: ImageVector,
    icon: ImageVector,
    title: String,
    sentence: String?,
    modifier: Modifier = Modifier,
    cookieModifier: Modifier = Modifier,
    behind: @Composable BoxScope.() -> Unit = {},
    /** The faint shapes turn slowly, as on Home's hero; false while a sheet is open. */
    animateBackground: Boolean = true,
) {
    val container = bannerContainer()
    val ink = MaterialTheme.colorScheme.contentColorFor(container)
    val dark = LocalDarkTheme.current.isDarkTheme()
    val end =
        if (dark) lerp(container, MaterialTheme.colorScheme.surface, 0.35f)
        else lerp(container, MaterialTheme.colorScheme.primary, 0.22f)
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(container, end)))
    ) {
        FaintCookies(animateBackground, Modifier.matchParentSize())
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().height(28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(labelIcon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    behind()
                    Box(Modifier.matchParentSize().then(cookieModifier), contentAlignment = Alignment.Center) {
                        Box(Modifier.matchParentSize().clip(MaterialShapes.Cookie9Sided.toShape()).background(ink))
                        Icon(icon, contentDescription = null, tint = container, modifier = Modifier.size(44.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style =
                            MaterialTheme.typography.titleLarge.copy(
                                fontFamily = GoogleSansWideFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                            ),
                    )
                    if (!sentence.isNullOrEmpty()) {
                        Text(
                            text = sentence,
                            color = ink.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The groups sheet, closed, at the bottom of Triage like a queue in a music player: a handle, what
 * comes next, how many places of the run are clear, and one piece per place. Tap it or drag it up
 * to open the sheet. It reaches under the navigation bar, so its colour runs to the screen's edge.
 */
@Composable
internal fun TriageQueueBar(
    top: String,
    sub: String,
    icon: ImageVector,
    clear: Int,
    total: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    /** The next place is a feed: its own icon (and name for the letter) instead of [icon]. */
    feedName: String? = null,
    feedIcon: String? = null,
    /** How far through the place you're in (0..1): its piece fills as you go. */
    partial: Float = 0f,
) {
    val colors = MaterialTheme.colorScheme
    // Dragged up it opens the sheet at once (the sheet then follows the finger itself); the bar doesn't move.
    var raw by remember { mutableFloatStateOf(0f) }
    var opened by remember { mutableStateOf(false) }
    val fill by androidx.compose.animation.core.animateFloatAsState(
        (clear + partial).coerceIn(0f, total.toFloat()),
        androidx.compose.animation.core.tween(450),
        label = "queue fill",
    )
    Surface(
        onClick = onOpen,
        modifier =
            modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { raw = 0f; opened = false },
                        onDragEnd = {},
                        onDragCancel = {},
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            raw += amount
                            if (!opened && raw < -8.dp.toPx()) {
                                opened = true
                                onOpen()
                            }
                        },
                    )
                },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = colors.surfaceContainerLow,
        shadowElevation = 4.dp,
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.systemBarsIgnoringVisibility.only(WindowInsetsSides.Bottom))) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.4f))
                )
            }
            Row(
                Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(11.dp)).background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (feedName != null) {
                        com.ay.briefyou.ui.component.FeedIcon(feedName = feedName, iconUrl = feedIcon, size = 20.dp)
                    } else {
                        Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = top,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(R.string.triage_queue_count, clear, total),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier =
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            // One piece per place; with many places, one plain bar.
            if (total in 2..40) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (total > 14) 2.dp else 4.dp),
                ) {
                    repeat(total) { i ->
                        Box(
                            Modifier.weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.2f))
                        ) {
                            Box(Modifier.fillMaxWidth((fill - i).coerceIn(0f, 1f)).fillMaxHeight().background(colors.primary))
                        }
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.2f))
                ) {
                    val fraction = if (total > 0) (fill / total).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.primary))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * A place's own icon: the group's chosen icon (a Material symbol, or an emoji or picture) or a folder,
 * and for a feed its own picture.
 */
@Composable
internal fun PlaceIcon(
    isFeed: Boolean,
    id: String?,
    name: String,
    feedIcon: String?,
    size: androidx.compose.ui.unit.Dp,
    tint: androidx.compose.ui.graphics.Color,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { com.ay.briefyou.brief.feeds.GroupIcons.load(context) }
    val chosen = if (!isFeed && id != null) com.ay.briefyou.brief.feeds.GroupIcons.icons[id] else null
    val symbol = com.ay.briefyou.brief.feeds.SymbolIcons.of(chosen)
    when {
        isFeed -> com.ay.briefyou.ui.component.FeedIcon(feedName = name, iconUrl = feedIcon, size = size)
        chosen != null && symbol == null -> com.ay.briefyou.ui.component.FeedIcon(feedName = name, iconUrl = chosen, size = size)
        else ->
            Icon(
                symbol ?: Icons.Rounded.Folder,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size),
            )
    }
}
