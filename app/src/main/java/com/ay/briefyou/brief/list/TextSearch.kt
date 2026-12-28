package com.ay.briefyou.brief.list

import com.ay.briefyou.domain.data.FilterState
import com.ay.briefyou.domain.model.article.ArticleWithFeed
import org.jsoup.Jsoup

/** The search's extra results: articles with the word only in their text, for [filterState]. */
data class TextMatches(val filterState: FilterState, val articles: List<ArticleWithFeed>)

/**
 * Keeps the candidates whose readable text really holds [term] (not just a tag or an address) and
 * puts the words around it in place of the description, so the row shows why it turned up.
 */
fun textMatches(candidates: List<ArticleWithFeed>, term: String): List<ArticleWithFeed> =
    candidates.mapNotNull { item ->
        val text = runCatching { Jsoup.parse(item.article.rawDescription).text() }.getOrNull() ?: return@mapNotNull null
        val snippet = snippetAround(text, term) ?: return@mapNotNull null
        item.copy(article = item.article.copy(shortDescription = snippet, rawDescription = ""))
    }

/** About two lines of [text] around the first [term], starting and ending on whole words. */
private fun snippetAround(text: String, term: String): String? {
    val at = text.indexOf(term, ignoreCase = true)
    if (at < 0) return null
    var start = (at - 36).coerceAtLeast(0)
    if (start > 0) {
        val space = text.indexOf(' ', start)
        if (space in start until at) start = space + 1
    }
    var end = (at + term.length + 110).coerceAtMost(text.length)
    if (end < text.length) {
        val space = text.lastIndexOf(' ', end)
        if (space >= at + term.length) end = space
    }
    return (if (start > 0) "\u2026" else "") + text.substring(start, end) + (if (end < text.length) "\u2026" else "")
}
