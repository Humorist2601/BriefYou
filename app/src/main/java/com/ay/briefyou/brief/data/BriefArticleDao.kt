package com.ay.briefyou.brief.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.Date
import com.ay.briefyou.domain.model.article.ArticleWithFeed
import com.ay.briefyou.infrastructure.db.AndroidDatabase

/**
 * Brief You's own article queries (kept out of the original ArticleDao): recent articles for the
 * filters, every article id, and the articles for an AI gist. The original database lists it with
 * one line (AndroidDatabase.briefArticleDao). Queries only: no new tables, so the database schema
 * is the original.
 */
@Dao
interface BriefArticleDao {

    /** Starred articles of an account, newest first, for their offline copies. */
    @Transaction
    @Query("SELECT * FROM article WHERE accountId = :accountId AND isStarred = 1 ORDER BY date DESC")
    suspend fun queryStarred(accountId: Int): List<ArticleWithFeed>

    /** A page of [queryStarred], so a big library is never held in memory at once. */
    @Transaction
    @Query("SELECT * FROM article WHERE accountId = :accountId AND isStarred = 1 ORDER BY date DESC LIMIT :limit OFFSET :offset")
    suspend fun queryStarredPage(accountId: Int, limit: Int, offset: Int): List<ArticleWithFeed>

    /** The starred articles' ids as they change, to keep their offline copies in step. */
    @Query("SELECT id FROM article WHERE isStarred = 1")
    fun starredIdsFlow(): kotlinx.coroutines.flow.Flow<List<String>>

    /**
     * One article's text, to work out its reading time once (the lists leave the text out; see
     * ListReadingTime).
     */
    @Query("SELECT rawDescription FROM article WHERE id = :id")
    suspend fun textOf(id: String): String?

    /** Which of a Kagi News feed's articles are saved, and whether with their full story (see KagiStories). */
    @Query("SELECT id, link, title, (rawDescription LIKE '<!--kagi-story-->%<!--v2-->') AS hasStory FROM article WHERE feedId = :feedId AND link IN (:links)")
    suspend fun storyRows(feedId: String, links: List<String>): List<com.ay.briefyou.brief.kagi.KagiStoryRow>

    /** A Kagi News story by its number ("%/2027010212/%") in its topic's feed. */
    @Query("SELECT id, title, shortDescription FROM article WHERE feedId = :feedId AND link LIKE :number LIMIT 1")
    suspend fun storyAt(feedId: String, number: String): com.ay.briefyou.brief.kagi.KagiSavedRow?

    /** Every feed's id and address. */
    @Query("SELECT id, url FROM feed")
    suspend fun feedUrls(): List<com.ay.briefyou.brief.kagi.KagiFeedRow>

    /** The recent Kagi News stories of an account, with the end of their text (the main story they belong to). */
    @Query(
        """
        SELECT a.id AS id, a.title AS title, a.link AS link, a.isUnread AS isUnread, f.name AS feedName, a.date AS date,
            substr(a.rawDescription, -600) AS tail
        FROM article AS a JOIN feed AS f ON f.id = a.feedId
        WHERE a.accountId = :accountId AND a.date >= :since AND f.url LIKE '%.kagi.com/%'
            AND a.rawDescription LIKE '<!--kagi-story-->%'
        """
    )
    suspend fun recentStories(accountId: Int, since: Date): List<com.ay.briefyou.brief.kagi.KagiRepeatRow>

    /** Gives a saved article its full Kagi News story. */
    @Query("UPDATE article SET title = :title, rawDescription = :html, shortDescription = :short, img = :img WHERE id = :id")
    suspend fun putStory(id: String, title: String, html: String, short: String, img: String?)

    /** A story behind the spoiler guard was shown: it stays open. */
    @Query("UPDATE article SET rawDescription = :html, shortDescription = :short, img = :img WHERE link = :link AND rawDescription LIKE '<!--kagi-story--><div class=\"bk-guard\"%'")
    suspend fun showStory(link: String, html: String, short: String, img: String?)

    /** What Triage's "the batch" needs of each unread article of a feed: no text, so it is small. */
    @Query("SELECT id, date, (img IS NOT NULL AND img != '') AS hasPicture FROM article WHERE feedId = :feedId AND isUnread = 1")
    suspend fun queryBatchOfFeed(feedId: String): List<BatchRow>

    /** The same for a group's feeds. */
    @Query(
        """
        SELECT a.id AS id, a.date AS date, (a.img IS NOT NULL AND a.img != '') AS hasPicture
        FROM article AS a
        JOIN feed AS f ON f.id = a.feedId
        WHERE f.groupId = :groupId AND a.isUnread = 1
        """
    )
    suspend fun queryBatchOfGroup(groupId: String): List<BatchRow>

    /** Every starred article's id (all accounts), so copies of unstarred ones can go. */
    @Query("SELECT id FROM article WHERE isStarred = 1")
    suspend fun queryStarredIds(): List<String>

    /** Every article id, so the filters' log can drop entries whose article is gone. */
    @Query("SELECT id FROM article")
    suspend fun queryAllIds(): List<String>

    /** Recent articles for mute filters and duplicate detection. */
    @Transaction
    @Query(
        """
        SELECT * FROM article
        WHERE accountId = :accountId
        AND date >= :since
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryRecentForFilters(accountId: Int, since: Date, limit: Int): List<ArticleWithFeed>

    /** Articles for an AI gist of everything, matching the list the user is looking at. */
    @Transaction
    @Query(
        """
        SELECT * FROM article
        WHERE accountId = :accountId
        AND (:unreadOnly = 0 OR isUnread = 1)
        AND (:starredOnly = 0 OR isStarred = 1)
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryForGist(
        accountId: Int,
        unreadOnly: Boolean,
        starredOnly: Boolean,
        limit: Int,
    ): List<ArticleWithFeed>

    /** Articles for an AI gist of a group. */
    @Transaction
    @Query(
        """
        SELECT a.* FROM article AS a
        LEFT JOIN feed AS f ON a.feedId = f.id
        WHERE a.accountId = :accountId
        AND f.groupId = :groupId
        AND (:unreadOnly = 0 OR a.isUnread = 1)
        AND (:starredOnly = 0 OR a.isStarred = 1)
        ORDER BY a.date DESC
        LIMIT :limit
        """
    )
    suspend fun queryForGistByGroupId(
        accountId: Int,
        groupId: String,
        unreadOnly: Boolean,
        starredOnly: Boolean,
        limit: Int,
    ): List<ArticleWithFeed>

    /** Articles for an AI gist of a feed. */
    @Transaction
    @Query(
        """
        SELECT * FROM article
        WHERE accountId = :accountId
        AND feedId = :feedId
        AND (:unreadOnly = 0 OR isUnread = 1)
        AND (:starredOnly = 0 OR isStarred = 1)
        ORDER BY date DESC
        LIMIT :limit
        """
    )
    suspend fun queryForGistByFeedId(
        accountId: Int,
        feedId: String,
        unreadOnly: Boolean,
        starredOnly: Boolean,
        limit: Int,
    ): List<ArticleWithFeed>

    /** Every unread article's title with its feed and group, as they change (watched counts at home). */
    @Query(
        """
        SELECT a.feedId AS feedId, f.groupId AS groupId, a.title AS title FROM article AS a
        LEFT JOIN feed AS f ON a.feedId = f.id
        WHERE a.accountId = :accountId AND a.isUnread = 1
        """
    )
    fun unreadTitles(accountId: Int): kotlinx.coroutines.flow.Flow<List<UnreadTitle>>

    /** Which of [ids] are still articles (for the tidy-up of Brief You's own notes). */
    @Query("SELECT id FROM article WHERE id IN (:ids)")
    suspend fun existingIds(ids: List<String>): List<String>

    /** Every feed's id, in every account (for the tidy-up of custom icons). */
    @Query("SELECT id FROM feed")
    suspend fun allFeedIds(): List<String>

    /** Every feed's address, in every account (for the tidy-up of noted feed pictures). */
    @Query("SELECT url FROM feed")
    suspend fun allFeedUrls(): List<String>

    /** Every group's id, in every account (for the tidy-up of group icons). */
    @Query("SELECT id FROM `group`")
    suspend fun allGroupIds(): List<String>

    /** Every account's id (for the tidy-up of what deleted accounts left). */
    @Query("SELECT id FROM account")
    suspend fun allAccountIds(): List<Int>

    /** An account's article ids (for the tidy-up of saved full-text pages). */
    @Query("SELECT id FROM article WHERE accountId = :accountId")
    suspend fun articleIds(accountId: Int): List<String>

    /** Forgets cleared articles' links of a local feed (see ArchivedLinks). */
    @Query("DELETE FROM archived_article WHERE feedId = :feedId AND link IN (:links)")
    suspend fun forgetArchivedLinks(feedId: String, links: List<String>)

    /**
     * Forgets the cleared articles' links of accounts that aren't local: only local feeds read
     * them (FreshRSS, Google Reader and the others never add an article twice).
     */
    @Query(
        "DELETE FROM archived_article WHERE feedId IN " +
            "(SELECT f.id FROM feed AS f JOIN account AS a ON f.accountId = a.id WHERE a.type != 1)"
    )
    suspend fun forgetArchivedLinksNotLocal()
}

/** An unread article's title and where it is. */
data class UnreadTitle(val feedId: String, val groupId: String?, val title: String)

@Module
@InstallIn(SingletonComponent::class)
object BriefDataModule {
    @Provides
    fun provideBriefArticleDao(androidDatabase: AndroidDatabase): BriefArticleDao =
        androidDatabase.briefArticleDao()

}

/** One unread article, as much as Triage's batch card needs. */
data class BatchRow(val id: String, val date: Date, val hasPicture: Boolean)
