package com.ay.briefyou.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.ColorFilter
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.Row
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.layout.fillMaxHeight
import androidx.glance.text.TextAlign
import android.text.format.DateUtils
import androidx.compose.ui.unit.Dp
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.EntryPointAccessors
import com.ay.briefyou.brief.app.BriefShortcuts
import com.ay.briefyou.brief.filters.WatchedWords
import com.ay.briefyou.ui.page.common.ExtraName
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.item
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.android.MainActivity
import com.ay.briefyou.ui.ext.collectAsStateValue

@AndroidEntryPoint
open class ArticleListWidgetReceiver : GlanceAppWidgetReceiver() {
    @Inject lateinit var repository: WidgetRepository

    override val glanceAppWidget: GlanceAppWidget = ArticleListWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        repository.clearConfig(appWidgetIds)
    }
}

class ArticleListWidget() : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*>?
        get() =
            object : GlanceStateDefinition<Preferences> {
                override fun getLocation(context: Context, fileKey: String): File {
                    TODO("Not yet implemented")
                }

                override suspend fun getDataStore(
                    context: Context,
                    fileKey: String,
                ): DataStore<Preferences> {
                    return context.widgetDataStore
                }
            }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repository = WidgetRepository.get(context)
        val config = repository.getDefaultConfig()
        val data = withContext(Dispatchers.IO) { repository.getData(config.dataSource).first() }
        WatchedWords.load(context)
        provideContent {
            GlanceTheme {
                WidgetContainer {
                    ArticleList(data, config.dataSource, config.theme)
                }
            }
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = WidgetRepository.get(context)
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        WatchedWords.load(context)
        val initialConfig = repository.getConfig(widgetId)
        val configFlow = repository.getConfigFlow(widgetId)

        val initialData =
            withContext(Dispatchers.IO) { repository.getData(initialConfig.dataSource).first() }

        provideContent {
            val config = configFlow.collectAsStateValue(initialConfig)
            val (theme, dataSource) = config

            val data =
                remember(dataSource) { repository.getData(dataSource) }
                    .collectAsStateValue(initialData)

            GlanceTheme { WidgetContainer { ArticleList(data, dataSource, theme) } }
        }
    }
}

@GlanceComposable
@Composable
fun WidgetContainer(modifier: GlanceModifier = GlanceModifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .appWidgetBackground()
            .widgetCornerRadius(),
        content = { content() },
    )
}

private fun GlanceModifier.widgetCornerRadius(): GlanceModifier {
    val cornerRadiusModifier =
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
        } else {
            GlanceModifier
        }

    return this.then(cornerRadiusModifier)
}

/** Marks one article read from the widget's round check button. */
class MarkReadAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ActionParameters.Key<String>(ExtraName.ARTICLE_ID)] ?: return
        EntryPointAccessors.fromApplication(
                context.applicationContext,
                BriefShortcuts.Dependencies::class.java,
            )
            .rssService()
            .get()
            .batchMarkAsRead(setOf(id), isUnread = false)
        ArticleListWidget().updateAll(context)
        ArticleCardWidget().updateAll(context)
        UnreadWidget().updateAll(context)
    }
}

private fun relativeTime(date: Long): String =
    if (date <= 0L) ""
    else
        DateUtils.getRelativeTimeSpanString(
                date,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
            )
            .toString()

private fun fontFamily(theme: Theme) =
    when (theme) {
        Theme.Serif -> FontFamily.Serif
        Theme.SansSerif -> FontFamily.SansSerif
    }

@GlanceComposable
@Composable
private fun RoundIcon(
    icon: Int,
    description: String,
    size: Dp,
    background: androidx.glance.unit.ColorProvider,
    tint: androidx.glance.unit.ColorProvider,
    modifier: GlanceModifier,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Image(
            provider = ImageProvider(R.drawable.widget_circle),
            contentDescription = null,
            colorFilter = ColorFilter.tint(background),
            modifier = GlanceModifier.fillMaxSize(),
        )
        Image(
            provider = ImageProvider(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(tint),
            modifier = GlanceModifier.size(size * 0.55f),
        )
    }
}

/** The title, a chip with how many are unread, and a button to sync. */
@GlanceComposable
@Composable
fun Header(text: String, total: Int, theme: Theme, modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
    ) {
        Text(
            text = text,
            style =
                TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    fontFamily = fontFamily(theme),
                ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        if (total > 0) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    provider = ImageProvider(R.drawable.widget_pill),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.primaryContainer),
                    contentScale = androidx.glance.layout.ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxSize(),
                )
                Text(
                    text = context.getString(R.string.widget_header_count, total),
                    style =
                        TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                        ),
                    maxLines = 1,
                    modifier = GlanceModifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Spacer(GlanceModifier.width(8.dp))
        }
        RoundIcon(
            icon = R.drawable.ic_widget_refresh,
            description = context.getString(R.string.widget_refresh),
            size = 36.dp,
            background = colors.secondaryContainer,
            tint = colors.onSecondaryContainer,
            modifier = GlanceModifier.clickable(actionRunCallback<SyncAction>()),
        )
    }
}

@Composable
fun ArticleList(
    data: WidgetData,
    dataSource: DataSource,
    theme: Theme,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val items = data.articles
    val openList = actionStartActivity<MainActivity>(makeActionParameters(null, dataSource))

    Column(modifier = modifier.fillMaxSize()) {
        Header(data.title, data.unreadTotal, theme)

        if (items.isEmpty()) {
            Column(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = GlanceModifier.fillMaxSize().padding(16.dp).clickable(openList),
            ) {
                RoundIcon(
                    icon = R.drawable.ic_widget_check,
                    description = "",
                    size = 56.dp,
                    background = colors.primaryContainer,
                    tint = colors.onPrimaryContainer,
                    modifier = GlanceModifier,
                )
                Spacer(GlanceModifier.size(10.dp))
                Text(
                    context.getString(R.string.widget_all_caught_up),
                    style =
                        TextStyle(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                        ),
                )
                Text(
                    context.getString(R.string.widget_all_caught_up_desc),
                    style =
                        TextStyle(
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        ),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp)) {
                itemsIndexed(items) { index, article ->
                    ArticleRow(article, index, items.size, dataSource, theme)
                }
                val more = data.unreadTotal - items.size
                if (more > 0) {
                    item {
                        Text(
                            text = context.getString(R.string.widget_more, more),
                            style =
                                TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary,
                                    textAlign = TextAlign.Center,
                                ),
                            modifier =
                                GlanceModifier.fillMaxWidth()
                                    .padding(vertical = 10.dp)
                                    .clickable(openList),
                        )
                    }
                }
                item { Spacer(modifier = GlanceModifier.height(8.dp)) }
            }
        }
    }
}

/** One headline, joined to its neighbors like the app's lists; a watched word makes it tertiary. */
@GlanceComposable
@Composable
fun ArticleRow(article: Article, index: Int, count: Int, dataSource: DataSource, theme: Theme) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val watched = WatchedWords.match(article.title)
    val shape =
        when {
            count == 1 -> R.drawable.widget_row_single
            index == 0 -> R.drawable.widget_row_top
            index == count - 1 -> R.drawable.widget_row_bottom
            else -> R.drawable.widget_row_middle
        }
    val fill = if (watched != null) colors.tertiaryContainer else colors.surfaceVariant
    val ink = if (watched != null) colors.onTertiaryContainer else colors.onSurface
    val accent = if (watched != null) colors.onTertiaryContainer else colors.primary
    val time = relativeTime(article.date)
    val meta =
        when {
            watched != null -> "$watched \u00B7 ${article.feedName}"
            time.isNotEmpty() -> "${article.feedName} \u00B7 $time"
            else -> article.feedName
        }

    Box(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 3.dp)) {
        Box(modifier = GlanceModifier.fillMaxWidth()) {
            Image(
                provider = ImageProvider(shape),
                contentDescription = null,
                colorFilter = ColorFilter.tint(fill),
                contentScale = androidx.glance.layout.ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    GlanceModifier.fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                        .clickable(
                            actionStartActivity<MainActivity>(makeActionParameters(article, dataSource))
                        ),
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (watched != null) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_digest_watch),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(accent),
                                modifier = GlanceModifier.size(12.dp),
                            )
                            Spacer(GlanceModifier.width(4.dp))
                        }
                        Text(
                            text = meta,
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = article.title,
                        style =
                            TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = ink,
                                fontFamily = fontFamily(theme),
                            ),
                        maxLines = 2,
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                RoundIcon(
                    icon = R.drawable.ic_widget_check,
                    description = context.getString(R.string.widget_mark_read),
                    size = 36.dp,
                    background = colors.surface,
                    tint = colors.primary,
                    modifier =
                        GlanceModifier.clickable(
                            actionRunCallback<MarkReadAction>(
                                actionParametersOf(ActionParameters.Key<String>(ExtraName.ARTICLE_ID) to article.id)
                            )
                        ),
                )
            }
        }
    }
}
