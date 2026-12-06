package com.ay.briefyou.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import com.ay.briefyou.R
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.brief.app.BriefShortcuts.Action as Shortcut

/** Brief You: the Shortcuts widget: Triage as a pill, then Unread, Starred and Sync as round buttons. */
@AndroidEntryPoint
open class ShortcutsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShortcutsWidget()
}

class ShortcutsWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { GlanceTheme { WidgetContainer { ShortcutsContent() } } }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { GlanceTheme { WidgetContainer { ShortcutsContent() } } }
    }
}

/** Syncs every feed, like the Sync now shortcut. */
class SyncAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        EntryPointAccessors.fromApplication(
                context.applicationContext,
                BriefShortcuts.Dependencies::class.java,
            )
            .rssService()
            .get()
            .doSyncOneTime()
    }
}

@Composable
private fun ShortcutsContent() {
    val context = LocalContext.current
    val size = LocalSize.current
    val colors = GlanceTheme.colors
    val button = minOf(size.height - 16.dp, 52.dp)

    fun open(action: Shortcut): Action = actionStartActivity(BriefShortcuts.intent(context, action))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        // Triage: a wide pill that takes the space the round buttons leave.
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(open(Shortcut.Triage)),
        ) {
            Image(
                provider = ImageProvider(R.drawable.widget_pill),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.primary),
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_triage),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.onPrimary),
                    modifier = GlanceModifier.size(20.dp),
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    context.getString(R.string.shortcut_triage),
                    style = TextStyle(color = colors.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
        RoundButton(R.drawable.ic_widget_unread, context.getString(R.string.shortcut_unread), button, open(Shortcut.Unread))
        RoundButton(R.drawable.ic_widget_star, context.getString(R.string.starred), button, open(Shortcut.Starred))
        RoundButton(R.drawable.ic_widget_refresh, context.getString(R.string.shortcut_sync), button, actionRunCallback<SyncAction>())
    }
}

@Composable
private fun RoundButton(icon: Int, description: String, size: androidx.compose.ui.unit.Dp, action: Action) {
    val colors = GlanceTheme.colors
    Spacer(GlanceModifier.width(8.dp))
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.size(size).clickable(action),
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_circle),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.secondaryContainer),
            modifier = GlanceModifier.fillMaxSize(),
        )
        Image(
            provider = ImageProvider(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(colors.onSecondaryContainer),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}
