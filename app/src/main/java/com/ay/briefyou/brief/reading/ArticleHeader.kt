package com.ay.briefyou.brief.reading

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.unit.em
import com.ay.briefyou.ui.ext.formatAsString
import com.ay.briefyou.ui.ext.requiresBidi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import coil3.size.Precision
import coil3.size.Scale
import com.ay.briefyou.infrastructure.preference.LocalReadingImageRoundedCorners
import com.ay.briefyou.infrastructure.preference.LocalReadingTextHorizontalPadding
import com.ay.briefyou.ui.component.base.BYAsyncImage
import com.ay.briefyou.ui.component.base.SIZE_1000

/*
 * Brief You's additions to the top of the original article (Content.kt): a large picture above the
 * title, the actual reading time, and the title lined up with the article text.
 */

/** An article split for display: its leading picture (shown large), the rest, and its length. */
@Immutable
data class BriefArticle(val hero: String?, val body: String, val minutes: Int?)

/** [content] split into a large leading picture and the rest, with the actual reading time. */
@Composable
fun rememberBriefArticle(content: String): BriefArticle =
    // Usually ready already: prepared in the background while the article loaded.
    remember(content) { FeedContent.prepared(content) }

/**
 * Lines the title block up with the article text: the reading text padding setting, less the
 * 12 dp the title block has inside it.
 */
@Composable
fun Modifier.briefHeadlinePadding(): Modifier {
    val textPadding = LocalReadingTextHorizontalPadding.current
    return padding(horizontal = (textPadding - 12).coerceAtLeast(0).dp)
}

/** The article's leading picture, large above the title; tap to open it. */
@Composable
fun BriefArticleHero(
    url: String,
    title: String,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)?,
) {
    val corners = LocalReadingImageRoundedCorners.current
    BYAsyncImage(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp, bottom = 8.dp)
                .heightIn(max = 280.dp)
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(corners.dp.coerceAtLeast(16.dp)))
                .clickable { onImageClick?.invoke(url, title) },
        data = url,
        scale = Scale.FILL,
        precision = Precision.INEXACT,
        size = SIZE_1000,
        contentScale = ContentScale.Crop,
        contentDescription = title,
        pulseWhileLoading = true, // Brief You: breathes while the picture loads
        failed = { retry -> com.ay.briefyou.brief.ui.PictureFailed(retry) },
    )
}

/**
 * The article's feed, date and reading time as small rounded chips above the title (in place of
 * the original plain date and feed lines), lined up like the title.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun BriefMetadataChips(
    feedName: String,
    readingMinutes: Int?,
    titleAlign: androidx.compose.ui.text.style.TextAlign,
    feedIconUrl: String? = null,
) {
    val readingLabel =
        readingMinutes?.let {
            androidx.compose.ui.res.stringResource(com.ay.briefyou.R.string.reading_time_short, it)
        }
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            androidx.compose.foundation.layout.Arrangement.spacedBy(
                6.dp,
                when (titleAlign) {
                    androidx.compose.ui.text.style.TextAlign.Center ->
                        androidx.compose.ui.Alignment.CenterHorizontally
                    androidx.compose.ui.text.style.TextAlign.End,
                    androidx.compose.ui.text.style.TextAlign.Right -> androidx.compose.ui.Alignment.End
                    else -> androidx.compose.ui.Alignment.Start
                },
            ),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
    ) {
        if (feedName.isNotBlank()) {
            HeaderChip(
                text = feedName,
                container = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
                content = androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
                leading = feedIconUrl?.let { url -> { com.ay.briefyou.ui.component.FeedIcon(feedName = feedName, iconUrl = url, size = 16.dp) } },
            )
        }
        readingLabel?.let { HeaderChip(text = it, boldNumber = readingMinutes.toString()) }
        // The article's comments, when its feed links to them: opened like other links.
        com.ay.briefyou.brief.player.LocalArticleExtras.current?.comments?.let { com.ay.briefyou.brief.media.WebUrl.of(it) }?.let { comments ->
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            HeaderChip(
                text = androidx.compose.ui.res.stringResource(com.ay.briefyou.R.string.article_comments),
                icon = androidx.compose.material.icons.Icons.Outlined.Forum,
                onClick = { runCatching { uriHandler.openUri(comments) } },
            )
        }
    }
    androidx.compose.foundation.layout.Spacer(
        modifier = Modifier.padding(top = 10.dp)
    )
}

/** A small rounded label in the header (feed, date, reading time, comments). */
@Composable
internal fun HeaderChip(
    text: String,
    container: androidx.compose.ui.graphics.Color =
        androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
    content: androidx.compose.ui.graphics.Color =
        androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null,
    /** A small picture before the text (the feed's icon). */
    leading: (@Composable () -> Unit)? = null,
    /** This part of [text] is set bold (the number in "5 min", as Home's counts). */
    boldNumber: String? = null,
) {
    val label: @Composable () -> Unit = {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
        ) {
            leading?.invoke()
            icon?.let {
                androidx.compose.material3.Icon(it, null, modifier = Modifier.size(14.dp))
            }
            androidx.compose.material3.Text(
                text =
                    androidx.compose.ui.text.buildAnnotatedString {
                        val at = if (boldNumber != null) text.indexOf(boldNumber) else -1
                        append(text)
                        if (at >= 0) addStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), at, at + boldNumber!!.length)
                    },
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        // Not the Surface(onClick) overload: it pads itself out to a 48 dp touch target, which made this chip
        // taller than the others and put it lower in the row.
        androidx.compose.material3.Surface(
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(50),
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
            content = label,
        )
    } else {
        androidx.compose.material3.Surface(
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(50),
            content = label,
        )
    }
}

/**
 * The day and time above the chips, in the list's day-label style (tracked caps, primary): "YESTERDAY · 22:58",
 * with a small star after it when the article is starred. Follows the title's alignment.
 */
@Composable
fun BriefDateLine(
    publishedDate: java.util.Date,
    titleAlign: androidx.compose.ui.text.style.TextAlign,
    starred: Boolean,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val line =
        androidx.compose.runtime.remember(publishedDate) {
            (publishedDate.formatAsString(context) + " · " + publishedDate.formatAsString(context, onlyHourMinute = true))
        }.uppercase()
    val bidi = line.requiresBidi()
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement =
            androidx.compose.foundation.layout.Arrangement.spacedBy(
                6.dp,
                when (titleAlign) {
                    androidx.compose.ui.text.style.TextAlign.Center -> androidx.compose.ui.Alignment.CenterHorizontally
                    androidx.compose.ui.text.style.TextAlign.End, androidx.compose.ui.text.style.TextAlign.Right -> androidx.compose.ui.Alignment.End
                    else -> androidx.compose.ui.Alignment.Start
                },
            ),
    ) {
        androidx.compose.material3.Text(
            text = line,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            style =
                androidx.compose.material3.MaterialTheme.typography.labelMedium.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    letterSpacing = if (bidi) androidx.compose.ui.unit.TextUnit.Unspecified else 0.12.em,
                ),
        )
        if (starred) {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Rounded.Star,
                contentDescription = null,
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}
