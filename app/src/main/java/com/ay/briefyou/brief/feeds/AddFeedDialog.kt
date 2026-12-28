package com.ay.briefyou.brief.feeds

import androidx.compose.foundation.text.input.clearText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.ay.briefyou.brief.ui.DialogConfirmButton
import com.ay.briefyou.brief.ui.sheetScrollFade
import com.ay.briefyou.R
import com.ay.briefyou.brief.ui.InWindowAlertDialog
import com.ay.briefyou.ui.component.FeedIcon
import com.ay.briefyou.ui.component.RenameDialog
import com.ay.briefyou.ui.component.base.BYTextField2
import com.ay.briefyou.ui.component.base.TextFieldDialog
import com.ay.briefyou.ui.ext.MimeType
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.interaction.alphaIndicationClickable
import com.ay.briefyou.ui.page.home.feeds.subscribe.SubscribeState
import com.ay.briefyou.ui.page.home.feeds.subscribe.SubscribeViewModel

/**
 * Add a feed, as a floating dialog like Change URL (drawn in the app's window, so the keyboard and
 * the cursor's handle behave): the address first, then the found feed with its settings in the
 * same design as a feed's options sheet (tiles, a sideways row of groups), and Subscribe.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddFeedDialog(viewModel: SubscribeViewModel) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState = viewModel.subscribeUiState.collectAsStateValue()
    val state = viewModel.subscribeState.collectAsStateValue()

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            it?.let { uri ->
                context.contentResolver.openInputStream(uri)?.let { input -> viewModel.importFromInputStream(input) }
            }
        }

    // Kept while it leaves (with its keyboard), so closing is not a cut: see LingerDialog.
    val visible = state is SubscribeState.Visible
    val last = androidx.compose.runtime.remember { arrayOfNulls<SubscribeState>(1) }
    if (visible) last[0] = state
    val shown = last[0] ?: return
    DisposableEffect(visible) { onDispose { if (visible) viewModel.cancelSearch() } }

    fun close() {
        focusManager.clearFocus()
        viewModel.hideDrawer()
    }

    // In a window of its own (no dialog host), like the dialogs over the option sheets. Drawn in
    // the app's window, every frame of the keyboard sliding re-laid out the whole feeds page
    // under it, which made the dialog lag.
    com.ay.briefyou.brief.ui.LingerDialog(visible) {
        com.ay.briefyou.brief.ui.OptionSheetDialogs { AddFeedDialogContent(viewModel, shown, uiState, { launcher.launch(it) }) { close() } }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddFeedDialogContent(
    viewModel: SubscribeViewModel,
    state: SubscribeState,
    uiState: com.ay.briefyou.ui.page.home.feeds.subscribe.SubscribeUiState,
    openFile: (Array<String>) -> Unit,
    close: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val configure = state as? SubscribeState.Configure
    // The feed's own picture (a podcast's cover), offered instead of the website's icon; used by default.
    val context = LocalContext.current
    val feedPicture = configure?.let { androidx.compose.runtime.remember(it.feedLink) { FeedPictures.get(context, it.feedLink) } }
    var useFeedPicture by androidx.compose.runtime.saveable.rememberSaveable(configure?.feedLink) { androidx.compose.runtime.mutableStateOf(true) }
    val websiteIcon = androidx.compose.runtime.remember(configure?.searchedFeed) { configure?.searchedFeed?.icon?.url }
    InWindowAlertDialog(
        keyboardFirst = true,
        plainIcon = configure != null, // Brief You: the feed's own picture is drawn as it is; the plain dialog keeps the cookie
        onDismissRequest = { close() },
        icon = {
            if (configure != null) {
                FeedIcon(
                    feedName = configure.searchedFeed.title,
                    iconUrl = if (feedPicture != null && useFeedPicture) feedPicture else websiteIcon,
                    size = 48.dp,
                )
            } else {
                Box(
                    modifier =
                        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.RssFeed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        },
        title = {
            if (configure != null) {
                // Tap the name to change it before subscribing.
                Text(
                    text = configure.searchedFeed.title ?: "",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alphaIndicationClickable { viewModel.showRenameDialog() },
                )
            } else {
                Text(
                    stringResource(
                        if (state is SubscribeState.Fetching) R.string.searching else R.string.add_feed_title
                    )
                )
            }
        },
        text = {
            AnimatedContent(
                targetState = state,
                transitionSpec = { (fadeIn() togetherWith fadeOut()).using(SizeTransform(clip = false)) },
                contentKey = { it is SubscribeState.Configure },
                label = "addFeed",
            ) { s ->
                when (s) {
                    is SubscribeState.Input -> {
                        val fetching = s is SubscribeState.Fetching
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.add_feed_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            BYTextField2(
                                state = s.linkState,
                                modifier = Modifier.fillMaxWidth(),
                                readOnly = fetching,
                                placeholder = stringResource(R.string.feed_or_site_url),
                                errorMessage = (s as? SubscribeState.Idle)?.errorMessage ?: "",
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                onKeyboardAction = KeyboardActionHandler { viewModel.searchFeed() },
                            )
                            // While it looks, a wavy line under the address.
                            AnimatedVisibility(
                                visible = fetching,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                            }
                        }
                    }

                    is SubscribeState.Configure -> {
                        val listScroll = rememberScrollState()
                        Column(modifier = Modifier.heightIn(max = 440.dp).sheetScrollFade(listScroll).verticalScroll(listScroll)) {
                            Text(
                                text = s.feedLink,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (feedPicture != null) {
                                Spacer(Modifier.height(14.dp))
                                IconSourceButtons(
                                    feedPictureUrl = feedPicture,
                                    websiteIconUrl = websiteIcon,
                                    feedName = configure.searchedFeed.title,
                                    feedPicture = useFeedPicture,
                                    onFeedPicture = { useFeedPicture = true },
                                    onWebsiteIcon = { useFeedPicture = false },
                                    // A picture that can't be loaded isn't used.
                                    onFeedPictureFailed = { useFeedPicture = false },
                                )
                            }
                            FeedPreview(s.searchedFeed, s.feedLink)
                            Spacer(Modifier.height(18.dp))
                            FeedOptions(
                                fullContent = s.fullContent,
                                browser = s.browser,
                                notification = s.notification,
                                onFullContent = { viewModel.toggleParseFullContentPreset() },
                                onBrowser = { viewModel.toggleOpenInBrowserPreset() },
                                onNotification = { viewModel.toggleAllowNotificationPreset() },
                                groups = s.groups,
                                selectedGroupId = s.selectedGroupId,
                                onGroupClick = { viewModel.selectedGroup(it) },
                                onAddNewGroup = { viewModel.showNewGroupDialog() },
                            )
                        }
                    }

                    SubscribeState.Hidden -> {}
                }
            }
        },
        confirmButton = {
            when (state) {
                is SubscribeState.Configure ->
                    DialogConfirmButton(
                        onClick = {
                            focusManager.clearFocus()
                            // The feed's own picture is kept once subscribed (whichever icon is chosen).
                            configure?.feedLink?.let { FeedPictures.keep(context, it) }
                            // The chosen icon: the feed's own picture, or the website's (as found).
                            if (feedPicture != null && useFeedPicture) {
                                FeedPictures.choose(context, configure.feedLink)
                                configure.searchedFeed.icon?.apply {
                                    link = feedPicture
                                    url = feedPicture
                                }
                            } else if (websiteIcon != null) {
                                configure?.searchedFeed?.icon?.apply {
                                    link = websiteIcon
                                    url = websiteIcon
                                }
                            }
                            viewModel.subscribe()
                        }
                    ) {
                        Text(stringResource(R.string.subscribe))
                    }

                is SubscribeState.Input ->
                    DialogConfirmButton(
                        enabled = state is SubscribeState.Idle && state.linkState.text.isNotBlank(),
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.searchFeed()
                        },
                    ) {
                        Text(stringResource(R.string.search))
                    }

                else -> {}
            }
        },
        dismissButton = {
            if (state is SubscribeState.Idle && state.importFromOpmlEnabled) {
                TextButton(
                    onClick = {
                        openFile(arrayOf(MimeType.ANY))
                        close()
                    }
                ) {
                    Text(stringResource(R.string.import_from_opml))
                }
            } else {
                TextButton(onClick = { close() }) { Text(stringResource(R.string.cancel)) }
            }
        },
    )

    RenameDialog(
        visible = uiState.renameDialogVisible,
        value = uiState.newName,
        onValueChange = { viewModel.inputNewName(it) },
        onDismissRequest = { viewModel.hideRenameDialog() },
        onConfirm = {
            viewModel.renameFeed()
            viewModel.hideRenameDialog()
        },
    )
    // The dialog's TextFieldState version (the value/onValueChange one is deprecated); the view model
    // still gets the name as it is typed, and the field starts empty each time the dialog opens.
    val groupName = androidx.compose.foundation.text.input.rememberTextFieldState()
    androidx.compose.runtime.LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { groupName.text.toString() }.collect { viewModel.inputNewGroup(it) }
    }
    androidx.compose.runtime.LaunchedEffect(uiState.newGroupDialogVisible) {
        if (!uiState.newGroupDialogVisible) groupName.clearText()
    }
    TextFieldDialog(
        textFieldState = groupName,
        visible = uiState.newGroupDialogVisible,
        title = stringResource(R.string.create_new_group),
        icon = Icons.Outlined.CreateNewFolder,
        placeholder = stringResource(R.string.name),
        onDismissRequest = { viewModel.hideNewGroupDialog() },
        onConfirm = { viewModel.addNewGroup() },
    )
}
