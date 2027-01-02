package com.ay.briefyou.brief.webview

/**
 * Brief You's touches to the elements inside an article (on top of the original style,
 * WebViewStyle): quotes, lists, subheads, code, tables, picture captions and dividers, all in the page's
 * accent colour and the same rounded shapes as the rest of the app.
 * - Quotes: a soft accent-tinted card with an accent rule, italic text, a faint opening mark, and a
 *   tracked line for the source when the quote has a `<cite>` or `<footer>`.
 * - Lists: accent dots, and accent number badges for numbered lists.
 * - Subheads: a short accent bar above (placed by the subhead alignment setting).
 * - Code: inline code is a pill; a code block is a rounded card with its language (from the `language-xxx`
 *   class, when there is one) and a Copy button ([SCRIPT]).
 * - Tables: a rounded card, a tinted header row, hairlines between rows, no cell grid.
 * - Picture captions: an accent tick at the left. Dividers (`<hr>`): three small accent dots.
 */
object ReadingElements {

    private fun hex(argb: Int) = String.format("#%06X", 0xFFFFFF and argb)

    fun css(accent: Int, codeBackground: Int, subheadAlign: String): String {
        val a = hex(accent)
        val card = hex(codeBackground)
        val barMargin = when (subheadAlign) {
            "center" -> "0 auto"
            "end", "right" -> "0 0 0 auto"
            else -> "0"
        }
        return """
/* Brief You: article elements (see ReadingElements) */
blockquote {
    position: relative;
    background: color-mix(in srgb, $a 9%, transparent) !important;
    border-left: 3px solid $a !important;
    border-radius: 6px 20px 20px 6px !important;
    padding: 16px 16px 12px 18px !important;
    margin: 14px 0 16px 0 !important;
    font-style: italic;
}
blockquote::before {
    content: "\201C";
    position: absolute;
    top: -4px;
    left: 10px;
    font-size: 2.6em;
    line-height: 1;
    color: $a;
    opacity: 0.55;
}
blockquote > :first-child { margin-top: 0 !important; padding-top: 0 !important; }
blockquote > :last-child { margin-bottom: 0 !important; padding-bottom: 0 !important; }
blockquote cite, blockquote footer {
    display: block;
    margin-top: 0.7em;
    font-style: normal;
    font-size: 0.68em;
    font-weight: 800;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    opacity: 0.75;
}

ul, ol { list-style: none !important; }
ul > li, ol > li { margin-left: 0 !important; position: relative; margin-bottom: 0.35em !important; }
ul > li { padding-left: 22px !important; }
ul > li::before {
    content: "";
    position: absolute;
    left: 4px;
    top: 0.72em;
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: $a;
}
/* A point under another point: a ring instead of a dot. */
li ul > li::before {
    box-sizing: border-box;
    width: 8px;
    height: 8px;
    background: transparent;
    border: 1.8px solid $a;
}
ol { counter-reset: brief-n; }
ol > li { padding-left: 34px !important; counter-increment: brief-n; }
ol > li::before {
    content: counter(brief-n);
    position: absolute;
    left: 0;
    top: 0.18em;
    width: 1.5em;
    height: 1.5em;
    border-radius: 50%;
    background: color-mix(in srgb, $a 16%, transparent);
    color: $a;
    font-size: 0.72em;
    font-weight: 800;
    text-align: center;
    line-height: 1.5em;
}

h2::before, h3::before {
    content: "";
    display: block;
    width: 28px;
    height: 3px;
    border-radius: 2px;
    background: $a;
    margin: $barMargin;
    margin-bottom: 0.45em;
}

:not(pre) > code {
    padding: 2px 7px !important;
    border-radius: 8px !important;
}
pre { border-radius: 20px !important; padding: 12px 16px !important; }
pre code { background: transparent !important; padding: 0 !important; margin: 0 !important; border: 0 !important; display: block !important; }
.brief-code { position: relative; background: $card; border-radius: 20px; margin: 8px 0 16px 0; }
.brief-code pre { background: transparent !important; margin: 0 !important; padding: 42px 16px 14px 16px !important; }
.brief-code .brief-lang {
    position: absolute;
    top: 14px;
    left: 16px;
    font-size: 10.5px;
    font-weight: 800;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    opacity: 0.65;
}
.brief-code .brief-copy {
    position: absolute;
    top: 8px;
    right: 8px;
    height: 28px;
    padding: 0 12px;
    border: 0;
    border-radius: 14px;
    background: color-mix(in srgb, var(--text-color) 10%, transparent);
    color: var(--bold-text-color);
    font: 600 11.5px/28px var(--font-family);
}

/* The card is the scrolling box FeedContent wraps around each table; the table inside is a real table again
   (the base style makes it a block, which collapses its columns and drops the cell padding). */
.brief-table {
    background: $card;
    border-radius: 20px;
    margin: 8px 0 16px 0 !important;
}
.brief-table table {
    display: table !important;
    width: 100% !important;
    background: transparent !important;
    margin: 0 !important;
    border: 0 !important;
    border-collapse: collapse !important;
}
/* the base style also makes rows blocks and lets cells sit inline, which is what ran the columns together */
.brief-table tr { display: table-row !important; background-color: transparent !important; }
.brief-table th, .brief-table td {
    display: table-cell !important;
    text-align: start !important;
    vertical-align: top;
}
table th, table td {
    border: 0 !important;
    border-top: 1px solid color-mix(in srgb, var(--text-color) 14%, transparent) !important;
    padding: 10px 14px !important;
}
table tr:first-child th, table tr:first-child td { border-top: 0 !important; }
table th {
    font-size: 0.72em;
    font-weight: 800;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    opacity: 0.75;
}
table tr:nth-child(even) { background-color: transparent !important; }

figcaption {
    border-left: 3px solid $a;
    padding-left: 10px;
}

hr {
    /* a hairline with a small accent dot in the middle */
    width: auto !important;
    height: 8px !important;
    border: 0 !important;
    margin: 22px 0 !important;
    opacity: 1 !important;
    border-radius: 0 !important;
    background:
        radial-gradient(circle at 50% 50%, $a 3px, transparent 3.5px),
        linear-gradient(color-mix(in srgb, var(--text-color) 22%, transparent), color-mix(in srgb, var(--text-color) 22%, transparent)) left center / calc(50% - 14px) 1px no-repeat,
        linear-gradient(color-mix(in srgb, var(--text-color) 22%, transparent), color-mix(in srgb, var(--text-color) 22%, transparent)) right center / calc(50% - 14px) 1px no-repeat !important;
}
"""
    }

    /** Wraps each code block in a card with its language and a Copy button. */
    const val SCRIPT = """
// Brief You: code blocks (see ReadingElements)
(function () {
    function lang(pre) {
        var code = pre.querySelector("code");
        var cls = ((code && code.className) || "") + " " + (pre.className || "");
        var m = cls.match(/(?:language|lang)-([A-Za-z0-9_+#-]+)/);
        return m ? m[1] : "";
    }
    function copy(pre, button) {
        var node = pre.querySelector("code") || pre;
        var text = node.textContent;
        var done = function () {
            button.textContent = "Copied";
            setTimeout(function () { button.textContent = "Copy"; }, 1200);
        };
        try {
            var range = document.createRange();
            range.selectNodeContents(node);
            var sel = window.getSelection();
            sel.removeAllRanges();
            sel.addRange(range);
            document.execCommand("copy");
            sel.removeAllRanges();
            done();
        } catch (e) {}
    }
    var blocks = document.querySelectorAll("article pre");
    for (var i = 0; i < blocks.length; i++) {
        var pre = blocks[i];
        if (!pre.parentElement || pre.parentElement.classList.contains("brief-code")) continue;
        var wrap = document.createElement("div");
        wrap.className = "brief-code";
        pre.parentElement.insertBefore(wrap, pre);
        wrap.appendChild(pre);
        var l = lang(pre);
        if (l) {
            var label = document.createElement("span");
            label.className = "brief-lang";
            label.textContent = l;
            wrap.insertBefore(label, pre);
        }
        var button = document.createElement("button");
        button.className = "brief-copy";
        button.textContent = "Copy";
        (function (p, b) { b.addEventListener("click", function () { copy(p, b); }); })(pre, button);
        wrap.insertBefore(button, pre);
    }
})();
"""
}
