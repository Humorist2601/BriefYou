package com.ay.briefyou.ui.page.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding // Brief You
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome // Brief You
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.outlined.Search
import com.ay.briefyou.ui.page.nav3.key.Route
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.preference.LocalNewVersionNumber
import com.ay.briefyou.infrastructure.preference.LocalSkipVersionNumber
import com.ay.briefyou.infrastructure.preference.toDisplayName
import com.ay.briefyou.ui.component.base.Banner
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.ext.getCurrentVersion
import com.ay.briefyou.ui.page.settings.tips.UpdateDialog
import com.ay.briefyou.ui.page.settings.tips.UpdateViewModel
import com.ay.briefyou.ui.theme.palette.onLight
import java.util.Locale
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Text
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.NotificationManagerCompat
import com.ay.briefyou.brief.ai.AiSettingsViewModel
import com.ay.briefyou.brief.ai.ModelState
import com.ay.briefyou.brief.ui.SettingGroup
import com.ay.briefyou.brief.ui.SettingTone
import com.ay.briefyou.brief.ui.StateChip
import com.ay.briefyou.infrastructure.preference.LocalDarkTheme
import com.ay.briefyou.infrastructure.preference.LocalThemeIndex
import com.ay.briefyou.ui.component.base.Subtitle

@Suppress("UNCHECKED_CAST")
@Composable
fun SettingsPage(
    updateViewModel: UpdateViewModel = hiltViewModel(),
    aiViewModel: AiSettingsViewModel = hiltViewModel(), // Brief You: the AI model's state for the page's line
    liveViewModel: SettingsLiveViewModel = hiltViewModel(), // Brief You: the numbers for the live lines
    onBack: () -> Unit,
    navigateToAccounts: () -> Unit,
    navigateToColorAndStyle: () -> Unit,
    navigateToInteraction: () -> Unit,
    navigateToFeedSettings: () -> Unit = {}, // Brief You
    navigateToBackupAndStorage: () -> Unit = {}, // Brief You
    navigateToAiModel: () -> Unit, // Brief You
    navigateToFilters: () -> Unit,
    navigateToTroubleshooting: () -> Unit,
    navigateToTipsAndSupport: () -> Unit,
) {
    val context = LocalContext.current
    val newVersion = LocalNewVersionNumber.current
    val skipVersion = LocalSkipVersionNumber.current
    val currentVersion by remember { mutableStateOf(context.getCurrentVersion()) }
    val updateAvailable = newVersion.whetherNeedUpdate(currentVersion, skipVersion)
    val modelState by aiViewModel.modelState.collectAsStateWithLifecycle()
    val modelMissing = modelState is ModelState.Missing || modelState is ModelState.ImportFailed
    val notificationsBlocked = !NotificationManagerCompat.from(context).areNotificationsEnabled()
    val darkTheme = LocalDarkTheme.current
    val themeIndex = LocalThemeIndex.current
    val colorLine =
        stringResource(if (themeIndex == 0) R.string.settings_line_wallpaper else R.string.settings_line_basic) +
            " \u00B7 " +
            stringResource(
                when (darkTheme) {
                    com.ay.briefyou.infrastructure.preference.DarkThemePreference.UseDeviceTheme -> R.string.settings_line_dark_device
                    com.ay.briefyou.infrastructure.preference.DarkThemePreference.ON -> R.string.settings_line_dark_on
                    com.ay.briefyou.infrastructure.preference.DarkThemePreference.OFF -> R.string.settings_line_dark_off
                }
            )

    val counts by liveViewModel.feedCounts.collectAsStateWithLifecycle()
    val accountCount by liveViewModel.accountCount.collectAsStateWithLifecycle()
    val muted by liveViewModel.filters.mutedKeywords.collectAsStateWithLifecycle()
    val hideDupes by liveViewModel.filters.hideDuplicates.collectAsStateWithLifecycle()
    val statsData = com.ay.briefyou.brief.stats.ReadingStats.data
    LaunchedEffect(Unit) { com.ay.briefyou.brief.stats.ReadingStats.load(context) }
    val weekMinutes = run {
        val today = java.time.LocalDate.now()
        val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        (0..6).sumOf { statsData.days[monday.plusDays(it.toLong()).toString()]?.seconds ?: 0L } / 60
    }
    val initialPage = com.ay.briefyou.infrastructure.preference.LocalInitialPage.current
    val swipeStart = com.ay.briefyou.infrastructure.preference.LocalArticleListSwipeStartAction.current
    val swipeEnd = com.ay.briefyou.infrastructure.preference.LocalArticleListSwipeEndAction.current
    var syncErrors by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { syncErrors = liveViewModel.syncErrorCount() }
    val lastBackup = remember { com.ay.briefyou.brief.backup.AutoBackup.last(context) }
    val backupLine = lastBackup?.let {
        stringResource(
            R.string.settings_line_backup_last,
            android.text.format.DateUtils.getRelativeTimeSpanString(it.first, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString(),
        )
    } ?: stringResource(R.string.backup_and_storage_desc)
    val troubleLine = if (syncErrors > 0) stringResource(R.string.settings_line_sync_errors, syncErrors) else stringResource(R.string.troubleshooting_desc)
    val usageLine = initialPage.toDesc(context) + " \u00B7 " + swipeStart.desc + " / " + swipeEnd.desc
    val feedsLine = if (notificationsBlocked) stringResource(R.string.feed_settings_blocked)
        else stringResource(R.string.settings_line_feeds, counts.notify, counts.browser)
    val filtersLine = stringResource(R.string.settings_line_filters, muted.size) + " \u00B7 " +
        stringResource(if (hideDupes) R.string.settings_line_dupes_hidden else R.string.settings_line_dupes_off)
    val statsLine = stringResource(R.string.settings_line_stats, weekMinutes)
    val accountsLine = androidx.compose.ui.res.pluralStringResource(R.plurals.settings_line_accounts, accountCount, accountCount)

    // Brief You: search over the settings (a maintained list; each hit opens the page it lives on).
    val backStack = com.ay.briefyou.brief.ui.LocalBackStack.current
    var searching by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val hits = remember {
        listOf(
            SettingHit(R.string.filters_settings, R.string.settings, Route.Filters),
            SettingHit(R.string.ai_settings, R.string.settings, Route.AiModel),
            SettingHit(R.string.feed_settings, R.string.settings, Route.Notifications),
            SettingHit(R.string.stats_title, R.string.settings, Route.ReadingStats),
            SettingHit(R.string.accounts, R.string.settings, Route.Accounts),
            SettingHit(R.string.backup_and_storage, R.string.settings, Route.BackupAndStorage),
            SettingHit(R.string.troubleshooting, R.string.settings, Route.Troubleshooting),
            SettingHit(R.string.tips_and_support, R.string.settings, Route.TipsAndSupport),
            SettingHit(R.string.color_and_style, R.string.settings, Route.ColorAndStyle),
            SettingHit(R.string.interaction, R.string.settings, Route.Interaction),
            SettingHit(R.string.dark_theme, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.black_dark_theme, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.app_font, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.wallpaper_colors, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.basic_colors, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.lists_page, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.reading_page, R.string.color_and_style, Route.ColorAndStyle),
            SettingHit(R.string.always_expand, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.hide_empty_groups, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.feed_favicons, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.feed_names, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.article_images, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.article_desc, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.article_date, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.reading_time_setting, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.article_date_sticky_header, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.grey_out_articles, R.string.lists_page, Route.ListsStyle),
            SettingHit(R.string.reading_fonts, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.bold_characters, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.auto_hide_toolbars, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.keep_screen_on, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.tidy_newsletters, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.text_and_headings, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.images_and_videos, R.string.reading_page, Route.ReadingPageStyle),
            SettingHit(R.string.font_size, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.letter_spacing, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.horizontal_padding, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.alignment, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.upper_case, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.title, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.subhead, R.string.text_and_headings, Route.ReadingPageText),
            SettingHit(R.string.rounded_corners, R.string.images_and_videos, Route.ReadingPageMedia),
            SettingHit(R.string.maximize, R.string.images_and_videos, Route.ReadingPageMedia),
            SettingHit(R.string.videos_same_as_images, R.string.images_and_videos, Route.ReadingPageMedia),
            SettingHit(R.string.initial_page, R.string.interaction, Route.Interaction),
            SettingHit(R.string.initial_filter, R.string.interaction, Route.Interaction),
            SettingHit(R.string.swipe_to_start, R.string.interaction, Route.Interaction),
            SettingHit(R.string.swipe_to_end, R.string.interaction, Route.Interaction),
            SettingHit(R.string.haptic_feedback, R.string.interaction, Route.Interaction),
            SettingHit(R.string.sort_unread_articles, R.string.interaction, Route.Interaction),
            SettingHit(R.string.mark_as_read_on_scroll, R.string.interaction, Route.Interaction),
            SettingHit(R.string.pull_from_bottom, R.string.interaction, Route.Interaction),
            SettingHit(R.string.pull_to_switch_article, R.string.interaction, Route.Interaction),
            SettingHit(R.string.mark_as_read_when_opened, R.string.interaction, Route.Interaction),
            SettingHit(R.string.player_mark_read, R.string.interaction, Route.Interaction),
            SettingHit(R.string.player_read_aloud_voice, R.string.interaction, Route.Interaction),
            SettingHit(R.string.triage_auto_action, R.string.interaction, Route.Interaction),
            SettingHit(R.string.triage_auto_delay_setting, R.string.interaction, Route.Interaction),
            SettingHit(R.string.initial_open_app, R.string.interaction, Route.Interaction),
            SettingHit(R.string.open_link_specific_browser, R.string.interaction, Route.Interaction),
            SettingHit(R.string.shared_content, R.string.interaction, Route.Interaction),
            SettingHit(R.string.notification_page, R.string.feed_settings, Route.Notifications),
            SettingHit(R.string.notify_follows_browser, R.string.feed_settings, Route.Notifications),
            SettingHit(R.string.notifications_android, R.string.feed_settings, Route.Notifications),
            SettingHit(R.string.notifications_test, R.string.feed_settings, Route.Notifications),
            SettingHit(R.string.prepare_ai_model, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.ai_button_long_press, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.ai_settings_instructions, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.ai_settings_article_prompt, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.ai_settings_gist_prompt, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.ai_settings_card_prompt, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.ai_remove_model, R.string.ai_settings, Route.AiModel),
            SettingHit(R.string.stats_reset, R.string.stats_title, Route.ReadingStats),
            SettingHit(R.string.add_account, R.string.accounts, Route.Accounts),
            SettingHit(R.string.backup_everything, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.restore_from_backup, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.export_as_opml, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.auto_backup_title, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.auto_backup_folder, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.auto_backup_keep, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.auto_backup_now, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.keep_archived_articles, R.string.backup_and_storage, Route.BackupAndStorage),
            SettingHit(R.string.bug_report, R.string.troubleshooting, Route.Troubleshooting),
            SettingHit(R.string.clear_sync_errors, R.string.troubleshooting, Route.Troubleshooting),
            SettingHit(R.string.tips_source_code, R.string.tips_and_support, Route.TipsAndSupport),
            SettingHit(R.string.tips_based_on, R.string.tips_and_support, Route.TipsAndSupport),
            SettingHit(R.string.tips_tour_again, R.string.tips_and_support, Route.TipsAndSupport),
            SettingHit(R.string.hint_show_again, R.string.tips_and_support, Route.TipsAndSupport),
            SettingHit(R.string.update_check_on_start, R.string.tips_and_support, Route.TipsAndSupport),
            SettingHit(R.string.open_source_licenses, R.string.tips_and_support, Route.LicenseList),
        )
    }
    val titles = hits.map { stringResource(it.title) }
    // Results follow the typing after a short pause, like the article search.
    var settled by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.isBlank()) settled = "" else { kotlinx.coroutines.delay(250); settled = query }
    }
    var showNone by remember { mutableStateOf(false) }
    val matches = if (settled.isBlank()) emptyList() else hits.filterIndexed { i, _ -> titles[i].contains(settled.trim(), ignoreCase = true) }
    LaunchedEffect(settled, matches.isEmpty()) {
        showNone = false
        if (settled.isNotBlank() && matches.isEmpty()) { kotlinx.coroutines.delay(300); showNone = true }
    }

    BYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        actions = {
            val lit by androidx.compose.animation.animateColorAsState(
                if (searching) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                label = "searchLit",
            )
            Box(Modifier.clip(CircleShape).background(lit)) {
                FeedbackIconButton(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.search),
                    tint = if (searching) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    onClick = { searching = !searching; if (!searching) query = "" },
                )
            }
        },
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack
            )
        },
        content = {
            LazyColumn {
                item(key = "title") { DisplayText(text = stringResource(R.string.settings), desc = "") }
                item(key = "search-field") {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = searching,
                        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                    ) {
                        com.ay.briefyou.ui.component.base.BYTextField2(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.padding(horizontal = 16.dp),
                            label = stringResource(R.string.settings_search_hint),
                        )
                    }
                }
                if (searching) {
                    if (settled.isNotBlank()) {
                        item(key = "search-count") {
                            androidx.compose.animation.AnimatedContent(
                                targetState = matches.size,
                                modifier = Modifier.animateItem(),
                                transitionSpec = {
                                    (androidx.compose.animation.slideInVertically { it / 2 } + androidx.compose.animation.fadeIn()) togetherWith
                                        (androidx.compose.animation.slideOutVertically { -it / 2 } + androidx.compose.animation.fadeOut())
                                },
                                label = "count",
                            ) { n ->
                                Text(
                                    text = stringResource(R.string.settings_search_count, n),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                    if (matches.isNotEmpty()) {
                        item(key = "search-results") {
                            Column(Modifier.animateItem()) {
                                SettingGroup {
                                    matches.forEach { hit ->
                                        SettingItem(
                                            title = stringResource(hit.title),
                                            highlight = settled,
                                            desc = stringResource(hit.path),
                                            onClick = { (backStack as? MutableList<Any>)?.add(hit.route) },
                                        ) {}
                                    }
                                }
                            }
                        }
                    } else if (showNone) {
                        item(key = "search-none") {
                            androidx.compose.animation.AnimatedVisibility(
                                visibleState = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } },
                                enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(400)),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_search_none),
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                // Brief You: something that needs you is a small joined card at the top, one action per row.
                if (updateAvailable || modelMissing || notificationsBlocked) {
                    item(key = "attention") {
                      Collapsing(!searching) {
                        SettingGroup {
                            if (updateAvailable) {
                                SelectableSettingGroupItem(
                                    title = stringResource(R.string.get_new_updates_short),
                                    desc = stringResource(R.string.settings_update_version, newVersion.toString()),
                                    icon = Icons.Outlined.SystemUpdate,
                                    tileIndex = 0,
                                    tone = SettingTone.Primary,
                                    trailing = { ActionPill(stringResource(R.string.settings_update)) { updateViewModel.showDialog() } },
                                    onClick = { updateViewModel.showDialog() },
                                )
                            }
                            if (notificationsBlocked) {
                                SelectableSettingGroupItem(
                                    title = stringResource(R.string.notifications_off_title),
                                    desc = stringResource(R.string.feed_settings_blocked),
                                    icon = Icons.Outlined.NotificationsOff,
                                    tileIndex = 2,
                                    tone = SettingTone.Secondary,
                                    trailing = { StateChip(stringResource(R.string.settings_blocked), problem = true) },
                                    onClick = navigateToFeedSettings,
                                )
                            }
                            if (modelMissing) {
                                SelectableSettingGroupItem(
                                    title = stringResource(R.string.settings_ai_not_set_up),
                                    desc = stringResource(R.string.settings_ai_needed),
                                    icon = Icons.Outlined.AutoAwesome,
                                    tileIndex = 1,
                                    tone = SettingTone.Tertiary,
                                    trailing = { ActionPill(stringResource(R.string.settings_set_up)) { navigateToAiModel() } },
                                    onClick = navigateToAiModel,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                      }
                    }
                }
                item(key = "sections") {
                  Collapsing(!searching) {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_reading))
                    SettingGroup {
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.color_and_style),
                            desc = colorLine,
                            icon = Icons.Outlined.Palette,
                            tileIndex = 0, tone = SettingTone.Primary,
                            onClick = navigateToColorAndStyle,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.interaction),
                            desc = usageLine,
                            icon = Icons.Outlined.TouchApp,
                            tileIndex = 1, tone = SettingTone.Primary,
                            onClick = navigateToInteraction,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.feed_settings),
                            desc = feedsLine,
                            icon = if (notificationsBlocked) Icons.Outlined.NotificationsOff else Icons.Outlined.Notifications,
                            tileIndex = 2, tone = SettingTone.Primary,
                            trailing = if (notificationsBlocked) ({ StateChip(stringResource(R.string.settings_blocked), problem = true) }) else null,
                            onClick = navigateToFeedSettings,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_briefing))
                    SettingGroup {
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.ai_settings),
                            desc = stringResource(
                                when (modelState) {
                                    is ModelState.Ready -> R.string.settings_ai_ready
                                    is ModelState.Importing -> R.string.settings_ai_downloading
                                    else -> R.string.settings_ai_missing
                                }
                            ),
                            icon = Icons.Outlined.AutoAwesome,
                            tileIndex = 3, tone = SettingTone.Tertiary,
                            onClick = navigateToAiModel,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.filters_settings),
                            desc = filtersLine,
                            icon = Icons.Outlined.FilterAlt,
                            tileIndex = 4, tone = SettingTone.Tertiary,
                            onClick = navigateToFilters,
                        )
                        com.ay.briefyou.brief.stats.ReadingStatsSettingsItem(tileIndex = 5, tone = SettingTone.Tertiary, desc = statsLine)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_your_data))
                    SettingGroup {
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.accounts),
                            desc = accountsLine,
                            icon = Icons.Outlined.AccountCircle,
                            tileIndex = 0, tone = SettingTone.Secondary,
                            onClick = navigateToAccounts,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.backup_and_storage),
                            desc = backupLine,
                            icon = Icons.Outlined.CloudUpload,
                            tileIndex = 1, tone = SettingTone.Secondary,
                            onClick = navigateToBackupAndStorage,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_app))
                    SettingGroup {
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.troubleshooting),
                            desc = troubleLine,
                            icon = Icons.Outlined.BugReport,
                            tileIndex = 2, tone = SettingTone.Primary,
                            onClick = navigateToTroubleshooting,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.tips_and_support),
                            desc = stringResource(R.string.tips_and_support_desc),
                            icon = Icons.Outlined.TipsAndUpdates,
                            tileIndex = 3, tone = SettingTone.Primary,
                            onClick = navigateToTipsAndSupport,
                        )
                    }
                  }
                }
                // end sections
                item(key = "footer") {
                    // Brief You: the version is a quiet line, not a card.
                    Text(
                        text = stringResource(R.string.settings_version_line, currentVersion.toString()) +
                            if (updateAvailable) " \u00B7 " + stringResource(R.string.settings_update_available_short) else "",
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    UpdateDialog()
}

/** Brief You: content that folds away (and back) smoothly, so opening the search doesn't jump. */
@Composable
private fun Collapsing(visible: Boolean, content: @Composable () -> Unit) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
    ) { Column { content() } }
}

private class SettingHit(val title: Int, val path: Int, val route: Route)

/** A round action button at the end of an attention row ("Update", "Set up"). */
@Composable
private fun ActionPill(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier =
            Modifier.clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}
