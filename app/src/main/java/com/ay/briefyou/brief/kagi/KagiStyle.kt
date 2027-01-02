package com.ay.briefyou.brief.kagi

/**
 * How a Kagi News story ([KagiStory]) looks and moves in the reading page, on top of
 * ReadingElements (subhead bars, quotes).
 * - Highlights, perspectives and "More on this story": one joined group of cards (20 dp outside
 *   corners, 6 dp inside, 2 dp apart), 8 dp wider than the text on both sides.
 * - A row of "More on this story" grows open and closed, its arrow turns over and its text fades;
 *   "+N more" grows to all the publishers; "Show the story" shrinks the guard away while the
 *   story fades in and rises. All 300 ms on the app's emphasized curve, straight away when the
 *   phone's animations are off. Everything grows downwards, so what is being read stays put.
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
.bk-head:active, .bk-chip:active { background: color-mix(in srgb, var(--text-color) 8%, transparent); }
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
.bk-show:active { opacity: 0.85; }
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
    function stop(el) { el.getAnimations().forEach(function (x) { x.cancel(); }); }
    // From one height to another, cut at its edge meanwhile.
    function grow(el, from, to, done) {
        el.style.overflow = "hidden";
        var move = el.animate([{ height: from + "px" }, { height: to + "px" }], { duration: MS, easing: EASE });
        move.onfinish = function () { el.style.overflow = ""; if (done) done(); };
    }

    // What is still to come, by today's date ("2027-01-03", or only "2027-01" or "2027").
    function ahead(root) {
        var d = new Date();
        var today = d.getFullYear() + "-" + ("0" + (d.getMonth() + 1)).slice(-2) + "-" + ("0" + d.getDate()).slice(-2);
        root.querySelectorAll(".bk-event[data-iso]").forEach(function (e) {
            var iso = e.dataset.iso;
            if (iso) e.classList.toggle("bk-ahead", iso > today.slice(0, iso.length));
        });
    }
    ahead(document);

    function toggle(head) {
        var body = head.nextElementSibling;
        var open = head.getAttribute("aria-expanded") !== "true";
        // Tapped again half-way: it turns back from where it is.
        var from = body.offsetHeight;
        stop(body);
        head.setAttribute("aria-expanded", open ? "true" : "false");
        if (open) body.style.display = "block";
        if (still()) { if (!open) body.style.display = "none"; return; }
        var inside = body.firstElementChild;
        var now = getComputedStyle(inside).opacity;
        stop(inside);
        if (open) {
            grow(body, from, body.scrollHeight);
            inside.animate([{ opacity: from ? now : 0 }, { opacity: 1 }], { duration: MS, easing: "ease-out" });
        } else {
            inside.animate([{ opacity: now }, { opacity: 0 }], { duration: MS / 2, easing: "ease-in", fill: "forwards" });
            grow(body, from, 0, function () { body.style.display = "none"; stop(inside); });
        }
    }

    function more(chip) {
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
            grow(box, from, box.offsetHeight);
            added.forEach(function (a) { a.animate([{ opacity: 0 }, { opacity: 1 }], { duration: MS, easing: "ease-out" }); });
        }
        if (chip.dataset.open) return;
        chip.dataset.open = "1";
        if (still()) { all(); return; }
        chip.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 120, easing: "ease-in", fill: "forwards" }).onfinish = all;
    }

    function show(button) {
        var guard = button.closest(".bk-guard");
        if (guard.dataset.open) return;
        guard.dataset.open = "1";
        var story = document.createElement("div");
        story.innerHTML = decode(guard.dataset.story);
        story.querySelectorAll("img").forEach(function (img) {
            img.onclick = function (e) { e.preventDefault(); JavaScriptInterface.onImgTagClick(img.src, img.alt); };
        });
        ahead(story);
        guard.after(story);
        if (document.body.getAttribute("br-mode") === "on") Array.from(story.childNodes).forEach(parseNode);
        try { BriefPage.storyShown(); } catch (e) {}
        if (still()) { guard.remove(); return; }
        story.animate(
            [{ opacity: 0, transform: "translateY(24px)" }, { opacity: 1, transform: "none" }],
            { duration: 400, easing: EASE }
        );
        guard.animate([{ opacity: 1 }, { opacity: 0 }], { duration: MS / 2, easing: "ease-in", fill: "forwards" });
        var style = getComputedStyle(guard);
        guard.style.overflow = "hidden";
        guard.style.boxSizing = "border-box";
        guard.animate(
            [
                { height: guard.offsetHeight + "px", paddingTop: style.paddingTop, paddingBottom: style.paddingBottom },
                { height: "0px", paddingTop: "0px", paddingBottom: "0px" },
            ],
            { duration: MS, easing: EASE, fill: "forwards" }
        ).onfinish = function () { guard.remove(); };
    }

    function act(target) {
        var el = target.closest && target.closest(".bk-head, .bk-more, .bk-show");
        if (!el) return false;
        if (el.classList.contains("bk-head")) toggle(el);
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
