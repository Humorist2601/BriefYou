package com.ay.briefyou.brief.kagi

/**
 * How a Kagi News story ([KagiStory]) looks and moves in the reading page, on top of
 * ReadingElements (subhead bars, quotes).
 * - Highlights, perspectives and "More on this story": one joined group of cards (20 dp outside
 *   corners, 6 dp inside, 2 dp apart), 8 dp wider than the text on both sides.
 * - A row of "More on this story" uncovers its text while everything below slides along and its arrow
 *   turns over; "+N more" does the same with all the publishers; "Show the story" fades the guard
 *   while the story rises in its place. All 300 ms on the app's emphasized curve, straight away
 *   when the phone's animations are off. Everything opens downwards, so what is being read stays put.
 * - Only positions, clips and opacity move, never the layout: the page takes its new height once, and
 *   the app slides what comes after the article by itself (PageGlide).
 */
object KagiStyle {
    private fun hex(argb: Int) = String.format("#%06X", 0xFFFFFF and argb)

    fun css(accent: Int, onAccent: Int, card: Int, container: Int, onContainer: Int): String {
        val a = hex(accent)
        val arrow = "url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%23000' stroke-width='2.2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M6 9l6 6 6-6'/%3E%3C/svg%3E\")"
        val eye = "url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%23000' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M3 3l18 18M10.600 10.600a2 2 0 0 0 2.800 2.800M9.400 5.300A9.600 9.600 0 0 1 12 5c6 0 9.500 7 9.500 7a16 16 0 0 1-2.700 3.600M6.300 6.600A15.600 15.600 0 0 0 2.500 12S6 19 12 19a9.300 9.300 0 0 0 4.600-1.200'/%3E%3C/svg%3E\")"
        return """
/* Brief You: Kagi News stories (see KagiStyle) */
.bk-cards, .bk-guard {
    margin: 12px calc(0px - min(8px, var(--text-margin))) 24px !important;
}
.bk-card, .bk-row { background: ${hex(card)}; border-radius: 6px; margin-bottom: 2px; overflow: hidden; }
.bk-card { padding: 12px 16px; }
.bk-cards > :first-child { border-top-left-radius: 20px; border-top-right-radius: 20px; }
.bk-cards > :last-child { border-bottom-left-radius: 20px; border-bottom-right-radius: 20px; margin-bottom: 0; }
.bk-cards p { margin: 0 !important; font-size: 0.9em; line-height: 1.45 !important; text-align: start !important; }
.bk-cards .bk-t, .bk-head p { font-size: 0.95em; font-weight: 700; color: var(--bold-text-color); margin-bottom: 4px !important; }
.bk-in > p + p { margin-top: 10px !important; }
.bk-in > .bk-t + p { margin-top: 0 !important; }
.bk-cards .bk-from { font-size: 0.78em; margin-top: 6px !important; }

.bk-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    min-height: 48px;
    padding: 0 16px;
    -webkit-tap-highlight-color: transparent;
    user-select: none;
    outline: none;
}
.bk-head p { margin: 0 !important; }
.bk-head::after {
    content: "";
    flex: none;
    width: 20px;
    height: 20px;
    background: currentColor;
    -webkit-mask: $arrow center / contain no-repeat;
    mask: $arrow center / contain no-repeat;
    transition: transform 0.3s cubic-bezier(0.2, 0, 0, 1);
}
.bk-head[aria-expanded="true"]::after { transform: rotate(180deg); }
/* Pressed: a light tint that fades in and, slower, out (a quick tap would only flash it). */
.bk-head, .bk-chips .bk-chip, .bk-show { position: relative; }
.bk-head::before, .bk-chips .bk-chip::after, .bk-show::after, .bk-link::after {
    content: "";
    position: absolute;
    inset: 0;
    border-radius: inherit;
    background: currentColor;
    opacity: 0;
    transition: opacity 0.35s ease-out;
    pointer-events: none;
}
.bk-head:active::before, .bk-link:active::after, .bk-chips .bk-chip:active::after, .bk-show:active::after { opacity: 0.1; transition-duration: 0.12s; }
.bk-body { display: none; }
.bk-in { padding: 2px 16px 14px; }

.bk-time { margin: 14px 0 24px; }
.bk-event { position: relative; padding: 0 0 14px 22px; }
.bk-event::before {
    content: "";
    position: absolute;
    box-sizing: border-box;
    left: 0;
    top: 0.3em;
    width: 10px;
    height: 10px;
    border-radius: 50%;
    background: $a;
}
.bk-event:not(:last-child)::after {
    content: "";
    position: absolute;
    left: 4px;
    top: calc(0.3em + 10px);
    bottom: -0.3em;
    width: 2px;
    background: color-mix(in srgb, var(--text-color) 22%, transparent);
}
.bk-event p { margin: 0 !important; font-size: 0.9em; line-height: 1.45 !important; text-align: start !important; }
.bk-event .bk-date { font-size: 0.78em; font-weight: 800; color: $a; }
/* Not yet: a hollow dot. */
.bk-event.bk-ahead::before { background: transparent; border: 2px solid $a; }
.bk-event.bk-ahead .bk-date::after { content: " · still to come"; }

/* Earlier stories and other angles: cards that open. */
.bk-cards a.bk-link {
    display: block !important;
    position: relative;
    color: var(--text-color) !important;
    font-weight: inherit !important;
    text-decoration: none !important;
    line-height: inherit;
    -webkit-tap-highlight-color: transparent;
}
.bk-link .bk-date { font-size: 0.78em; font-weight: 800; color: $a; margin-bottom: 3px !important; }
.bk-link .bk-line { color: var(--bold-text-color); }
.bk-fold { display: none; }
.bk-unfold > * { display: none; }
.bk-unfold[data-more] { font-size: 0.855em; font-weight: 700; color: var(--bold-text-color); justify-content: flex-start; }
.bk-unfold > i { display: block; font-style: normal; flex: 1; }
.bk-chips .bk-out::before { content: attr(aria-label) " ↗︎"; }

.bk-count { font-size: 0.66em; font-weight: 400; color: var(--text-color); text-transform: none; }
.bk-count::before { content: attr(data-n); }
.bk-chips { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0 20px; }
.bk-chips .bk-chip {
    display: inline-flex !important;
    align-items: center;
    min-height: 36px;
    box-sizing: border-box;
    padding: 0 12px;
    border-radius: 12px;
    background: ${hex(card)};
    color: var(--bold-text-color) !important;
    font-size: 0.82em;
    font-weight: 400 !important;
    line-height: 1.2 !important;
    text-decoration: none !important;
    -webkit-tap-highlight-color: transparent;
    user-select: none;
    outline: none;
}
.bk-chip::before { content: attr(aria-label); }
.bk-chips .bk-more { background: ${hex(container)}; color: ${hex(onContainer)} !important; font-weight: 700 !important; }

.bk-credit { font-size: 0.76em; opacity: 0.8; margin: 20px 0 8px !important; }

.bk-guard { background: ${hex(container)}; color: ${hex(onContainer)}; border-radius: 28px; padding: 20px; }
.bk-guard p { margin: 10px 0 16px !important; font-size: 0.9em; line-height: 1.5 !important; text-align: start !important; }
.bk-guard-head { display: flex; gap: 12px; align-items: center; }
.bk-guard-head::before {
    content: "";
    flex: none;
    width: 24px;
    height: 24px;
    background: currentColor;
    -webkit-mask: $eye center / contain no-repeat;
    mask: $eye center / contain no-repeat;
}
.bk-guard-head p { margin: 0 !important; font-size: 1em; font-weight: 700; line-height: 1.3 !important; }
.bk-guard-head:has(+ .bk-show) { margin-bottom: 16px; }
.bk-show {
    display: flex;
    align-items: center;
    justify-content: center;
    min-height: 48px;
    border-radius: 24px;
    background: $a;
    color: ${hex(onAccent)};
    font-size: 14px;
    font-weight: 700;
    -webkit-tap-highlight-color: transparent;
    user-select: none;
    outline: none;
}
.bk-show::before { content: attr(aria-label); }
/* The story's pictures keep their place while they load. */
.bk-shown img { display: block; width: calc(100% + 2 * var(--text-margin) - 2 * var(--img-margin)) !important; aspect-ratio: 16 / 9; object-fit: cover; background: ${hex(card)}; }
"""
    }

    const val SCRIPT = """
// Brief You: Kagi News stories (see KagiStyle)
(function () {
    if (!document.querySelector(".bk-cards, .bk-guard, .bk-chips")) return;
    var EASE = "cubic-bezier(0.2, 0, 0, 1)", MS = 300;
    function still() { return !document.body.animate || matchMedia("(prefers-reduced-motion: reduce)").matches; }
    function decode(code) {
        var s = atob(code), b = new Uint8Array(s.length);
        for (var i = 0; i < s.length; i++) b[i] = s.charCodeAt(i);
        return new TextDecoder().decode(b);
    }
    // Everything below [el] on the page, in the order it is drawn.
    function below(el) {
        var out = [];
        for (; el && el.tagName !== "ARTICLE"; el = el.parentElement)
            for (var n = el.nextElementSibling; n; n = n.nextElementSibling) out.push(n);
        return out;
    }
    // The app moves what comes after the article by the same amount, in step (see PageGlide).
    function glide(h) { try { BriefPage.glide(h); } catch (e) {} }
    // Opens (or closes) [h] px at the bottom of [el], already laid out at its full height. Nothing is laid
    // out while it moves: [el] is uncovered, and all that is below it slides along. Laying the
    // article out again in every frame, with the web view growing each time, stuttered.
    function unfold(el, h, open, fade, done) {
        var c = getComputedStyle(el);
        var round = " round " + [c.borderTopLeftRadius, c.borderTopRightRadius, c.borderBottomRightRadius, c.borderBottomLeftRadius].join(" ");
        var timing = { duration: MS, easing: EASE, fill: "both" };
        function ends(a, b) { return open ? [a, b] : [b, a]; }
        var moves = [el.animate(ends({ clipPath: "inset(0 0 " + h + "px 0" + round + ")" }, { clipPath: "inset(0 0 0px 0" + round + ")" }), timing)];
        below(el).forEach(function (n) {
            // Added up, so two rows can move at once.
            moves.push(n.animate(ends({ transform: "translateY(" + -h + "px)" }, { transform: "translateY(0px)" }), { duration: MS, easing: EASE, fill: "both", composite: "add" }));
        });
        if (fade) moves.push(fade.animate(ends({ opacity: 0 }, { opacity: 1 }), timing));
        var run = { open: open };
        run.turn = function () {
            run.open = !run.open;
            moves.forEach(function (m) { m.reverse(); });
            glide(run.open ? h : -h);
        };
        glide(open ? h : -h);
        moves[0].onfinish = function () {
            if (done) done(run.open);
            moves.forEach(function (m) { m.cancel(); });
        };
        return run;
    }

    // What is still to come, by today's date ("2027-01-03", or only "2027-01" or "2027"). Where Kagi gives
    // no such date, by the first month its words name ("February or March 2027").
    var MONTHS = ["january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december"];
    function dateOf(event) {
        if (event.dataset.iso) return event.dataset.iso;
        var words = (event.querySelector(".bk-date") || event).textContent.toLowerCase();
        var year = words.match(/\b(20\d\d)\b/);
        if (!year) return "";
        var month = words.match(new RegExp("\\b(" + MONTHS.join("|") + ")\\b"));
        return year[1] + (month ? "-" + ("0" + (MONTHS.indexOf(month[1]) + 1)).slice(-2) : "");
    }
    function ahead(root) {
        var d = new Date();
        var today = d.getFullYear() + "-" + ("0" + (d.getMonth() + 1)).slice(-2) + "-" + ("0" + d.getDate()).slice(-2);
        root.querySelectorAll(".bk-event").forEach(function (e) {
            var iso = dateOf(e);
            if (iso) e.classList.toggle("bk-ahead", iso > today.slice(0, iso.length));
        });
    }
    ahead(document);

    // "Show 8 more" says "Show fewer" once they are there (the words are put in here: nothing to read aloud).
    function label(head) { head.firstElementChild.textContent = head.getAttribute("aria-expanded") === "true" ? "Show fewer" : head.dataset.more; }
    function labels(root) {
        root.querySelectorAll(".bk-unfold").forEach(function (head) { head.innerHTML = "<i></i>"; label(head); });
    }
    labels(document);
    // The rest of the earlier stories, uncovered above their button.
    function fold(head) {
        var row = head.parentElement, box = row.previousElementSibling;
        var open = head.getAttribute("aria-expanded") !== "true";
        head.setAttribute("aria-expanded", open ? "true" : "false");
        label(head);
        if (row.run) { row.run.turn(); return; }
        if (open) box.style.display = "flow-root";
        if (still()) { if (!open) box.style.display = "none"; return; }
        row.run = unfold(box, box.offsetHeight, open, null, function (opened) {
            if (!opened) box.style.display = "none";
            row.run = null;
        });
    }

    function toggle(head) {
        var row = head.parentElement, body = head.nextElementSibling;
        var open = head.getAttribute("aria-expanded") !== "true";
        head.setAttribute("aria-expanded", open ? "true" : "false");
        // Tapped again half-way: it turns back from where it is.
        if (row.run) { row.run.turn(); return; }
        if (open) body.style.display = "block";
        if (still()) { if (!open) body.style.display = "none"; return; }
        row.run = unfold(row, body.offsetHeight, open, body.firstElementChild, function (opened) {
            if (!opened) body.style.display = "none";
            row.run = null;
        });
    }

    function more(chip) {
        if (chip.dataset.open) return;
        chip.dataset.open = "1";
        var box = chip.parentElement, list = JSON.parse(decode(chip.dataset.rest));
        function all() {
            var from = box.offsetHeight;
            chip.remove();
            var added = list.map(function (s) {
                var a = document.createElement("a");
                a.className = "bk-chip";
                a.href = s[1];
                a.setAttribute("aria-label", s[0]);
                box.appendChild(a);
                return a;
            });
            if (still()) return;
            added.forEach(function (a) { a.animate([{ opacity: 0 }, { opacity: 1 }], { duration: MS, easing: "ease-out" }); });
            var grown = box.offsetHeight - from;
            if (grown > 0) unfold(box, grown, true);
        }
        if (still()) { all(); return; }
        chip.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 120, easing: "ease-in", fill: "forwards" }).onfinish = all;
    }

    function show(button) {
        var guard = button.closest(".bk-guard");
        if (guard.dataset.open) return;
        guard.dataset.open = "1";
        var article = guard.closest("article"), from = article.offsetHeight;
        var place = { top: guard.offsetTop, left: guard.offsetLeft, width: guard.offsetWidth };
        var story = document.createElement("div");
        story.className = "bk-shown";
        story.innerHTML = decode(guard.dataset.story);
        story.querySelectorAll("img").forEach(function (img) {
            img.onclick = function (e) { e.preventDefault(); JavaScriptInterface.onImgTagClick(img.src, img.alt); };
        });
        ahead(story);
        labels(story);
        guard.after(story);
        if (document.body.getAttribute("br-mode") === "on") Array.from(story.childNodes).forEach(parseNode);
        try { BriefPage.storyShown(); } catch (e) {}
        if (still()) { guard.remove(); return; }
        // The guard fades where it was, over the story that takes its place and rises in.
        guard.style.position = "absolute";
        guard.style.boxSizing = "border-box";
        guard.style.top = place.top + "px";
        guard.style.left = place.left + "px";
        guard.style.width = place.width + "px";
        guard.style.setProperty("margin", "0", "important");
        glide(article.offsetHeight - from);
        below(story).concat(story).forEach(function (n) {
            n.animate([{ opacity: 0, transform: "translateY(24px)" }, { opacity: 1, transform: "none" }], { duration: 400, easing: EASE });
        });
        guard.animate([{ opacity: 1, transform: "none" }, { opacity: 0, transform: "scale(0.96)" }], { duration: MS / 2, easing: "ease-in", fill: "forwards" })
            .onfinish = function () { guard.remove(); };
    }

    function act(target) {
        var el = target.closest && target.closest(".bk-head, .bk-more, .bk-show");
        if (!el) return false;
        if (el.classList.contains("bk-unfold")) fold(el);
        else if (el.classList.contains("bk-head")) toggle(el);
        else if (el.classList.contains("bk-more")) more(el);
        else show(el);
        return true;
    }
    document.addEventListener("click", function (e) { if (act(e.target)) e.preventDefault(); });
    document.addEventListener("keydown", function (e) {
        if ((e.key === "Enter" || e.key === " ") && act(e.target)) e.preventDefault();
    });
})();
"""
}
