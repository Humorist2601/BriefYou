package com.ay.briefyou.brief.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ay.briefyou.R
import com.ay.briefyou.brief.feeds.rememberFeedAccent
import com.ay.briefyou.brief.ui.LiterataFontFamily
import com.ay.briefyou.infrastructure.preference.LocalReadingTheme
import com.ay.briefyou.infrastructure.preference.ReadingThemePreference
import com.ay.briefyou.ui.component.FeedIcon
import com.ay.briefyou.ui.ext.extractDomain
import com.ay.briefyou.ui.ext.formatAsString
import java.text.DateFormat
import java.util.Date

/*
 * The Newspaper look of the reading page (the default): a flag with the feed and the date between
 * rules, a serif headline, a standfirst when the article really has one, a byline strip, and at
 * the end a ■ mark. The body text is Literata, justified, with a drop cap (see
 * brief/webview/NewspaperText.kt). Colours: the page's own accent everywhere, except the feed
 * name, which has the feed's accent as in the article list.
 */

@Composable fun isNewspaperLook(): Boolean = LocalReadingTheme.current is ReadingThemePreference.Newspaper

private val TAGS = Regex("<[^>]*>")
private val SPACES = Regex("\\s+")

private fun plain(html: String, max: Int): String =
    TAGS.replace(html.take(max * 4), " ").replace("&nbsp;", " ").replace(SPACES, " ").trim().take(max)

/**
 * A short summary that differs from the body's opening, or null: only a real standfirst is shown,
 * never the first sentences of the text again.
 */
fun newspaperStandfirst(summary: String?, bodyHtml: String): String? {
    val s = summary?.replace(SPACES, " ")?.trim().orEmpty()
    if (s.length !in 30..240) return null
    val opening = plain(bodyHtml, 400).lowercase()
    val head = s.lowercase().take(40)
    if (opening.startsWith(head) || opening.contains(head)) return null
    return s
}

/** The Newspaper header: flag, double rule, headline, standfirst, byline strip, lead photo. */
@Composable
fun NewspaperHeader(
    feedName: String,
    feedIcon: String?,
    title: String,
    author: String?,
    date: Date,
    minutes: Int?,
    standfirst: String?,
    heroUrl: String?,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onSurface
    val rule = ink.copy(alpha = 0.85f)
    val hair = MaterialTheme.colorScheme.outlineVariant
    val feedAccent = rememberFeedAccent(feedIcon) ?: MaterialTheme.colorScheme.primary
    val day = remember(date) { date.formatAsString(context).uppercase() }
    val time = remember(date) { DateFormat.getTimeInstance(DateFormat.SHORT).format(date) }
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        // The flag.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FeedIcon(feedName = feedName, iconUrl = feedIcon, size = 20.dp)
            Text(
                text = feedName,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = feedAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = day,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.12.em, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(rule))
        Spacer(Modifier.height(3.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(rule))
        Spacer(Modifier.height(16.dp))
        // The headline.
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            color = ink,
            textAlign = TextAlign.Start,
            style =
                MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = LiterataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (title.length > 70) 28.sp else 34.sp,
                    lineHeight = if (title.length > 70) 34.sp else 40.sp,
                ),
        )
        if (standfirst != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = standfirst,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style =
                    MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LiterataFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                    ),
            )
        }
        Spacer(Modifier.height(16.dp))
        // The byline strip, between two hairlines.
        Box(Modifier.fillMaxWidth().height(1.dp).background(hair))
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val parts =
                listOfNotNull(
                    author?.takeIf { it.isNotBlank() }?.let { "By $it" },
                    time,
                    minutes?.let { stringResource(R.string.reading_time_short, it) },
                )
            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            com.ay.briefyou.brief.player.LocalArticleExtras.current?.comments
                ?.let { com.ay.briefyou.brief.media.WebUrl.of(it) }
                ?.let { comments ->
                    val uriHandler = LocalUriHandler.current
                    HeaderChip(
                        text = stringResource(R.string.article_comments),
                        icon = Icons.Outlined.Forum,
                        onClick = { runCatching { uriHandler.openUri(comments) } },
                    )
                }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(hair))
        }
        // The lead photo has its own 12 dp sides, like the other looks.
        heroUrl?.let { BriefArticleHero(it, title, onImageClick) }
    }
}

/** The end of the story: a ■ between two hairlines. */
@Composable
fun NewspaperEndMark(modifier: Modifier = Modifier) {
    val hair = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(hair))
        Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary))
        Box(Modifier.weight(1f).height(1.dp).background(hair))
    }
}

/** "Read the original on <site>": opens the article's own page (all looks). */
@Composable
fun ReadOriginalRow(link: String?, modifier: Modifier = Modifier) {
    if (link.isNullOrBlank()) return
    val uriHandler = LocalUriHandler.current
    val site = remember(link) { link.extractDomain()?.removePrefix("www.") ?: link }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                .clickable { runCatching { uriHandler.openUri(link) } }
                .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Read the original on $site",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
    }
}
