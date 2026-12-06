package com.ay.briefyou.domain.service

import com.ay.briefyou.brief.app.scheduledTooFar // Brief You
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetManager.Companion.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
import androidx.glance.appwidget.updateAll
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import com.ay.briefyou.infrastructure.preference.SyncIntervalPreference
import com.ay.briefyou.infrastructure.preference.SyncOnlyOnWiFiPreference
import com.ay.briefyou.infrastructure.preference.SyncOnlyWhenChargingPreference
import com.ay.briefyou.ui.widget.ArticleCardWidget
import com.ay.briefyou.ui.widget.ArticleCardWidgetReceiver
import com.ay.briefyou.ui.widget.ArticleListWidget
import com.ay.briefyou.ui.widget.ArticleListWidgetReceiver
import com.ay.briefyou.ui.widget.ShortcutsWidget
import com.ay.briefyou.ui.widget.ShortcutsWidgetReceiver
import com.ay.briefyou.ui.widget.UnreadWidget
import com.ay.briefyou.ui.widget.UnreadWidgetReceiver
import com.ay.briefyou.ui.widget.WidgetRepository

@HiltWorker
class WidgetUpdateWorker
@AssistedInject
constructor(
    @Assisted private val context: Context,
    @Assisted private val workerParams: WorkerParameters,
    private val repository: WidgetRepository,
) : CoroutineWorker(context, workerParams) {
    var haveSetPreviews = false

    override suspend fun doWork(): Result {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            generatePreviews()
        }

        ArticleListWidget().updateAll(applicationContext)
        ArticleCardWidget().updateAll(applicationContext)
        UnreadWidget().updateAll(applicationContext) // Brief You
        ShortcutsWidget().updateAll(applicationContext) // Brief You
        return Result.success()
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private suspend fun generatePreviews() {
        if (haveSetPreviews) return
        val glanceManager = GlanceAppWidgetManager(context)
        val ok =
            listOf(
                    ArticleCardWidgetReceiver::class,
                    ArticleListWidgetReceiver::class,
                    UnreadWidgetReceiver::class, // Brief You
                    ShortcutsWidgetReceiver::class, // Brief You
                )
                .map { glanceManager.setWidgetPreviews(it) == SET_WIDGET_PREVIEWS_RESULT_SUCCESS }
        haveSetPreviews = ok.all { it }
    }

    companion object {
        private const val WORK_NAME_PERIODIC = "WidgetUpdateWorker"

        fun enqueueOneTimeWork(workManager: WorkManager) =
            workManager.enqueue(OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build())

        fun enqueuePeriodicWork(
            workManager: WorkManager,
            syncInterval: SyncIntervalPreference,
            syncOnlyWhenCharging: SyncOnlyWhenChargingPreference,
            syncOnlyOnWiFi: SyncOnlyOnWiFiPreference,
        ) {
            workManager.enqueueUniquePeriodicWork(
                WORK_NAME_PERIODIC,
                // Brief You: scheduled again from now if the clock left its next run far ahead.
                if (workManager.scheduledTooFar(WORK_NAME_PERIODIC, syncInterval.value))
                    ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE
                else ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<WidgetUpdateWorker>(syncInterval.value, TimeUnit.MINUTES)
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiresCharging(syncOnlyWhenCharging.value)
                            .setRequiredNetworkType(
                                if (syncOnlyOnWiFi.value) NetworkType.UNMETERED
                                else NetworkType.CONNECTED
                            )
                            .build()
                    )
                    .setInitialDelay(syncInterval.value, TimeUnit.MINUTES)
                    .build(),
            )
        }

        fun cancelPeriodicWork(workManager: WorkManager) =
            workManager.cancelUniqueWork(WORK_NAME_PERIODIC)
    }
}
