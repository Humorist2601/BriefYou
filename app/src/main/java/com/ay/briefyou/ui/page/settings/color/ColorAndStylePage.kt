package com.ay.briefyou.ui.page.settings.color

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ViewList
import com.ay.briefyou.infrastructure.preference.LocalFlowArticleListImage
import com.ay.briefyou.infrastructure.preference.LocalReadingFonts
import com.ay.briefyou.infrastructure.preference.LocalReadingTheme
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.preference.BasicFontsPreference
import com.ay.briefyou.infrastructure.preference.CustomPrimaryColorPreference
import com.ay.briefyou.infrastructure.preference.LocalBasicFonts
import com.ay.briefyou.infrastructure.preference.LocalCustomPrimaryColor
import com.ay.briefyou.infrastructure.preference.LocalAmoledDarkTheme
import com.ay.briefyou.infrastructure.preference.LocalDarkTheme
import com.ay.briefyou.infrastructure.preference.DarkThemePreference
import com.ay.briefyou.infrastructure.preference.LocalThemeIndex
import com.ay.briefyou.infrastructure.preference.ThemeIndexPreference
import com.ay.briefyou.infrastructure.preference.not
import com.ay.briefyou.ui.component.base.BlockRadioButton
import com.ay.briefyou.ui.component.base.BlockRadioGroupButtonItem
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.DynamicSVGImage
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.component.base.BYSwitch
import com.ay.briefyou.ui.component.base.RadioDialog
import com.ay.briefyou.ui.component.base.RadioDialogOption
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.component.base.TextFieldDialog
import com.ay.briefyou.ui.ext.ExternalFonts
import com.ay.briefyou.ui.ext.MimeType
import com.ay.briefyou.ui.ext.showToast
import com.ay.briefyou.ui.page.settings.SettingItem
import com.ay.briefyou.ui.svg.PALETTE
import com.ay.briefyou.ui.svg.SVGString
import com.ay.briefyou.ui.theme.palette.TonalPalettes
import com.ay.briefyou.ui.theme.palette.TonalPalettes.Companion.toTonalPalettes
import com.ay.briefyou.ui.theme.palette.checkColorHex
import com.ay.briefyou.ui.theme.palette.dynamic.extractTonalPalettesFromUserWallpaper
import com.ay.briefyou.ui.theme.palette.onDark
import com.ay.briefyou.ui.theme.palette.onLight
import com.ay.briefyou.ui.theme.palette.safeHexToColor

@Composable
fun ColorAndStylePage(
    onBack: () -> Unit,
    navigateToDarkTheme: () -> Unit,
    navigateToListsStyle: () -> Unit,
    navigateToReadingPageStyle: () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = LocalDarkTheme.current
    val amoled = LocalAmoledDarkTheme.current
    var darkDialogVisible by remember { mutableStateOf(false) }
    val themeIndex = LocalThemeIndex.current
    val customPrimaryColor = LocalCustomPrimaryColor.current
    val fonts = LocalBasicFonts.current
    val scope = rememberCoroutineScope()

    val wallpaperTonalPalettes = extractTonalPalettesFromUserWallpaper()
    var radioButtonSelected by remember { mutableStateOf(if (themeIndex > 4) 0 else 1) }
    var fontsDialogVisible by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            ExternalFonts(context, it, ExternalFonts.FontType.BasicFont).copyToInternalStorage()
            BasicFontsPreference.External.put(context, scope)
        } ?: context.showToast("Cannot get activity result with launcher")
    }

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
                    DisplayText(text = stringResource(R.string.color_and_style), desc = "")
                }
                item {
                    StylePreview() // Brief You: live preview in the chosen colours
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item {
                    ColorTabs(
                        selected = radioButtonSelected,
                        onSelected = { radioButtonSelected = it },
                        labels = listOf(stringResource(R.string.wallpaper_colors), stringResource(R.string.basic_colors)),
                    ) { tab ->
                        if (tab == 0) {
                            Palettes(
                                context = context,
                                palettes = wallpaperTonalPalettes.run {
                                    if (this.size > 5) this.subList(5, wallpaperTonalPalettes.size) else emptyList()
                                },
                                themeIndex = themeIndex,
                                themeIndexPrefix = 5,
                                customPrimaryColor = customPrimaryColor,
                            )
                        } else {
                            Palettes(
                                context = context,
                                themeIndex = themeIndex,
                                palettes = wallpaperTonalPalettes.subList(0, 5),
                                customPrimaryColor = customPrimaryColor,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.appearance),
                    )
                    com.ay.briefyou.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.dark_theme),
                        desc = darkTheme.toDesc(context),
                        onClick = { darkDialogVisible = true },
                    ) {}
                    SettingItem(
                        enabled = darkTheme != DarkThemePreference.OFF, // greyed when the app is always light
                        title = stringResource(R.string.black_dark_theme),
                        desc = stringResource(R.string.black_dark_theme_desc),
                        onClick = { (!amoled).put(context, scope) },
                    ) {
                        BYSwitch(activated = amoled.value) { (!amoled).put(context, scope) }
                    }
                    SettingItem(
                        title = stringResource(R.string.app_font),
                        desc = fonts.toDesc(context),
                        onClick = { fontsDialogVisible = true },
                    ) {}
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.style)
                    )
                    com.ay.briefyou.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    com.ay.briefyou.ui.page.settings.SelectableSettingGroupItem(
                        title = stringResource(R.string.lists_page),
                        desc = stringResource(
                            if (LocalFlowArticleListImage.current.value) R.string.style_line_lists_images else R.string.style_line_lists_plain
                        ),
                        icon = Icons.AutoMirrored.Outlined.ViewList,
                        tileIndex = 0,
                        tone = com.ay.briefyou.brief.ui.SettingTone.Primary,
                        onClick = navigateToListsStyle,
                    )
                    com.ay.briefyou.ui.page.settings.SelectableSettingGroupItem(
                        title = stringResource(R.string.reading_page),
                        desc = LocalReadingFonts.current.toDesc(context) + " \u00B7 " +
                            LocalReadingTheme.current.toDesc(context),
                        icon = Icons.AutoMirrored.Outlined.Article,
                        tileIndex = 1,
                        tone = com.ay.briefyou.brief.ui.SettingTone.Primary,
                        onClick = navigateToReadingPageStyle,
                    )
                    } // Brief You
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    RadioDialog(
        visible = darkDialogVisible,
        title = stringResource(R.string.dark_theme),
        options = DarkThemePreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == darkTheme,
            ) { it.put(context, scope) }
        }
    ) {
        darkDialogVisible = false
    }

    RadioDialog(
        visible = fontsDialogVisible,
        title = stringResource(R.string.app_font),
        icon = com.ay.briefyou.brief.ui.SettingIcons.BasicFonts,
        options = BasicFontsPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                style = TextStyle(fontFamily = it.asFontFamily(context)),
                selected = it == fonts,
            ) {
                if (it.value == BasicFontsPreference.External.value) {
                    launcher.launch(arrayOf(MimeType.FONT))
                } else {
                    it.put(context, scope)
                }
            }
        }
    ) {
        fontsDialogVisible = false
    }
}

/**
 * Brief You: a compressed Home in the colours and dark setting now chosen: the hero as a short strip
 * (cookie with a count, the sentence) and two one-line group rows. It recolours live.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StylePreview() {
    val container = com.ay.briefyou.brief.ui.bannerContainer()
    val ink = androidx.compose.material3.contentColorFor(container)
    val end =
        if (LocalDarkTheme.current.isDarkTheme()) {
            androidx.compose.ui.graphics.lerp(container, MaterialTheme.colorScheme.surface, 0.35f)
        } else {
            androidx.compose.ui.graphics.lerp(container, MaterialTheme.colorScheme.primary, 0.22f)
        }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(com.ay.briefyou.brief.ui.groupShape(0, 3))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(container, end)))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape())
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "24",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.style_preview_unread),
                    style = MaterialTheme.typography.titleMedium,
                    color = ink,
                )
                Text(
                    text = stringResource(R.string.style_preview_oldest),
                    style = MaterialTheme.typography.bodySmall,
                    color = ink.copy(alpha = 0.8f),
                )
            }
        }
        listOf(R.string.style_preview_group_a to "12", R.string.style_preview_group_b to "8").forEachIndexed { i, (label, n) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(com.ay.briefyou.brief.ui.groupShape(i + 1, 3))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = n,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
fun Palettes(
    context: Context,
    palettes: List<TonalPalettes>,
    themeIndex: Int = 0,
    themeIndexPrefix: Int = 0,
    customPrimaryColor: String = "",
) {
    val scope = rememberCoroutineScope()
    val tonalPalettes = customPrimaryColor.safeHexToColor().toTonalPalettes()
    var addDialogVisible by remember { mutableStateOf(false) }
    var customColorValue by remember { mutableStateOf(customPrimaryColor) }

    if (palettes.isEmpty()) {
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    MaterialTheme.colorScheme.inverseOnSurface
                            onLight MaterialTheme.colorScheme.surfaceContainer,
                )
                .clickable {},
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1)
                    stringResource(R.string.no_palettes)
                else stringResource(R.string.only_android_8_1_plus),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.inverseSurface,
            )
        }
    } else {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            val gap = 8.dp
            val count = palettes.size
            // Tiles share the width (never bigger than 88 dp), so the four presets and the custom one fit on a line.
            val tile = minOf(88.dp, (maxWidth - gap * (count - 1)) / count)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                palettes.forEachIndexed { index, palette ->
                    val isCustom = index == palettes.lastIndex && themeIndexPrefix == 0
                    val i = themeIndex - themeIndexPrefix
                    SelectableMiniPalette(
                        modifier = Modifier.size(tile),
                        selected = if (i >= palettes.size) i == 0 else i == index,
                        isCustom = isCustom,
                        onClick = {
                            if (isCustom) {
                                customColorValue = customPrimaryColor
                                addDialogVisible = true
                            } else {
                                ThemeIndexPreference.put(context, scope, themeIndexPrefix + index)
                            }
                        },
                        palette = if (isCustom) tonalPalettes else palette,
                    )
                }
            }
        }
    }

    TextFieldDialog(
        visible = addDialogVisible,
        title = stringResource(R.string.primary_color),
        icon = Icons.Outlined.Palette,
        value = customColorValue,
        placeholder = stringResource(R.string.primary_color_hint),
        onValueChange = {
            customColorValue = it
        },
        onDismissRequest = {
            addDialogVisible = false
        },
        onConfirm = {
            it.checkColorHex()?.let {
                CustomPrimaryColorPreference.put(context, scope, it)
                ThemeIndexPreference.put(context, scope, 4)
                addDialogVisible = false
            }
        }
    )
}

@Composable
fun SelectableMiniPalette(
    modifier: Modifier = Modifier,
    selected: Boolean,
    isCustom: Boolean = false,
    onClick: () -> Unit,
    palette: TonalPalettes,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (isCustom) {
            MaterialTheme.colorScheme.primaryContainer
                .copy(0.5f) onDark MaterialTheme.colorScheme.onPrimaryContainer.copy(0.3f)
        } else {
            MaterialTheme.colorScheme
                .inverseOnSurface onLight MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Box(Modifier.fillMaxSize().clickable { onClick() }.padding(14.dp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.fillMaxSize().aspectRatio(1f),
                shape = CircleShape,
                color = palette primary 90,
            ) {
                Box {
                    val lowerLeft = palette tertiary 90
                    val lowerRight = palette secondary 60
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        drawRect(lowerLeft, topLeft = androidx.compose.ui.geometry.Offset(0f, size.height / 2), size = androidx.compose.ui.geometry.Size(size.width / 2, size.height / 2))
                        drawRect(lowerRight, topLeft = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2), size = androidx.compose.ui.geometry.Size(size.width / 2, size.height / 2))
                    }
                    // The chosen one shows a check; the custom one, when not chosen, a plus (tap to pick any color).
                    val showMark = selected || isCustom
                    AnimatedVisibility(
                        visible = showMark,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxSize(0.5f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        enter = fadeIn() + expandIn(expandFrom = Alignment.Center),
                        exit = shrinkOut(shrinkTowards = Alignment.Center) + fadeOut()
                    ) {
                        Icon(
                            imageVector = if (selected && !isCustom) Icons.Outlined.Check else if (selected) Icons.Outlined.Check else Icons.Outlined.Add,
                            contentDescription = if (isCustom) "Custom color" else "Checked",
                            modifier = Modifier.padding(4.dp),
                            tint = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }
        }
    }
}

/** Brief You: the two color tabs as round pills (the chosen one filled), then the chosen tab's tiles. */
@Composable
private fun ColorTabs(
    selected: Int,
    onSelected: (Int) -> Unit,
    labels: List<String>,
    content: @Composable (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            val bg by androidx.compose.animation.animateColorAsState(
                if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                label = "tabBg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onSelected(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    content(selected)
}
