package com.ay.briefyou.brief.ai

/**
 * Takes out the sentences of a finished summary whose numbers are not in the text it was written
 * from: a wrong figure is worse than a missing sentence. Small whole numbers are let through (the
 * text may spell them out). No Android code, so it can be checked on its own.
 */
object NumberCheck {

    /** The checked [text]; [suspect]: the sentences with an unknown number; [removed]: how many of them went. */
    class Result(val text: String, val removed: Int, val suspect: List<String>)

    private val Number = Regex("""\p{Nd}+(?:[.,٫٬]\p{Nd}+)*""")
    private val Grouping = Regex("""(?<=\d)[,٬](?=\d{3}(?!\d))""")
    private val Marker = Regex("""^\s*(?:[•\-–*]|\p{Nd}{1,2}[.)])\s+""")
    private val Label = Regex("""^[^:.]{2,32}:\s+""")

    /** After a full stop (not one in U.S. or Dr.) that a letter or quote follows, or a semicolon. */
    private val SentenceEnd =
        Regex("""(?<=[.!?…۔。])(?<!\b\p{Lu}\p{Ll}{0,2}\.)\s+(?=[\p{L}"'“‘$€£])|(?<=;)\s+""")

    private fun numbers(text: String): Set<String> =
        Number.findAll(text)
            .map { found ->
                val plain = buildString { found.value.forEach { append(if (it.isDigit()) Character.digit(it, 10).digitToChar() else it) } }
                val one = plain.replace(Grouping, "").replace('٫', '.')
                // 4.70 is 4.7.
                if (one.count { it == '.' } == 1) one.trimEnd('0').trimEnd('.') else one
            }
            .toSet()

    private val Tens =
        listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
    private val Teens =
        listOf("thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
    private val Ones = listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine")
    private val Spelled =
        Regex("""\b(?:(${Teens.joinToString("|")})|(${Tens.joinToString("|")})(?:[\s-]+(${Ones.joinToString("|")}))?)\b""")

    /**
     * What the source gives: its numbers, those it spells out in English ("twenty-three" may be
     * summed up as 23), and the parts of a joined one (10.30 may be written 10:30).
     */
    private fun given(source: String): Set<String> = buildSet {
        for (n in numbers(source)) {
            add(n)
            if (n.length <= 5) addAll(n.split('.'))
        }
        for (m in Spelled.findAll(source.lowercase())) {
            val (teen, ten, one) = m.destructured
            add((if (teen.isNotEmpty()) 13 + Teens.indexOf(teen) else (Tens.indexOf(ten) + 2) * 10 + Ones.indexOf(one) + 1).toString())
        }
    }

    private fun known(number: String, source: Set<String>) =
        number in source || (number.toIntOrNull()?.let { it <= 12 } == true)

    fun clean(answer: String, source: String): Result {
        val given = given(source)
        val suspect = ArrayList<String>()
        val lines =
            answer.lines().mapNotNull { line ->
                val marker = Marker.find(line)?.value.orEmpty()
                val afterMarker = line.substring(marker.length)
                val label = Label.find(afterMarker)?.value.orEmpty()
                val sentences = afterMarker.substring(label.length).split(SentenceEnd)
                val kept = sentences.filter { s -> numbers(s).all { known(it, given) } }
                val labelOk = numbers(label).all { known(it, given) }
                when {
                    labelOk && kept.size == sentences.size -> line
                    !labelOk || kept.isEmpty() -> null.also { suspect += label + sentences.joinToString(" ") }
                    else -> {
                        suspect += sentences - kept.toSet()
                        marker + label + kept.joinToString(" ").trimEnd(';', ' ').let {
                            if (it.last() in ".!?…۔。") it else "$it."
                        }
                    }
                }
            }
        val text = lines.joinToString("\n").trim()
        // Nothing left: the answer stays as it was rather than vanish.
        return if (text.isEmpty()) Result(answer, 0, suspect) else Result(text, suspect.size, suspect)
    }
}
