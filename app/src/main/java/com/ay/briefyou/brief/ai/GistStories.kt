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

    /** A gist's stories: those for its themes, and the few its "Also" line tells. */
    class Split(val main: List<List<GistItem>>, val also: List<List<GistItem>>)

    /**
     * Picks the "Also" stories here instead of leaving it to the model, which keeps to the top of
     * the list even when asked not to: the second half is cut into [count] stretches and each
     * gives its fullest story, so the end of the list is always in the gist.
     */
    fun split(stories: List<List<GistItem>>, count: Int = 4): Split {
        val from = stories.size / 2
        val rest = stories.size - from
        if (rest < count * 2) return Split(stories, emptyList())
        val picked =
            (0 until count).map { i ->
                (from + rest * i / count until from + rest * (i + 1) / count).maxByOrNull { at ->
                    // More articles first, then more said about it (a bare "The Weather" says little).
                    val story = stories[at]
                    story.size * 1_000 + words(story.first().title).size * 20 + story.first().description.length.coerceAtMost(200)
                }!!
            }
        return Split(stories.filterIndexed { i, _ -> i !in picked }, picked.map { stories[it] })
    }

    /**
     * For the stutter log: the places in [stories] (from 1) that [gist] tells of, judged by the
     * rare words they share, so roughly.
     */
    fun told(gist: String, stories: List<List<GistItem>>): List<Int> =
        toldBy(gist.split(Regex("""(?<=[.;])\s+|\n+""")), stories).filterNotNull().distinct().sorted()

    /** [gist] without the "Also" items whose story one of its themes tells. */
    fun withoutRepeats(gist: String, stories: List<List<GistItem>>): String {
        val at = gist.lastIndexOf("\nAlso: ") + 1
        if (at == 0) return gist
        val items = gist.substring(at + "Also: ".length).split(Regex(""";\s+"""))
        val before = told(gist.substring(0, at), stories)
        val kept = items.zip(toldBy(items, stories)).filter { it.second == null || it.second !in before }.map { it.first }
        if (kept.size == items.size || kept.isEmpty()) return gist
        val also = kept.joinToString("; ").replaceFirstChar(Char::uppercase)
        return gist.substring(0, at) + "Also: " + if (also.last() in ".!?") also else "$also."
    }

    /** For each sentence, the place of the story it tells, or null when none fits. */
    private fun toldBy(sentences: List<String>, stories: List<List<GistItem>>): List<Int?> {
        val all = stories.map { story -> words(story.joinToString(" ") { it.title + " " + it.description }) }
        val seenIn = HashMap<String, Int>()
        for (set in all) for (w in set) seenIn.merge(w, 1, Int::plus)
        return sentences
            .map { sentence ->
                val said = words(sentence.replace(Label, ""))
                all.indices
                    .map { i -> i + 1 to (said intersect all[i]).sumOf { ln(stories.size.toDouble() / seenIn.getValue(it)) } }
                    .maxByOrNull { it.second }
                    ?.takeIf { it.second >= 5.0 }
                    ?.first
            }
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
