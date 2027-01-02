# Brief You — design basis

The **Home screen** (branch `screens/home`, Nightly 1.0.19 onward) is the owner's approved design and the
**basis for every screen designed after it**. When you design or change a screen, start from what is written
here, reuse the same components and tokens, and only add something new when nothing here fits. If you think
Home itself should change, say so and ask first: the owner signed this off on a real phone.

The owner's working rules (mock-up first, ask before committing, README note) are in
[HANDOVER.md §2](HANDOVER.md#2-how-to-work-on-it-rules-the-owner-set). This file is only about how it looks, moves and reads.

## 1. Principles

1. **Calm and finished.** Nothing blinks, nothing nags. Motion is slow or springy, never busy.
2. **Say each thing once.** A number or fact appears in one place on a screen (the hero says what is in
   your articles, the row below says how many feeds and groups there are). Check every new sentence against
   what is already on screen.
3. **One system, no one-offs.** Same corner scale, same tonal colours, same press feel, same fades everywhere.
4. **Honest states.** Every state is real (syncing, offline, failed, first sync, empty). No placeholder
   that claims something is true when it is not (a first sync is "first sync", not "caught up").
5. **Material 3 Expressive**, with the app's own touches below. Use theme colours and the app's type;
   no hard-coded colours except the white/black tints of the hero's background shapes.

## 2. Layout (Home, top to bottom)

| Part | Rule |
|---|---|
| Top bar | Settings circle (40 dp) at the left; Sort, Filters and Add as one connected pill of 48 × 40 dp buttons at the right (`TonalCircleButton`, `TopBarButtonGroup`). The account name moves up into the bar as the page scrolls (collapsing title). Red dot on Settings = app update. |
| Page title | `DisplayText`: the big "Brief You" (the account name), tappable to switch account. About 48 dp of space above it. |
| Hero card | One card per page, 16 dp from the edges. See §4. |
| Feed row | 30 dp side padding (lines up with the groups' chips). Big feed count (headlineSmall, bold, onSurface) + "feeds in N groups" (labelLarge, onSurfaceVariant, baseline-aligned) on the left; a **40 × 32 dp** round pill (surfaceContainerHigh) with the unfold-more / unfold-less icon on the right (the two icons cross-fade and scale). |
| Groups | One connected list. Rows are `groupShape(index, count)`: big corners (24 dp) on the outside, small (6 dp) between, a 3 dp gap. A group row: icon + capital label, then the big count; up to **4** overlapping feed icons then a "+N" circle, then a round chevron chip. An open group's container uses the **same colour as the group row** (surfaceContainerHigh), so it reads as one card; feed rows inside sit on `surface` with a surfaceContainerHigh count chip. |
| Bottom bar | A floating glass-style pill, 64 dp high, 16 dp above the system bar (`BriefFilterBar`, `BarScreenOffset`). Three filters (Starred, Unread, All); the selected one is an accent pill with its name; the pill follows a swipe between pages and a finger dragged along the bar, ticks at each filter, and wobbles a little (kept small). |
| Edges | The list fades into the bars at both edges with the same S-curve (`edgeFadeBrush`): 28 dp under the top bar, and the height of the bottom bar + offset + navigation bar + 14 dp at the bottom. Never a straight-line fade, never a visible edge. A brush drawn into a smaller rectangle needs its own height. |

Corner scale (`Corner`): Inner 6, Small 16, Card 24, Tile 28, Banner 32 dp. Buttons, chips and pills are fully round.
Group corners: `Group.Outer` 24 / `Group.Inner` 6 / `Group.Gap` 3 (nested lists inside smaller things: 16 / 4).

## 3. Colour and type

- Surfaces: the page is `surface`; cards and rows are `surfaceContainerHigh`; quiet chips and pills inside them are
  `surfaceContainerHigh` or `surfaceContainer`. Text: `onSurface` for the main fact, `onSurfaceVariant` for support,
  `primary` for section labels.
- Hero: `bannerContainer()` (primaryContainer in dark, primaryFixed in light) with a **diagonal gradient** from that
  colour toward `surface` (dark, 35%) or `primary` (light, 22%). Content colour is `contentColorFor(container)`.
- Errors only for real problems: `errorContainer` / `onErrorContainer` chips ("failed · retry", "sign in").
- Type: the page title and the hero's big word use Google Sans Wide (ExtraBold, 22 sp for the hero word); everything
  else is the app's normal font. The hero count is the normal font, **plain bold**, auto-sized to fit the cookie.
  Chip text is labelMedium SemiBold with equal-width digits.
- Words are lower-case sentences ("mostly in Technology"), numbers in the sentence are bold, a group or feed name is
  under a thin wavy line.

## 4. The hero card

- Shape: rounded 32 dp, shrinking to 18 dp while pressed (press feel, §6). Padding 14 / 16 / 16 dp.
- Top row (28 dp high): greeting icon + greeting in capitals (morning, afternoon, evening, night) at the left; one chip at the right.
- Body: a **92 dp cookie** (104 dp for five or more characters) holding the count (a nine-sided Material cookie,
  still, turns a little when pressed), then the big word and one sentence of up to two lines.
- Background: three faint Material shapes turning slowly (a 12-sided cookie top right, a pill bottom left, a rounded square between;
  36 s, 28 s reversed, 44 s per turn). Drawn once and only the layer turns. They **pause** while a sheet is open or the app is not in front.
- Chip: ink at 12% on the card; while syncing it fills left to right (ink 32%) with "17 of 40" and a spinning icon, and keeps
  the width of its longest text. Error chips use the error colours.
- A tap gives the app's click sound and a short context-click vibration, then opens the article list (or Add feed when there are no feeds).

### Menu on an article row

The long-press menu dims and blurs the page, but the pressed row is drawn again inside the menu's own window (`AnimatedDropdownMenu`
`highlight` + `highlightBounds`, `MenuDim`), so it stays sharp and bright; a tap on it closes the menu. It is drawn as the row's own card (4 dp in from the sides, the row's 20 dp corners, `surfaceContainerHigh`) and stays whole until the dim has gone: fading it shows the still-blurred row underneath as a flicker. Windows other than the activity's are not blurred.

### States (first match wins)

1. **Setup:** no feeds ("+" cookie, "add a feed"); counting (dots, "counting…"); first sync (dots, "first sync", "getting your articles…").
2. **Sync and connection** (replace the sentence and chip, in this order): syncing; sign-in expired (red, tap opens the account, accounts with a server only);
   offline (also a Wi-Fi without internet); sync failed (red, tap retries); **feeds that could not update** (red "retry" chip, shown for about 2 minutes after the sync, then the card goes back to its normal sentence; one feed is
   named and underlined, several say "3 feeds couldn't update"; local accounts only, reported by `RssHelper.queryRssXml` into `SyncStatus.failedFeeds`).
   **Feeds that keep failing** (three syncs in a row, local accounts only; `FeedFailures`): the chip "N feeds failing" (error colours, red exclamation-circle icon) takes the place of the age chip ("just now") until they are fixed, below the triage and tidy-up chips; a tap opens **Feeds with problems** (a sheet: one connected list, a row per feed with its reason and how long, opening to Retry / Open site / Options; Retry all at the foot). On Home the feed's row has a red exclamation circle and "reason · days" under its name ("not found · 6 days"; the sheet adds the code, "not found (404)") and its group's row a small one beside the name. **The warning mark everywhere is the circle with an exclamation (`ErrorOutline`), as on the other error chips** (a triangle was tried and dropped). Retry (the hero's chip with no flagged feed, Retry all, a row's Retry) syncs only the failed feeds. From the `fp1` mock-up. A feed that works again after Retry doesn't vanish: its row turns to a primary "Fixed" with a check and stays until you close the sheet; nothing folds away or closes on its own (Retry all is disabled when nothing is failing).
3. **Unread page:** caught up (tick) ·
   **backlog, over 500 unread:** "over 500 waiting" with a "triage them" chip (Style icon, opens Triage), or "most are over a month old" with
   "mark old as read" (asks once more: "mark 640 as read?", forgets after 4 s) when half or more are over 30 days old ·
   **watched words:** "2 about Pixel, Gemma" (two words, then "+N") · oldest is N days old (30 or more) · mostly from <feed> (one group) ·
   mostly in <group> (that group holds at least 40%) or <group> has the most · in <group>.
   The full picture of every state, light and dark, is the mock-up sheet `hc91_all` (kept in the toolkit; redo it when a state is added).
4. **Starred page:** the same group wording; nothing starred (star icon, "no stars yet").
5. **All page:** "articles", "N came out today" (or "nothing new today").
6. **Chip when nothing is wrong:** the age of the last sync ("just now", "5m ago", "2h ago", "3d ago"); grey with a cloud-off icon and
   "synced …" when it is more than twice the sync interval old (at least an hour; never with manual sync).

Not wanted (the owner found them too much): reading-time, streak, recap and trend sentences. Keep the card to these states.

## 5. Writing

- Short, lower-case, plain. No exclamation marks, no emoji.
- A sentence has to add something the screen does not already show. No repeated counts.
- Keep sentences to one line where possible, so a state change never makes a card taller or shorter.

## 6. Motion and feel

- **Press feel** (`rememberPressFeel`): cards and tiles squeeze (96%, a gentler 98% for big cards) and their corners tighten, with a springy
  return (damping 0.45, medium-low stiffness). Use it on every tappable card or tile.
- Icons that swap cross-fade and scale (0.6 → 1), not cut.
- Springs, not linear tweens, for anything that responds to a finger. Slow linear turns only for the background shapes.
- Player swipe-to-close: the pill flies solid (no fade) to the real screen edge in a fixed 220 ms, no overshoot; the red Close tray fades out in 160 ms from the release.
- Haptics: a tick at each filter while dragging the bottom bar; a context click on the hero and other main taps. Nothing buzzes on its own.
- Pause anything that animates forever while a sheet is open or the app is in the background.

## 7. Building a new screen from this

1. Reuse: `groupShape` lists, `Corner` sizes, `TonalCircleButton` / `TopBarButtonGroup`, `DisplayText` title + collapsing title,
   `edgeFadeBrush`, `rememberPressFeel`, `bannerContainer()`, the hero's chip and cookie parts.
2. Start every screen with a mock-up in light **and** dark and show it before building.
3. List the screen's real states (empty, loading, error, offline) and design each, as Home does.
4. Check the screen against §1 (say each thing once) before showing it.
5. Test on the Nightly; send a screenshot back; fix differences from the mock-up.
6. Add the user-visible part to the README in the same commit.

## 8. Credit

The floating bottom pill's movement (`NavPill.kt`) and the card gradient idea come from Trainable (GPL-3.0); keep their credit comments.

## 9a. Article list (style B: open rows)

Chosen by the owner from mock-ups (A cards, B open rows): **B, no unread dots.** The page is `surface`; rows are flat (no cards).
- Title: big wide heading, then a count line: a bold number (`headlineSmall` Bold) with a muted sentence beside it (`labelLarge`, `onSurfaceVariant`), the same sizes as the feed count above Home's groups. While searching, the number rolls (`RollingNumber`, like Home's cookie) to the number of results ("50+" while more pages load): "27 unread in 2 feeds" (the tab decides unread / starred / all; one feed: "27 unread"). Its room is always reserved, so nothing shifts. Once the title shrinks into the slim bar, the count rides there as a `CountChip` (28 dp, `primaryContainer` pill, `CollapsingTitle.kt`). Home does the same with the page count (`DisplayText(count = ...)`). Data: `ArticleListReaderViewModel.listScope`, which reads the same per-feed counts Home uses (no extra query).
- Row: feed name (feed accent) + time, bold title when unread (medium when read), two-line description, 80 dp picture with 16 dp corners. Read rows dim (the user's read-indicator setting).
- Day label: `StickyHeader`, tracked capitals (labelMedium ExtraBold, 0.12 em, `primary`), no count and no line under the pinned day (articles pass under it; a 28 dp top fade, same as Home, does the rest).
- Search: the app's normal text field (`BYTextField2`, label chip, `surfaceContainerHighest`) fully rounded (`pill = true`, text and chip 24 dp in), with a close button as its trailing icon. The other text fields keep their normal corners. In every text field, text too long to fit fades out at an edge while more is hidden that way (28 dp, the lists' S curve, `fadingText`), never a hard cut; the fade backs off where the cursor is.
- **App-wide rule: side margins are 16 dp** (every screen designed from now on, and older ones as they are reached; the settings pages, dialogs, sheets, Triage and reading screen still use 24 or other values until then).
- Side margins are 16 dp (rows, day labels, title, search and read-all bars), like Home.
- Pinned day: the day heading is an ordinary row in the list; the one that stays at the top is drawn over the list (`PinnedDay`), so it is always under the top bar and never pushed up beneath it. Its band is the top bar's colour and a 28 dp fade follows it, the same as Home's top; articles slide away under it softly. Only shown once the list has moved. It appears only when the real day heading has reached the top (never two headings of the same day), is pushed out by the next day's heading as it arrives, and fades in with the scroll. The swipe card's shadow and action lift follow the card's real offset, so they fade as it returns. Neither Home nor the article page leaves a gap for the refresh icon (the pages don't shift while pulling or refreshing).
- Swipe: two layers. Behind, the action surface is the whole row (20 dp, inset 4 dp, `surfaceContainerHigh`) with a small cookie waiting at the screen edge; above it the row lifts into a rounded card (`surfaceContainerHighest`, a soft shadow) that slides over it. The card has the same shape as an article row's press highlight, and the row, its press highlight and the pulse after an action are all cut to it (never the full-width rectangle). The action fires only once the cookie is fully uncovered (80 dp); the cookie's pop and the tray's colour change happen at that same moment. They are never joined edge to edge; past the threshold the cookie pops with a spring overshoot (`primary`, icon `onPrimary`) and the tray fills with `primaryContainer`. No labels.
- Starred article: a small filled star in `onSurface` at 70% (the original look, not the accent) beside the time in the row's top line (title row when the feed name and time are hidden). Not on the picture or the feed icon.
- Hero card: there is no "new since you last opened" state (removed 13 December 2026, the owner found it unnecessary); the card always shows the whole unread count.
- Pull to refresh on Home: no gap is left for the indicator (removed on request; it can cover the title while it spins). Marking articles read in the app (Mark all as read, the 7/3/1-day buttons, swiping up) also takes them out of the new-articles notification, and the notification goes when none are left.
- Bottom bar while swiping: one continuous position drives everything. (1) Sources: a finger on the bar, the swiped pages, or the settling spring; at every hand-over they agree (the spring is kept on the pill's own position while the pages drive it, a finger on the pill keeps its place on it), so the pill never jumps or wobbles after a swipe ends. A finger's place is walked to (a step at a time) rather than looked up, because button widths change with the position. (2) Geometry: each button's name is as wide as the pill is near it (linear, 1 on it, 0 a button away); the row writes where its buttons are as it places them and the pill is drawn from that, in the same frame. (3) Drawing: the row is drawn twice: in the bar's colours (icons only, outline into filled as the pill comes, names laid out but invisible), and over it a copy in the pill's colours, visible only inside the wobbling pill, which is the only place a name is drawn. So whatever the pill covers has its colours, nothing outside it does, and a name is never seen outside the pill. (4) Placement: the bar and the AI button are centred as one group by a single layout, from the bar's width in that frame (reading the width back after layout put the group one frame behind and made it shiver sideways while the bar changed width). A page slide started from the bar (tap or drag) has no bounce, so the title doesn't move again after it arrives.
- Rows leaving a list (unstarred on Starred, read on Unread) fade out while the rows and day labels below glide up to close the gap (`animateItem`, spring 0.85 / 380); the empty state waits ~140 ms and then fades in. Same motion as a search.
- Emoji feed icon: the disc is chosen from the emoji's own lightness (`FeedAccent.lightnessOfEmoji`: average CIE lightness of its visible pixels as the system emoji font draws it, so independent of the theme; the feed accent can't tell, it is always light in the dark theme and dark in the light theme). Lighter than 55 (`EMOJI_LIGHT_LIGHTNESS`): a deep disc (accent 16% over `#0F0D13`); otherwise a pale one (accent 14% over white). Glyph 58% of the disc. Examples: ◼️ (30) pale, ⬜ (88) deep, 🎵 (44) pale, 📰 (83) deep, 🍳 (53) pale.
- Read-all bar: label plus joined buttons (7 days / 3 days / 1 day / Everything), 26 dp outer and 9 dp inner corners, last one `primary`. Results follow the typing after 250 ms; the list keeps its old results until the new ones are loaded (`shownItems` in `FlowPage`), and rows use `animateItem` only while searching.
- Not built from the mock-up: the result count under the search field, and the card style A.

- Search matches in the article text (owner's choice, 27 December 2026): after the other results, a 28 dp `primaryContainer` chip like `CountChip` ("2 more in the article text"; no divider), then ordinary rows without day labels, the description replaced by the words around the match, the match bold.
- A failed picture (same day): the list thumbnail shows the feed's icon; large slots show "Picture didn't load" and a `primaryContainer` Retry pill (`PictureFailed`).
- Add a feed: a closed "Latest · about N a day" row (24 dp; open: 24/6 joined rows, 3 dp gaps) between the address and the options (`FeedPreview`).

## 9b. Reading page (in progress)

A bigger Newspaper look was tried and taken back; the reading page is redesigned again in smaller steps. What stays, in every look:

- The text fades into the top bar and behind the bottom pill on an S curve, like Home and the article list.
- The collapsed top bar has the title and "N min left" left-aligned.
- Header (a date line and chips above the headline, author below): the date line is the list's day label (labelMedium ExtraBold, 0.12 em tracking, `primary`, e.g. `YESTERDAY · 22:58`, with a small star after it when starred); the chips are the feed (`secondaryContainer`, with its icon, hidden when the name is blank), the reading time with a bold number, and Comments. All follow the title alignment. Author and headline are as before.
- The Next card's "UP NEXT" line is tracked capitals like the article list's day label (`labelMedium`, ExtraBold, 0.12 em, `primary`); the rest of the card is as it was.
- Elements inside the article (brief/webview/ReadingElements.kt), all in the page accent: quotes as a soft tinted card with an accent rule, italic text, a faint opening mark and a tracked source line; lists with accent dots (a hollow ring for a point under another point) and number badges; subheads with a 28 x 3 dp accent bar above (placed by the subhead alignment); inline code as a pill and code blocks as a 20 dp card with the language and a Copy button; tables as a 20 dp card with a tinted header row and hairlines; picture captions with a 3 dp accent tick; dividers as a hairline with a small accent dot in the middle; the article itself ends with a hairline with a short accent bar in the middle, above the Up next card (the end line was added after a test showed it missing).

- Kagi News stories (`brief/kagi/KagiStyle.kt`; approved 2 January 2027): cards in joined groups (20 dp outside corners, 6 dp inside, 2 dp apart, 8 dp wider than the text on each side, the code blocks' tonal colour), no numbers on them; a bold label over its text; the timeline as 10 dp accent dots on a thin line, hollow with "still to come" for a date ahead; "More on this story" as closed 48 dp rows with an arrow; "The story so far" (date in `primary` over the headline; four, then "Show N more") and "Other angles" (topic, headline, first sentence) as the same joined cards, other topics you don't follow as chips with ↗; publishers as 36 dp chips, "+N more" in `primaryContainer`; the spoiler guard as a 28 dp `primaryContainer` card with one 48 dp `primary` pill; a small credit line at the end. Motion: 300 ms on `cubic-bezier(0.2, 0, 0, 1)`, a row uncovers its text while everything below slides along and the arrow turns over, a row tapped half-way turns back from where it is, chips appear together the same way, the guard fades as the story rises 24 dp in its place; a pressed row, chip or button gets a 10% tint that fades in (120 ms) and out (350 ms). Everything grows downwards; nothing moves when animations are off.

## AI summary sheet

Fixed 70% height (never jumps). Loading = one card where the first point appears (`LoadingIndicator` inside). States cross-fade (`AnimatedContent` keyed by state kind). New cards rise and fade in (`SlideIn`), cards grow with `animateContentSize`, and the newest 18 characters fade in from faint (`writingText`) instead of a cursor glyph. An article summary and a gist are built the same: plain cards in one joined group, full-width text and no numbers (owner, 2 January 2027: they took room and said nothing; a gist's have their theme as a `labelLarge` SemiBold `primary` heading), then a `secondaryContainer` closing card (the colour of the buttons below; `tertiaryContainer` was too loud for the owner) with its icon on a 24 dp cookie beside the heading ("Why it matters", "Also"). A Triage card has no cards inside it: the same label and text styles, with small dots in the colours of its glow. The view follows the newest line unless the user scrolled up.

## 9. The rest of the app: what is left to redesign

Home is done. Everything below is still to do, on the branch `screens/home`, one surface at a time. The merge to `main`
is the **last step**, after the whole design is done and the owner says so. Do not merge earlier.

**Order (agreed as a suggestion; the owner picks each next one):**

1. **Shared sheet and dialog building blocks** (`brief/ui`: `OptionSheet`, `ChoiceSheet`, `NumberSheet`, `SpeedSheet`, `SheetParts`,
   `InWindowDialog`; `ui/component/base`: `BYDialog`, `RadioDialog`, `TextFieldDialog`).
   Restyle these once and about 23 sheets and 55 dialogs follow.
2. **Article list** (`ui/page/home/flow`, `brief/list`): list, day headers, Read all bar, search, pull to sync / load. It is where the hero card leads.
3. **Reading page** (`brief/reading`): header, top bar, reading bar, images, extras.
4. **Settings pages** (about 20 routes under `ui/page/settings` plus Filters, Notifications, Reading stats, AI model): reuse the joined group cards.
5. **Triage** (`brief/triage`) (**done**, confirmed by the owner 6 Dec 2026): redesigned from the `tr12` mock-ups (owner: "good design"), in the look of Home.
   Top bar: close circle, then the group's own icon (`PlaceIcon`; the RSS symbol for a feed, whose own picture is on the card) and NAME (uppercase, `primary`) over a big count (wide ExtraBold number + "left"), then the joined play/undo pill. Wavy progress line under it only on cards. The card ends above the bottom buttons (no overlap). Buttons are round, spread evenly on one line, each in its own colour, with no label (hold one for its name in the hint bubble, `TransientHint`): Save `tertiaryContainer`, Skip `surfaceContainerHighest`, Open `secondaryContainer`, Read `primaryContainer` and biggest (84 dp, tick 34 dp; others 60 dp). Queue bar (`TriageQueueBar`): top corners 28 dp, handle, 32 dp tile, "Up next / Name · N unread", "n of m" pill, one piece per group; tap opens the groups sheet, and dragging up opens it at once (the bar itself doesn't move; the sheet follows the finger); one piece per place up to 40 (thinner gaps past 14), then a plain bar; the place you're in is a taller (6 dp) piece, one left part-way is dimmer than a finished one, and each piece fills where its own place stands (a finished place full, the one you're in as you swipe, one you left part-way as far as you got), not left to right by count, and the pieces fade in only when the run turns from groups to feeds or back (not from place to place of the same kind), while the icon, "Up next" and the name slide and fade into the next ones; a place you come back to starts from what you'd already done there; the sheet's summary strip shows the same run (feeds in a run of feeds), and a cleared feed stays in the bar and the sheet as done, like a cleared group (the live list hides empty feeds, so they are remembered: `BriefListViewModel.seenGroups`; everything seen with unread articles when Triage started stays, in either kind of run and in a group's feed list, and shows as cleared once nothing is unread there, however it was cleared); progress is one model for both kinds of run: every card read, saved or opened counts for its feed and its feed's group (`TriageSession.readInFeed/readInGroup`, `progressOf`), measured against what they had unread when Triage started, so reading a whole feed moves its group's piece (one of three feeds: a third) and the other way round, and the sheet's rows say "N unread · 33% read" for a place part-way; skipped cards don't count, so a place you skipped in shows its real share (not full) on its own end screen too and isn't counted clear; the wavy line at the top counts every card gone through, the bar what was read; "Cleared" is the word everywhere (group and feed rows); the first-use hint on a card also says to hold a button for its name; finished places stay shown as done after switching between a run of groups and a run of feeds (`TriageSession.finishedEarlier`); the piece for the place you're in fills as you swipe, the next place shows its own icon (a feed's favicon for a feed); hidden for all-articles runs, a single group or feed, inbox zero; on end screens it reads "Groups / Jump to a group". Progress is shown once, in the queue bar. End screen (`TriageHero`): Home-hero card (gradient, faint cookies, cookie with check, "All clear"), three tiles (saved `tertiaryContainer`, skipped `surfaceContainerHigh`, read `primaryContainer`; uppercase label with icon, big number), an "Up next" group card (its up arrow sits on a 44 dp nine-sided cookie that swirls 80° while the card is pressed and winds back with a spring overshoot, the arrow itself staying upright) with "the batch" under its count (up to four `surfaceContainerHigh` tiles in a joined 20/6 grid, each with a figure, a label and a small graph in the primary tones: reading time with a quick / medium / long bar, oldest and newest with a dot for each article, pictures as a thick 60 dp ring beside the count (percentage inside, 11 sp at 100%; the label carries the total, "of 142 have pictures"), and for a group its feeds as a split bar or for a feed its share of everything left; a tile with nothing to say is left out; the first mock-ups showed day bars, which were dropped as of no use), "Back to list"; at inbox zero a "This run" card takes the Up next card's place and is built the same way: `surfaceContainer` 24 dp, uppercase primary label with a timer icon, the big figure (Google Sans Wide ExtraBold, "~6 h 20" + "given back") with the 44 dp cookie button at its end (sync icon; swirls on press, turns while syncing), the joined tiles (cleared, opened, you spent: an odd last tile is wide), and two full-round `surfaceContainerHigh` chips (Read your saved, Reading stats; one chip takes the row when nothing was saved). Groups sheet: cookie head, summary strip ("n of m groups clear", "N unread left", segments), two-line rows with 40 dp icon tile (current row `primaryContainer`, cleared rows dimmed with a tick and "Cleared"), the open group's feeds as inset `surface` rows with a count pill, joined 24/6 shape, Skip / Mark as read at the foot; the list fades out at an edge only where it scrolls on, and it is the app's normal `ModalBottomSheet` (page blur, drag to close), as tall as its rows up to 70% of the screen (a cap, never pinned, so no empty space above the buttons); in both kinds of run it is the same sheet, titled "Groups and feeds" with a tree icon (groups, with their feeds inside them). The count rolls digit by digit like the hero card's (`RollingCount`; each digit in a slot as wide as the widest, so "left" stays still), and "left" glides left when the count loses a digit; it comes in as a whole (fade, rise, settle) with the check's cookie popping and turning in, and the top bar and the wavy line keep their place on it (and fade out and in, they don't jump, whenever you move to another place: from the end screen, from the sheet mid-group, or by Undo into the one before) (hidden, not removed) so nothing jumps, and the "Up next" card shows the pictures of the next group's feeds (a feed's own for a feed). A card's long-press AI summary appears the way the AI summary sheet's does: the shimmer cross-fades into the points, each point rises and fades in once, and the newest characters fade in from faint (`SlideIn`, `writingText` from `SummarySheet.kt`). Picture slots that load (article header, Triage card, reading extras, and the pictures in the article text via `ImagePlaceholders`) show the app's own shape-morphing `LoadingIndicator` bare in the middle (46 dp, 40 dp in the article text, less in a small slot) over the resting colour; nothing shows for the first 0.4 s so a quick picture never flashes it, it fades away as the picture arrives, and the picture then fades in over 0.4 s. With animations off or battery saver on it stays a still tone (the article text keeps a still shape). Owner chose the bare indicator on 15 December 2026 (after trying blooms, glow outlines and calmer shapes).
6. **Startup and first run** (splash, restore backup, AI check, tour, hints). **Done** (confirmed by the owner 6 Dec 2026).
7. **Player** (now-playing pill and card, controls, video): **done**, no change needed (owner checked it on the phone 6 Dec 2026). Left alone on purpose (owner, 6 Dec 2026): **recaps** (month and year), **Newspaper** share page.
8. **Widgets**: **done** (four widgets, confirmed on the phone 6 Dec 2026; see the Widgets paragraph below). The redesign list is finished apart from the recaps and the Newspaper page.

**Widgets** (`ui/widget`, designed 6 Dec 2026 from the owner's approved mock-ups; built and confirmed by the owner on the phone, 6 Dec 2026): four, in the look of Home. *Unread count* (`UnreadWidget`, 2x2 up to 4x2 and 2x1): the Home hero's gradient with faint cookies, the count in the nine-sided cookie and "unread" under it, plus "oldest waited N days/hours"; tap opens the Unread list. *Headlines* (`ArticleListWidget`, the old List view, same receiver so placed widgets stay): header with the title, an "N unread" chip and a sync button, rows with 18 dp corners and a round check button that marks one read, a watched word turns a row `tertiaryContainer` with an eye, "+N more" at the end, and an "All caught up" state. *Article card* (`ArticleCardWidget`, same receiver): picture with the scrim and the headline in Google Sans Flex (or the hero gradient when there is no picture), the feed on a pill. *Shortcuts* (`ShortcutsWidget`, 4x1): a Triage pill and round Unread, Starred and Sync buttons (`BriefShortcuts.Action.Starred` is new). Every piece of text, the number, the chips and the hero background are drawn into pictures (`WidgetBitmaps`, Google Sans Flex only, at most 600 x 600 px each) because Glance has no custom fonts; a picture that sits in a box that wraps its content must have its own size (`PictureImage`), never fill it (it stretched over the whole widget on the first build); the rest is Glance with the theme's colours, so it follows light, dark and wallpaper colours. The font choice in the old config screen no longer changes anything.

**Surfaces to ask about first** (partly outside the app's own UI): the home-screen **widgets** (`ui/widget`) and the digest
**notification** (since 5 Dec 2026 in Android's own style, not the app's look: the owner found the custom card did not look like part of Android; Android's own chat layout (`MessagingStyle`), since Android strips bold and sizes from plain text: a message per group with its icon as a round avatar, its name and count as the sender and its newest headline with the feed name before it ("Feed · Headline"); the collapsed line is the last message, "+4 groups · 18" over the remaining group names; the `+N` avatar is drawn in the app's own Google Sans Flex; four messages fit on the owner's phone; sentence case throughout). They can only follow the design in wording, colour and icon.

**For every surface:** list its real states (empty, loading, error, offline), mock it in light and dark, show it, build it on the
Nightly, get a screenshot back, fix differences, add the README note. Dialogs and sheets are designed as one family first
(item 1), then checked on each screen that uses them.

## 10. Sheets: one head, one body, one foot

The language every bottom sheet follows, taken from Home (the hero's cookie, the joined group cards, the Banner corner, primary section
labels, the edge fades, the press feel). Official Material 3 values were not fetchable (the spec site needs JavaScript), so the container
values below are the Compose defaults the app already uses. Dialogs are in §10.6.

### 10.1 Sheet or dialog

- **Sheet:** content tied to the screen you are on, longer lists, sliders and text editing: Account switcher, Sort, Filters, Edit group / feed,
  AI gist / summary and its prompt, Translate, Reader settings, Stats month, Now playing, number / speed / sleep timer, Triage places. It
  applies as you change it and closes by swipe, scrim or back. **A sheet is never taller than 70% of the screen**: it is as tall as its
  content up to that (`Modifier.sheetMaxHeight()`), and what does not fit scrolls inside with the edge fade (`sheetScrollFade`).
- **Dialog:** every settings choice (a short list you pick from and are done: the setting's own icon on the cookie, joined rows, a scroll with
  the edge fade inside if long), confirmations, one short text, notices, the Add account forms, Change icon and the Newspaper's
  progress. Tapping the dim area closes every dialog (Add feed too). A dialog opened from a sheet opens **above** it. A sheet never opens
  a sheet, and a dialog never opens a sheet.

### 10.2 Container

- `ModalBottomSheet` with `SheetShape` (top corners **Banner 32 dp**), Material's `surfaceContainerLow`, default scrim (and the page behind blurred, as behind a dialog, through `brief/ui/BlurSheet.kt`) and handle, no divider,
  centred and at most 640 dp wide on a tablet. Full-height state only (`rememberFullSheetState`); the sheet wraps its content.
- Cards inside are `surfaceContainerHigh` (as Home's cards on `surface`); quiet pills and fields inside cards are `surfaceContainerHighest`.
- The player sheet keeps its cover colours and Triage keeps its own window, but both follow the same anatomy and corner.

### 10.3 Anatomy, top to bottom

Cards sit **16 dp** from the edges (as on Home). Section labels and text inset **30 dp** (Home's feed row lines up with the chips the same way).

1. **Handle** (Material's).
2. **Head**, one of two kinds, never mixed:
   - **Identity head** for a thing with a name and live facts (group, feed, a feed being added): one card, `surfaceContainerHigh`, Tile 28 dp,
     16 dp padding. A **56 dp cookie** (nine-sided, `primaryContainer`, the thing's icon inside) or the thing's own picture (a feed's round icon);
     title `headlineSmall` SemiBold, **one line**, ellipsis; under it **one fact line** (`bodyMedium`, `onSurfaceVariant`: a group's feed count, a feed's address; the unread number is
     not repeated, Home already shows it and it depends on the page's filter). Anything editable says so: a 24 dp `primary` **pencil badge** on the icon opens the icon picker; a 40 dp round
     `surfaceContainerHighest` **pencil button** at the card's end renames; an address has its own small pencil. Pencils are hidden where
     the account cannot rename or edit.
   - **Plain head** for everything else (pickers, numbers, content): a 44 dp cookie with an icon, title `titleLarge` SemiBold, an optional hint
     (`bodyMedium`, `onSurfaceVariant`, at most two lines), 18 dp below. No card.
3. **Body**: sections of `labelLarge` SemiBold `primary` label (8 dp above its content, 18 dp between sections), then one of these blocks,
   and only these:
   - **Tiles** (60 dp, three in a row, label under; lit = `primaryContainer` with corners morphing 16 → 30 dp; press feel). A tile that only
     acts (a group applying to all its feeds) is never lit; the label above says what it applies to ("For all 23 feeds").
   - **Joined list** (`groupShape`: 24 / 6, 3 dp gap; rows at least 58 dp; the chosen row `primaryContainer` with a check) for choices.
   - **Chips row** (sideways, 8 dp gap, `fadingEdgesHorizontal` 32 dp, a round 36 dp "+" at the end) for choosing among many names.
   - **Value card** (label and value on one line, slider or stepper below; `Custom` / `Reset` as a joined pair under it).
   - **Joined buttons** (26 / 10 dp corners, 52 dp) for two or three exclusive modes.
   - **Content card** for text the sheet shows (summary, translation), and a **filled field** (Small 16 dp, `surfaceContainerHighest`).
4. **Foot**, only when the sheet has actions: **pinned**, it does not scroll. At most two round 48 dp buttons side by side: tonal for a
   normal action, `errorContainer` for one that deletes or clears, **filled only** for the one button that commits. A sheet that applies as
   you change it has no foot (no Cancel, no Save).

### 10.4 Behaviour

- Only the body scrolls; head and foot stay. A scrolling body fades into the head and the foot with `edgeFadeBrush`, never a hard cut.
- Selection changes tick (`SegmentTick`); a commit gives the context click. Cards and tiles use `rememberPressFeel`. Icons that swap cross-fade.
- A confirm dialog opened from a sheet closes the sheet after it is confirmed.
- Pause anything that turns forever behind the sheet (Home's background shapes already do).

### 10.5 Writing

Title is the name of the thing or the job ("Sort", "Font size"), never a sentence. A hint is one line where possible and says something the
sheet does not already show: Home's "The following options apply to all feeds in this group" becomes the section label "For all 23 feeds".

### 10.6 Dialogs (same family)

Banner 32 dp, `surfaceContainerLow`, the same base as a sheet, with everything on it (rows, tiles, chips) `surfaceContainerHigh`, as in a sheet, a 48 dp cookie (red for delete/clear) **on the same line as** the title (`headlineSmall` SemiBold), the same as a sheet's head; a scrolling list in a dialog fades into that same base at its edge; a text Cancel and
one round filled 48 dp main button (`DialogConfirmButton`, red when `danger`). A feed's own picture is drawn as it is (`plainIcon`).
Fields (`ChipLabelField` in `BYTextField.kt`) are tonal rounded boxes (20 dp, `surfaceContainerHighest`) with an outline: the label is the faint hint in the empty box and rises onto the top edge as a small chip (`primary` while focused, `error` on an error, quiet `surfaceContainerHighest` otherwise); the outline thickens to 2.5 dp in the accent with springs; the client-certificate field is the same, everywhere (account dialogs included); the dialog around them is unchanged.

### 10.7 Where each sheet stands against this

| Sheet | Head | Body | Foot | Change needed |
|---|---|---|---|---|
| Group options | Identity | tiles (acting), chips | Clear · Delete | new identity head with badge and pencil; label "For all N feeds"; foot pinned |
| Feed options | Identity (icon, name, address pencils) | tiles (lit), chips | Clear · Unsubscribe | as above |
| Choice (radio dialogs) | now a dialog (`ChoiceDialog`, icons in `SettingIcons`) | joined list | Cancel | done |
| Number, Speed | Plain | value card, joined Custom / Reset | none | sides 16 dp |
| Sort, Sleep timer | Plain | tiles, joined buttons | none | section labels `primary` (Sort's are muted today) |
| Summary, Translate | Plain | content card, filled field | none | sides 16 dp, content in a card |
| Reader text settings | Plain | value cards, tiles | none | slider icons, head icon, 52 dp button → 48 dp round |
| Newspaper, Month recap | Plain | content | optional | check |
| Triage places | Plain | joined list | none | `ModalBottomSheet` (`brief/ui/BlurSheet.kt`) with `SheetShape`, like the other sheets |
| Now playing | Own colours | player | none | corner only |
| Read later activity | Plain | joined list | none | check |

### 10.8 Menus (`AnimatedDropdownMenu(bare = true)`)

A menu has no box of its own: it is separate pieces on `surfaceContainerHigh` with the normal 1 dp shadow (every menu the same; only the AI button's menu is its own), 3 dp apart, and **the screen behind is dimmed** (32% black, fading with the menu; a tap on it closes the menu) **and blurred** (20 dp, Android 12 and up, the same blur as behind a dialog, following the dim's fade; done by blurring the page itself through `PageBlur`, not through the window manager, which a menu's popup window ignores). The image viewer's menu is the exception: dark grey whatever the theme (`LocalMenuOnImage`), and the picture is not dimmed (`Group.Gap`, as in a joined group; `MenuParts.kt`).
- `MenuStrip`: a 28 dp card of `MenuRoundButton`s (52 dp circles, icon only, 24 dp icon, a content description for each; a long press shows it as a `TransientHint`, the hint bubble's look without "Got it", for about 2 s, fading out). A button that is on
  (read, starred) is `primaryContainer`, the others `surfaceContainerLow`.
- `MenuRow`: its own 20 dp card, icon and text (Mark above / Mark below as read, above and below the strip).
- Choices of one setting (Triage "Skip after"): one 28 dp card with a `primary` title and 72 x 56 dp chips in a grid; the chosen chip is round (28 dp)
  and solid `primary` (card colours: see the last line of this section), the others 16 dp on `surfaceContainerHigh`.
- Menus: article long-press (above row, strip of Read, Star, Share, Newspaper, below row), Triage "Skip after", image viewer (Save, Share link, Share image).
- Image viewer menus are fixed dark grey (the picture sits on black); the hint bubble from a long press on their round buttons is grey too (`LocalMenuOnImage`), never the article's colour.
- A menu drawn as one card (Triage "Skip after") is the same surface as the pieces above: `surfaceContainerHigh`, 1 dp shadow, no outline (Material cards and menus have none), its chips on `surfaceContainerHighest`, the chosen one solid `primary`. Menus made of separate pieces already stand apart; any new card-shaped menu follows this surface.
- Stat tiles (Reading stats, Filters page): full-size `StatTile`s, 12 dp apart, equal height (`IntrinsicSize.Min` + `fillMaxHeight`); one is always picked (`tertiaryContainer`, the others `surfaceContainerHigh`) and decides what shows below. Filters: Duplicates, Muted, Watched. Watched on Home: an eye badge by the group name; in a feed row only the number, in a 40 x 28 dp `tertiaryContainer` chip like the unread count.

## 11. Settings (6 December 2026)

Built on the Home design, lightly: no hero card on Settings.

- Sections are one joined card (`SettingGroup`: 24 dp outer / 6 dp inner corners, 3 dp gaps, 16 dp side padding) under a capital label (`Subtitle`: 12 sp bold, letter spacing 0.3, primary colour). Labels and the wide `DisplayText` title sit 24 dp from the edge.
- Rows have a shape tile (`SettingTile`, shape by position, colour by section tone), a title and a live line with real values only. State is shown with `StateChip`; red only when something is really broken (`problem = true`).
- Attention items (update, AI model not set up) are a small joined card at the top with one pill each; the version is a footer line.
- Resets and removals that do not open a sheet are an outlined red 48 dp pill (`DangerPill`): Remove model, Reset stats, Clear sync errors. Pairs of destructive buttons use `ManageButtons` (tonal + errorContainer). **Reset stats, Clear all articles and Delete account stand on the page with no container (card) behind them.** Confirmation dialogs are the app's own `BYDialog` with `danger = true` when something is deleted.
- Dialogs are only for choosing one value or a number; bigger edits use the existing bottom sheets.
- Light mode is built from Material roles; check it on a phone.
- **Edge fades:** a page with the plain top bar (all Settings pages; `BYScaffold` without its own `topBar`) fades its list in under the top bar (28 dp, `edgeFadeBrush`) and, when it has no bottom bar, into the navigation bar (its height + 14 dp). Home, the article list and the reading page draw their own.
- **Feed settings:** each feed is its own lazily built joined card (icon, name, group, and three 40 dp round toggles: Full content, In browser, Notifications; filled = on, outlined = off; Full content and In browser exclude each other). The All feeds row has the same three toggles for every feed. Chips: All, Notifying, Full content, In browser. Tapping the name or icon opens the feed's own options sheet.
- **Lists preview:** the preview's feed row has rounded top corners; its picture is a small animated day cycle (sun and moon cross the sky left to right, clouds drift).
- **AI model:** instruction rows are Article summary / Group gist / Triage card; an Edited chip shows only on a changed one; section label WHEN IT RUNS.
- **Open-source licenses:** each library is a lazily built joined card (name, version, author, license chip); a tap shows the license text.
