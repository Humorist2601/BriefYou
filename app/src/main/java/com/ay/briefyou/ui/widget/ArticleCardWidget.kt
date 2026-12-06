package com.ay.briefyou.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.LocalSize
import androidx.compose.ui.graphics.toArgb
import androidx.glance.layout.size
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.wrapContentSize
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.ay.briefyou.R
import com.ay.briefyou.infrastructure.android.MainActivity
import com.ay.briefyou.ui.ext.collectAsStateValue
import timber.log.Timber

@AndroidEntryPoint
open class ArticleCardWidgetReceiver : GlanceAppWidgetReceiver() {
    @Inject lateinit var repository: WidgetRepository
    override val glanceAppWidget: GlanceAppWidget = ArticleCardWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        repository.clearConfig(appWidgetIds)
    }
}

class ArticleCardWidget() : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        runCatching {
                val repository = WidgetRepository.get(context)
                val config = repository.getDefaultConfig()
                val data =
                    withContext(Dispatchers.IO) { repository.getData(config.dataSource).first() }
                val article =
                    data.articles.let {
                        it.firstOrNull { !it.imgUrl.isNullOrEmpty() } ?: it.firstOrNull()
                    }
                val bitmap = repository.fetchBitmap(article?.imgUrl)

                provideContent {
                    GlanceTheme {
                        GlanceTheme {
                            ArticleCard(
                                article = article,
                                dataSource = config.dataSource,
                                bitmap = bitmap,
                            )
                        }
                    }
                }
            }
            .onFailure { Timber.e(it) }
    }

    @SuppressLint("RestrictedApi")
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = WidgetRepository.get(context)
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        val initialConfig = repository.getConfig(widgetId)

        val initialData =
            withContext(Dispatchers.IO) { repository.getData(initialConfig.dataSource).first() }

        val configFlow = repository.getConfigFlow(widgetId)

        val initialArticle =
            withContext(Dispatchers.IO) {
                initialData.articles.let {
                    it.firstOrNull { !it.imgUrl.isNullOrEmpty() } ?: it.firstOrNull()
                }
            }

        val initialBitmap = repository.fetchBitmap(initialArticle?.imgUrl)

        provideContent {
            val (_, dataSource) = configFlow.collectAsStateValue(initialConfig)

            val articleFlow =
                remember(dataSource) { repository.getData(dataSource) }
                    .map {
                        it.articles.let {
                            it.firstOrNull { !it.imgUrl.isNullOrEmpty() } ?: it.firstOrNull()
                        }
                    }

            val article = articleFlow.collectAsStateValue(initialArticle)

            val bitmap =
                articleFlow
                    .map { repository.fetchBitmap(it?.imgUrl) }
                    .collectAsStateValue(initialBitmap)

            GlanceTheme { ArticleCard(article = article, dataSource = dataSource, bitmap = bitmap) }
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
fun ArticleCard(
    article: Article?,
    bitmap: Bitmap?,
    dataSource: DataSource,
    modifier: GlanceModifier = GlanceModifier,
) {

    val context = LocalContext.current
    val size = LocalSize.current
    val colors = GlanceTheme.colors
    val onImage = bitmap != null

    val ink = if (onImage) Color.White.toArgb() else colors.onPrimaryContainer.getColor(context).toArgb()
    val top = colors.primaryContainer.getColor(context).toArgb()
    val bottom = colors.surface.getColor(context).toArgb()
    val shape = (ink and 0x00FFFFFF) or 0x1A000000
    val parameters = makeActionParameters(article, dataSource)

    val pad = 14.dp
    val textWidth = size.width - pad * 2
    val textSp = if (size.height >= 150.dp) 18f else 15f
    val lines = ((size.height.value - 28f - 34f) / (textSp * 1.3f)).toInt().coerceIn(2, 7)

    val headline =
        remember(article?.title, textWidth, ink, textSp, lines) {
            WidgetBitmaps.text(
                context,
                article?.title ?: context.getString(R.string.widget_all_caught_up),
                textWidth.value,
                textSp,
                ink,
                serif = article != null,
                maxLines = lines,
                lineHeight = 1.1f,
            )
        }
    val background =
        if (onImage) null
        else
            remember(size, top, bottom, shape) {
                WidgetBitmaps.hero(context, size.width.value, size.height.value, top, bottom, shape)
            }

    WidgetContainer(modifier = modifier) {
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier =
                GlanceModifier.fillMaxSize()
                    .clickable(actionStartActivity<MainActivity>(parameters)),
        ) {
            if (bitmap != null) {
                Spacer(
                    modifier =
                        GlanceModifier.fillMaxSize()
                            .background(
                                imageProvider = ImageProvider(bitmap),
                                contentScale = ContentScale.Crop,
                            )
                )
                Spacer(
                    modifier =
                        GlanceModifier.fillMaxSize()
                            .background(imageProvider = ImageProvider(R.drawable.scrim_gradient))
                )
            } else if (background != null) {
                Image(
                    provider = ImageProvider(background),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            }

            Column(GlanceModifier.padding(pad)) {
                if (article != null) {
                    // The feed and how long ago, on a pill.
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            provider = ImageProvider(R.drawable.widget_pill),
                            contentDescription = null,
                            colorFilter =
                                androidx.glance.ColorFilter.tint(
                                    if (onImage) ColorProvider(Color(0x66000000)) else colors.primary
                                ),
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier.fillMaxSize(),
                        )
                        Text(
                            article.feedName,
                            style =
                                TextStyle(
                                    color = if (onImage) ColorProvider(Color.White) else colors.onPrimary,
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            maxLines = 1,
                            modifier = GlanceModifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(GlanceModifier.size(6.dp))
                }
                Image(
                    provider = ImageProvider(headline),
                    contentDescription = article?.title,
                    modifier = GlanceModifier.wrapContentSize(),
                )
            }
        }
    }
}
