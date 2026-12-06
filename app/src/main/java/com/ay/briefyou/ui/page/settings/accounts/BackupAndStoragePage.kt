package com.ay.briefyou.ui.page.settings.accounts

import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ay.briefyou.R
import com.ay.briefyou.brief.backup.AutoBackupSettingItems
import com.ay.briefyou.brief.backup.BackupSettingItems
import com.ay.briefyou.brief.offline.OfflineSettingsItem
import com.ay.briefyou.brief.ui.DialogConfirmButton
import com.ay.briefyou.brief.ui.SettingGroup
import com.ay.briefyou.infrastructure.preference.KeepArchivedPreference
import com.ay.briefyou.ui.component.base.BYDialog
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.RadioDialog
import com.ay.briefyou.ui.component.base.RadioDialogOption
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.component.base.Tips
import com.ay.briefyou.ui.ext.DateFormat
import com.ay.briefyou.ui.ext.MimeType
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.currentAccountId
import com.ay.briefyou.ui.ext.getCurrentVersion
import com.ay.briefyou.ui.ext.toString
import com.ay.briefyou.ui.page.settings.SettingItem
import com.ay.briefyou.ui.theme.palette.onLight
import java.util.Date

/**
 * Backup and storage: everything that keeps a copy of your data, moved out of the account page.
 * Backups, OPML and the archive setting belong to one account, chosen in the first row.
 */
@Composable
fun BackupAndStoragePage(onBack: () -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val accounts = viewModel.accounts.collectAsStateValue(initial = emptyList())
    var selectedId by remember { mutableIntStateOf(context.currentAccountId) }
    val account = accounts.firstOrNull { it.id == selectedId } ?: accounts.firstOrNull()
    var chooserVisible by remember { mutableStateOf(false) }
    var keepArchivedDialogVisible by remember { mutableStateOf(false) }
    var exportOPMLModeDialogVisible by remember { mutableStateOf(false) }
    val uiState = viewModel.accountUiState.collectAsStateValue()

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.ANY)) { result ->
            account?.id?.let { id ->
                viewModel.exportAsOPML(id) { string ->
                    result?.let { uri ->
                        context.contentResolver.openOutputStream(uri)?.use { it.write(string.toByteArray()) }
                    }
                }
            }
        }

    BYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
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
                item { DisplayText(text = stringResource(R.string.backup_and_storage), desc = "") }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.account))
                    SettingGroup {
                        SettingItem(
                            title = account?.name ?: "",
                            desc =
                                (account?.type?.toDesc(context) ?: "") + " · " +
                                    stringResource(R.string.backup_applies_to_account),
                            onClick = { if (accounts.size > 1) chooserVisible = true },
                            action = {
                                if (accounts.size > 1) {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapHoriz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (account?.id != null) {
                    item {
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.backup_section))
                        SettingGroup {
                            BackupSettingItems(account.id)
                            SettingItem(
                                title = stringResource(R.string.export_as_opml),
                                desc = stringResource(R.string.export_as_opml_desc),
                                onClick = { exportOPMLModeDialogVisible = true },
                            ) {}
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.auto_backup_section))
                        SettingGroup { AutoBackupSettingItems(account.id) }
                        Spacer(modifier = Modifier.height(16.dp))
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.storage_section))
                        SettingGroup {
                            OfflineSettingsItem()
                            SettingItem(
                                title = stringResource(R.string.keep_archived_articles),
                                desc = account.keepArchived.toDesc(context),
                                onClick = { keepArchivedDialogVisible = true },
                            ) {}
                        }
                        Tips(text = stringResource(R.string.keep_archived_tips))
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    RadioDialog(
        visible = chooserVisible,
        title = stringResource(R.string.account),
        options =
            accounts.map {
                RadioDialogOption(text = it.name, selected = it.id == account?.id) { selectedId = it.id ?: selectedId }
            },
    ) {
        chooserVisible = false
    }

    RadioDialog(
        visible = keepArchivedDialogVisible,
        title = stringResource(R.string.keep_archived_articles),
        icon = com.ay.briefyou.brief.ui.SettingIcons.KeepArchived,
        options =
            KeepArchivedPreference.values.map {
                RadioDialogOption(text = it.toDesc(context), selected = it == account?.keepArchived) {
                    account?.id?.let { accountId -> it.put(accountId, viewModel) }
                }
            },
    ) {
        keepArchivedDialogVisible = false
    }

    BYDialog(
        visible = exportOPMLModeDialogVisible,
        title = {
            Text(
                text = stringResource(R.string.export_as_opml),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                Text(text = stringResource(R.string.additional_info_desc_brief))
                Spacer(modifier = Modifier.height(16.dp))
                listOf(
                        RadioDialogOption(
                            text = context.getString(R.string.include_additional_info),
                            selected = uiState.exportOPMLMode == ExportOPMLMode.ATTACH_INFO,
                        ) {
                            viewModel.changeExportOPMLMode(ExportOPMLMode.ATTACH_INFO)
                        },
                        RadioDialogOption(
                            text = context.getString(R.string.exclude),
                            selected = uiState.exportOPMLMode == ExportOPMLMode.NO_ATTACH,
                        ) {
                            viewModel.changeExportOPMLMode(ExportOPMLMode.NO_ATTACH)
                        },
                    )
                    .forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(CircleShape).clickable { option.onClick() },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option.selected, onClick = { option.onClick() })
                            Text(
                                modifier = Modifier.padding(start = 6.dp),
                                text = option.text,
                                style =
                                    MaterialTheme.typography.bodyLarge
                                        .copy(baselineShift = BaselineShift.None)
                                        .merge(other = option.style),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
            }
        },
        confirmButton = {
            DialogConfirmButton(
                onClick = {
                    exportOPMLModeDialogVisible = false
                    opmlFileLauncher(context, launcher)
                }
            ) {
                Text(stringResource(R.string.export))
            }
        },
        dismissButton = {
            TextButton(onClick = { exportOPMLModeDialogVisible = false }) { Text(stringResource(R.string.cancel)) }
        },
        onDismissRequest = { exportOPMLModeDialogVisible = false },
    )
}

private fun opmlFileLauncher(context: Context, launcher: ManagedActivityResultLauncher<String, Uri?>) {
    launcher.launch(
        "Brief-You-" +
            "${context.getCurrentVersion()}-subscription-" +
            "${Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH)}.opml"
    )
}
