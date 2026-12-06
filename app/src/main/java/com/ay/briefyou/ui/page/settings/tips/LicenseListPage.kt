package com.ay.briefyou.ui.page.settings.tips

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue // Brief You: AboutLibraries 15
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries // Brief You
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.ay.briefyou.R
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material3.Icon
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.page.settings.SelectableSettingGroupItem
import com.ay.briefyou.infrastructure.preference.OpenLinkPreference
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.ext.openURL
import com.ay.briefyou.ui.theme.palette.onLight

@Composable
fun LicenseListPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current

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
            Column {
                // Brief You: AboutLibraries 15. Named by its resource, so shrinking keeps the list
                // (looked up by name, it was removed from the app and the page stayed empty).
                val libraries by produceLibraries(R.raw.aboutlibraries)
                LibrariesContainer(
                    libraries = libraries, // Brief You
                    header = { // Brief You: wide title with the count, then this app's own license
                        item {
                            DisplayText(
                                text = stringResource(R.string.open_source_licenses),
                                desc = stringResource(R.string.licenses_count, libraries?.libraries?.size ?: 0),
                            )
                        }
                        item {
                            Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.licenses_this_app))
                            com.ay.briefyou.brief.ui.SettingGroup {
                                SelectableSettingGroupItem(
                                    title = stringResource(R.string.app_display_name),
                                    desc = stringResource(R.string.licenses_this_app_desc),
                                    icon = Icons.Rounded.Balance,
                                    tileIndex = 0,
                                    tone = com.ay.briefyou.brief.ui.SettingTone.Primary,
                                    trailing = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        context.openURL(
                                            url = context.getString(R.string.github_link) + "/blob/main/LICENSE",
                                            openLink = OpenLinkPreference.AutoPreferCustomTabs,
                                        )
                                    },
                                )
                            }
                            Subtitle(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 16.dp), text = stringResource(R.string.licenses_libraries))
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = WindowInsets(0, 0, 0, 24)
                        .add(WindowInsets.navigationBars)
                        .asPaddingValues(),
                )
            }
        },
    )
}
