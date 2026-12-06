@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.ay.briefyou.brief.stats

import com.ay.briefyou.brief.ui.DialogConfirmButton

import com.ay.briefyou.infrastructure.preference.isOn
import com.ay.briefyou.brief.ui.rememberPressFeel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.YearMonth
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ay.briefyou.R
import com.ay.briefyou.brief.feeds.rememberFeedAccent
import com.ay.briefyou.brief.ui.GoogleSansWideFontFamily
import com.ay.briefyou.brief.ui.StatTile
import com.ay.briefyou.brief.ui.LocalBackStack
import com.ay.briefyou.domain.repository.FeedDao
import com.ay.briefyou.domain.service.AccountService
import com.ay.briefyou.ui.component.FeedIcon
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYDialog
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.page.nav3.key.Route
import com.ay.briefyou.ui.page.settings.SelectableSettingGroupItem
import com.ay.briefyou.ui.theme.palette.onLight

/** Reading stats in the Settings list. The original SettingsPage shows it with a single line. */
@Composable
fun ReadingStatsSettingsItem(tileIndex: Int? = null, tone: com.ay.briefyou.brief.ui.SettingTone? = null, desc: String? = null) {
    val backStack = LocalBackStack.current
    SelectableSettingGroupItem(
        title = stringResource(R.string.stats_title),
        desc = desc ?: stringResource(R.string.stats_settings_desc),
        icon = Icons.Outlined.Insights,
        tileIndex = tileIndex,
        tone = tone,
        onClick = {
            // The app's back stack (see BriefNavigationHost).
            @Suppress("UNCHECKED_CAST")
            (backStack as? MutableList<Any>)?.add(Route.ReadingStats)
        },
    )
}

/**
 * Reading stats, Material 3 Expressive: a hero card with this week's reading time and a wavy ring
 * for the days you read; three tiles (minutes, articles, streak), one of which the weekly chart
 * shows; the feeds you read most as ranked cards; and all-time numbers as tonal tiles. Kept on
 * the phone only.
 */
@Composable
fun ReadingStatsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        ReadingStats.load(context)
        ReadingStats.loadRecap(context)
    }
    val data = ReadingStats.data
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    // Which stat the weekly chart shows: tap a tile to choose (it turns tertiary, like the bars).
    var chartStat by rememberSaveable { mutableStateOf(ChartStat.Minutes) }

    val today = LocalDate.now()
    // This week, Monday to Sunday (days still to come stay empty).
    val week =
        remember(today) {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            (0..6).map { monday.plusDays(it.toLong()) }
        }
    val weekDays = week.map { data.days[it.toString()] ?: StatsDay() }
    val weekMinutes = weekDays.sumOf { it.seconds } / 60
    val weekArticles = weekDays.sumOf { it.articles }
    val daysRead = weekDays.count { it.articles > 0 }
    val lastWeekMinutes = week.sumOf { (data.days[it.minusDays(7).toString()] ?: StatsDay()).seconds } / 60
    val streak = remember(data) { streakDays(data, today) }
    val month = YearMonth.from(today)
    val thisMonth = remember(data, month) { monthTotals(data, month) }
    // Brief You: the same days of last month ("vs Nov 1–6"), not the whole of it.
    val dayNow = today.dayOfMonth
    val lastMonth = remember(data, month) { monthTotals(data, month.minusMonths(1), dayNow) }
    val lastMonthShort = month.minusMonths(1).month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    val lastMonthName = if (dayNow <= 1) "$lastMonthShort 1" else "$lastMonthShort 1\u2013$dayNow"
    val topFeeds = remember(data) { data.feeds.entries.sortedByDescending { it.value }.take(5) }
    // The feeds' current icons (stats keep feed names; the icons are looked up when shown).
    val feedIcons by
        produceState(emptyMap<String, String?>(), topFeeds) {
            value =
                withContext(Dispatchers.IO) {
                    runCatching {
                            val deps =
                                EntryPointAccessors.fromApplication(
                                    context.applicationContext,
                                    StatsDependencies::class.java,
                                )
                            deps.feedDao()
                                .queryAll(deps.accountService().getCurrentAccountId())
                                .associate { it.name to it.icon }
                        }
                        .getOrDefault(emptyMap())
                }
        }
    val chartValues =
        remember(data, chartStat, week) {
            week.map { day ->
                when (chartStat) {
                    ChartStat.Minutes -> (data.days[day.toString()]?.seconds ?: 0) / 60
                    ChartStat.Articles -> (data.days[day.toString()]?.articles ?: 0).toLong()
                    ChartStat.Streak -> streakOn(data, day).toLong()
                }
            }
        }

    // The settings pages' common scaffold, so this page looks like the others.
    BYScaffold(
        containerColor =
            MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LazyColumn {
                item {
                    DisplayText(text = stringResource(R.string.stats_title), desc = "")
                    Spacer(Modifier.height(8.dp))
                    // Last month's recap, for the first week of a month.
                    RecapAtTop()
                    HeroCard(minutes = weekMinutes, lastWeekMinutes = lastWeekMinutes, read = weekDays.map { it.articles > 0 })
                    Spacer(Modifier.height(12.dp))
                    // All three as tall as the tallest (a label may take two lines).
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            icon = Icons.Outlined.Schedule,
                            value = weekMinutes.toString(),
                            label = stringResource(R.string.stats_minutes_week),
                            selected = chartStat == ChartStat.Minutes,
                            onClick = { chartStat = ChartStat.Minutes },
                        )
                        StatTile(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            icon = Icons.AutoMirrored.Outlined.Article,
                            value = weekArticles.toString(),
                            label = stringResource(R.string.stats_articles_week),
                            selected = chartStat == ChartStat.Articles,
                            onClick = { chartStat = ChartStat.Articles },
                        )
                        StatTile(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            icon = Icons.Outlined.LocalFireDepartment,
                            value = streak.toString(),
                            label = stringResource(R.string.stats_streak),
                            selected = chartStat == ChartStat.Streak,
                            onClick = { chartStat = ChartStat.Streak },
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text =
                            stringResource(
                                when (chartStat) {
                                    ChartStat.Minutes -> R.string.stats_this_week
                                    ChartStat.Articles -> R.string.stats_this_week_articles
                                    ChartStat.Streak -> R.string.stats_this_week_streak
                                }
                            ),
                    )
                    WeekChart(week = week, today = today, values = chartValues)
                    Spacer(Modifier.height(28.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.stats_top_feeds),
                    )
                    if (topFeeds.isEmpty()) {
                        Text(
                            text = stringResource(R.string.stats_nothing_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    } else {
                        val most = topFeeds.first().value.coerceAtLeast(1)
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            topFeeds.forEachIndexed { i, (name, count) ->
                                FeedCard(
                                    rank = i + 1,
                                    name = name,
                                    iconUrl = feedIcons[name],
                                    count = count,
                                    fraction = count.toFloat() / most,
                                    shape = connectedShape(i, topFeeds.size),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text =
                            stringResource(
                                R.string.stats_this_month,
                                month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()),
                            ),
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SmallTile(
                                Modifier.weight(1f).fillMaxHeight(),
                                Icons.Outlined.Schedule,
                                thisMonth.minutes.toString(),
                                stringResource(R.string.stats_tile_minutes),
                                compareToLast(thisMonth.minutes, lastMonth.minutes, lastMonthName),
                            )
                            SmallTile(
                                Modifier.weight(1f).fillMaxHeight(),
                                Icons.AutoMirrored.Outlined.Article,
                                thisMonth.articles.toString(),
                                stringResource(R.string.stats_tile_articles),
                                compareToLast(thisMonth.articles, lastMonth.articles, lastMonthName),
                            )
                        }
                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SmallTile(
                                Modifier.weight(1f).fillMaxHeight(),
                                Icons.Outlined.DoneAll,
                                thisMonth.inboxZero.toString(),
                                stringResource(R.string.stats_tile_inbox_zero),
                                compareToLast(thisMonth.inboxZero, lastMonth.inboxZero, lastMonthName),
                            )
                            SmallTile(
                                Modifier.weight(1f).fillMaxHeight(),
                                Icons.Outlined.Style,
                                thisMonth.triaged.toString(),
                                stringResource(R.string.stats_tile_triage),
                                compareToLast(thisMonth.triaged, lastMonth.triaged, lastMonthName),
                            )
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    PastMonths(data)
                    // Counting on or off (what is kept stays; Reset below clears it).
                    val collecting = com.ay.briefyou.infrastructure.preference.BriefSwitch.CollectStats.isOn()
                    val collectScope = androidx.compose.runtime.rememberCoroutineScope()
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clickable {
                                    com.ay.briefyou.infrastructure.preference.BriefSwitch.CollectStats.put(context, collectScope, !collecting)
                                }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 16.dp)) {
                            Text(
                                text = stringResource(R.string.collect_stats),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.collect_stats_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = collecting,
                            onCheckedChange = {
                                com.ay.briefyou.infrastructure.preference.BriefSwitch.CollectStats.put(context, collectScope, it)
                            },
                        )
                    }
                    // Last month's recap on home too (the first week of a month).
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clickable { ReadingStats.setRecapOnHome(context, !ReadingStats.recapOnHome) }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 16.dp)) {
                            Text(
                                text = stringResource(R.string.recap_on_home),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.recap_on_home_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = ReadingStats.recapOnHome,
                            onCheckedChange = { ReadingStats.setRecapOnHome(context, it) },
                        )
                    }
                    Text(
                        text = stringResource(R.string.stats_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    com.ay.briefyou.brief.ui.DangerPill(
                        text = stringResource(R.string.stats_reset),
                        onClick = { confirmReset = true },
                    )
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    BYDialog(
        visible = confirmReset,
        danger = true,
        title = { Text(stringResource(R.string.stats_reset)) },
        text = { Text(stringResource(R.string.stats_reset_confirm)) },
        confirmButton = {
            DialogConfirmButton(
                onClick = {
                    ReadingStats.reset(context)
                    confirmReset = false
                }
            ) {
                Text(stringResource(R.string.stats_reset_action))
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) }
        },
        onDismissRequest = { confirmReset = false },
    )
}

/** For looking up the feeds' icons. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface StatsDependencies {
    fun feedDao(): FeedDao

    fun accountService(): AccountService
}

/** What the weekly chart shows. */
private enum class ChartStat {
    Minutes,
    Articles,
    Streak,
}

/** Days in a row with an article opened, up to today (or yesterday, if nothing yet today). */
private fun streakDays(data: ReadingStatsData, today: LocalDate): Int {
    val read = (data.days[today.toString()]?.articles ?: 0) > 0
    return streakOn(data, if (read) today else today.minusDays(1))
}

/** The streak on [day]: days in a row with an article opened, ending that day (0 if none). */
private fun streakOn(data: ReadingStatsData, day: LocalDate): Int {
    var d = day
    var count = 0
    while ((data.days[d.toString()]?.articles ?: 0) > 0) {
        count++
        d = d.minusDays(1)
    }
    return count
}

/** Rounded at the outer ends only, so the cards read as one connected group. */
private fun connectedShape(index: Int, count: Int): RoundedCornerShape =
    com.ay.briefyou.brief.ui.groupShape(index, count)

/**
 * This week at a glance: the reading time in large wide type, and a wavy ring filling with the
 * days you read (an Expressive shape in the middle, like a badge).
 */
@Composable
private fun HeroCard(minutes: Long, lastWeekMinutes: Long, read: List<Boolean>) {
    val daysRead = read.count { it }
    val grow = remember { Animatable(0f) }
    LaunchedEffect(daysRead) { grow.animateTo(1f) }
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_this_week_label),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.3.sp),
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = minutes.toString(),
                        style =
                            MaterialTheme.typography.displayLarge.copy(
                                fontFamily = GoogleSansWideFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 64.sp,
                                lineHeight = 64.sp,
                            ),
                    )
                    Text(
                        text = stringResource(R.string.stats_unit_min),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                    )
                }
                // A pill comparing with last week (nothing when last week has nothing to compare).
                if (lastWeekMinutes > 0) {
                    val diff = minutes - lastWeekMinutes
                    Text(
                        text =
                            when {
                                diff > 0 -> stringResource(R.string.stats_week_more, diff)
                                diff < 0 -> stringResource(R.string.stats_week_less, -diff)
                                else -> stringResource(R.string.stats_week_same)
                            },
                        style = MaterialTheme.typography.labelMedium,
                        modifier =
                            Modifier.padding(top = 8.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
            // The ring is split into seven weekday segments; the days you read are solid.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(104.dp)) {
                    val stroke = 9.dp.toPx()
                    val gap = 10f
                    val sweep = 360f / 7 - gap
                    val inset = stroke / 2
                    for (i in 0 until 7) {
                        drawArc(
                            color = if (read.getOrElse(i) { false }) primary else primary.copy(alpha = 0.18f),
                            startAngle = -90f + i * 360f / 7 + gap / 2,
                            sweepAngle = sweep * grow.value,
                            useCenter = false,
                            topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        )
                    }
                }
                Box(
                    modifier =
                        Modifier.size(62.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$daysRead/7",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = stringResource(R.string.stats_days),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The chosen stat on each of the last seven days, as pill-shaped tertiary bars that grow in when
 * the page opens and change smoothly when you pick another stat. Today's value sits in an
 * Expressive shape on top of its bar.
 */
@Composable
private fun WeekChart(week: List<LocalDate>, today: LocalDate, values: List<Long>) {
    val most = values.maxOf { it }.coerceAtLeast(1)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(208.dp).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            week.forEachIndexed { i, date ->
                val value = values[i]
                val isToday = date == today
                val isFuture = date.isAfter(today)
                val target = (value.toFloat() / most).coerceIn(0.06f, 1f)
                val fraction by animateFloatAsState(target, label = "bar")
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    // Every day gets the same slot for its number, centred: today's cookie and the
                    // other numbers sit on one line, and all bars below share the same height scale.
                    Box(modifier = Modifier.height(34.dp), contentAlignment = Alignment.Center) {
                        if (isToday) {
                            Box(
                                modifier =
                                    Modifier.size(34.dp)
                                        .clip(MaterialShapes.Cookie7Sided.toShape())
                                        .background(MaterialTheme.colorScheme.tertiary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = value.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Text(
                                text = if (value > 0) value.toString() else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier.weight(1f).width(26.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .fillMaxHeight((fraction * grow.value).coerceAtLeast(0.06f))
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isToday -> MaterialTheme.colorScheme.tertiary
                                            // Days still to come: just a faint stub.
                                            isFuture -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                            else -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                        }
                                    )
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color =
                            if (isToday) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * One of the feeds you read most: its rank, icon and name, how many of its articles you opened,
 * and a thick rounded bar in the feed's own colour (from its icon), relative to the top feed.
 */
@Composable
private fun FeedCard(
    rank: Int,
    name: String,
    iconUrl: String?,
    count: Int,
    fraction: Float,
    shape: RoundedCornerShape,
) {
    val accent = rememberFeedAccent(iconUrl) ?: MaterialTheme.colorScheme.primary
    val fill by animateFloatAsState(fraction.coerceIn(0.04f, 1f), label = "feedBar")
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier.size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (rank == 1) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.secondaryContainer
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = rank.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color =
                            if (rank == 1) MaterialTheme.colorScheme.onTertiary
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                FeedIcon(feedName = name, iconUrl = iconUrl, size = 24.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier =
                        Modifier.fillMaxWidth(fill).height(12.dp).clip(CircleShape).background(accent)
                )
            }
        }
    }
}

/** A small tonal tile for this month's numbers, with last month's for comparison. */
@Composable
private fun SmallTile(
    modifier: Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    compare: String?,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier.size(40.dp)
                        .clip(MaterialShapes.Cookie4Sided.toShape())
                        .background(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (compare != null) {
                    Text(
                        text = compare,
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalContentColor.current.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A month's totals. */
private data class MonthTotals(val minutes: Long, val articles: Int, val inboxZero: Int, val triaged: Int)

private fun monthTotals(data: ReadingStatsData, month: YearMonth, upToDay: Int = 31): MonthTotals {
    val prefix = "$month-" // days are ISO dates: "2026-10-18"
    val days = data.days.filter { (k, _) -> k.startsWith(prefix) && (k.takeLast(2).toIntOrNull() ?: 0) <= upToDay }.values
    return MonthTotals(
        minutes = days.sumOf { it.seconds } / 60,
        articles = days.sumOf { it.articles },
        inboxZero = days.sumOf { it.inboxZero },
        triaged = days.sumOf { it.triaged },
    )
}

/** "+40 vs Sep", "−5 vs Sep" or "Same as Sep"; nothing when last month has nothing to compare. */
@Composable
private fun compareToLast(now: Number, last: Number, lastMonthName: String): String? {
    val a = now.toLong()
    val b = last.toLong()
    if (b == 0L) return null
    val diff = a - b
    return when {
        diff == 0L -> stringResource(R.string.stats_same_as_last_month, lastMonthName)
        else ->
            stringResource(
                R.string.stats_vs_last_month,
                if (diff > 0) "+$diff" else "\u2212${-diff}",
                lastMonthName,
            )
    }
}
