package com.ay.briefyou.ui.page.settings.accounts

import com.ay.briefyou.brief.ui.DialogConfirmButton

import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalAnimationApi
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Date
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.preference.KeepArchivedPreference
import com.ay.briefyou.infrastructure.preference.SyncIntervalPreference
import com.ay.briefyou.infrastructure.preference.not
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYDialog
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.component.base.BYSwitch
import com.ay.briefyou.ui.component.base.RadioDialog
import com.ay.briefyou.ui.component.base.RadioDialogOption
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.component.base.TextFieldDialog
import com.ay.briefyou.ui.component.base.Tips
import com.ay.briefyou.ui.ext.DateFormat
import com.ay.briefyou.ui.ext.MimeType
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.getCurrentVersion
import com.ay.briefyou.ui.ext.showToastLong
import com.ay.briefyou.ui.ext.toString
import com.ay.briefyou.ui.page.settings.SettingItem
import com.ay.briefyou.ui.page.settings.accounts.connection.AccountConnection
import com.ay.briefyou.ui.theme.palette.onLight

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountDetailsPage(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    navigateToFeeds: () -> Unit,
) {
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val context = LocalContext.current

    val selectedAccount = uiState.selectedAccount.collectAsStateValue(initial = null)

    var nameValue by remember { mutableStateOf(selectedAccount?.name) }
    var nameDialogVisible by remember { mutableStateOf(false) }
    var syncIntervalDialogVisible by remember { mutableStateOf(false) }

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
        actions = {
            val haptic = LocalHapticFeedback.current
            Button(
                modifier = Modifier.padding(end = 8.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    navigateToFeeds()
                },
                shapes = ButtonDefaults.shapes(),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryFixedDim,
                        contentColor = MaterialTheme.colorScheme.onPrimaryFixedVariant,
                    ),
            ) {
                Text(stringResource(R.string.done))
            }
        },
        content = {
            LazyColumn {
                item {
                    DisplayText(
                        text = selectedAccount?.name ?: "",
                        desc =
                            selectedAccount?.let {
                                val updated =
                                    it.updateAt?.let { date ->
                                        android.text.format.DateUtils.getRelativeTimeSpanString(
                                            date.time,
                                            System.currentTimeMillis(),
                                            android.text.format.DateUtils.MINUTE_IN_MILLIS,
                                        ).toString()
                                    }
                                if (updated == null) it.type.toDesc(context)
                                else context.getString(R.string.account_type_updated, it.type.toDesc(context), updated)
                            } ?: "",
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.account),
                    )
                    com.ay.briefyou.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.name),
                        desc = selectedAccount?.name ?: "",
                        onClick = {
                            nameValue = selectedAccount?.name
                            nameDialogVisible = true
                        },
                    ) {}
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                }
                if (selectedAccount != null) {
                    item { AccountConnection(account = selectedAccount) }
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.synchronous),
                    )
                    com.ay.briefyou.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.sync_interval),
                        desc = selectedAccount?.syncInterval?.toDesc(context),
                        onClick = { syncIntervalDialogVisible = true },
                    ) {}
                    SettingItem(
                        title = stringResource(R.string.sync_once_on_start),
                        onClick = {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnStart).put(it, viewModel)
                            }
                        },
                    ) {
                        BYSwitch(activated = selectedAccount?.syncOnStart?.value == true) {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnStart).put(it, viewModel)
                            }
                        }
                    }
                    SettingItem(
                        title = stringResource(R.string.only_on_wifi),
                        onClick = {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyOnWiFi).put(it, viewModel)
                            }
                        },
                    ) {
                        BYSwitch(activated = selectedAccount?.syncOnlyOnWiFi?.value == true) {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyOnWiFi).put(it, viewModel)
                            }
                        }
                    }
                    SettingItem(
                        title = stringResource(R.string.only_when_charging),
                        onClick = {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyWhenCharging).put(it, viewModel)
                            }
                        },
                    ) {
                        BYSwitch(activated = selectedAccount?.syncOnlyWhenCharging?.value == true) {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyWhenCharging).put(it, viewModel)
                            }
                        }
                    }
                    } // Brief You
                    Tips(text = stringResource(R.string.synchronous_tips))
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.manage),
                    )
                    com.ay.briefyou.brief.ui.ManageButtons(
                        firstText = stringResource(R.string.clear_all_articles),
                        onFirst = { viewModel.showClearDialog() },
                        secondText = stringResource(R.string.delete_account),
                        onSecond = { viewModel.showDeleteDialog() },
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(
                        modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)
                    )
                }
            }
        },
    )

    com.ay.briefyou.brief.ui.LingerDialog(nameDialogVisible) {
        val textFieldState = rememberTextFieldState(nameValue ?: "")
        TextFieldDialog(
            title = stringResource(R.string.name),
            textFieldState = textFieldState,
            onDismissRequest = { nameDialogVisible = false },
            onConfirm = {
                if (textFieldState.text.isNotBlank() == true) {
                    selectedAccount?.id?.let {
                        viewModel.update(it) { copy(name = textFieldState.text.toString()) }
                    }
                    nameDialogVisible = false
                }
            },
        )
    }

    RadioDialog(
        visible = syncIntervalDialogVisible,
        title = stringResource(R.string.sync_interval),
        icon = com.ay.briefyou.brief.ui.SettingIcons.SyncInterval,
        options =
            SyncIntervalPreference.values.map {
                RadioDialogOption(
                    text = it.toDesc(context),
                    selected = it == selectedAccount?.syncInterval,
                ) {
                    selectedAccount?.id?.let { accountId -> it.put(accountId, viewModel) }
                }
            },
    ) {
        syncIntervalDialogVisible = false
    }

    BYDialog(
        visible = uiState.clearDialogVisible,
        onDismissRequest = { viewModel.hideClearDialog() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteSweep,
                contentDescription = stringResource(R.string.clear_all_articles),
            )
        },
        danger = true,
        title = { Text(text = stringResource(R.string.clear_all_articles)) },
        text = { Text(text = stringResource(R.string.clear_all_articles_tips)) },
        confirmButton = {
            DialogConfirmButton(
                onClick = {
                    selectedAccount?.let {
                        viewModel.clear(it) {
                            viewModel.hideClearDialog()
                            context.showToastLong(
                                context.getString(R.string.clear_all_articles_toast)
                            )
                        }
                    }
                }
            ) {
                Text(text = stringResource(R.string.clear))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.hideClearDialog() }) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )

    BYDialog(
        visible = uiState.deleteDialogVisible,
        onDismissRequest = { viewModel.hideDeleteDialog() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.PersonOff,
                contentDescription = stringResource(R.string.delete_account),
            )
        },
        danger = true,
        title = { Text(text = stringResource(R.string.delete_account)) },
        text = { Text(text = stringResource(R.string.delete_account_tips)) },
        confirmButton = {
            DialogConfirmButton(
                onClick = {
                    selectedAccount?.id?.let {
                        viewModel.delete(it) {
                            onBack()
                            context.showToastLong(context.getString(R.string.delete_account_toast))
                        }
                    }
                }
            ) {
                Text(text = stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.hideDeleteDialog() }) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}
