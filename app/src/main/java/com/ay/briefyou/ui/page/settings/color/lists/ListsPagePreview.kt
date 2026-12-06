package com.ay.briefyou.ui.page.settings.color.lists

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ay.briefyou.R
import com.ay.briefyou.brief.ui.Group
import com.ay.briefyou.brief.ui.groupShape
import com.ay.briefyou.domain.model.article.Article
import com.ay.briefyou.domain.model.article.ArticleWithFeed
import com.ay.briefyou.domain.model.feed.Feed
import com.ay.briefyou.domain.model.group.Group as FeedGroup
import com.ay.briefyou.ui.ext.formatAsString
import com.ay.briefyou.ui.page.home.feeds.FeedItem
import com.ay.briefyou.ui.page.home.feeds.GroupItem
import com.ay.briefyou.ui.page.home.feeds.GroupWithFeedsContainer
import com.ay.briefyou.ui.page.home.flow.ArticleItem
import java.util.Date

/**
 * The Lists page's preview, built from the app's own components so it looks like the real Feeds
 * and Articles lists and follows the switches below it.
 */
@Composable
fun ListsPagePreview(groupListExpand: Boolean) {
    val article = generateArticleWithFeedPreview()

    // Compact: a group (with its feed when expanded) and two article rows, which is what the
    // switches below change.
    Column(
        modifier = Modifier
            .animateContentSize()
            .padding(vertical = 8.dp)
    ) {
        // In the preview's own card, which is the same tone as a group's card, so the group (and its feed
        // when expanded) would vanish into it: a tone up.
        GroupWithFeedsContainer(shape = groupShape(0, 1), top = Group.Gap, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            GroupItem(isExpanded = { groupListExpand }, group = generateGroupPreview(), count = 3)
            FeedItem(feed = generateFeedPreview(), isFirstItem = true, isLastItem = { true }, isExpanded = { groupListExpand })
        }
        Spacer(Modifier.height(8.dp))
        // The first is unread with a picture; the second is read (dimmed by the read indicator
        // switch below) and not starred, since the default indicator leaves starred ones as they are.
        ArticleItem(
            feedName = article.feed.name,
            title = article.article.title,
            shortDescription = article.article.shortDescription,
            timeString = article.article.dateString,
            imgData = R.drawable.preview_picture,
            imageContent = { DayCyclePicture() },
            readingMinutes = 4,
            isStarred = true,
            isUnread = true,
        )
        ArticleItem(
            feedName = article.feed.name,
            title = article.article.title,
            shortDescription = article.article.shortDescription,
            timeString = article.article.dateString,
            imgData = R.drawable.preview_picture,
            imageContent = { DayCyclePicture() },
            readingMinutes = 4,
            isStarred = false,
            isUnread = false,
        )
    }
}

@Stable
@Composable
fun generateFeedPreview(): Feed =
    Feed(
        id = "",
        name = stringResource(R.string.preview_feed_name),
        icon = "",
        accountId = 0,
        groupId = "",
        url = "",
        important = 100,
    )

@Stable
@Composable
fun generateGroupPreview(): FeedGroup =
    FeedGroup(id = "", name = stringResource(R.string.defaults), accountId = 0)

@Stable
@Composable
fun generateArticleWithFeedPreview(): ArticleWithFeed =
    ArticleWithFeed(
        Article(
            id = "",
            title = stringResource(R.string.preview_article_title),
            shortDescription = stringResource(R.string.preview_article_desc),
            rawDescription = stringResource(R.string.preview_article_desc),
            link = "",
            feedId = "",
            accountId = 0,
            date = Date(1654053729L),
            isStarred = true,
            img = null,
        ).apply {
            dateString = date.formatAsString(context = LocalContext.current, onlyHourMinute = true)
        },
        feed = Feed(
            id = "",
            name = stringResource(R.string.preview_feed_name),
            icon = "",
            accountId = 0,
            groupId = "",
            url = "",
        ),
    )

/** Brief You: a small picture that goes from day to night and back (a sun and a moon over hills), drawn in code. */
@Composable
private fun DayCyclePicture() {
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "day").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(8000, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "t",
    )
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        // The sun rises on the left, crosses the sky and sets on the right; the moon does the same half a turn later.
        val angle = t * 2 * Math.PI
        val sunUp = kotlin.math.sin(angle).toFloat() // 1 at noon, -1 at midnight
        val night = (0.5f - sunUp * 0.8f).coerceIn(0f, 1f) // 0 day .. 1 night
        val dayTop = androidx.compose.ui.graphics.Color(0xFF7FA6D8)
        val dayBottom = androidx.compose.ui.graphics.Color(0xFFE8CFA0)
        val nightTop = androidx.compose.ui.graphics.Color(0xFF1B2440)
        val nightBottom = androidx.compose.ui.graphics.Color(0xFF3A4A6B)
        drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(
                    androidx.compose.ui.graphics.lerp(dayTop, nightTop, night),
                    androidx.compose.ui.graphics.lerp(dayBottom, nightBottom, night),
                )
            )
        )
        fun body(a: Double, color: androidx.compose.ui.graphics.Color) {
            val cx = size.width * (0.5f - 0.3f * kotlin.math.cos(a).toFloat())
            val cy = size.height * (0.55f - 0.35f * kotlin.math.sin(a).toFloat())
            drawCircle(color, radius = size.width * 0.11f, center = androidx.compose.ui.geometry.Offset(cx, cy))
        }
        body(angle, androidx.compose.ui.graphics.Color(0xFFF6DD7A))
        body(angle + Math.PI, androidx.compose.ui.graphics.Color(0xFFE9ECF5))
        // Clouds drift left to right and come back in from the left; they fade to grey at night.
        val cloud = androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), androidx.compose.ui.graphics.Color(0xFF6B7794).copy(alpha = 0.6f), night)
        fun cloudAt(phase: Float, y: Float, scale: Float) {
            val x = size.width * ((t * 2f + phase) % 1f * 1.5f - 0.25f) // two passes per cycle
            val r = size.width * 0.06f * scale
            val cy = size.height * y
            drawCircle(cloud, r, androidx.compose.ui.geometry.Offset(x, cy))
            drawCircle(cloud, r * 1.25f, androidx.compose.ui.geometry.Offset(x + r * 1.2f, cy - r * 0.35f))
            drawCircle(cloud, r * 0.9f, androidx.compose.ui.geometry.Offset(x + r * 2.3f, cy))
        }
        cloudAt(0f, 0.22f, 1f)
        cloudAt(0.55f, 0.38f, 0.7f)
        val hill = androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.Color(0xFF4F7A8C), androidx.compose.ui.graphics.Color(0xFF1F2E3C), night)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, size.height * 0.72f)
            lineTo(size.width * 0.35f, size.height * 0.45f)
            lineTo(size.width * 0.6f, size.height * 0.68f)
            lineTo(size.width * 0.8f, size.height * 0.52f)
            lineTo(size.width, size.height * 0.7f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, hill)
    }
}
