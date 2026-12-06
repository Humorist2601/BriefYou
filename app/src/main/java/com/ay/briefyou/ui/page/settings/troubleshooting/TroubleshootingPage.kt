package com.ay.briefyou.ui.page.settings.troubleshooting

import android.content.ClipData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.work.WorkInfo
import java.util.Date
import kotlinx.coroutines.launch
import com.ay.briefyou.R
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import com.ay.briefyou.brief.ui.DangerPill
import com.ay.briefyou.brief.ui.SettingGroup
import com.ay.briefyou.brief.ui.SettingTone
import com.ay.briefyou.brief.ui.StateChip
import com.ay.briefyou.ui.component.base.Tips
import com.ay.briefyou.ui.page.settings.SelectableSettingGroupItem
import com.ay.briefyou.ui.page.settings.SettingItem
import com.ay.briefyou.domain.data.Log
import com.ay.briefyou.domain.service.SyncWorker.Companion.ONETIME_WORK_TAG
import com.ay.briefyou.domain.service.SyncWorker.Companion.PERIODIC_WORK_TAG
import com.ay.briefyou.infrastructure.preference.OpenLinkPreference
import com.ay.briefyou.ui.component.base.Banner
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.openURL
import com.ay.briefyou.ui.theme.palette.onLight

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TroubleshootingPage(onBack: () -> Unit, viewModel: TroubleshootingViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val syncLogList = remember { mutableStateListOf<Log>() }

    LaunchedEffect(viewModel) { viewModel.getSyncLogs().let { syncLogList.addAll(it) } }

    val onetimeWorkerInfos =
        viewModel.workManager
            .getWorkInfosByTagFlow(ONETIME_WORK_TAG)
            .collectAsStateValue(emptyList())

    val periodicWorkerInfos =
        viewModel.workManager
            .getWorkInfosByTagFlow(PERIODIC_WORK_TAG)
            .collectAsStateValue(emptyList())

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
                    DisplayText(text = stringResource(R.string.troubleshooting), desc = "")
                }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.troubleshooting_help))
                    SettingGroup {
                        SelectableSettingGroupItem(
                            title = stringResource(R.string.bug_report),
                            desc = stringResource(R.string.bug_report_desc),
                            icon = Icons.Outlined.BugReport,
                            tileIndex = 0,
                            tone = SettingTone.Primary,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = stringResource(R.string.go_to),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                context.openURL(
                                    context.getString(R.string.issue_tracer_url),
                                    OpenLinkPreference.AutoPreferCustomTabs,
                                )
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.troubleshooting_sync_status))
                    SettingGroup {
                        (periodicWorkerInfos + onetimeWorkerInfos).forEachIndexed { index, info ->
                            val title =
                                when {
                                    info.tags.contains(PERIODIC_WORK_TAG) -> R.string.worker_background_sync
                                    info.tags.contains("READER_TAG") -> R.string.worker_article_reader
                                    else -> R.string.worker_last_sync
                                }
                            val next =
                                if (info.tags.contains(PERIODIC_WORK_TAG) && info.state != WorkInfo.State.FAILED) {
                                    context.getString(
                                        R.string.worker_next_run,
                                        android.text.format.DateFormat.getTimeFormat(context).format(Date(info.nextScheduleTimeMillis)),
                                    )
                                } else null
                            val failed = info.state == WorkInfo.State.FAILED
                            SelectableSettingGroupItem(
                                title = stringResource(title),
                                desc = next ?: stringResource(if (failed) R.string.worker_last_failed else R.string.worker_last_ok),
                                icon = if (info.tags.contains(PERIODIC_WORK_TAG)) Icons.Outlined.Sync else Icons.Outlined.Refresh,
                                tileIndex = index,
                                tone = SettingTone.Primary,
                                trailing = { StateChip(stringResource(workStateLabel(info.state)), problem = failed) },
                                onClick = {
                                    scope.launch {
                                        clipboard.setClipEntry(
                                            ClipEntry(
                                                ClipData.newPlainText(
                                                    "worker",
                                                    info.tags.toString() + "\n" + info.state + "\n" +
                                                        "Next scheduled time: " + Date(info.nextScheduleTimeMillis),
                                                )
                                            )
                                        )
                                    }
                                },
                            )
                        }
                    }
                    Tips(text = stringResource(R.string.worker_copy_hint))
                    Spacer(modifier = Modifier.height(8.dp))
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.troubleshooting_sync_errors) + if (syncLogList.isNotEmpty()) " " + syncLogList.size else "",
                    )
                    SettingGroup {
                        if (syncLogList.isEmpty()) {
                            SettingItem(
                                title = stringResource(R.string.no_sync_errors),
                                desc = stringResource(R.string.no_sync_errors_desc),
                                onClick = {},
                                enabled = false,
                            )
                        } else {
                            syncLogList.forEach { log ->
                                SyncLogItem(log = log)
                            }
                        }
                    }
                    if (syncLogList.isNotEmpty()) {
                        Tips(text = stringResource(R.string.sync_error_copy_hint))
                        Spacer(modifier = Modifier.height(12.dp))
                        DangerPill(
                            text = stringResource(R.string.clear_sync_errors),
                            modifier = Modifier.padding(horizontal = 16.dp),
                            onClick = {
                                viewModel.clearSyncLogs()
                                syncLogList.clear()
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            },
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
}

private fun workStateLabel(state: WorkInfo.State): Int =
    when (state) {
        WorkInfo.State.SUCCEEDED -> R.string.work_state_succeeded
        WorkInfo.State.ENQUEUED -> R.string.work_state_waiting
        WorkInfo.State.RUNNING -> R.string.work_state_running
        WorkInfo.State.FAILED -> R.string.work_state_failed
        WorkInfo.State.BLOCKED -> R.string.work_state_waiting
        WorkInfo.State.CANCELLED -> R.string.work_state_cancelled
    }

/** A sync error: its time as the title, the exception's first line below; tapping copies the full report. */
@Composable
fun SyncLogItem(log: Log, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val when_ =
        remember(log.fileName) {
            runCatching {
                    val parsed =
                        java.time.LocalDateTime.parse(
                            log.fileName.take(19),
                            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"),
                        )
                    val millis = parsed.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    android.text.format.DateUtils.formatDateTime(
                        context,
                        millis,
                        android.text.format.DateUtils.FORMAT_SHOW_DATE or
                            android.text.format.DateUtils.FORMAT_SHOW_TIME or
                            android.text.format.DateUtils.FORMAT_ABBREV_MONTH,
                    )
                }
                .getOrDefault(log.fileName)
        }
    SettingItem(
        modifier = modifier,
        title = when_,
        desc = log.content.lineSequence().firstOrNull { it.isNotBlank() } ?: log.content,
        descMaxLines = 2,
        onClick = {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(log.fileName, log.content)))
            }
        },
    )
}
