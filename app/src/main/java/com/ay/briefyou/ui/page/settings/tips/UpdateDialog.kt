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
import androidx.compose.runtime.collectAsState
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
import com.ay.briefyou.ui.component.base.BYDialog
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.installLatestApk
import com.ay.briefyou.ui.ext.openURL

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
    val downloadingState = androidx.compose.runtime.remember(context) { com.ay.briefyou.brief.update.UpdateDownload.state(context) }.collectAsState(initial = com.ay.briefyou.brief.update.UpdateDownload.State.Idle).value // Brief You

    BYDialog(
        modifier = Modifier.heightIn(max = 400.dp),
        visible = updateUiState.updateDialogVisible,
        onDismissRequest = { updateViewModel.hideDialog() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Update,
                contentDescription = stringResource(R.string.change_log),
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = stringResource(R.string.change_log))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "$newVersionPublishDate $newVersionSize",
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        },
        text = {
            Column {
                // Brief You: a progress bar while the update downloads (a moving one until the size is known).
                val progress = downloadingState as? com.ay.briefyou.brief.update.UpdateDownload.State.Downloading
                if (progress != null) {
                    val pct = progress.percent
                    if (pct != null) {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    } else {
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                }
                SelectionContainer {
                    Text(
                        text = newVersionLog,
                    )
                }
            }
        },
        confirmButton = {
            // Brief You: Download (in the background), its percent, then Install.
            val downloading = downloadingState as? com.ay.briefyou.brief.update.UpdateDownload.State.Downloading // Brief You
            TextButton(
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
                        downloading != null -> downloading.percent?.let { "$it%" } ?: stringResource(R.string.download_update) // Brief You
                        downloadingState is com.ay.briefyou.brief.update.UpdateDownload.State.Ready -> stringResource(R.string.install_update) // Brief You
                        else -> stringResource(R.string.download_update) // Brief You
                    }
                )
            }
        },
        dismissButton = {
            if (downloadingState !is com.ay.briefyou.brief.update.UpdateDownload.State.Downloading) { // Brief You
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
