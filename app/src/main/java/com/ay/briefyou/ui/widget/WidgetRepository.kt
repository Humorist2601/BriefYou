package com.ay.briefyou.ui.widget

import com.ay.briefyou.brief.reading.FeedContent // Brief You
import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmapOrNull
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import coil3.imageLoader // Brief You: Coil 3
import coil3.toBitmap // Brief You: Coil 3
import coil3.request.ImageRequest // Brief You: Coil 3
import coil3.size.Dimension // Brief You: Coil 3
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import com.ay.briefyou.R
import com.ay.briefyou.domain.repository.ArticleDao
import com.ay.briefyou.domain.repository.FeedDao
import com.ay.briefyou.domain.repository.GroupDao
import com.ay.briefyou.domain.service.AccountService
import com.ay.briefyou.infrastructure.di.ApplicationScope

internal val Context.widgetDataStore by preferencesDataStore("widgets")

@Singleton
class WidgetRepository
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val coroutineScope: CoroutineScope,
    private val articleDao: ArticleDao,
    private val feedDao: FeedDao,
    private val groupDao: GroupDao,
    private val accountService: AccountService,
) {

    private val json = Json { ignoreUnknownKeys = true }

    private fun Context.getConfigFlow(
        widgetId: Int,
        default: WidgetConfig = WidgetConfig.default(accountService.getCurrentAccountId()),
    ): Flow<WidgetConfig> =
        widgetDataStore.data.map {
            val string = it[stringPreferencesKey(widgetId.toString())]
            if (string == null) default
            else
                runCatching { json.decodeFromString<WidgetConfig>(string) }
                    .getOrDefault(default)
        }

    private suspend fun Context.writeConfig(widgetId: Int, config: WidgetConfig) =
        withContext(Dispatchers.IO) {
            widgetDataStore.edit { preferences ->
                val configString =
                    runCatching { json.encodeToString(config) }.getOrNull() ?: return@edit
                preferences[stringPreferencesKey(widgetId.toString())] = configString
            }
        }

    fun getCurrentDataSources(): Flow<List<NamedDataSource>> =
        accountService.currentAccountFlow.mapNotNull { account ->
            val accountId = account?.id!!
            val feeds = feedDao.queryAll(accountId)
            val groups = groupDao.queryAll(accountId)
            buildList {
                add(NamedDataSource(name = account.name, DataSource.Account(accountId)))
                groups.mapTo(this) {
                    NamedDataSource(name = it.name, dataSource = DataSource.Group(it.id))
                }
                feeds.mapTo(this) {
                    NamedDataSource(name = it.name, dataSource = DataSource.Feed(it.id))
                }
            }
        }

    fun getDefaultConfig() = WidgetConfig.default(accountService.getCurrentAccountId())

    suspend fun writeConfig(widgetId: Int, config: WidgetConfig) =
        context.writeConfig(widgetId, config)

    suspend fun getConfig(widgetId: Int): WidgetConfig = getConfigFlow(widgetId).first()

    fun getConfigFlow(widgetId: Int): Flow<WidgetConfig> = context.getConfigFlow(widgetId)

    fun clearConfig(widgetIds: IntArray) =
        coroutineScope.launch(Dispatchers.IO) {
            context.widgetDataStore.edit { preferences ->
                widgetIds.forEach { preferences.remove(stringPreferencesKey(it.toString())) }
            }
        }

    private fun getArticles(dataSource: DataSource): Flow<List<Article>> =
        when (dataSource) {
            is DataSource.Account ->
                articleDao.queryLatestUnreadArticles(
                    accountId = dataSource.accountId,
                    limit = LIST_LIMIT,
                )
            is DataSource.Feed ->
                articleDao.queryLatestUnreadArticlesFromFeed(
                    feedId = dataSource.feedId,
                    limit = LIST_LIMIT,
                )
            is DataSource.Group ->
                articleDao.queryLatestUnreadArticlesFromGroup(
                    groupId = dataSource.groupId,
                    limit = LIST_LIMIT,
                )
        }.map { items ->
            items.map { (article, feed) ->
                Article(
                    title = article.title,
                    imgUrl = FeedContent.listImage(article.img, article.link), // Brief You
                    feedName = feed.name,
                    id = article.id,
                    date = article.date.time,
                )
            }
        }

    private fun getUnreadTotal(dataSource: DataSource): Flow<Int> =
        when (dataSource) {
            is DataSource.Account -> articleDao.queryUnreadTotal(dataSource.accountId)
            is DataSource.Feed -> articleDao.queryUnreadTotalOfFeed(dataSource.feedId)
            is DataSource.Group -> articleDao.queryUnreadTotalOfGroup(dataSource.groupId)
        }

    fun getData(dataSource: DataSource): Flow<WidgetData> {
        return combine(getArticles(dataSource), getUnreadTotal(dataSource)) { articles, total ->
            val title =
                when (dataSource) {
                    is DataSource.Account -> context.getString(R.string.unread)
                    is DataSource.Feed ->
                        feedDao.queryById(dataSource.feedId)?.name
                            ?: context.getString(R.string.unread)
                    is DataSource.Group ->
                        groupDao.queryById(dataSource.groupId)?.name
                            ?: context.getString(R.string.unread)
                }
            WidgetData(title, articles, total)
        }
    }

    /** Brief You: the Unread widget's numbers: how many unread, and when the oldest was published. */
    fun unreadSummary(): Flow<UnreadSummary> {
        val accountId = accountService.getCurrentAccountId()
        return combine(
            articleDao.queryUnreadTotal(accountId),
            articleDao.queryOldestUnreadDate(accountId),
        ) { count, oldest ->
            UnreadSummary(count, if (count > 0) oldest else null)
        }
    }

    suspend fun fetchBitmap(imgUrl: String?): Bitmap? {
        if (imgUrl == null) return null
        return withContext(Dispatchers.IO) {
            val link = imgUrl
            val imageLoader = context.imageLoader
            imageLoader
                .execute(
                    ImageRequest.Builder(context)
                        .data(link)
                        // Android 17 caps a widget picture's memory: at most 600 x 600.
                        .size(width = Dimension.Pixels(600), height = Dimension.Pixels(600))
                        .build()
                )
                .image // Brief You: Coil 3
                ?.toBitmap() // Brief You
        }
    }

    @InstallIn(SingletonComponent::class)
    @EntryPoint
    interface WidgetEntryPoint {
        fun repository(): WidgetRepository
    }

    companion object {
        /** Brief You: how many headlines the Headlines widget keeps ready for a tall size (each is a picture, so not more). */
        const val LIST_LIMIT = 15

        fun get(context: Context): WidgetRepository {
            return EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java,
                )
                .repository()
        }
    }
}

data class NamedDataSource(val name: String, val dataSource: DataSource)

data class WidgetData(val title: String, val articles: List<Article>, val unreadTotal: Int = articles.size)

/** Brief You: [count] unread articles; [oldest] is when the oldest was published (milliseconds), null when none. */
data class UnreadSummary(val count: Int, val oldest: Long?)

data class Article(
    val id: String,
    val title: String,
    val imgUrl: String? = null,
    val feedName: String,
    val date: Long = 0L,
)
