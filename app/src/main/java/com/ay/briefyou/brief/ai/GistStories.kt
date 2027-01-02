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

    private val Label = Regex("""^([^:.;\n]{2,40}):\s+""")
    private val LoneLabel = Regex("""^([^:.;\n]{2,40}):$""")
    private val Bullet = Regex("""^([•\-–*]|\d{1,2}[.)])\s""")
    private val Heading = Regex("""^#+\s*""")
    private val Stars = Regex("""\*\*|(?<=\S)\*""")
    private val NextSentence = Regex(""";\s+(\p{L})""")
    private val InnerLabel = Regex("""(?<=[.!?]\s)([^:.;!?\n]{2,40}):\s+(?=(\p{Lu}[^.;\n]*))""")

    /** A short line with no full stop: a theme the model put on a line of its own. */
    private fun isHeading(line: String) =
        line.length in 2..40 && line.last() !in ".!?…;,。۔" && ':' !in line && !Bullet.containsMatchIn(line)

    /**
     * The model's layouts put right, whichever it chose: each theme with its sentences on one line,
     * as "Theme: sentences". A theme on a line of its own is joined to what follows; a second label
     * ("Economy: Recovery at risk: …") goes, and so does a story's own label when its sentence says
     * the same; a theme's sentences end in full stops. Works on text still being written; until it
     * is [done], words that may turn out to be a label are held back.
     */
    fun tidy(gist: String, done: Boolean = true): String {
        class Part(val theme: String?, val body: StringBuilder)
        val lines =
            gist.replace(Stars, "").lines().map { it.trim().replace(Heading, "") }.filter { it.isNotEmpty() }
        val lineOpen = !done && !gist.endsWith("\n")
        // Nothing but a label so far: it may go once its sentence starts.
        fun onlyLabel(text: String) = LoneLabel.matches(text) || (text.length <= 40 && text.none { it in ":.;" })
        val parts = ArrayList<Part>()
        lines.forEachIndexed { i, line ->
            val current = parts.lastOrNull()
            val label = Label.find(line)
            fun add(part: Part, text: String) {
                if (part.body.isNotEmpty()) part.body.append(if (part.theme == "Also") "; " else " ")
                part.body.append(if (part.theme == "Also") text.trimEnd(';') else text)
            }
            val lone = LoneLabel.find(line)?.groupValues?.get(1) ?: line.takeIf { isHeading(it) && (i < lines.lastIndex || !done) }
            when {
                // A line just begun could still become a theme, a sentence or a point: wait for it.
                lineOpen && i == lines.lastIndex && label == null && current?.theme != "Also" &&
                    (isHeading(line) || line.length < 3 || (current != null && current.body.isEmpty() && onlyLabel(line))) ->
                    if (current?.theme != null && current.body.isEmpty()) add(current, line)
                Bullet.containsMatchIn(line) -> parts += Part(null, StringBuilder(line))
                // The "Also" stories, each on its own line.
                current?.theme == "Also" -> add(current, line)
                lone != null -> parts += Part(lone, StringBuilder())
                label?.groupValues?.get(1) == "Also" ->
                    parts += Part("Also", StringBuilder(line.substring(label.value.length)))
                // The first line under a theme on a line of its own.
                current?.theme != null && current.body.isEmpty() -> add(current, line)
                label != null -> parts += Part(label.groupValues[1], StringBuilder(line.substring(label.value.length)))
                current?.theme != null -> add(current, line)
                else -> parts += Part(null, StringBuilder(line))
            }
        }
        // A theme with nothing under it is never shown.
        if (done) parts.removeAll { it.theme != null && it.body.isBlank() }
        return parts.mapIndexed { i, part ->
                val theme = part.theme ?: return@mapIndexed part.body.toString()
                var body = part.body.toString()
                if (!done && i == parts.lastIndex && theme != "Also" && onlyLabel(body)) body = ""
                Label.find(body)?.value?.takeIf { label -> label.none { it.isDigit() } }?.let {
                    body = body.substring(it.length)
                }
                if (theme != "Also") {
                    body = body.replace(NextSentence) { ". " + it.groupValues[1].uppercase() }
                    body = body.replace(InnerLabel) { if (repeats(it.groupValues[1], it.groupValues[2])) "" else it.value }
                }
                "$theme: ${body.replaceFirstChar(Char::uppercase)}".trimEnd()
            }
            .joinToString("\n\n")
    }

    /** Whether a [sentence] says what its [label] does ("Cuba/China ties: Cuba …"), not who it is about. */
    private fun repeats(label: String, sentence: String): Boolean {
        val said = Regex("""[\p{L}\p{N}]{2,}""").findAll(sentence.lowercase()).map { it.value.take(5) }.toSet()
        return Regex("""[\p{L}\p{N}]{2,}""").findAll(label.lowercase()).any { it.value.take(5) in said }
    }
}
