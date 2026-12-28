package com.ay.briefyou.brief.feeds

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ay.briefyou.R
import com.rometools.rome.feed.synd.SyndFeed
import org.jsoup.Jsoup
import kotlin.math.roundToInt

private data class PreviewItem(val title: String, val time: Long?)

/**
 * Before subscribing: a "Latest" row saying about how often the feed posts, closed at first; it opens
 * to the three newest headlines. Nothing is shown for a feed with no items.
 */
@Composable
fun FeedPreview(feed: SyndFeed, key: String) {
    val items =
        remember(feed) {
            feed.entries.map { entry ->
                PreviewItem(
                    title = Jsoup.parse(entry.title.orEmpty()).text(),
                    time = (entry.publishedDate ?: entry.updatedDate)?.time,
                )
            }
        }
    val latest = remember(items) { items.filter { it.title.isNotBlank() }.sortedByDescending { it.time ?: 0L }.take(3) }
    if (latest.isEmpty()) return
    var open by rememberSaveable(key) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "preview arrow")
    val scheme = MaterialTheme.colorScheme

    Spacer(Modifier.height(14.dp))
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(
                        if (open) RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                        else RoundedCornerShape(24.dp)
                    )
                    .background(scheme.surfaceContainerHighest)
                    .clickable { open = !open }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.feed_preview_latest), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.width(6.dp))
            Text(
                text = postingRate(items.mapNotNull { it.time })?.let { "\u00B7 $it" }.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.rotate(turn), tint = scheme.onSurface)
        }
        AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                latest.forEachIndexed { index, item ->
                    val bottom = if (index == latest.lastIndex) 24.dp else 6.dp
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = bottom, bottomEnd = bottom))
                            .background(scheme.surfaceContainerHighest)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        item.time?.let {
                            Text(
                                text = DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** "about 12 a day", from the dates of the items the feed lists; null when there are too few to tell. */
@Composable
private fun postingRate(times: List<Long>): String? {
    if (times.size < 3) return null
    val span = times.max() - times.min()
    if (span <= 0L) return null
    val perDay = (times.size - 1) * DateUtils.DAY_IN_MILLIS.toDouble() / span
    val (plural, count) =
        when {
            perDay >= 1 -> R.plurals.feed_preview_per_day to perDay.roundToInt()
            perDay * 7 >= 1 -> R.plurals.feed_preview_per_week to (perDay * 7).roundToInt()
            perDay * 30 >= 1 -> R.plurals.feed_preview_per_month to (perDay * 30).roundToInt()
            else -> return stringResource(R.string.feed_preview_rarely)
        }
    return pluralStringResource(plural, count, count)
}
