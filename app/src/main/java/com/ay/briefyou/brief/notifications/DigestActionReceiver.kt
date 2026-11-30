package com.ay.briefyou.brief.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.ay.briefyou.domain.service.RssService
import com.ay.briefyou.infrastructure.di.ApplicationScope
import com.ay.briefyou.ui.page.common.ExtraName
import timber.log.Timber

/**
 * The buttons of the new-article notifications, done without opening the app (through the
 * account, so a sync service hears about it too): Mark all read on a group's header, Mark read and
 * Star on an article's card.
 */
@AndroidEntryPoint
class DigestActionReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var rssService: RssService
    @Inject @ApplicationScope lateinit var applicationScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_MARK_ALL_READ && action != ACTION_MARK_READ && action != ACTION_STAR) return
        val groupId = intent.getStringExtra(ExtraName.GROUP_ID)
        val articleId = intent.getStringExtra(ExtraName.ARTICLE_ID)
        val pending = goAsync()
        applicationScope.launch {
            try {
                when (action) {
                    ACTION_MARK_ALL_READ -> {
                        val ids = notificationHelper.articleIds(groupId ?: "")
                        if (ids.isNotEmpty()) rssService.get().batchMarkAsRead(ids, isUnread = false)
                        notificationHelper.articlesRead(ids)
                    }
                    ACTION_MARK_READ -> if (articleId != null) {
                        rssService.get().markAsRead(null, null, articleId, null, isUnread = false)
                        notificationHelper.articlesRead(listOf(articleId))
                    }
                    ACTION_STAR -> if (articleId != null) {
                        rssService.get().markAsStarred(articleId, true)
                    }
                }
            } catch (e: Exception) {
                Timber.w(e, "notification action failed: $action")
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_ALL_READ = "com.ay.briefyou.brief.digest.MARK_ALL_READ"
        const val ACTION_MARK_READ = "com.ay.briefyou.brief.digest.MARK_READ"
        const val ACTION_STAR = "com.ay.briefyou.brief.digest.STAR"
    }
}
