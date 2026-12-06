package com.ay.briefyou.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.ay.briefyou.R
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.ui.ext.collectAsStateValue
import timber.log.Timber

/** Brief You: the Unread count widget: the Home screen's number in its cookie, on the hero's gradient. */
@AndroidEntryPoint
open class UnreadWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UnreadWidget()
}

class UnreadWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        runCatching {
                val summary =
                    withContext(Dispatchers.IO) { WidgetRepository.get(context).unreadSummary().first() }
                provideContent { GlanceTheme { UnreadContent(summary) } }
            }
            .onFailure { Timber.e(it) }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = WidgetRepository.get(context)
        val initial = withContext(Dispatchers.IO) { repository.unreadSummary().first() }
        provideContent {
            val summary =
                remember { repository.unreadSummary() }.collectAsStateValue(initial)
            GlanceTheme { UnreadContent(summary) }
        }
    }
}

/** "oldest waited 3 days" / "5 hours" / "all of them are fresh" / "All caught up". */
internal fun waitedText(context: Context, summary: UnreadSummary): String {
    if (summary.count == 0) return context.getString(R.string.widget_all_caught_up)
    val oldest = summary.oldest ?: return context.getString(R.string.widget_fresh)
    val millis = (System.currentTimeMillis() - oldest).coerceAtLeast(0)
    val days = TimeUnit.MILLISECONDS.toDays(millis).toInt()
    val hours = TimeUnit.MILLISECONDS.toHours(millis).toInt()
    return when {
        days >= 1 -> context.resources.getQuantityString(R.plurals.widget_waited_days, days, days)
        hours >= 1 -> context.resources.getQuantityString(R.plurals.widget_waited_hours, hours, hours)
        else -> context.getString(R.string.widget_fresh)
    }
}

@SuppressLint("RestrictedApi")
@Composable
private fun UnreadContent(summary: UnreadSummary) {
    val context = LocalContext.current
    val size = LocalSize.current
    val colors = GlanceTheme.colors
    val top = colors.primaryContainer.getColor(context).toArgb()
    val bottom = colors.surface.getColor(context).toArgb()
    val ink = colors.onPrimaryContainer.getColor(context).toArgb()
    val cookieColor = colors.primary.getColor(context).toArgb()
    val onCookie = colors.onPrimary.getColor(context).toArgb()
    val shape = (ink and 0x00FFFFFF) or 0x1A000000

    val wide = size.width >= size.height * 1.5f
    val short = size.height < 80.dp
    val pad = if (short) 8.dp else 14.dp
    val cookieDp: Dp = if (wide) minOf(size.height - pad * 2, 104.dp) else minOf(size.width * 0.5f, size.height * 0.46f)
    val textWidth: Dp = if (wide) size.width - cookieDp - pad * 2 - 12.dp else size.width - pad * 2

    val background = remember(size, top, bottom, shape) {
        WidgetBitmaps.hero(context, size.width.value, size.height.value, top, bottom, shape)
    }
    val countText = summary.count.toString()
    val cookie = remember(cookieDp, countText, cookieColor, onCookie) {
        WidgetBitmaps.cookieCount(context, cookieDp.value, countText, cookieColor, onCookie)
    }
    val word = remember(textWidth, ink, short) {
        WidgetBitmaps.text(context, context.getString(R.string.widget_unread_word), textWidth.value, if (short) 17f else 22f, ink, serif = false, maxLines = 1)
    }
    val line = waitedText(context, summary)
    val sub = remember(textWidth, ink, line, short) {
        WidgetBitmaps.text(context, line, textWidth.value, if (short) 11f else 13f, (ink and 0x00FFFFFF) or 0xB3000000.toInt(), serif = false, maxLines = 2)
    }

    Box(
        modifier =
            GlanceModifier.fillMaxSize()
                .clickable(actionStartActivity(BriefShortcuts.intent(context, BriefShortcuts.Action.Unread))),
    ) {
        Image(
            provider = ImageProvider(background),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize(),
        )
        val cookieImage: @Composable () -> Unit = {
            Image(
                provider = ImageProvider(cookie),
                contentDescription = "$countText ${context.getString(R.string.widget_unread_word)}",
                modifier = GlanceModifier.size(cookieDp),
            )
        }
        val texts: @Composable () -> Unit = {
            Image(provider = ImageProvider(word), contentDescription = null)
            Image(provider = ImageProvider(sub), contentDescription = null)
        }
        if (wide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier.fillMaxSize().padding(pad),
            ) {
                cookieImage()
                Spacer(GlanceModifier.width(12.dp))
                Column { texts() }
            }
        } else {
            Column(
                verticalAlignment = Alignment.Bottom,
                modifier = GlanceModifier.fillMaxSize().padding(pad),
            ) {
                cookieImage()
                Spacer(GlanceModifier.size(8.dp))
                texts()
            }
        }
    }
}
