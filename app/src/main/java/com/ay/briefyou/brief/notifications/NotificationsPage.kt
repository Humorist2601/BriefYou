package com.ay.briefyou.brief.notifications

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Language
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.ay.briefyou.R
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.service.AccountService
import com.ay.briefyou.domain.service.RssService
import com.ay.briefyou.infrastructure.di.IODispatcher
import com.ay.briefyou.infrastructure.preference.isOn
import com.ay.briefyou.ui.component.base.Banner
import com.ay.briefyou.ui.component.base.DisplayText
import com.ay.briefyou.ui.component.base.FeedbackIconButton
import com.ay.briefyou.ui.component.base.BYScaffold
import com.ay.briefyou.ui.component.base.BYSwitch
import com.ay.briefyou.ui.component.base.Subtitle
import com.ay.briefyou.ui.component.base.Tips
import com.ay.briefyou.ui.ext.collectAsStateValue
import com.ay.briefyou.ui.ext.showToast
import com.ay.briefyou.ui.page.settings.SettingItem
import com.ay.briefyou.ui.theme.palette.onLight
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A feed with the name of its group. */
data class NotifyRow(val feed: Feed, val group: String)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotificationsViewModel
@Inject
constructor(
    private val accountService: AccountService,
    private val rssService: RssService,
    private val notificationHelper: NotificationHelper,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    /** Every feed of the account (null while it is read). */
    val rows: StateFlow<List<NotifyRow>?> =
        accountService.currentAccountFlow
            .filterNotNull()
            .flatMapLatest { rssService.get(it.type.id).pullFeeds() }
            .map<List<com.ay.briefyou.domain.model.group.GroupWithFeed>, List<NotifyRow>?> { groups ->
                groups.flatMap { g -> g.feeds.map { NotifyRow(it, g.group.name) } }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Posts a silent digest from the newest unread articles; false when nothing is unread. */
    suspend fun sendTest(): Boolean =
        withContext(ioDispatcher) { notificationHelper.sendTest(accountService.getCurrentAccountId()) }

    fun setAll(on: Boolean) {
        val all = rows.value.orEmpty().map { it.feed }
        viewModelScope.launch(ioDispatcher) {
            all.filter { it.isNotification != on }.forEach { rssService.get().updateFeed(it.copy(isNotification = on)) }
        }
    }

    fun set(feed: Feed, on: Boolean) {
        viewModelScope.launch(ioDispatcher) { rssService.get().updateFeed(feed.copy(isNotification = on)) }
    }

    // Full content and In browser exclude each other (as in the feed's own options sheet).
    fun setFull(feed: Feed, on: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            rssService.get().updateFeed(feed.copy(isFullContent = on, isBrowser = if (on) false else feed.isBrowser))
        }
    }

    fun setBrowser(feed: Feed, on: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            rssService.get().updateFeed(feed.copy(isBrowser = on, isFullContent = if (on) false else feed.isFullContent))
        }
    }

    fun setAllFull(on: Boolean) {
        val all = rows.value.orEmpty().map { it.feed }
        viewModelScope.launch(ioDispatcher) {
            all.filter { it.isFullContent != on }.forEach { setFullNow(it, on) }
        }
    }

    fun setAllBrowser(on: Boolean) {
        val all = rows.value.orEmpty().map { it.feed }
        viewModelScope.launch(ioDispatcher) {
            all.filter { it.isBrowser != on }.forEach { setBrowserNow(it, on) }
        }
    }

    private suspend fun setFullNow(feed: Feed, on: Boolean) =
        rssService.get().updateFeed(feed.copy(isFullContent = on, isBrowser = if (on) false else feed.isBrowser))

    private suspend fun setBrowserNow(feed: Feed, on: Boolean) =
        rssService.get().updateFeed(feed.copy(isBrowser = on, isFullContent = if (on) false else feed.isFullContent))
}

/**
 * Settings → Notifications: the feeds that notify, each with its switch, and a way into Android's
 * own settings for the app's notifications (sound, lock screen). A feed switched off stays in the
 * list until you leave, so it can be switched on again.
 */
@Composable
fun NotificationsPage(onBack: () -> Unit, viewModel: NotificationsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    // Brief You: tapping a feed opens the feed's own options sheet (Full content, In browser, Notify).
    val feedSheet = com.ay.briefyou.brief.ui.rememberSheetSwitch()
    val feedOptionViewModel: com.ay.briefyou.ui.page.home.feeds.drawer.feed.FeedOptionViewModel = hiltViewModel()
    val followsBrowser = com.ay.briefyou.infrastructure.preference.BriefSwitch.NotifyFollowsBrowser.isOn()
    val opensFlow = com.ay.briefyou.infrastructure.preference.BriefSwitch.NotifyOpensFlow.isOn()
    var pageDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val rows = viewModel.rows.collectAsStateValue()
    // The feeds that had each setting when the page opened, kept in the list while it is open (so a feed you
    // just switched off does not vanish from the filter under your finger).
    var openedWith by remember { mutableStateOf<Triple<Set<String>, Set<String>, Set<String>>?>(null) }
    LaunchedEffect(rows != null) {
        if (openedWith == null && rows != null) {
            openedWith = Triple(
                rows.filter { it.feed.isNotification }.map { it.feed.id }.toSet(),
                rows.filter { it.feed.isFullContent }.map { it.feed.id }.toSet(),
                rows.filter { it.feed.isBrowser }.map { it.feed.id }.toSet(),
            )
        }
    }
    // 0 = All, 1 = Notifying, 2 = Full content, 3 = In browser.
    var filter by remember { mutableStateOf(0) }
    val all = rows.orEmpty()
    val shown = when (filter) {
        1 -> all.filter { it.feed.isNotification || it.feed.id in (openedWith?.first ?: emptySet()) }
        2 -> all.filter { it.feed.isFullContent || it.feed.id in (openedWith?.second ?: emptySet()) }
        3 -> all.filter { it.feed.isBrowser || it.feed.id in (openedWith?.third ?: emptySet()) }
        else -> all
    }

    // Whether Android lets the app notify at all, checked again when coming back from its settings.
    var allowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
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
                item {
                    DisplayText(text = stringResource(R.string.feed_settings), desc = "")
                    Spacer(Modifier.height(8.dp))
                    if (!allowed) {
                        Banner(
                            modifier = Modifier.padding(bottom = 12.dp),
                            title = stringResource(R.string.notifications_off_title),
                            desc = stringResource(R.string.notifications_off_desc),
                            icon = Icons.Outlined.NotificationsOff,
                        ) {
                            openAndroidSettings(context)
                        }
                    }
                    com.ay.briefyou.brief.ui.SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.notification_page),
                            desc = stringResource(if (opensFlow) R.string.flow_page else R.string.feeds_page),
                            onClick = { pageDialog = true },
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.notify_follows_browser),
                            desc = stringResource(R.string.notify_follows_browser_desc),
                            descMaxLines = 3,
                            onClick = { com.ay.briefyou.infrastructure.preference.BriefSwitch.NotifyFollowsBrowser.put(context, scope, !followsBrowser) },
                        ) {
                            BYSwitch(activated = followsBrowser) {
                                com.ay.briefyou.infrastructure.preference.BriefSwitch.NotifyFollowsBrowser.put(context, scope, !followsBrowser)
                            }
                        }
                        SettingItem(
                            title = stringResource(R.string.notifications_android),
                            desc = stringResource(R.string.notifications_android_desc),
                            icon = Icons.Outlined.Settings,
                            onClick = { openAndroidSettings(context) },
                        ) {}
                        SettingItem(
                            title = stringResource(R.string.notifications_test),
                            desc = stringResource(R.string.notifications_test_desc),
                            icon = Icons.Outlined.Notifications,
                            onClick = {
                                scope.launch {
                                    when {
                                        !allowed -> context.showToast(context.getString(R.string.notifications_off_title))
                                        !viewModel.sendTest() -> context.showToast(context.getString(R.string.notifications_test_none))
                                    }
                                }
                            },
                        ) {}
                    }
                    Spacer(Modifier.height(24.dp))
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.notifications_feeds),
                    )
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier
                            .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 4.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            stringResource(R.string.feeds_filter_all, all.size),
                            stringResource(R.string.feeds_filter_notifying, all.count { it.feed.isNotification }),
                            stringResource(R.string.feeds_filter_full, all.count { it.feed.isFullContent }),
                            stringResource(R.string.feeds_filter_browser, all.count { it.feed.isBrowser }),
                        ).forEachIndexed { index, label ->
                            androidx.compose.material3.FilterChip(
                                selected = filter == index,
                                onClick = { filter = index },
                                label = { androidx.compose.material3.Text(label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (rows != null && shown.isEmpty()) {
                    item { Tips(text = stringResource(if (filter == 0 || filter == 1) R.string.notifications_none else R.string.feeds_filter_empty)) }
                } else if (shown.isNotEmpty()) {
                    // Lazy rows (72+ feeds with icons were all built at once when the page opened), each its own joined card.
                    val withAll = filter == 0
                    val count = shown.size + if (withAll) 1 else 0
                    if (withAll) {
                        item(key = "all-feeds") {
                            val fs = all.map { it.feed }
                            FeedCard(com.ay.briefyou.brief.ui.groupShape(0, count)) {
                                FeedToggleRow(
                                    title = stringResource(R.string.feeds_all),
                                    desc = stringResource(R.string.feeds_all_desc),
                                    full = fs.isNotEmpty() && fs.all { it.isFullContent },
                                    browser = fs.isNotEmpty() && fs.all { it.isBrowser },
                                    notify = fs.isNotEmpty() && fs.all { it.isNotification },
                                    onFull = { viewModel.setAllFull(it) },
                                    onBrowser = { viewModel.setAllBrowser(it) },
                                    onNotify = { viewModel.setAll(it) },
                                )
                            }
                        }
                    }
                    itemsIndexed(shown, key = { _, row -> row.feed.id }) { index, row ->
                        FeedCard(com.ay.briefyou.brief.ui.groupShape(index + if (withAll) 1 else 0, count)) {
                            FeedToggleRow(
                                title = row.feed.name,
                                desc = row.group.takeIf { it.isNotBlank() },
                                icon = {
                                    com.ay.briefyou.ui.component.FeedIcon(
                                        feedName = row.feed.name,
                                        iconUrl = row.feed.icon,
                                        size = 40.dp,
                                    )
                                },
                                full = row.feed.isFullContent,
                                browser = row.feed.isBrowser,
                                notify = row.feed.isNotification,
                                onFull = { viewModel.setFull(row.feed, it) },
                                onBrowser = { viewModel.setBrowser(row.feed, it) },
                                onNotify = { viewModel.set(row.feed, it) },
                                // The name and icon still open the feed's own sheet (group, icon, delete…).
                                onClick = { scope.launch { feedOptionViewModel.fetchFeed(row.feed.id); feedSheet.show() } },
                            )
                        }
                    }
                    item(key = "tips") { Tips(text = stringResource(R.string.notifications_tips)) }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
    com.ay.briefyou.ui.page.home.feeds.drawer.feed.FeedOptionDrawer(drawerState = feedSheet)

    com.ay.briefyou.ui.component.base.RadioDialog(
        visible = pageDialog,
        title = stringResource(R.string.notification_page),
        icon = com.ay.briefyou.brief.ui.SettingIcons.InitialPage,
        options = listOf(false, true).map { flow ->
            com.ay.briefyou.ui.component.base.RadioDialogOption(
                text = stringResource(if (flow) R.string.flow_page else R.string.feeds_page),
                selected = flow == opensFlow,
            ) {
                com.ay.briefyou.infrastructure.preference.BriefSwitch.NotifyOpensFlow.put(context, scope, flow)
            }
        },
        onDismissRequest = { pageDialog = false },
    )
}

/** One joined card of the feed list (its corners follow its place in the list). */
@Composable
private fun FeedCard(shape: androidx.compose.ui.graphics.Shape, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 3.dp)) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) { content() }
    }
}

/**
 * A feed row: its icon, name and group, and three round buttons that switch what the feed is set to,
 * right in the list: Full content, In browser, Notifications. On = filled, off = outlined.
 */
@Composable
private fun FeedToggleRow(
    title: String,
    desc: String?,
    icon: (@Composable () -> Unit)? = null,
    full: Boolean,
    browser: Boolean,
    notify: Boolean,
    onFull: (Boolean) -> Unit,
    onBrowser: (Boolean) -> Unit,
    onNotify: (Boolean) -> Unit,
    onClick: (() -> Unit)? = null,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (icon != null) 12.dp else 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .weight(1f)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            icon?.invoke()
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                androidx.compose.material3.Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (desc != null) {
                    androidx.compose.material3.Text(
                        text = desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
        androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
            RoundToggle(
                on = full,
                icon = Icons.AutoMirrored.Outlined.Article,
                label = stringResource(R.string.feed_line_full),
                onChange = onFull,
            )
            RoundToggle(
                on = browser,
                icon = Icons.Outlined.Language,
                label = stringResource(R.string.feed_line_browser),
                onChange = onBrowser,
            )
            RoundToggle(
                on = notify,
                icon = if (notify) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                label = stringResource(R.string.feed_line_notifying),
                onChange = onNotify,
            )
        }
    }
}

@Composable
private fun RoundToggle(on: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (on) colors.primary else Color.Transparent)
            .then(if (on) Modifier else Modifier.border(1.dp, colors.outlineVariant, CircleShape))
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (on) colors.onPrimary else colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun openAndroidSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
