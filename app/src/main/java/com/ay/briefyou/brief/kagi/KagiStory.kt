package com.ay.briefyou.brief.kagi

import java.util.Base64
import java.util.Collections
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup

/**
 * A Kagi News story as the article's own text. Kagi's feed carries a shortened story; its full
 * version (fetched by [KagiStories] while syncing) is written here as the article's HTML: the
 * summary, highlights and perspectives as joined cards, the timeline, the extra sections as rows
 * that open, and the sources as chips. It is saved as the article's text, so search, gists,
 * translation, read aloud, offline reading and the clean-up work as for any article. The look and
 * the motion are in [KagiStyle]. Brief You.
 *
 * What only the page shows (the sources' names, button labels) is kept in attributes, so the AI and
 * read aloud don't read it.
 */
object KagiStory {
    /** The start of a story's HTML. */
    const val MARK = "<!--kagi-story-->"

    /** The end of it: raised when a story holds something new, so today's are fetched again. */
    const val VERSION = "<!--v2-->"

    /** The main story's address in a saved story's last part; empty when it is the main one itself. */
    fun mainOf(tail: String): String = tail.substringAfterLast("data-main=\"", "").substringBefore('"').replace("&amp;", "&")

    /** How a story is saved: its HTML, and what the lists show. */
    class Saved(val title: String, val html: String, val short: String, val image: String?)

    fun isStory(html: String?): Boolean = html?.startsWith(MARK) == true

    /** An earlier story on the same event. [date]: the day of its edition (2027-01-01). */
    class Past(val date: String, val title: String, val url: String)

    /** [past]: the story so far, newest first. */
    fun build(story: JSONObject, link: String, past: List<Past> = emptyList()): Saved {
        val title = story.text("title")
        val short = clean(story.text("short_summary")).replace(SPACES, " ").take(280)
        val image = story.optJSONObject("primary_image")?.text("url")?.let(::web)
        val spoiler = story.optJSONObject("spoiler")
        val body = body(story, image, past)
        val credit = "<p class=\"bk-credit\">From <a href=\"${esc(link)}\">Kagi News</a> · written by AI from its sources</p>" +
            // The main story this one is a version of, for the lists (see BriefFilters), and the format.
            "<div hidden data-main=\"${esc(story.optJSONObject("main_story")?.text("url").orEmpty())}\"></div>$VERSION"
        if (spoiler == null) return Saved(title, "$MARK$body$credit", short, image)
        // A story that spoils a film, show, book or game: the text, the picture and the lists' preview
        // are kept coded in the card until "Show the story" is tapped (see [reveal]), so nothing
        // that reads the article gives it away.
        val warning = "Spoilers for ${clean(spoiler.text("spoils")).ifEmpty { "this story" }}"
        val reason = clean(spoiler.text("reason"))
        val payload = JSONObject().put("html", "$MARK$body$credit").put("short", short).put("img", image ?: "")
        val guard =
            "<div class=\"bk-guard\" data-story=\"${encode(body)}\" data-saved=\"${encode(payload.toString())}\">" +
                "<div class=\"bk-guard-head\"><p>${esc(warning)}</p></div>" +
                (if (reason.isEmpty()) "" else "<p>${esc(reason)}</p>") +
                "<div class=\"bk-show\" role=\"button\" tabindex=\"0\" aria-label=\"Show the story\"></div></div>"
        return Saved(title, "$MARK$guard$credit", listOf("$warning.", reason).filter { it.length > 1 }.joinToString(" "), null)
    }

    // ---- The spoiler guard ----

    /** Stories shown since the app started, by their guard's code: a text read before is out of date. */
    private val shown = Collections.synchronizedSet(HashSet<Int>())

    /** What a guarded story is once it is shown, and marks it as shown; null when [html] has no guard. */
    fun reveal(html: String): Saved? {
        val code = guardCode(html) ?: return null
        val saved = decode(code) ?: return null
        shown += code.hashCode()
        return saved
    }

    /** [html], or the story itself when its guard has been opened since [html] was read. */
    fun current(html: String): String {
        val code = guardCode(html) ?: return html
        if (code.hashCode() !in shown) return html
        return decode(code)?.html ?: html
    }

    private fun decode(code: String): Saved? =
        runCatching {
                val o = JSONObject(String(Base64.getDecoder().decode(code), Charsets.UTF_8))
                Saved("", o.getString("html"), o.getString("short"), o.getString("img").ifEmpty { null })
            }
            .getOrNull()

    private fun guardCode(html: String): String? {
        val at = html.indexOf(GUARD)
        if (at < 0) return null
        val end = html.indexOf('"', at + GUARD.length)
        return if (end < 0) null else html.substring(at + GUARD.length, end)
    }

    private const val GUARD = "data-saved=\""

    private fun encode(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

    // ---- The story ----

    private fun body(story: JSONObject, image: String?, past: List<Past>): String = buildString {
        // First in the text: the reading page shows it large above the title.
        if (image != null) append("<img src=\"${esc(image)}\" alt=\"${esc(caption(story.optJSONObject("primary_image")))}\">")
        append(paragraphs(story.text("short_summary")))

        val about = clean(story.text("title") + "\n" + story.text("short_summary"))
        val highlights = story.strings("talking_points").map { clean(it) }
        cards("Highlights", highlights.map { point(it, labelled(highlights, about)) })

        val quote = clean(story.text("quote"))
        if (quote.isNotEmpty()) {
            val by = clean(story.text("quote_author")).ifEmpty { clean(story.text("quote_attribution")) }
            append("<blockquote><p>${esc(quote.trim('"', '“', '”', ' '))}</p>")
            if (by.isNotEmpty()) append("<cite>${esc(by)}</cite>")
            append("</blockquote>")
        }

        val second = story.optJSONObject("secondary_image")
        second?.text("url")?.let(::web)?.let { url ->
            val caption = caption(second)
            append("<figure class=\"brief-figure\"><img src=\"${esc(url)}\" alt=\"${esc(caption)}\">")
            if (caption.isNotEmpty()) append("<figcaption>${esc(caption)}</figcaption>")
            append("</figure>")
        }

        val views = story.objects("perspectives")
        val viewLabels = labelled(views.map { clean(it.text("text")) }, about)
        cards("Perspectives", views.map { view ->
            val sources =
                view.objects("sources").mapNotNull { s ->
                    val name = clean(s.text("name"))
                    val url = web(s.text("url"))
                    if (name.isEmpty()) null else if (url == null) esc(name) else "<a href=\"${esc(url)}\">${esc(name)}</a>"
                }
            point(clean(view.text("text")), viewLabels) + if (sources.isEmpty()) "" else "<p class=\"bk-from\">${sources.joinToString(" · ")}</p>"
        })

        val events = story.objects("timeline").filter { clean(it.text("content")).isNotEmpty() }
        if (events.isNotEmpty()) {
            append("<h2>Timeline</h2><div class=\"bk-time\">")
            for (event in events) {
                // The page marks what is still to come itself, by this date, each time it is opened.
                append("<div class=\"bk-event\" data-iso=\"${esc(event.text("date_iso"))}\">")
                append("<p class=\"bk-date\">${esc(clean(event.text("date")))}</p><p>${esc(clean(event.text("content")))}</p></div>")
            }
            append("</div>")
        }

        soFar(past)

        // The same event in other topics. Which of them are in the app is known when the article is
        // opened (see KagiStories.open), so they are only listed here.
        val angles = listOfNotNull(story.optJSONObject("main_story")) + story.objects("other_angles")
        if (angles.isNotEmpty()) {
            val list = JSONArray()
            angles.forEach { list.put(JSONArray().put(it.text("url")).put(clean(it.text("category_name")).replace(" | ", ", ")).put(clean(it.text("title")))) }
            append("<div class=\"bk-angles\" data-angles=\"${encode(list.toString())}\"></div>")
        }

        val rows = EXTRAS.mapNotNull { (title, keys) ->
            val inside = keys.joinToString("") { key -> extra(story, key, about) }
            if (inside.isEmpty()) null
            else "<div class=\"bk-row\"><div class=\"bk-head\" role=\"button\" tabindex=\"0\" aria-expanded=\"false\"><p>$title</p></div>" +
                "<div class=\"bk-body\"><div class=\"bk-in\">$inside</div></div></div>"
        }
        if (rows.isNotEmpty()) append("<h2>More on this story</h2><div class=\"bk-cards\">${rows.joinToString("")}</div>")

        sources(story)
    }

    private fun StringBuilder.cards(title: String, items: List<String>) {
        val filled = items.filter { it.isNotEmpty() }
        if (filled.isEmpty()) return
        append("<h2>$title</h2><div class=\"bk-cards\">")
        filled.forEach { append("<div class=\"bk-card\">$it</div>") }
        append("</div>")
    }

    /** Earlier stories as joined cards, newest first; past [PAST], folded behind a row. */
    private fun StringBuilder.soFar(past: List<Past>) {
        if (past.isEmpty()) return
        fun card(p: Past) =
            "<a class=\"bk-card bk-link\" href=\"${esc(p.url)}\"><p class=\"bk-date\">${esc(day(p.date))}</p><p class=\"bk-line\">${esc(clean(p.title))}</p></a>"
        // One more than fits is shown rather than folded alone.
        val first = if (past.size <= PAST + 1) past else past.take(PAST)
        val rest = past.drop(first.size)
        append("<h2>The story so far</h2><div class=\"bk-cards\">")
        first.forEach { append(card(it)) }
        if (rest.isNotEmpty()) {
            append("<div class=\"bk-fold\">")
            rest.forEach { append(card(it)) }
            append("</div><div class=\"bk-row\"><div class=\"bk-head bk-unfold\" role=\"button\" tabindex=\"0\" aria-expanded=\"false\" data-more=\"Show ${rest.size} more\"></div></div>")
        }
        append("</div>")
    }

    /** "2027-01-01" as "1 January", with the year when it is long ago. */
    private fun day(date: String): String {
        val d = runCatching { java.time.LocalDate.parse(date.take(10)) }.getOrNull() ?: return date
        val month = d.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
        return "${d.dayOfMonth} $month" + if (d.isAfter(java.time.LocalDate.now().minusMonths(9))) "" else " ${d.year}"
    }

    // ---- Other angles, when the article is opened ----

    /** Another topic's story on the same event, as the story lists it. */
    class Angle(val url: String, val topic: String, val title: String)

    fun angles(html: String): List<Angle> {
        val code = ANGLES.find(html)?.groupValues?.get(1) ?: return emptyList()
        return runCatching {
                val list = JSONArray(String(Base64.getDecoder().decode(code), Charsets.UTF_8))
                (0 until list.length()).map { i -> list.getJSONArray(i).let { Angle(it.getString(0), it.getString(1), it.getString(2)) } }
            }
            .getOrDefault(emptyList())
    }

    /** [html] with its other angles: those in the app as cards with their first lines ([inApp], by address), the rest as chips. */
    fun withAngles(html: String, angles: List<Angle>, inApp: Map<String, Pair<String, String>>): String {
        val cards =
            angles.mapNotNull { a ->
                val (title, text) = inApp[a.url] ?: return@mapNotNull null
                "<a class=\"bk-card bk-link\" href=\"${esc(SITE + a.url)}\"><p class=\"bk-date\">${esc(a.topic)}</p><p class=\"bk-t\">${esc(title)}</p><p>${esc(firstLines(text))}</p></a>"
            }
        val chips =
            angles.filter { it.url !in inApp }.map { "<a class=\"bk-chip bk-out\" href=\"${esc(SITE + it.url)}\" aria-label=\"${esc(it.topic)}\"></a>" }
        val section =
            "<h2>Other angles</h2>" + (if (cards.isEmpty()) "" else "<div class=\"bk-cards\">${cards.joinToString("")}</div>") +
                (if (chips.isEmpty()) "" else "<div class=\"bk-chips\">${chips.joinToString("")}</div>")
        return ANGLES.replace(html, java.util.regex.Matcher.quoteReplacement(section))
    }

    /** The first sentence or so, never cut inside a word. */
    private fun firstLines(text: String): String {
        val sentence = Regex("""^.{60,220}?[.!?](?=\s)""").find(text)?.value
        return sentence ?: if (text.length <= 200) text else text.take(200).substringBeforeLast(' ') + "…"
    }

    const val SITE = "https://news.kagi.com"
    private val ANGLES = Regex("<div class=\"bk-angles\" data-angles=\"([^\"]*)\"></div>")

    /** One publisher each, in Kagi's order, going to its first article; past [CHIPS], behind a "+N more" chip. */
    private fun StringBuilder.sources(story: JSONObject) {
        val seen = LinkedHashMap<String, String>()
        for (article in story.objects("articles")) {
            val domain = article.text("domain").trim()
            val url = web(article.text("link")) ?: continue
            if (domain.isNotEmpty()) seen.putIfAbsent(domain, url)
        }
        if (seen.isEmpty()) return
        val all = seen.entries.toList()
        val first = if (all.size <= CHIPS + 1) all else all.take(CHIPS)
        val rest = all.drop(first.size)
        append("<h2>Sources <small class=\"bk-count\" data-n=\"· ${all.size} ${if (all.size == 1) "publisher" else "publishers"}\"></small></h2>")
        append("<div class=\"bk-chips\">")
        first.forEach { (domain, url) -> append("<a class=\"bk-chip\" href=\"${esc(url)}\" aria-label=\"${esc(domain)}\"></a>") }
        if (rest.isNotEmpty()) {
            val list = JSONArray()
            rest.forEach { (domain, url) -> list.put(JSONArray().put(domain).put(url)) }
            append("<div class=\"bk-chip bk-more\" role=\"button\" tabindex=\"0\" aria-label=\"+${rest.size} more\" data-rest=\"${encode(list.toString())}\"></div>")
        }
        append("</div>")
    }

    private fun extra(story: JSONObject, key: String, about: String): String =
        when (val value = story.opt(key)) {
            is String -> paragraphs(value)
            is JSONArray -> {
                val points = (0 until value.length()).mapNotNull { (value.opt(it) as? String)?.let(::clean) }
                val labels = labelled(points, about)
                points.joinToString("") { point(it, labels) }
            }
            else -> ""
        }

    /**
     * Whether a list's points start with a label ("Oil market: futures jumped…"), not a name with a
     * colon in it ("Spider-Man: Brand New Day introduced…"): the story's summary has such a name too.
     */
    private fun labelled(points: List<String>, about: String): Boolean =
        points.none { point ->
            LABEL.find(point)?.let { "${it.groupValues[1]}: ${it.groupValues[2].substringBefore(' ')}" in about } == true
        }

    /** A point's label as a small heading and its text; without a label, the text. */
    private fun point(text: String, labels: Boolean): String {
        if (text.isEmpty()) return ""
        val label = (if (labels) LABEL.find(text) else null) ?: return "<p>${esc(text)}</p>"
        return "<p class=\"bk-t\">${esc(label.groupValues[1].trim())}</p><p>${esc(label.groupValues[2].trim())}</p>"
    }

    private fun paragraphs(raw: String): String =
        raw.split(BLANK_LINES).map { clean(it) }.filter { it.isNotEmpty() }.joinToString("") { "<p>${esc(it)}</p>" }

    private fun caption(image: JSONObject?): String {
        val text = clean(image?.text("caption").orEmpty())
        val credit = clean(image?.text("credit").orEmpty())
        return listOf(text, credit).filter { it.isNotEmpty() }.joinToString(" · ")
    }

    /** Without Kagi's source marks ("[dawn.com#1]", "[common]") and any tags. */
    internal fun clean(text: String): String {
        val plain = if ('<' in text && TAGS.containsMatchIn(text)) Jsoup.parse(text).text() else text
        return plain.replace(CITATION, "").trim()
    }

    private fun web(url: String): String? =
        url.trim().takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }

    private fun esc(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    // A JSON null reads as "null" through optString.
    private fun JSONObject.text(key: String): String = (opt(key) as? String).orEmpty()

    private fun JSONObject.strings(key: String): List<String> =
        optJSONArray(key)?.let { a -> (0 until a.length()).mapNotNull { a.opt(it) as? String } }.orEmpty()

    private fun JSONObject.objects(key: String): List<JSONObject> =
        optJSONArray(key)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }.orEmpty()

    /** Earlier stories shown before "Show N more". */
    private const val PAST = 4

    /** Publishers shown before the "+N more" chip. */
    private const val CHIPS = 6

    private val CITATION = Regex("""\s*\[(?:[^\[\]\s]+#\d+|common(?: knowledge)?|\*)]""")
    private val TAGS = Regex("""</?[a-zA-Z][^<>]*>""")
    private val SPACES = Regex("""\s+""")
    private val BLANK_LINES = Regex("""\n\s*\n|\n""")
    private val LABEL = Regex("""^([^:：]{1,80})(?::\s|：\s*)(.+)$""", RegexOption.DOT_MATCHES_ALL)

    /** The sections behind "More on this story", in order, with the story's fields each shows. */
    private val EXTRAS =
        listOf(
            "Background" to listOf("historical_background", "geopolitical_context"),
            "Reactions by country" to listOf("international_reactions"),
            "Impact on people" to listOf("humanitarian_impact"),
            "Key people" to listOf("key_players"),
            "Economy" to listOf("economic_implications"),
            // (business_angle holds the same points again)
            "Business angle" to listOf("business_angle_text", "business_angle_points"),
            "Industry impact" to listOf("industry_impact"),
            "Technical details" to listOf("technical_details", "technical_specifications"),
            "Scientific significance" to listOf("scientific_significance"),
            "Statistics" to listOf("performance_statistics"),
            "Standings" to listOf("league_standings"),
            "Gameplay" to listOf("gameplay_mechanics"),
            "Design" to listOf("design_principles", "user_experience_impact"),
            "Travel advice" to listOf("travel_advisory", "destination_highlights", "culinary_significance"),
            "What you can do" to listOf("user_action_items", "diy_tips"),
            "What's next" to listOf("future_outlook"),
            "Did you know" to listOf("did_you_know"),
        )
}
