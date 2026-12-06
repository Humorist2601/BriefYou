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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.runtime.collectAsState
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

@Composable
fun SettingsPage(
    updateViewModel: UpdateViewModel = hiltViewModel(),
    aiViewModel: AiSettingsViewModel = hiltViewModel(), // Brief You: the AI model's state for the page's line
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
    val modelState by aiViewModel.modelState.collectAsState()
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

    BYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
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
                item { DisplayText(text = stringResource(R.string.settings), desc = "") }
                // Brief You: something that needs you is a small joined card at the top, one action per row.
                if (updateAvailable || modelMissing) {
                    item {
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
                item {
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
                            desc = stringResource(R.string.interaction_desc),
                            icon = Icons.Outlined.TouchApp,
                            tileIndex = 1, tone = SettingTone.Primary,
                            onClick = navigateToInteraction,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.feed_settings),
                            desc = stringResource(if (notificationsBlocked) R.string.feed_settings_blocked else R.string.feed_settings_desc),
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
                            desc = stringResource(R.string.filters_settings_desc),
                            icon = Icons.Outlined.FilterAlt,
                            tileIndex = 4, tone = SettingTone.Tertiary,
                            onClick = navigateToFilters,
                        )
                        com.ay.briefyou.brief.stats.ReadingStatsSettingsItem(tileIndex = 5, tone = SettingTone.Tertiary)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_your_data))
                    SettingGroup {
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.accounts),
                            desc = stringResource(R.string.accounts_desc),
                            icon = Icons.Outlined.AccountCircle,
                            tileIndex = 0, tone = SettingTone.Secondary,
                            onClick = navigateToAccounts,
                        )
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.backup_and_storage),
                            desc = stringResource(R.string.backup_and_storage_desc),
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
                            desc = stringResource(R.string.troubleshooting_desc),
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
                item {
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
