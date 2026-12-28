package com.ay.briefyou.ui.page.home.flow

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.remember // Brief You
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.ay.briefyou.domain.data.Diff
import com.ay.briefyou.domain.model.article.ArticleFlowItem
import com.ay.briefyou.domain.model.article.ArticleWithFeed

@Suppress("FunctionName")
@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.ArticleList(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    diffMap: Map<String, Diff>,
    isShowFeedIcon: Boolean,
    isSwipeEnabled: () -> Boolean = { false },
    isMenuEnabled: Boolean = true,
    onClick: (ArticleWithFeed, Int) -> Unit = { _, _ -> },
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
    textMatches: List<ArticleWithFeed> = emptyList(), // Brief You: search results found only in the article text
    searchTerm: String = "",
) {
    // Brief You: whenever the list changes (a search, an article unstarred or read and so leaving
    // the page), rows that stay glide to their new place, new ones fade in and the ones that go
    // fade out, so the gap closes smoothly instead of the list jumping. Day headings move too.
    val rowMotion: androidx.compose.foundation.lazy.LazyItemScope.() -> Modifier = {
        Modifier.animateItem(
            fadeInSpec = androidx.compose.animation.core.tween(220, delayMillis = 40),
            placementSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 380f),
            fadeOutSpec = androidx.compose.animation.core.tween(160),
        )
    }
    // https://issuetracker.google.com/issues/193785330
    // FIXME: Using sticky header with paging-compose need to iterate through the entire list
    //  to figure out where to add sticky headers, which significantly impacts the performance
    // Brief You: the day headings are plain rows now; the pinned one is drawn over the list by FlowPage (so it never
    // slides under the top bar, and the list no longer has to be walked end to end to place sticky headers).
        items(
        count = pagingItems.itemCount,
            key = pagingItems.itemKey(::key),
            contentType = pagingItems.itemContentType(::contentType),
        ) { index ->
            when (val item = pagingItems[index]) {
                is ArticleFlowItem.Article -> {
                    // Brief You: a reload that brings the same article keeps the row as it is (articles
                    // are compared as objects, so a reload rebuilt every row on screen).
                    val articleWithFeed = remember(item.articleWithFeed) { item.articleWithFeed } // Brief You
                    val article = articleWithFeed.article // Brief You
                    SwipeableArticleItem(
                        modifier = rowMotion(),
                        articleWithFeed = articleWithFeed, // Brief You
                        isUnread = diffMap[article.id]?.isUnread ?: article.isUnread,
                        onClick = { onClick(it, index) },
                        isSwipeEnabled = isSwipeEnabled,
                        isMenuEnabled = isMenuEnabled,
                        onToggleStarred = onToggleStarred,
                        onToggleRead = onToggleRead,
                        onMarkAboveAsRead =
                            if (index == 1) null
                            else onMarkAboveAsRead, // index == 0 -> ArticleFlowItem.Date
                        onMarkBelowAsRead =
                            if (index == pagingItems.itemCount - 1) null else onMarkBelowAsRead,
                        onShare = onShare,
                    )
                }

                is ArticleFlowItem.Date -> {
                    androidx.compose.foundation.layout.Column(modifier = rowMotion()) {
                        if (item.showSpacer) {
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                        StickyHeader(item.date, isShowFeedIcon)
                    }
                }

                else -> {}
            }
        }

    // Brief You: then the articles with the searched word only in their text, under their own chip.
    if (textMatches.isNotEmpty()) {
        val above = pagingItems.itemCount > 0
        item(key = TEXT_MATCHES_KEY, contentType = TEXT_MATCHES_KEY) {
            TextMatchesChip(textMatches.size, above, rowMotion())
        }
        items(count = textMatches.size, key = { "text:" + textMatches[it].article.id }, contentType = { TEXT_MATCHES_KEY }) { index ->
            val articleWithFeed = textMatches[index]
            val article = articleWithFeed.article
            SwipeableArticleItem(
                modifier = rowMotion(),
                articleWithFeed = articleWithFeed,
                isUnread = diffMap[article.id]?.isUnread ?: article.isUnread,
                // Not one of the paged rows: no place in the list.
                onClick = { onClick(it, -1) },
                isSwipeEnabled = isSwipeEnabled,
                isMenuEnabled = isMenuEnabled,
                onToggleStarred = onToggleStarred,
                onToggleRead = onToggleRead,
                onShare = onShare,
                highlight = searchTerm,
            )
        }
    }

}

private fun key(item: ArticleFlowItem): String {
    return when (item) {
        is ArticleFlowItem.Article -> item.articleWithFeed.article.id
        is ArticleFlowItem.Date -> item.date
    }
}

private fun contentType(item: ArticleFlowItem): Int {
    return when (item) {
        is ArticleFlowItem.Article -> CONTENT_TYPE_ARTICLE
        is ArticleFlowItem.Date -> CONTENT_TYPE_DATE_HEADER
    }
}

const val CONTENT_TYPE_ARTICLE = 1
const val CONTENT_TYPE_DATE_HEADER = 2
const val TEXT_MATCHES_KEY = "brief:textMatches" // Brief You

/** Brief You: the heading of the extra search results, a chip like the title bar's count chip. */
@Composable
private fun TextMatchesChip(count: Int, more: Boolean, modifier: Modifier = Modifier) {
    val label =
        androidx.compose.ui.res.pluralStringResource(
            if (more) com.ay.briefyou.R.plurals.search_more_in_text else com.ay.briefyou.R.plurals.search_in_text,
            count,
            count,
        )
    androidx.compose.foundation.layout.Box(modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp)) {
        androidx.compose.foundation.layout.Box(
            modifier =
                Modifier.height(28.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, androidx.compose.foundation.shape.CircleShape)
                    .padding(horizontal = 10.dp),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            androidx.compose.material3.Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
