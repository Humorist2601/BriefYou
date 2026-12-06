package com.ay.briefyou.ui.page.settings.tips

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.mikepenz.aboutlibraries.entity.Library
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
                // Brief You: the libraries as joined cards (name and version, author, license chip); a tap shows the license text.
                val list = libraries?.libraries.orEmpty()
                var shown by remember { mutableStateOf<Library?>(null) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = WindowInsets(0, 0, 0, 24)
                        .add(WindowInsets.navigationBars)
                        .asPaddingValues(),
                ) {
                    item {
                        DisplayText(
                            text = stringResource(R.string.open_source_licenses),
                            desc = stringResource(R.string.licenses_count, list.size),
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
                    itemsIndexed(list, key = { _, lib -> lib.uniqueId }) { index, lib ->
                        LibraryCard(lib, com.ay.briefyou.brief.ui.groupShape(index, list.size)) { shown = lib }
                    }
                }
                shown?.let { lib ->
                    AlertDialog(
                        onDismissRequest = { shown = null },
                        title = { Text(lib.name) },
                        text = {
                            Text(
                                text = lib.licenses.firstOrNull()?.licenseContent.orEmpty(),
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        confirmButton = { TextButton(onClick = { shown = null }) { Text(stringResource(R.string.close)) } },
                    )
                }
            }
        },
    )
}

@Composable
private fun LibraryCard(lib: Library, shape: androidx.compose.ui.graphics.Shape, onClick: () -> Unit) {
    Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 3.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = lib.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                lib.artifactVersion?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                    )
                }
            }
            val author = lib.developers.firstOrNull()?.name ?: lib.organization?.name
            if (!author.isNullOrBlank()) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            lib.licenses.firstOrNull()?.name?.let {
                Spacer(Modifier.height(8.dp))
                com.ay.briefyou.brief.ui.StateChip(it)
            }
        }
    }
}
