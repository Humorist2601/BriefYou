package com.ay.briefyou.ui.page.settings.tips

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.Dispatchers
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.preference.*
import com.ay.briefyou.infrastructure.net.Download
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import com.ay.briefyou.brief.ui.DialogConfirmButton
import com.ay.briefyou.brief.ui.StateChip
import com.ay.briefyou.brief.ui.groupShape
import com.ay.briefyou.ui.component.base.BYDialog
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.installLatestApk
import com.ay.briefyou.ui.ext.openURL

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun UpdateDialog(
    updateViewModel: UpdateViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val updateUiState = updateViewModel.updateUiState.collectAsStateValue() // Brief You: the old download state is replaced below
    val scope = rememberCoroutineScope { Dispatchers.IO }
    val newVersionNumber = LocalNewVersionNumber.current
    val newVersionPublishDate = LocalNewVersionPublishDate.current
    val newVersionLog = LocalNewVersionLog.current
    val newVersionSize = LocalNewVersionSize.current

    // Brief You: the update downloads in the background, like the AI model; then Install.
    val newVersionDownloadUrl = LocalNewVersionDownloadUrl.current // Brief You
    val downloadingState = androidx.compose.runtime.remember(context) { com.ay.briefyou.brief.update.UpdateDownload.state(context) }.collectAsStateWithLifecycle(initialValue = com.ay.briefyou.brief.update.UpdateDownload.State.Idle).value // Brief You

    BYDialog(
        visible = updateUiState.updateDialogVisible,
        onDismissRequest = { updateViewModel.hideDialog() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Update,
                contentDescription = stringResource(R.string.change_log),
            )
        },
        title = { Text(text = stringResource(R.string.change_log)) },
        text = {
            // Brief You: the version, its date and its size as chips; the download's progress in its own card; the log in a card.
            Column {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(newVersionNumber.toString(), newVersionPublishDate, newVersionSize)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { StateChip(text = it) }
                }
                val progress = downloadingState as? com.ay.briefyou.brief.update.UpdateDownload.State.Downloading
                // The last progress seen, so the card keeps its content while it fades out (when the download ends).
                var lastProgress by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.ay.briefyou.brief.update.UpdateDownload.State.Downloading?>(null) }
                if (progress != null) lastProgress = progress
                // Grows in and shrinks away, its gap with it (the gap is the card's own top padding).
                androidx.compose.animation.AnimatedVisibility(
                    visible = progress != null,
                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                ) {
                    val pct = lastProgress?.percent
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = groupShape(0, 1),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.update_downloading),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                // The percent is shown here only (not on the button as well).
                                if (pct != null) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            // A moving line until the size is known.
                            if (pct != null) {
                                LinearWavyProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth())
                            } else {
                                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = groupShape(0, 1),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = newVersionLog,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            // Brief You: Download (in the background), its percent, then Install.
            val downloading = downloadingState as? com.ay.briefyou.brief.update.UpdateDownload.State.Downloading // Brief You
            DialogConfirmButton(
                enabled = downloading == null, // Brief You
                onClick = {
                    when (downloadingState) { // Brief You
                        is com.ay.briefyou.brief.update.UpdateDownload.State.Ready -> context.installLatestApk() // Brief You
                        else -> if (newVersionDownloadUrl.isNotBlank()) com.ay.briefyou.brief.update.UpdateDownload.start(context, newVersionDownloadUrl) // Brief You
                        else context.openURL("${context.getString(R.string.github_link)}/releases/latest", OpenLinkPreference.AutoPreferCustomTabs) // Brief You
                    }
                }
            ) {
                Text(
                    text = when { // Brief You
                        downloading != null -> stringResource(R.string.download_update) // Brief You: the progress is in the card, not here
                        downloadingState is com.ay.briefyou.brief.update.UpdateDownload.State.Ready -> stringResource(R.string.install_update) // Brief You
                        else -> stringResource(R.string.download_update) // Brief You
                    }
                )
            }
        },
        dismissButton = {
            // Brief You: fades and narrows away while downloading (it does not pop out), and back after.
            androidx.compose.animation.AnimatedVisibility(
                visible = downloadingState !is com.ay.briefyou.brief.update.UpdateDownload.State.Downloading,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandHorizontally(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkHorizontally(),
            ) {
                TextButton(
                    onClick = {
                        SkipVersionNumberPreference.put(context, scope, newVersionNumber.toString())
                        updateViewModel.hideDialog()
                    }
                ) {
                    Text(text = stringResource(R.string.skip_this_version))
                }
            }
        },
    )
}
