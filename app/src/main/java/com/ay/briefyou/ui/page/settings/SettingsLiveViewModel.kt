package com.ay.briefyou.ui.page.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ay.briefyou.brief.filters.BriefFilters
import com.ay.briefyou.domain.service.AccountService
import com.ay.briefyou.domain.service.RssService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Brief You: the real numbers behind the live lines on the Settings page. */
data class FeedCounts(val feeds: Int = 0, val notify: Int = 0, val browser: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsLiveViewModel
@Inject
constructor(
    accountService: AccountService,
    rssService: RssService,
    val filters: BriefFilters,
    private val syncLogger: com.ay.briefyou.domain.data.SyncLogger,
) : ViewModel() {

    /** How many sync errors are kept (read when the page opens). */
    suspend fun syncErrorCount(): Int = runCatching { syncLogger.list().size }.getOrDefault(0)

    val feedCounts: StateFlow<FeedCounts> =
        accountService.currentAccountFlow
            .filterNotNull()
            .flatMapLatest { rssService.get(it.type.id).pullFeeds() }
            .map { groups ->
                val feeds = groups.flatMap { it.feeds }
                FeedCounts(feeds.size, feeds.count { it.isNotification }, feeds.count { it.isBrowser })
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedCounts())

    val accountCount: StateFlow<Int> =
        accountService.getAccounts().map { it.size }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
