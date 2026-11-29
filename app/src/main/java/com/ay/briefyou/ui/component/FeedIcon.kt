package com.ay.briefyou.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Bookmark // Brief You
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ay.briefyou.R
import com.ay.briefyou.ui.component.base.Base64Image
import com.ay.briefyou.ui.component.base.BYAsyncImage

/** Feed icons stored as "emoji:😀" are custom emoji icons (Brief You). */
const val EMOJI_PREFIX = "emoji:"

/** The icon of Read later's Saved Articles feed: a bookmark, drawn like the letter icons (Brief You). */
const val SAVED_ARTICLES_ICON = "icon:bookmark"

/** Emoji lighter than this (CIE lightness, 0-100) get a deep disc, the others a pale one (Brief You). */
private const val EMOJI_LIGHT_LIGHTNESS = 55f

@Composable
fun FeedIcon(
    modifier: Modifier = Modifier,
    feedName: String? = "",
    iconUrl: String?,
    size: Dp = 20.dp,
    placeholderIcon: ImageVector? = null,
) {
    val symbol = com.ay.briefyou.brief.feeds.SymbolIcons.of(iconUrl) // Brief You: a chosen Material icon
    if (iconUrl == SAVED_ARTICLES_ICON || symbol != null) { // Brief You: Saved Articles, or a chosen Material icon
        Box(
            modifier = modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary), // Brief You
            contentAlignment = Alignment.Center, // Brief You
        ) { // Brief You
            Icon( // Brief You
                imageVector = if (iconUrl == SAVED_ARTICLES_ICON) androidx.compose.material.icons.Icons.Rounded.Bookmark else symbol ?: androidx.compose.material.icons.Icons.Rounded.Bookmark, // Brief You: Saved Articles keeps its filled bookmark
                contentDescription = feedName, // Brief You
                tint = MaterialTheme.colorScheme.onPrimary, // Brief You
                modifier = Modifier.size(size * 0.6f), // Brief You
            ) // Brief You
        } // Brief You
    } else if (iconUrl != null && iconUrl.startsWith(EMOJI_PREFIX)) { // Brief You
        // On a circle in the feed's name colour (taken from the emoji itself), like the website
        // icons and the Material icons are round.
        val accent = com.ay.briefyou.brief.feeds.rememberFeedAccent(iconUrl) ?: MaterialTheme.colorScheme.primary
        // A disc that stands apart from the emoji itself: deep for a light emoji, pale for a dark or mid-tone
        // one, chosen from the emoji's own lightness (the accent can't tell: it is always light in the dark
        // theme and dark in the light theme). Tinted faintly with the accent.
        val emoji = iconUrl.removePrefix(EMOJI_PREFIX)
        val lightEmoji = androidx.compose.runtime.remember(emoji) { com.ay.briefyou.brief.feeds.FeedAccent.lightnessOfEmoji(emoji) >= EMOJI_LIGHT_LIGHTNESS }
        val disc =
            if (lightEmoji) accent.copy(alpha = 0.16f).compositeOver(Color(0xFF0F0D13))
            else accent.copy(alpha = 0.14f).compositeOver(Color.White)
        Box(
            modifier = modifier.size(size).clip(CircleShape).background(disc),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emoji,
                fontSize = (size.value * 0.58f).sp,
                lineHeight = (size.value * 0.68f).sp,
                maxLines = 1,
            )
        }
    } else if (iconUrl.isNullOrEmpty()) {
        if (placeholderIcon == null) {
            FontIcon(modifier, size, feedName ?: "")
        } else {
            ImageIcon(modifier, placeholderIcon, feedName ?: "")
        }
    }
    // e.g. image/gif;base64,R0lGODlh...
    else if (iconUrl.startsWith("image/") && iconUrl.contains(";base64,")) { // Brief You: no pattern built on every redraw
        Base64Image(
            modifier = modifier
                .size(size)
                .clip(CircleShape),
            base64Uri = iconUrl,
            onEmpty = { FontIcon(modifier, size, feedName ?: "") },
        )
    } else {
        // Brief You: decoded at the size it's shown (icons are often 512 px or more)
        val px = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
        BYAsyncImage(
            modifier = modifier
                .size(size)
                .clip(CircleShape),
            contentDescription = feedName ?: "",
            data = iconUrl,
            size = coil3.size.Size(px, px), // Brief You
            placeholder = null,
            imageLoader = com.ay.briefyou.brief.feeds.FeedIconLoader.get(androidx.compose.ui.platform.LocalContext.current), // Brief You: icons are kept in their own store
            fallback = { FontIcon(Modifier, size, feedName ?: "") }, // Brief You: the letter circle until the icon is there
        )
    }
}

@Composable
private fun ImageIcon(modifier: Modifier, placeholderIcon: ImageVector, feedName: String) {
    Icon(
        modifier = modifier,
        imageVector = placeholderIcon,
        contentDescription = feedName,
    )
}

@Composable
private fun FontIcon(modifier: Modifier, size: Dp, feedName: String) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = feedName.ifEmpty { " " }.first().toString(),
            style = MaterialTheme.typography.bodyMedium.merge(
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        )
    }
}
