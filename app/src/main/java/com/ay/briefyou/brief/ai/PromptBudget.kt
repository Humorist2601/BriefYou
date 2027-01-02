package com.ay.briefyou.brief.ai

import kotlin.math.ceil

/**
 * Makes every AI request fit the model. The model counts tokens, not characters, and the library
 * offers no way to count them before sending, so they are estimated here, on the high side: digits
 * cost one each, and text in other scripts more than English. No Android code, so it can be
 * checked on its own.
 */
object PromptBudget {

    /** The working limit asked of the model (what it reads and writes together). */
    const val CONTEXT_TOKENS = 8_192

    /** Used when a phone can't load the model with [CONTEXT_TOKENS]. */
    const val SMALL_CONTEXT_TOKENS = 4_096

    /** Kept free for the answer. */
    private const val ANSWER_TOKENS = 1_024

    /** The chat template's own markers around the instructions and the text. */
    private const val TEMPLATE_TOKENS = 64

    /** The share of the remaining room that is used, since the estimate is only an estimate. */
    private const val MARGIN = 0.9

    /** The longest description a gist line carries (the most a feed article keeps). */
    private const val MAX_DESC_CHARS = 280

    /**
     * The longest description used when a gist is written: what happened is in its first words, and
     * a shorter list is read sooner and copied from more reliably.
     */
    const val GIST_DESC_CHARS = 110

    private fun weight(c: Char): Double =
        when {
            // Fitted against the Gemma 4 tokenizer: never more than a tenth under its count.
            c.isDigit() -> 1.0
            c == ' ' || c == '\n' -> 0.25
            c.code < 128 && c.isLowerCase() -> 0.24
            c.code < 128 && c.isLetter() -> 0.55
            c.code < 128 -> 1.05
            c.code in 0x0600..0x06FF -> 0.4 // Arabic script, Urdu included
            c.code in 0x0900..0x097F -> 0.3 // Devanagari
            c.code in 0x0E00..0x0E7F -> 0.5 // Thai
            c.code in 0x2E80..0x9FFF || c.code in 0xAC00..0xD7AF -> 0.9 // Chinese, Japanese, Korean
            c.isSurrogate() -> 1.0
            else -> 0.7
        }

    fun estimate(text: CharSequence): Int {
        var sum = 0.0
        for (c in text) sum += weight(c)
        return ceil(sum).toInt()
    }

    /** The tokens left for the text, after the answer and the instructions. */
    fun room(contextTokens: Int, instructions: String): Int =
        ((contextTokens - ANSWER_TOKENS - TEMPLATE_TOKENS - estimate(instructions)) * MARGIN)
            .toInt()
            .coerceAtLeast(256)

    /**
     * [text] within [tokens]. Whole when it fits; otherwise its beginning and its end (where an
     * article sums up), cut between sentences where one is near.
     */
    fun trim(text: String, tokens: Int): String {
        if (estimate(text) <= tokens) return text
        val usable = (tokens - 4).coerceAtLeast(0)
        var head = text.substring(0, headLength(text, (usable * 0.7).toInt()))
        val sentenceEnd = head.lastIndexOf(". ")
        if (sentenceEnd > head.length * 0.8) head = head.substring(0, sentenceEnd + 1)
        var tail = text.substring(tailStart(text, (usable * 0.3).toInt()))
        val sentenceStart = tail.indexOf(". ")
        if (sentenceStart >= 0 && sentenceStart < tail.length * 0.2) tail = tail.substring(sentenceStart + 2)
        return head + "\n…\n" + tail
    }

    private fun headLength(text: String, tokens: Int): Int {
        var sum = 0.0
        var end = 0
        while (end < text.length && sum + weight(text[end]) <= tokens) sum += weight(text[end++])
        if (end > 0 && text[end - 1].isHighSurrogate()) end-- // never half a character
        return end
    }

    private fun tailStart(text: String, tokens: Int): Int {
        var sum = 0.0
        var start = text.length
        while (start > 0 && sum + weight(text[start - 1]) <= tokens) sum += weight(text[--start])
        if (start < text.length && text[start].isLowSurrogate()) start++
        return start
    }

    /** A gist's article list as sent, and the articles that are in it. */
    class GistText(val text: String, val items: List<GistItem>)

    /**
     * The article list of a gist within [tokens]. Every article goes in with its whole title; when
     * room is short the longest descriptions are shortened first, all to one length. Only when the
     * titles alone don't fit are the last (oldest) articles left out.
     */
    fun gist(heading: String, items: List<GistItem>, tokens: Int): GistText =
        stories(heading, items.map { listOf(it) }, tokens, MAX_DESC_CHARS, feeds = true)

    /**
     * The same for a list in stories (see [GistStories]): one line for each, with the titles of all
     * its articles and the first one's description, up to [maxDesc] characters.
     */
    fun stories(
        heading: String,
        items: List<List<GistItem>>,
        tokens: Int,
        maxDesc: Int = GIST_DESC_CHARS,
        feeds: Boolean = false,
    ): GistText {
        fun line(index: Int, story: List<GistItem>, cap: Int) = line(index, story, cap, feeds)
        var left = tokens - estimate(heading)
        val kept = ArrayList<List<GistItem>>()
        for (item in items) {
            val cost = estimate(line(kept.size, item, 0))
            if (cost > left) break
            left -= cost
            kept += item
        }
        val bare = kept.indices.sumOf { estimate(line(it, kept[it], 0)) }
        val forDescriptions = tokens - estimate(heading) - bare
        var low = 0
        var high = maxDesc
        while (low < high) {
            val cap = (low + high + 1) / 2
            val cost = kept.indices.sumOf { estimate(line(it, kept[it], cap)) } - bare
            if (cost <= forDescriptions) low = cap else high = cap - 1
        }
        val text = buildString {
            append(heading)
            kept.forEachIndexed { i, item -> append(line(i, item, low)) }
        }
        return GistText(text, kept.flatten())
    }

    private fun line(index: Int, story: List<GistItem>, cap: Int, feeds: Boolean): String = buildString {
        val item = story.first()
        append(index + 1).append(". ")
        if (feeds) append('[').append(item.feedName).append("] ")
        append(story.joinToString(" / ") { it.title })
        val whole = item.description.trim()
        var desc = whole
        if (desc.length > cap) {
            // Between words, so a number is never cut in half.
            val cut = desc.take(cap + 1)
            desc = if (' ' in cut) cut.substringBeforeLast(' ') else desc.take(cap) // no spaces: Chinese and the like
        }
        // The dots tell the model it was cut, or it copies the half sentence as if it were whole.
        if (desc.isNotEmpty()) append(" — ").append(desc).append(if (desc.length < whole.length) "…" else "")
        append('\n')
    }
}
