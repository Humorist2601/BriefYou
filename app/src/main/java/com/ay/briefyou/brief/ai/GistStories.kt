package com.ay.briefyou.brief.ai

import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Puts a gist's articles in the order the model should read them. Models asked to sum up many
 * articles favour the ones at the top of the list, so a list in feed order gave a gist of its
 * first few articles. Here, before the model sees anything: articles about the same story are
 * joined (the more feeds tell it, the higher it goes), then the feeds take turns, so no feed fills
 * the top. Plain word counting, so it takes no noticeable time. No Android code, so it can be
 * checked on its own.
 */
object GistStories {

    /** How alike two articles must be to count as one story (0 = nothing shared). */
    private const val SAME_STORY = 0.42

    private val Word = Regex("""[\p{L}\p{N}]{3,}""")

    /** Common English words say nothing about the story (rare words weigh more in any language). */
    private val Common =
        ("the and for from after over its are was were been has have had his her their that this will would could " +
                "says said say new more than into about amid out not but who what how why when against two three " +
                "first year years day week with")
            .split(' ')
            .toSet()

    private fun words(text: String): Set<String> =
        Word.findAll(text.lowercase()).map { it.value }.filter { it !in Common }.toSet()

    fun order(items: List<GistItem>): List<List<GistItem>> {
        if (items.size < 3) return items.map { listOf(it) }
        val titles = items.map { words(it.title) }
        val all = items.map { words(it.title + " " + it.description) }
        val seenIn = HashMap<String, Int>()
        for (set in all) for (w in set) seenIn.merge(w, 1, Int::plus)
        fun weight(w: String) = ln(items.size.toDouble() / (seenIn[w] ?: 1))
        val titleWeight = titles.map { set -> set.sumOf(::weight) }
        fun alike(a: Int, b: Int): Double {
            val shared = (titles[a] intersect all[b]) + (titles[b] intersect all[a])
            // One rare word in common (a place, a company) isn't the same story.
            if (shared.size < 2) return 0.0
            val scale = sqrt(titleWeight[a] * titleWeight[b])
            return if (scale <= 0.0) 0.0 else shared.sumOf(::weight) / scale
        }

        val stories = ArrayList<MutableList<Int>>()
        for (i in items.indices) {
            val best = stories.map { story -> story to story.maxOf { alike(i, it) } }.maxByOrNull { it.second }
            if (best != null && best.second >= SAME_STORY) best.first += i else stories += mutableListOf(i)
        }
        val (told, single) = stories.partition { it.size > 1 }
        val top =
            told.sortedWith(
                compareByDescending<List<Int>> { story -> story.distinctBy { items[it].feedName }.size }
                    .thenByDescending { it.size }
            )
        // The feeds take turns, each with its newest first.
        val queues = single.groupBy { items[it[0]].feedName }.values.map { ArrayDeque(it) }
        val turns = ArrayList<List<Int>>()
        while (queues.any { it.isNotEmpty() }) queues.forEach { q -> q.removeFirstOrNull()?.let { turns += it } }
        return (top + turns).map { story -> story.map { items[it] } }
    }

    private val Label = Regex("""^([^:.;\n]{2,32}):\s+""")
    private val LoneLabel = Regex("""(?m)^([^:.;\n]{2,32}:)[ \t]*\n+(?=\S)""")
    private val NextSentence = Regex(""";\s+(\p{L})""")

    /**
     * Small habits of the model put right: a second label after a paragraph's theme ("Economy:
     * Recovery at risk: …") goes, and a theme's sentences end in full stops. Works on text that is
     * still being written.
     */
    fun tidy(gist: String): String =
        gist.replace("**", "").replace(LoneLabel, "$1 ").lines().filter { it.isNotBlank() }
            .mapIndexed { i, line ->
                val theme = Label.find(line)?.value ?: return@mapIndexed line
                var rest = line.substring(theme.length)
                Label.find(rest)?.value?.takeIf { label -> label.none { it.isDigit() } }?.let {
                    rest = rest.substring(it.length)
                }
                // The last paragraph is a list of short items; the themes before it are sentences.
                if (i < 3 && !theme.startsWith("Also")) {
                    rest = rest.replace(NextSentence) { ". " + it.groupValues[1].uppercase() }
                }
                theme + rest.replaceFirstChar(Char::uppercase)
            }
            .joinToString("\n\n")
}
