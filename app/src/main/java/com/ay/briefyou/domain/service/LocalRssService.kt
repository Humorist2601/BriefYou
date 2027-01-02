package com.ay.briefyou.domain.service

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import com.ay.briefyou.domain.data.SyncLogger
import com.ay.briefyou.domain.model.account.AccountType
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.feed.FeedWithArticle
import com.ay.briefyou.domain.repository.ArticleDao
import com.ay.briefyou.domain.repository.FeedDao
import com.ay.briefyou.domain.repository.GroupDao
import com.ay.briefyou.brief.notifications.NotificationHelper // Brief You
import com.ay.briefyou.infrastructure.di.DefaultDispatcher
import com.ay.briefyou.infrastructure.di.IODispatcher
import com.ay.briefyou.infrastructure.rss.RssHelper
import timber.log.Timber

private const val TAG = "LocalRssService"

class LocalRssService
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val articleDao: ArticleDao,
    private val feedDao: FeedDao,
    private val rssHelper: RssHelper,
    private val notificationHelper: NotificationHelper,
    private val groupDao: GroupDao,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    private val workManager: WorkManager,
    private val accountService: AccountService,
    private val syncLogger: SyncLogger,
) :
    AbstractRssRepository(
        articleDao,
        groupDao,
        feedDao,
        workManager,
        rssHelper,
        notificationHelper,
        ioDispatcher,
        defaultDispatcher,
        accountService,
    ) {

    override suspend fun sync(
        accountId: Int,
        feedId: String?,
        groupId: String?
    ): ListenableWorker.Result =
        syncWith(accountId, touchAccount = true) {
            when {
                feedId != null -> listOfNotNull(feedDao.queryById(feedId))
                groupId != null -> feedDao.queryByGroupId(accountId, groupId)
                else -> feedDao.queryAll(accountId)
            }
        }

    /** Brief You: only the feeds that failed, again. The account's "last synced" time stays as it was. */
    override suspend fun syncFeeds(accountId: Int, feedIds: Set<String>): ListenableWorker.Result =
        syncWith(accountId, touchAccount = false) { feedIds.mapNotNull { feedDao.queryById(it) } }

    private suspend fun syncWith(
        accountId: Int,
        touchAccount: Boolean,
        pick: suspend () -> List<Feed>,
    ): ListenableWorker.Result = supervisorScope {
        return@supervisorScope runCatching {
            val preTime = System.currentTimeMillis()
            val preDate = Date(preTime)
            val currentAccount = accountService.getAccountById(accountId)!!
            require(currentAccount.type.id == AccountType.Local.id) {
                "Account type is invalid"
            }
            val semaphore = Semaphore(16)

            val feedsToSync =
                pick().filterNot { com.ay.briefyou.brief.readlater.ReadLater.isSavedFeed(it) } // Brief You: saved pages aren't fetched

            com.ay.briefyou.brief.app.SyncStatus.total(feedsToSync.size) // Brief You: "17 of 40" on the hero card
            feedsToSync
                .mapIndexed { _, currentFeed ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val archivedArticles =
                                feedDao
                                    .queryArchivedArticles(currentFeed.id)
                                    .map { it.link }
                                    .toSet()
                            val fetchedFeed = syncFeed(currentFeed, preDate)
                            com.ay.briefyou.brief.media.ArchivedLinks.tidy(currentFeed.id, archivedArticles, fetchedFeed.articles.map { it.link }) // Brief You: forgets links the feed no longer lists
                            val fetchedArticles =
                                fetchedFeed.articles.filterNot {
                                    archivedArticles.contains(it.link)
                                }.let { rssHelper.fullKagiStories(currentFeed, it) } // Brief You: Kagi News's full stories

                            // Brief You: a feed's first sync is its whole backlog, not news: no notification for it.
                            val firstSyncOfFeed = articleDao.countAllByFeedId(currentFeed.id) == 0
                            val newArticles =
                                articleDao.insertListIfNotExist(
                                    articles = fetchedArticles,
                                    feed = currentFeed,
                                )
                            if (currentFeed.isNotification && !firstSyncOfFeed && newArticles.isNotEmpty()) {
                                notificationHelper.notify(
                                    fetchedFeed.copy(articles = newArticles, feed = currentFeed)
                                )
                            }
                            com.ay.briefyou.brief.app.SyncStatus.step()
                        }
                    }
                }
                .awaitAll()

            Timber.tag("RlOG").i("onCompletion: ${System.currentTimeMillis() - preTime}")
            if (touchAccount) accountService.update(currentAccount.copy(updateAt = Date()))
            ListenableWorker.Result.success()
        }
            .onFailure { syncLogger.log(it) }
            .getOrNull() ?: ListenableWorker.Result.retry()
    }

    private suspend fun syncFeed(feed: Feed, preDate: Date = Date()): FeedWithArticle {
        val articles = rssHelper.queryRssXml(feed, "", preDate)
        if (feed.icon == null) {
            val iconLink = rssHelper.queryRssIconLink(feed.url)
            if (iconLink != null) {
                rssHelper.saveRssIcon(feedDao, feed, iconLink)
            }
        }
        return FeedWithArticle(
            feed = feed.copy(isNotification = feed.isNotification && articles.isNotEmpty()),
            articles = articles,
        )
    }
}
