package com.ay.briefyou.brief.webview

/**
 * The Newspaper look's touches to an article's text (see brief/reading/Newspaper.kt for the
 * page around it): a drop cap on the first paragraph, and real quotes set in italic with a rule
 * in the app's accent colour. The serif font (Literata) and the justified, hyphenated text come
 * from the reading settings the look overrides (BYWebView, [ReadingText]).
 */
object NewspaperText {

    private fun hex(argb: Int) = String.format("#%06X", 0xFFFFFF and argb)

    fun css(accent: Int): String =
        """
/* Brief You: Newspaper look (see NewspaperText) */
article > p:first-of-type::first-letter {
    float: left;
    font-size: 3.5em;
    line-height: 0.8;
    font-weight: 700;
    padding: 0.06em 0.08em 0 0;
    color: ${hex(accent)};
}
blockquote {
    font-style: italic !important;
    border-left: 3px solid ${hex(accent)} !important;
}
h2, h3, h4 { font-weight: 700 !important; }
"""
}
