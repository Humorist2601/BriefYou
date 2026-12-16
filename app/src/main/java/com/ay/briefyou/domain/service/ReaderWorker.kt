package com.ay.briefyou.domain.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import com.ay.briefyou.infrastructure.rss.ReaderCacheHelper

@HiltWorker
class ReaderWorker
@AssistedInject
constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val rssService: RssService,
    private val cacheHelper: ReaderCacheHelper,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val semaphore = Semaphore(2)

        val deferredList =
            withContext(Dispatchers.IO) {
                val rssService = rssService.get()
                // 50 articles at a time, so a large backlog is never held in memory at once
                val results = mutableListOf<Deferred<Boolean>>()
                var offset = 0
                while (true) {
                    val batch = rssService.queryUnreadFullContentArticles(BATCH_SIZE, offset)
                    if (batch.isEmpty()) break
                    batch.mapTo(results) {
                        async { semaphore.withPermit { cacheHelper.checkOrFetchFullContent(it) } }
                    }
                    results.awaitAll()
                    offset += BATCH_SIZE
                }
                results
            }

        return if (deferredList.awaitAll().any { !it }) Result.retry() else Result.success()
    }

    private companion object {
        const val BATCH_SIZE = 50
    }
}
