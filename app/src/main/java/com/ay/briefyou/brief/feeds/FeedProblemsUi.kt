package com.ay.briefyou.brief.feeds

import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ay.briefyou.R
import com.ay.briefyou.brief.ui.Group
import com.ay.briefyou.brief.ui.ModalBottomSheet
import com.ay.briefyou.brief.ui.SheetShape
import com.ay.briefyou.brief.ui.SheetTitle
import com.ay.briefyou.brief.ui.groupShape
import com.ay.briefyou.brief.ui.rememberFullSheetState
import com.ay.briefyou.brief.ui.sheetMaxHeight
import com.ay.briefyou.brief.ui.sheetScrollFade
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.ui.component.FeedIcon
import kotlinx.coroutines.launch

private const val DAY_MS = 24 * 60 * 60 * 1000L

/** Why a feed could not be read, in plain words: "not found", with the code when [withCode] ("not found (404)"). */
@Composable
private fun reasonText(f: FeedFailures.Failure, withCode: Boolean): String {
    val label =
        stringResource(
            when (f.reason) {
                FeedFailures.Reason.NotFound -> R.string.feed_problem_not_found
                FeedFailures.Reason.Blocked -> R.string.feed_problem_blocked
                FeedFailures.Reason.LoginNeeded -> R.string.feed_problem_login
                FeedFailures.Reason.Timeout -> R.string.feed_problem_timeout
                FeedFailures.Reason.Unreachable -> R.string.feed_problem_unreachable
                FeedFailures.Reason.NotFeed -> R.string.feed_problem_not_feed
                FeedFailures.Reason.ServerError -> R.string.feed_problem_server
                FeedFailures.Reason.Other -> R.string.feed_problem_other
            }
        )
    return if (withCode && f.code > 0) "$label (${f.code})" else label
}

/** How long it has been failing: days when it is a day or more, else the number of syncs; the sheet gives both. */
@Composable
private fun spanText(f: FeedFailures.Failure, both: Boolean): String {
    val days = ((System.currentTimeMillis() - f.firstAt) / DAY_MS).toInt()
    val syncs = pluralStringResource(R.plurals.feed_problem_syncs, f.count, f.count)
    return when {
        days < 1 -> syncs
        both -> pluralStringResource(R.plurals.feed_problem_days, days, days) + ", " + syncs
        else -> pluralStringResource(R.plurals.feed_problem_days, days, days)
    }
}

/** The line under a feed's name on Home: "not found · 6 days". */
@Composable
fun feedProblemLine(f: FeedFailures.Failure): String = reasonText(f, withCode = false) + " · " + spanText(f, both = false)

/** The red circle with an exclamation mark that marks a feed or group with a problem. */
@Composable
fun FeedProblemIcon(size: androidx.compose.ui.unit.Dp = 14.dp, modifier: Modifier = Modifier) {
    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = modifier.size(size))
}

/**
 * "Feeds with problems": the feeds that keep failing, one connected list. A row opens to show what can
 * be done: try again, open the site, or the feed's own options (change the address, remove it).
 * [items] are the feeds still failing; the sheet closes by itself when the last one is fixed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedProblemsSheet(
    visible: Boolean,
    items: List<Pair<Feed, FeedFailures.Failure>>,
    syncing: Boolean,
    onRetryAll: () -> Unit,
    onRetryFeed: (Feed) -> Unit,
    onOptions: (Feed) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    LaunchedEffect(Unit) { if (items.isEmpty()) onDismiss() }
    val context = LocalContext.current
    val state = rememberFullSheetState()
    val scope = rememberCoroutineScope()
    // Slide down first, like a swipe does, then act.
    fun close(then: () -> Unit) {
        scope.launch { state.hide() }.invokeOnCompletion { then() }
    }
    var open by remember { mutableStateOf<String?>(null) }
    var retried by remember { mutableStateOf(setOf<String>()) }
    // A feed that works again doesn't vanish: its row says "Fixed" for a moment, then folds away; when the
    // last one is fixed the sheet slides down afterwards, like a swipe does.
    var rows by remember { mutableStateOf(items) }
    var fixedIds by remember { mutableStateOf(setOf<String>()) }
    var exiting by remember { mutableStateOf(setOf<String>()) }
    val latest by androidx.compose.runtime.rememberUpdatedState(items)
    LaunchedEffect(items) {
        val ids = items.map { it.first.id }.toSet()
        fixedIds = fixedIds.filter { it !in ids }.toSet() // failing again: no longer "Fixed"
        val kept = rows.map { r -> items.firstOrNull { it.first.id == r.first.id } ?: r }
        val added = items.filter { i -> rows.none { it.first.id == i.first.id } }
        val newRows = kept + added
        val newlyFixed = newRows.map { it.first.id }.filter { it !in ids && it !in fixedIds }
        rows = newRows
        if (newlyFixed.isEmpty()) return@LaunchedEffect
        fixedIds = fixedIds + newlyFixed
        // Not in this effect (it restarts when the list changes again): the fold-away must always finish.
        scope.launch {
            kotlinx.coroutines.delay(1000)
            if (latest.isEmpty()) {
                close { onDismiss() }
            } else {
                exiting = exiting + newlyFixed
                kotlinx.coroutines.delay(350)
                rows = rows.filter { it.first.id !in newlyFixed }
                fixedIds = fixedIds - newlyFixed.toSet()
                exiting = exiting - newlyFixed.toSet()
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = SheetShape,
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets.navigationBars },
    ) {
        Column(modifier = Modifier.sheetMaxHeight().padding(horizontal = 16.dp)) {
            val last = items.maxOfOrNull { it.second.lastAt } ?: System.currentTimeMillis()
            val ago = DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
            SheetTitle(
                stringResource(R.string.feed_problems_title),
                stringResource(R.string.feed_problems_hint, ago),
                icon = Icons.Outlined.ErrorOutline,
            )
            val scroll = rememberScrollState()
            Column(
                modifier = Modifier.weight(1f, fill = false).sheetScrollFade(scroll).verticalScroll(scroll).animateContentSize(),
            ) {
                rows.forEachIndexed { i, (feed, failure) ->
                    val expanded = open == feed.id && feed.id !in fixedIds
                    val fixed = feed.id in fixedIds
                    androidx.compose.animation.AnimatedVisibility(
                        visible = feed.id !in exiting,
                        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                    ) {
                    Surface(
                        onClick = { if (!fixed) open = if (expanded) null else feed.id },
                        shape = groupShape(i, rows.size),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().padding(top = if (i > 0) Group.Gap else 0.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 38.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        feed.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val trying = syncing && feed.id in retried && !fixed
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            when {
                                                fixed -> stringResource(R.string.feed_problem_fixed)
                                                trying -> stringResource(R.string.feed_problem_retrying)
                                                else -> reasonText(failure, withCode = true)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                fixed -> MaterialTheme.colorScheme.primary
                                                trying -> MaterialTheme.colorScheme.onSurfaceVariant
                                                else -> MaterialTheme.colorScheme.error
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (!trying && !fixed) {
                                            Text(
                                                " · " + spanText(failure, both = true),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    if (fixed) Icons.Rounded.Check else if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = if (fixed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            retried = retried + feed.id
                                            onRetryFeed(feed)
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                                    ) {
                                        Text(stringResource(R.string.feed_problem_retry), maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            // The site's front page, not the feed's address (that is the page that failed).
                                            runCatching {
                                                val u = Uri.parse(feed.url)
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("${u.scheme}://${u.host}")))
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                                    ) {
                                        Text(stringResource(R.string.feed_problem_open_site), maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = { close { onOptions(feed) } },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                                    ) {
                                        Text(stringResource(R.string.feed_problem_options), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(
                onClick = onRetryAll,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(stringResource(R.string.feed_problems_retry_all))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
