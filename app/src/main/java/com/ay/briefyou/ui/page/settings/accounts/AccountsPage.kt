package com.ay.briefyou.ui.page.settings.accounts

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ay.briefyou.R
import com.ay.briefyou.ui.ext.currentAccountId
import com.ay.briefyou.ui.component.base.*
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.page.settings.SettingItem
import com.ay.briefyou.ui.theme.palette.onLight

@Composable
fun AccountsPage(
    viewModel: AccountViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToAddAccount: () -> Unit,
    navigateToAccountDetails: (Int) -> Unit,
) {
    val context = LocalContext.current
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val accounts = viewModel.accounts.collectAsStateValue(initial = emptyList())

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
                item {
                    DisplayText(text = stringResource(R.string.accounts), desc = "")
                    Spacer(modifier = Modifier.height(16.dp))
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.accounts),
                    )
                }
                item { // Brief You: the accounts and Add account as one joined card
                    val currentId = context.currentAccountId
                    com.ay.briefyou.brief.ui.SettingGroup {
                        accounts.forEach {
                            val updated =
                                it.updateAt?.let { date ->
                                    android.text.format.DateUtils.getRelativeTimeSpanString(
                                        date.time,
                                        System.currentTimeMillis(),
                                        android.text.format.DateUtils.MINUTE_IN_MILLIS,
                                    ).toString()
                                }
                            SettingItem(
                                title = it.name,
                                desc =
                                    if (updated == null) it.type.toDesc(context)
                                    else context.getString(R.string.account_type_updated, it.type.toDesc(context), updated),
                                icon = it.type.toIcon().takeIf { it is ImageVector }?.let { it as ImageVector },
                                iconPainter = it.type.toIcon().takeIf { it is Painter }?.let { it as Painter },
                                onClick = { navigateToAccountDetails(it.id!!) },
                            ) {
                                if (it.id == currentId) {
                                    com.ay.briefyou.brief.ui.StateChip(stringResource(R.string.account_active))
                                }
                            }
                        }
                        SettingItem(
                            title = stringResource(R.string.add_account),
                            desc = stringResource(R.string.add_accounts_desc),
                            icon = Icons.Outlined.PersonAdd,
                            onClick = navigateToAddAccount,
                        ) {}
                    }
                    Tips(text = stringResource(R.string.accounts_tips))
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )
}
