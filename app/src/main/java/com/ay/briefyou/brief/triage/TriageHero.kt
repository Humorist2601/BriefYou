@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.ay.briefyou.brief.triage

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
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
    /** The end page: the card fills the height it is given, with the cookie, title and sentence centred in it. */
    grow: Boolean = false,
    /** The end page's sign-off (time of day), small capitals at the foot of the card. */
    signOff: String? = null,
    signOffIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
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
        Column(Modifier.then(if (grow) Modifier.fillMaxSize() else Modifier).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)) {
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
            // The end page's cookie is a toy: held, it turns slowly (one tick as you touch it); let go, it spins
            // quickly and slows down, with a slight tick for every bump that passes.
            val turn = remember { androidx.compose.animation.core.Animatable(0f) }
            val spinning = remember { mutableStateOf(false) }
            val shrink = remember { androidx.compose.animation.core.Animatable(1f) }
            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            val playScope = androidx.compose.runtime.rememberCoroutineScope()
            androidx.compose.runtime.LaunchedEffect(grow) {
                if (!grow) return@LaunchedEffect
                androidx.compose.runtime.snapshotFlow { (turn.value / 40f).toInt() }.collect {
                    if (spinning.value) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
                }
            }
            val cookie: @Composable (Dp) -> Unit = { size ->
                Box(
                    Modifier.size(size).then(
                        if (grow) {
                            Modifier.pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown()
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick)
                                    spinning.value = false
                                    playScope.launch { shrink.animateTo(0.82f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 500f)) }
                                    val hold = playScope.launch {
                                        turn.animateTo(turn.value + 36_000f, androidx.compose.animation.core.tween(300_000, easing = androidx.compose.animation.core.LinearEasing))
                                    }
                                    waitForUpOrCancellation()
                                    hold.cancel()
                                    playScope.launch { shrink.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f, stiffness = 300f)) }
                                    playScope.launch {
                                        spinning.value = true
                                        turn.animateTo(turn.value + 720f, androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                                        spinning.value = false
                                    }
                                }
                            }
                        } else Modifier
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    behind()
                    Box(Modifier.matchParentSize().then(cookieModifier), contentAlignment = Alignment.Center) {
                        Box(Modifier.matchParentSize().graphicsLayer { rotationZ = turn.value; scaleX = shrink.value; scaleY = shrink.value }.clip(MaterialShapes.Cookie9Sided.toShape()).background(ink))
                        Icon(icon, contentDescription = null, tint = container, modifier = Modifier.size(size * 0.48f).graphicsLayer { scaleX = shrink.value; scaleY = shrink.value })
                    }
                }
            }
            if (grow) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    cookie(148.dp)
                    Text(
                        text = title,
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp),
                        style =
                            MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = GoogleSansWideFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                    )
                    if (!sentence.isNullOrEmpty()) {
                        Text(
                            text = sentence,
                            color = ink.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                if (signOff != null) {
                    Row(
                        Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (signOffIcon != null) Icon(signOffIcon, contentDescription = null, tint = ink.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                        Text(
                            text = signOff.uppercase(),
                            color = ink.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Row(
                    Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    cookie(92.dp)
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
    /** How many places are clear, and how far each place is (0..1), in the run's order: a piece fills where its place is. */
    clear: Int,
    fills: List<Float>,
    /** Which piece is the place you're in (taller, brighter), or -1 on an end screen. The others that aren't full were left part-way and are dimmer. */
    current: Int = -1,
    /** Changes when another place starts: the bar fades in again. */
    key: Any? = null,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    /** The next place is a feed: its own icon (and name for the letter) instead of [icon]. */
    feedName: String? = null,
    feedIcon: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val total = fills.size
    // The bar comes in softly when another place starts.
    val appear = remember(key) { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(key) { appear.animateTo(1f, androidx.compose.animation.core.tween(450)) }
    // Dragged up it opens the sheet at once (the sheet then follows the finger itself); the bar doesn't move.
    var raw by remember { mutableFloatStateOf(0f) }
    var opened by remember { mutableStateOf(false) }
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
                // What comes next (its icon and name) slides and fades into the next one when it changes.
                androidx.compose.animation.AnimatedContent(
                    targetState = QueueNext(top, sub, icon, feedName, feedIcon),
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260, delayMillis = 60)) +
                            androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 3 }) togetherWith
                            (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) +
                                androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -it / 3 })
                    },
                    label = "queue next",
                ) { next ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(32.dp).clip(RoundedCornerShape(11.dp)).background(colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (next.feedName != null) {
                                com.ay.briefyou.ui.component.FeedIcon(feedName = next.feedName, iconUrl = next.feedIcon, size = 20.dp)
                            } else {
                                Icon(next.icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = next.top,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Text(
                                text = next.sub,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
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
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp).graphicsLayer { alpha = appear.value },
                    horizontalArrangement = Arrangement.spacedBy(if (total > 14) 2.dp else 4.dp),
                ) {
                    fills.forEachIndexed { i, target ->
                        val part by androidx.compose.animation.core.animateFloatAsState(
                            target.coerceIn(0f, 1f),
                            androidx.compose.animation.core.tween(450),
                            label = "queue piece",
                        )
                        val here = i == current
                        // The place you're in is taller; one left part-way is dimmer than a finished one.
                        val thickness by androidx.compose.animation.core.animateDpAsState(
                            if (here) 6.dp else 4.dp,
                            androidx.compose.animation.core.tween(300),
                            label = "queue piece height",
                        )
                        val fillAlpha by androidx.compose.animation.core.animateFloatAsState(
                            if (here || target >= 1f) 1f else 0.45f,
                            androidx.compose.animation.core.tween(300),
                            label = "queue piece tone",
                        )
                        Box(Modifier.weight(1f).height(6.dp), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.fillMaxWidth()
                                    .height(thickness)
                                    .clip(CircleShape)
                                    .background(colors.primary.copy(alpha = if (here) 0.3f else 0.2f))
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(part).fillMaxHeight()
                                        .clip(CircleShape) // a round end, not a cut one
                                        .background(colors.primary.copy(alpha = fillAlpha))
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxWidth()
                        .graphicsLayer { alpha = appear.value }
                        .padding(horizontal = 18.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.2f))
                ) {
                    val fraction = if (total > 0) (fills.sum() / total).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(colors.primary))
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

/**
 * The cards left, rolling digit by digit as the hero card's count does: a digit that changes slides
 * in from above (the count went down) and fades into the next. Every digit has a slot as wide as the
 * widest digit, so "left" next to it stays still while the number counts down; a digit that goes
 * away (10 to 9) shrinks its slot, so "left" glides to the left.
 */
@Composable
internal fun RollingCount(value: Int, maxDigits: Int, modifier: Modifier = Modifier) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val prev = remember { androidx.compose.runtime.mutableIntStateOf(value) }
    val up = value >= prev.intValue
    androidx.compose.runtime.SideEffect { prev.intValue = value }
    val text = value.toString()
    val style =
        MaterialTheme.typography.headlineSmall.copy(
            fontFamily = GoogleSansWideFontFamily,
            fontWeight = FontWeight.ExtraBold,
        )
    val d = with(density) { 14.sp.roundToPx() }
    val ease = androidx.compose.animation.core.FastOutSlowInEasing
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        for (pos in maxOf(maxDigits, text.length) - 1 downTo 0) androidx.compose.runtime.key(pos) {
            val ch = text.getOrNull(text.length - 1 - pos)
            // A digit on its way out keeps showing what it showed.
            val keep = remember { charArrayOf('0') }
            if (ch != null) keep[0] = ch
            androidx.compose.animation.AnimatedVisibility(
                visible = ch != null,
                enter =
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)) +
                        androidx.compose.animation.expandHorizontally(androidx.compose.animation.core.tween(260, easing = ease)),
                exit =
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) +
                        androidx.compose.animation.shrinkHorizontally(androidx.compose.animation.core.tween(260, easing = ease)),
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = keep[0],
                    transitionSpec = {
                        (androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(260, easing = ease)) { if (up) d else -d } +
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 60)) togetherWith
                            androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(260, easing = ease)) { if (up) -d else d } +
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))) using
                            androidx.compose.animation.SizeTransform(clip = false) { _, _ -> androidx.compose.animation.core.snap() }
                    },
                    label = "count digit",
                ) { c ->
                    // The slot is as wide as the widest digit.
                    Box {
                        Text(text = "8", style = style, maxLines = 1, softWrap = false, modifier = Modifier.graphicsLayer { alpha = 0f })
                        Text(text = c.toString(), style = style, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

/** What the queue bar says about what comes next: it animates as a whole when any of it changes. */
private data class QueueNext(
    val top: String,
    val sub: String,
    val icon: ImageVector,
    val feedName: String?,
    val feedIcon: String?,
)
