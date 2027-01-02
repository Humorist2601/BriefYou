# Brief You — handover guide

Everything needed to change, fix or release Brief You without any earlier chat history. It is
written for two readers at once: **you** (the owner), and **an AI assistant** (Claude or any
other) that you hand this repository to. If you start a new chat, give it this repository and
say: *"Read HANDOVER.md first, then …"*.

Last updated: 8 December 2026 (release 1.0.5; the 1.0 reset of 22 November 2026 is described in §9). The agreed list of pending work is
in [§9](#9-pending-work-the-baseline).

---

## 1. What Brief You is

- An Android RSS reader: **built on [Read You](https://github.com/ReadYouApp/ReadYou)** by Ashinch (now its own app)
  (Kotlin, Jetpack Compose, Material 3), redesigned with **Material 3 Expressive** and extended
  with its own features: Triage, on-device AI (Gemma), read aloud, a calmer digest notification,
  muted keywords and duplicate hiding, Read Later, reading stats, backup and more.
  FEATURES.md lists every feature in detail; it is kept up to date and is the feature reference. The README is the short front page (install, a paragraph per feature area, AI setup, credits).
- Repository: **github.com/Humorist2601/BriefYou** (owner: Humorist2601). Branch `main` is the
  released app.
- App IDs: **`com.ay.briefyou`** (release), **`com.ay.briefyou.nightly`** (test builds, installs
  next to it). The code's Kotlin package is `com.ay.briefyou` (renamed from Read You's `me.ash.reader` in 0.16.2.163; see step 17).
- Phones: Android 8.0+ (minSdk 26), 64-bit ARM only (`arm64-v8a`), targetSdk 34, compileSdk 36.
- The owner uses: a **Local account** (no sync service), ~300–400 articles a day, Triage first
  thing, GrapheneOS on a Pixel 9 Pro (Android 16).

---

## 2. How to work on it (rules the owner set)

> **Design:** the Home screen is the approved design and the basis for everything else. Read [DESIGN.md](DESIGN.md) before designing or changing any screen.

These are the owner's standing preferences. A new assistant should follow them.

1. **Ask before committing.** Every commit, test branches included, needs the owner's OK
   ("commit" from the owner = approval for that change).
2. **Ask questions before building a feature**, and show a **preview/mock-up for anything
   visual** before building it. Keep it if they like it; remove it cleanly if they don't.
3. **Keep FEATURES.md updated** with every user-visible change, in the same commit (and the README's short list when a feature area is added or removed).
   The README's hero, feature cards, section headers and feature tables (`TABLES` in the script) are pictures (light and dark) in
   `.github/assets/readme/`, drawn by `.github/readme/make_assets.py` (Google Sans Flex outlines,
   Material Symbols in `.github/readme/icons/`). To change their text or add one, edit the lists in
   the script and run `python3 .github/readme/make_assets.py` from the repository root.
   All feature tables share one name-column width (`NAME_W`), so they line up. The screenshot
   strip has a dark twin, `.github/assets/screenshots-dark.png`, made from `screenshots.png` by
   darkening the background around the phones and turning the white label pills into dark tonal
   ones; remake it whenever the screenshots change.
4. **Watch every build to the end.** After a push, follow the GitHub Actions run until it
   finishes; read failures, fix them, push again, and report the result (and the release name).
   **"Commit and build"** from the owner means all of it, every time: commit, push once, watch the build to
   the end, send the APK (check its name has the new commit hash), and list everything the owner should
   test on it.
5. **Plain language** in replies: what changed and what the owner will notice, not jargon.
6. **Commit messages:** a short title, then bullet points of what changed for the user. Commits
   have been authored as `Claude <noreply@anthropic.com>` (owner's choice); keep or change that
   as the owner prefers.
7. **Never commit straight to `main` for experiments.** Use a test branch (it builds a Nightly),
   let the owner try it, then merge to `main` with a full changelog (that makes a release).
8. When the owner says something "causes more issues", remove it entirely rather than patching
   around it.
9. **New screens and sheets look like the existing ones** (the owner wants Brief You to feel
   cohesive, down to the last corner). Pages: `BYScaffold` with the collapsing `DisplayText`
   title, the tonal back circle, hero cards (32 dp), cards and tiles (28 dp). Connected lists come
   from `brief/ui/Groups.kt`: `groupShape` (24 dp outer, 6 dp inner) on pages and sheets,
   `nestedGroupShape` (16 / 4) inside dialogs and cards, rows `Group.Gap` (3 dp) apart. Bottom
   sheets: a Title Large title (normal weight), an optional Body Medium muted subtitle, a divider,
   24 dp sides, opened fully (`skipPartiallyExpanded`; the AI sheet's 70 % is the one exception).
   Dialogs: `InWindowAlertDialog` (Read You's `BYDialog` draws through it), the standard title, no
   icon. Labels: pills (`RoundedCornerShape(50)`), Label Medium, 10 × 4 dp padding; tertiary for
   what's yours or watched, neutral for plain info. Tiles, cards, banners (Read You's `Banner`: the Starred / Unread / All
   openers and the Settings banners; their icon sits on a turning cookie, `BannerCookie`, and the openers' arrow
   nudges right, `pressNudge`) and the tour's buttons press with `PressFeel`.
   Corners come from one scale, `Corner` in `Groups.kt` (6 / 16 / 24 / 28 / 32, pills full).
   Settings sections are `SettingGroup` cards (`brief/ui/SettingGroup.kt`): Read You's `SettingItem`
   and `SelectableSettingGroupItem` draw no background and pad themselves for the card when inside
   one; every row's title is 16 sp. Banners are `bannerContainer()`: Read You's lavender in light
   mode, the tinted primary container in dark mode.
   Feeds page: groups joined via `GroupWithFeedsContainer(shape, top)`, with
   `GroupIconTile` and `CountPill` (`brief/feeds/GroupTile.kt`); group icons are chosen in the group's
   options and kept in `GroupIcons` (prefs `group_icons`, images in `files/group_icons`; in backups as
   `group_icons.json`, by group name; Triage's places sheet shows them too). Feed and group icons can be Material icons (outlined, 54; `brief/feeds/SymbolIcons.kt`, stored as `icon:<name>`;
   or any emoji typed in the same dialog). Day labels show a count (`brief/list/DayCount.kt`, passed to Read You's
   `StickyHeader`, which draws a faint line only while articles pass under it: `rememberScrolledUnder`). Option
   sheets (hold a feed or group) are Material 3 sheets: `OptionSheet`/`SheetSwitch`/`SheetHeader`/
   `SheetTile`/`SheetActions` in `brief/ui/OptionSheet.kt`, with `FeedOptions`/`SettingTiles`/`GroupChips`
   (`brief/feeds/FeedOptions.kt`); they ignore the keyboard. **Every other sheet is built from the same pieces**
   (`brief/ui/SheetParts.kt`): `SheetTitle` (title, a muted line, divider), `ChoiceRow` (a joined list; the chosen
   one filled in `primaryContainer` with a tick), `JoinedChoices`/`JoinedLabel` (a joined row of buttons, like the
   sleep timer's) and `ValueStepper` (a value large in a pill with − and +). Sheets use 24 dp sides, 16 dp at the
   bottom, and open fully. Read You's `RadioDialog` (36 settings) now draws `ChoiceSheet` (`brief/ui/ChoiceSheet.kt`);
   the Text sheet has a live preview, a joined slider group and joined font/alignment buttons; the Translate sheet
   shows each language in its own name (`TranslationPrefs.ownName`); the Number and Speed sheets use the stepper
   (Speed adds quick picks); the Sponsor sheet is in the same design. Add a feed is a floating dialog
   (`AddFeedDialog`) using the same `FeedOptions`, in its own window like the sheets' dialogs (in the app's window
   the keyboard's slide re-laid out the feeds page every frame). `SubscribeState.Configure` compares its `SyndFeed` by
   identity: Rome's reflective `equals` over every entry made each tap in the found-feed dialog lag. Every `InWindowAlertDialog` (so BYDialog and
   TextFieldDialog too) is drawn in a full-screen window of its own that doesn't move for the keyboard: the
   dialog moves above it inside, the cursor's handle stays put, and nothing behind is re-laid out per keyboard
   frame. `DialogHost` now only carries `ScreenOverlay`; `OptionSheetDialogs` is kept but no longer needed. Read You's `FeedOptionView` is no longer used (`BottomDrawer`, its old sheet wrapper, has been deleted)
   by the feeds page. Empty lists: `EmptyListState`
   (`brief/list/EmptyState.kt`, shown from `BriefFlowOverlays`). Card colour: surfaceContainerHigh. Number tiles (Filters, Reading stats) are one `StatTile` (`brief/ui/StatTile.kt`):
   icon on a cookie, wide number, left-aligned.

---

## 3. How Brief You relates to Read You (important)

Brief You is **built on Read You** (GPL-3.0) but **no longer follows it** (since 17 November 2026,
0.16.2.38: Read You had been quiet since 12 August, Brief You had changed 122 of its files, and
merging had become unrealistic). Read You's code that Brief You uses is now simply Brief You's
code: change it like any other file. Keep the GPL-3.0 licence, Read You's copyright notices and
the credit in the README and the About screen.

1. **Brief You's own code lives in `app/src/main/java/com/ay/briefyou/brief/`** (and its own
   resources: `res/values/strings_fork.xml`, `res/values/themes_fork.xml`, drawables named
   `ic_shortcut_*` etc.). New code still goes there.
2. **Read You's files** can be edited freely. The old `// Brief You` comments on earlier hooks stay
   as useful notes; they are no longer required or checked.
3. **Unused Read You code** is being removed over time (§9, item 19), each piece checked first. The
   11 Read You files Brief You had replaced with its own copies were deleted in November 2026.

**Read You watch:** the **`readyou-watch.yaml`** workflow runs on Mondays (04:43 UTC) and, when Read
You has new commits, opens or updates one Issue, *Read You changes to look at* (`.github/readyou_watch.py`):
new releases first, then commits touching account syncing, feed parsing, the database or security,
then the rest; translation-only commits are counted. Nothing is merged. Copy over by hand what's
worth having, then close the Issue (its `reviewed-up-to` note is where the next look starts; before
any Issue, it starts from `d2b979cc`, Read You's last commit included in Brief You).

---

## 4. Code map — `app/src/main/java/com/ay/briefyou/brief/`

| Folder | What's there |
| --- | --- |
| `ai/` | On-device AI. `PromptBudget.kt`: every request is fitted to the model's working limit (8,192 tokens, 4,096 if a phone can't load that) by estimated tokens, never by characters; gists keep every article and shorten descriptions, long articles keep beginning and end; a "too long" refusal is retried smaller. It has no Android code, so it can be compiled and tested alone; nor have `GistStories.kt` (joins same-story articles and orders the list, because the model favours the top of it; picks the four "Also" stories from the second half, sent under "Also list", and drops one a theme already told; `told` gives the log the places a gist speaks of) and `NumberCheck.kt` (drops a finished sentence whose number is not in the source; the sentences are in the stutter log, with each answer's speed, the model's loading time and the memory in use). `GemmaSummarizer.kt`: loads Gemma through **LiteRT-LM** (`com.google.ai.edge.litertlm`, version in `libs.versions.toml`), GPU first with 32-bit activations (16-bit garbles copied numbers past about 2,000 tokens), falls back to CPU and remembers a failed GPU for 30 days (`KEY_GPU_FAILED_AT`); loads in the background 2.5 s after the app comes to the foreground (`onAppForeground`, called from `BriefActivity`) if battery/memory allow, stays loaded while the app is open, unloads 3 minutes after the app leaves the screen; streams text. A request never waits forever: no first word within 3 minutes, or 60 s of silence after that, ends it with "The model stopped answering. Try again."; an answer the model didn't stop in time (`stuck`) is closed when it finally stops, and the next request waits up to 15 s for it, then says the model is still busy. `SummarySheet.kt` (the 70 % sheet with key-point cards, Ask, Regenerate, Read), `SummaryViewModel.kt` (article summary or list gist; gist = newest 50 unread in one pass, about 110 words: `Theme: sentences` paragraphs drawn as the summary's own cards with a heading, "Also" as its closing card; the instructions of gists, summaries and Triage cards go after the text (`after` in `generate`); the owner rejected one line per article, subject groups and long paragraphs), `AiSettingsPage.kt` (import the model file, edit the instructions). The model is **not bundled**: the user downloads `gemma-4-E2B-it.litertlm` (~2.6 GB) and imports it. `ModelDownload.kt`: the in-app download (a WorkManager job in the foreground, `dataSync`, resumable with Range, straight into `files/models`, then renamed into place) and `PhoneCheck` (memory size as sold, free space, mobile data). `ArticleText.kt`: the text the AI gets; a teaser (under ~1,500 characters) is swapped for the full article through Read You's `ReaderCacheHelper`. |
| `app/` | `BriefActivity.kt` (called from MainActivity: splash, in-window dialogs, shortcuts publishing, spare web view, Saved Articles refresh), `BriefNavigation.kt` (around Navigation 3: back preview, the shared filter bar, screen transitions), `BriefShortcuts.kt` (app shortcuts Triage / AI gist / Unread / Sync now, also used by the digest's Triage button), `BriefSync.kt` (after-sync work: filters, duplicates, icons). |
| `backup/` | Full backup/restore to one file (subscriptions, starred articles, filters, settings, AI instructions, custom icons, feed order, …). `AutoBackup.kt`: automatic backups (prefs `auto_backup`: frequency Off/Daily/Weekly, folder tree URI from the document picker with a persisted permission, keep 1–30, last time and size). `AutoBackupWorker` (periodic, needs charging and battery not low) calls `AutoBackup.run`, which writes `BriefYou-backup-<date>.zip` through `DocumentsContract` (no storage permission) and deletes older ones beyond *keep* (by name, the date sorts). The rows (`AutoBackupSettingItems`) sit under Back up / Restore on the account page; *Back up now* uses the same `run`. `AndroidApp` calls `AutoBackup.schedule`. |
| `data/` | `BriefArticleDao.kt`: Brief You's own Room queries (Read You's DB lists it with one line). |
| `feeds/` | Swipeable Starred/Unread/All pages on Feeds (`BriefFeeds.kt`, `FilterFeedLists.kt` — lists stay live with `SharingStarted.Eagerly` so returning never shows stale groups), feed/group sort (`FeedOrdering`, `FeedSort`), feed accent colours from icons (`FeedAccent`; a white or grey icon keeps its faint tint, muted, and a colourless article picture gives a muted reading page; an unreadable icon or picture keeps Brief You's own colours), custom feed icons (`FeedIconOverrides`, `FeedIconDialog`), the feed's own picture vs the website's icon (`FeedPictures`: noted by feed address in prefs `brief_feed_pictures` when a feed is found and on each local sync, from its RSS image / Atom logo, iTunes cover or Atom icon; `IconSourceButtons`, the joined "Feed's picture" | "Website icon" in Add a feed and Change icon; a chosen picture is kept as a `FeedIconOverrides` value (its address), so it survives syncs that rewrite icons; Add a feed's choice is noted by address and becomes an override at the next `reapply`; feeds added earlier get the choice once a local sync notes their picture), weekly retry for missing site icons (`IconLookups`); the website icon is found by `SiteIconFinder` (replaces Read You's `BestIconFinder` in `RssHelper.queryRssIconLink`): home-screen icons, the web app manifest's icons, favicons, `/apple-touch-icon.png` and `/favicon.ico`, measured (the biggest roughly square one up to 256 px wins; never og:image or Safari's mask-icon). Sheets use `rememberFullSheetState()` and sliders `BriefSlider` (`brief/ui/SheetParts.kt`), Material 3 1.5's replacements for the deprecated calls. |
| `feeds/` (failing feeds) | `FeedFailures.kt`: remembers, per feed id (prefs `feed_failures`: reason, HTTP code, first and last time, failed syncs in a row), why a feed couldn't be read (`RssHelper.queryRssXml` reports it, with the HTTP status; `classify` turns status and exception into a reason; a success clears it; deleting the feed forgets it); a feed is *flagged* after 3 failed syncs in a row (`FLAG_AFTER`; every failed sync counts, a retry too: an earlier rule that counted failures within 10 minutes once hid the marks after three quick syncs), and `FeedFailures.flagged` is what the UI reads. `FeedProblemsUi.kt`: the plain-words reasons, the red exclamation-circle icon (`FeedProblemIcon`, `ErrorOutline`) and the **Feeds with problems** sheet (`FeedProblemsSheet`, opened from the hero's chip in `FeedsPage`; Retry syncs that feed alone through `FeedsViewModel.syncFeed`; Retry all and the hero's "retry" sync only the failed feeds (`FeedsViewModel.syncFeeds` → `doSyncFeedsOneTime` → `SyncWorker` data `feedIds` → `AbstractRssRepository.syncFeeds`, overridden by `LocalRssService.syncFeeds`, which leaves the account's `updateAt` alone; other accounts fall back to a full sync); `FeedFailures.load` is called from `FeedsPage` so the marks are there after a restart, Options opens the feed's own options sheet). Local accounts only (other accounts fetch on their server). |
| `filters/` | Muted keywords and duplicate stories (`BriefFilters.kt`), the Filters screen with the "recently filtered" log and Undo. |
| `list/` | Article list additions: `BriefFlow.kt` (Triage/gist state, `briefAiActions` for the AI button), `InboxZero.kt`. |
| `offline/` | **Offline copies of starred articles** (Read later and Triage saves are starred too). `OfflineCopies.kt`: stores the full text (feeds set to Full content) in `files/offline/text` and each picture once, by address hash, in `files/offline/images` (+ `.type` file), with a per-article list in `lists/`; `prune` removes copies of unstarred articles and unused pictures. `OfflineWorker.kt`: WorkManager job (setting `OfflineCopies.Mode`: Off, Mobile, Wifi (default) or Both, chosen in Account → Syncing: `OfflineSettingsItem.kt`; Off cancels the job). `AndroidApp` watches the starred ids (debounced 2 s) and schedules it, so starring, old stars after the update, and app start all use one path. Offline use: `webview/WebViewClient.kt` serves a stored picture before the network; `ReaderCacheHelper.readFullContent` falls back to the stored text. Stored outside the cache on purpose (Android may clear caches). |
| `media/` | `ArticleMedia.kt`: an article's podcast episode or video, episode picture and length, and comments link (`ArticleExtras`), plus playback positions, in a small Room database of Brief You's own (`brief_media`, version 1, so Read You's tables and schema stay as they are). Filled by `FeedMedia.fromSyndEntry` (hooked into `RssHelper.buildArticleFromSyndEntry`: RSS enclosures, Media RSS, iTunes tags, `<comments>`) and `fromEnclosures` (the Google Reader sync's `enclosure` list). Articles from before: the audio or video file sits in `Article.img` (Read You took the first attachment as the picture), so `ArticleMedia.of` falls back to it, and `MediaFiles` keeps such files out of pictures (`FeedContent.listImage`, Triage, offline copies, `RssHelper.findThumbnail`). |
| `player/` | **The podcast and video player** (Media3 1.11). `PlayerService` (a `MediaSessionService`: ExoPlayer, its own media notification with back/forward 30 s, speed and stop as custom session commands; its session activity follows the playing article via `PlayerIntents`, which read aloud's notification uses too; `MainActivity` leaves an already open article as it is and keeps the list's filter for these; it keeps Read You's half-second wait before opening a different article: adding the new reading entry in the same frame as removing the old one put the list/reader scaffold's shared navigator in two transitions at once and crashed ("SeekableTransitionState has been used in different Transitions"); read aloud keeps `ReadAloudService`). `http://` media are played as `https://`; a playback error sets `State.error` (the card and sheet show Try again / Open in browser). Notification: ±30 in the back/forward slots, speed and stop as overflow custom commands; speed icons are our own number drawables for every speed (`SpeedIcons`, `ic_brief_speed_*`, made from Poppins Bold at one size), used by read aloud too. The service keeps the place itself on pause and stop. Each notification has its own tap link (`PlayerIntents.open(readAloud =)`). `play()` uses a token so a slower earlier load can't win. Media RSS `medium` isn't trusted for web pages or Flash (`MediaFiles.isPage`). A chosen feed picture follows the feed's new cover in `reapply`. Android's playback resumption: `onPlaybackResumption` returns the last item at its kept speed and attaches the app (`BriefPlayer.attach`) (`BriefPlayer.lastItem`, prefs `last_*`), with Media3's `MediaButtonReceiver` in the manifest; `BriefPlayer.adopt` takes over an item the app didn't start. Motion: the card's play button and wave only move while the card is on screen (`onGloballyPositioned`), the pill's button turns for 4 s after play (`spinFor`) and settles on one of the cookie's nine turns. The sleep timer's end moves on while paused. Sheets and full screen close when picture-in-picture starts. Video shapes are kept per article (prefs `brief_video_shapes`); `BriefSync.afterSync` forgets shapes, attachments and places of removed articles. The player's database exports its schema (CI uploads it as the `brief-schemas-<sha>` artifact; commit it to `app/schemas` when it changes, and write a migration instead of relying on the destructive fallback). The speed number icons come from `tools/make_speed_icons.py`. Only Brief You, its notification and Android's trusted controllers can connect to the player session. Feed-given addresses are web-only (`WebUrl`). One shared speed sheet and label (`brief/ui/SpeedSheet.kt`) for read aloud and the player. The bottom bar and video host watch only the parts of the player and read aloud state they need. Item details found while reading feeds are held in memory (`ArticleMedia.found` → `flush`, three tries 5 s apart) and only saved for items that became articles. Add a feed only keeps a feed's picture on subscribe (`FeedPictures.foundForAdding` / `keep`); deleting a feed removes its custom icon, image file and picture (`FeedIconOverrides.feedDeleted`). `BriefCleanup.sweepIfDue` (after a sync, as often as the account's Keep archived articles, monthly for Always) sweeps what else is gone: attachments/places/shapes of missing articles, the resume item, custom icons and image files of missing feeds, noted pictures of missing feeds, group icons and pictures of missing groups (deleting a group or choosing its website icon removes them at once), website-icon failures older than a week, Read You's saved full-text pages (`cache/readability/<account>/<sha256(id)>.html`) of missing articles, and what deleted accounts left (their pages, `cache/diff/<account>`, their `feed_order` key). Once after an update (not waiting for the sweep): the old feed-colour caches, and the `archived_article` notes of accounts that aren't local. **Cleared-article notes:** Read You keeps the link of every cleared article (`archived_article`) so a local feed doesn't add it again, and never forgot them. Now only local accounts keep them (`clearKeepArchivedArticles`), and `ArchivedLinks.tidy` (after each local feed's sync) forgets a link once the feed hasn't listed it for 5 syncs in a row and at least 3 days; a feed that lists nothing (couldn't be read) isn't counted. The counts are in the player database (`archived_miss`, version 2, an AutoMigration from 1). Read You's database is at version 9: `MIGRATION_8_9` adds the `archived_article.feedId` index. Version 8's schema file was never kept, and the 7 → 8 AutoMigration needs it once there is a 9: `app/schemas/…AndroidDatabase/8.json` is rebuilt from 7.json plus 8's two article indexes (its identity hash is a stand-in; only the tables matter for migrations). If Read You adds database versions of its own, renumber ours when merging. CI now uploads every schema (`brief-schemas-<sha>`); commit the new ones to `app/schemas`. **Opening an article with an episode or video doesn't mark it read** (`ArticleListReaderViewModel.markOpened`, `ArticleMedia.keepsUnread`); the player marks episodes and videos read past the chosen share. `BriefPlayer` (the app's side, a `MediaController`: state, play/resume from the saved position, speed in prefs `brief_player` (`speed` for podcasts, `speed_video` for videos), sleep timer with a fade, mark episodes and videos as read past the chosen share; pauses read aloud, and read aloud's `read`/`resume` pause it). The player's UI is in four files: `PlayerUi.kt` (the article's card, `ArticleMediaCard`, in `Content`'s `afterHeadline` slot; `SeekRow`, `PlayError`), `PlayerControls.kt` (play, skip, speed pill, seek bar, artwork), `PlayerSheets.kt` and `NowPlaying.kt`. The speed sheet and the sleep timer sheet (separate, opening fully expanded; the speed pill and the moon are the same size), the Expressive `PlayButton` (Twine's: circle → turning `Cookie9Sided` morph, bouncy size, `primary` → `primaryContainer`), `MediaControls` (the other buttons spring in, each in its own weighted slot so play stays centred), `NowPlayingPill` + `NowPlayingSheet` (drawn above the shared bottom bar; `FilterBarSpace` keeps room for it so lists move up; the pill's bottom padding is `FloatingBarGap - FILTER_BAR_TOP_PADDING` so the gaps above and below it are both 12 dp; it keeps its last content while sliding away; its width is the widest bar group's (`WidestGroupWidth`, measured in `SharedFilterBar`), its height the bottom bar's; read aloud shows here too and **keeps going after its article is closed** (no stop on close any more): its picture is the feed's icon (`FeedIcon`, its letter when none, the sound wave only without a feed; `TextToSpeechManager.feedName/feedIcon`, set by `readHtml`), tapping it opens the article through `PlayerIntents.open`; `Artwork(fillIcon = true)` draws feed icons full circle in the pill; the pill and the sheet are tinted by the cover's picture scheme (`rememberCoverScheme`: cover, else the feed icon); a long title scrolls while playing; **swipe the pill either way to close it**: a muted `errorContainer` "✕ Close" reveal sits behind it, a light haptic marks the dismiss line (a third of the width), release past it stops playback/read aloud like the old close button, which no longer exists). The reading bar's read aloud button stays read aloud. `VideoUi.kt`: `VideoFrame` (the video in its own shape, capped at 3:4, with PiP and full screen on its corner; in the card and in `NowPlayingSheet`, which takes the picture while open via `VideoWindow.inSheet`), full screen (a dialog, sideways) and picture-in-picture (`VideoHost` in `BriefRoot`; `MainActivity` handles size changes itself and supports PiP). `PlayerSettings.kt`: *Usage → Audio and video*. |
| `webview/YouTubeCards.kt` | **YouTube cards**: the reading web view replaces embedded YouTube players (`embed/`, `v/`, `shorts/`, also youtube-nocookie) with a card (thumbnail `i.ytimg.com/vi/<id>/hqdefault.jpg`; in the middle a wide play tile in `--link-text-color` with a "YouTube" chip under it; Videos corners/padding; no YouTube logo or red, which is their trademark) by script before the picture placeholders; a tap (and any YouTube watch link) opens a plain `ACTION_VIEW` so the YouTube app takes it. Why: YouTube refuses embeds without a Referer ("Error 153"), and the page is loaded with no base URL; giving it one would block `http` pictures (mixed content) and the phone font. The picture-tap script and placeholders skip `.brief-yt`. The text-only reader already did this (Read You's `VideoTagHunter`). |
| list position | **Back from an article** (single pane) the list pane is composed again, so `FlowPage`'s return effect runs every time: it leaves the list alone if the article's row is fully on screen, else jumps to it. It used to compare and jump by the paging item number, but with pinned (sticky) date headings a day's gap above its heading is a row of its own in the `LazyColumn`, so the list's row numbers run ahead: the row was never "on screen" and the jump landed a screen or so higher each time. It now finds the row by its key (the article id) and scrolls to the list's own row (`brief/list/ListIndex.kt` `lazyIndexOf`; two-pane uses it too). Nightly stutter log notes: "list: article opened from row", "list: shown at row", "list: moved by itself from … to …". |
| `notifications/` | **The digest** (`NotificationHelper.kt`): one notification per sync, posted once after the sync, in **Android's own chat layout** (`NotificationCompat.MessagingStyle`, since 5 Dec 2026; the custom `RemoteViews` card of 1 Dec looked foreign next to other apps, and an earlier bug in it kept every notification from posting, see below; plain `BigTextStyle` text was tried first and Android stripped its bold and sizes, so every line looked alike; mock-ups `nt24`..`nt33`). Title = the count ("346 new articles", sentence case, as Material's writing guidelines say; `digest_title` takes the formatted count as text, `%1$s`); header sub text = "6 groups"; collapsed text set with `setContentText` = `countsLine`: "70 News · 27 Linux · 4 Daily briefs · +3", biggest groups first, as many as fit (`textRoom`: screen width minus `TEXT_RESERVED_DP`, measured on a 412 dp phone), or the watched sentence ("2 about Pixel, Gemma"). **Unverified:** Android's chat layout shows the LAST message in the collapsed view instead of `setContentText` (seen on the owner's phone), so the last message is built for that: sender "+4 groups · 15" (`digest_more_groups`: remaining groups and their article count) over the names of those groups, as the owner specified; check how the collapsed line reads with the test button. Expanded = `messagingStyle`: a "message" per group, biggest first: sender "News · 70" with the group's own icon as the round avatar (`avatar`: the Material drawing from `SymbolIcons.pathData`, an emoji, the picture cropped round, else the `ic_digest_folder` vector, in the colours of the theme at posting time; read with `GroupIcons.peek`), text = its newest headline cut to one line (`TextUtils.ellipsize` to `textRoom`, the whole text column: the messages' text starts where the title does, the avatar is left of it; first built with the avatar subtracted, which cut headlines about 50 dp early on the owner's 412 dp phone; a long line wraps and pushes the rest out of the limited height); a watched-word message first (eye avatar `ic_digest_watch`); "+3 groups · 245" over the names of the rest last, with a "+3" text avatar drawn in the app's own Google Sans Flex (`R.font.google_sans_flex`, the variable font, set to `wght` 700 with `Paint.fontVariationSettings`; system bold if it fails to load); three groups, two with the watched block. A single article shows "feed · group" over its headline. The whole notification opens Unread (or the one article); the messages don't open their group. A watched word uses the louder `article.watched` channel. Buttons: Mark all read (`DigestActionReceiver`) and Triage. If building the layout throws, the collapsed line is posted as plain text. The lock screen's public version is the title only. **Test button** (Settings → Notifications → Send a test notification): `NotificationHelper.sendTest(accountId)` builds the same digest from the newest 300 unread articles (`ArticleDao.queryLatestUnreadArticles`), silently, under its own id `TEST_ID`, without touching the waiting list (it shares `post(…, test = true)` with the real one). Waiting articles are stored in SharedPreferences (`lines2`: feed, title, id, date, group id, group name; older lines with feed id and icon still read; ids with group id for the counts). The grouped per-article version (one build, commit d60d3507) was dropped earlier: Android doesn't show a bundle header's buttons, and its cards cut titles short; its leftover notifications are cancelled on the first post. |
| `readaloud/` | Text-to-speech by sentences with a media notification/lock-screen controls (`ReadAloudService`: a Media3 `MediaSession` over `ReadAloudPlayer`, a `SimpleBasePlayer` that only reports what `TextToSpeechManager` does; speed and stop as custom commands; only Brief You and Android's trusted controllers connect), progress ring buttons. |
| `reading/` | The reading page: colours from the article picture (`BriefReading.kt`), header, top bar, floating reading bar, next-article card, image viewer, reading time (`ReadingTime.kt`, one-pass counter), **`FeedContent.kt`** (tidies every article's HTML: complete URLs, removes share junk, lead-picture split; cached with `prepared()`, done off the main thread with `forReaderInBackground()`), **`EmailContent.kt`** (newsletters read as feeds: detects emails, turns layout tables into plain blocks, removes hidden preheaders/Outlook XML/pixels/social/footers, makes big text headings, no lead picture; `adjust()` is hooked into `RssHelper.buildArticleFromSyndEntry` for the list text, picture, author and the "view in browser" link), screen transitions (`PaneTransitions.kt`). |
| `readlater/` | **Read Later**: `ReadLaterActivity` (Share menu entry "Read Later": fetches the page, saves it starred+unread with full text into a never-synced **Saved Articles** feed, shows a sheet that closes after 3 s). `ReadLater.kt` does the saving. Local accounts only. The saved feed has URL `briefyou://saved-for-later`; `LocalRssService` and OPML export skip it. Its icon is `icon:bookmark`, drawn by `FeedIcon.kt`. |
| `splash/` | Animated splash (card stack). |
| `tour/` | `BriefTour.kt`: the first-run tour (replaces Read You's welcome page through one hook in `AppEntry`'s `Route.Startup`, which takes the tour off the back stack when you start, so back on Feeds closes the app; the tour (first run and from Tips & support) opens with a Restore page and then the AI page (the two with *Later*, together): Restore takes the zip from *Back up everything* (`BackupService.restore` through `TourEntryPoint`, the same as an account's *Restore from backup*) or a settings JSON file; the agreement is on its last page) and a tour button in *Settings → Tips & support* (a full-screen dialog). `BriefHints.kt`: one-time hint bubbles (`BriefHint`, a `Popup` placed against its parent Box; one at a time; remembered in `brief_hints` prefs, with one shared change counter so every bubble sees *Got it*); `ShowHintsAgain` (under the round buttons in Tips & support) resets them. |
| `share/` | `Newspaper.kt`: an article as a newspaper front page (hold Share on the reading page, or the list's long-press menu). One `NewspaperMaker` lives in `BriefNavigationHost` (`LocalNewspaperMaker`); it runs the steps (full text via `ArticleText`, *In brief* via `summarizeForCard`, the page), shows `PressSheet` after 0.5 s, and takes the picture off screen. The picture is a toned black-and-white photo with a faint dot screen, drawn on the CPU; the page is straight, cut with a transparent zig-zag top and bottom, and captured with `OffscreenPictureAt` at a fixed 1600 px (a 400 dp page at 4×, font scale 1). `BriefYouMark` on shared pictures is the themed-icon glyph in the accent colour on a cookie; the newspaper's is black and white on a squircle. Masthead: Literata at weight 900. |
| `stats/` | Reading stats page and data; `MonthRecap.kt` is the monthly recap (Stats card, Past months, home row). `YearRecap.kt` is the year in review (first week of January in place of December's card, then first under Past months); it reuses the month card's heading, tiles and rows. Days also count opens per feed and filtered articles (for the recap). |
| `ai/Translation.kt` | **Translate an article** with Gemma. `TranslationState` (per article, reset when the article changes): parses the shown HTML with Jsoup, translates the title and the leaf text blocks (`p, h1–h6, li, figcaption, blockquote, td, th`) in batches as numbered paragraphs (`[3] text`, `GemmaSummarizer.translate`): a small first batch (450 characters) so words show quickly, then about 1,800. While the model writes, each paragraph that is complete (the next `[n]` has begun) replaces its original with `Element.text` (links and bold/italic words are sent as numbered tags `<1>…</1>`, and `rebuild` turns them back into the original elements; broken tags give plain text) and the HTML is published. The web view is given the page as it was when the run began (`shownHtml`, blocks marked `data-bt`) and each finished paragraph is swapped in with JavaScript from `patches` (`BYWebView`, via `LocalTranslation`), so the page never reloads; `htmlFor(webView)` picks it (the native reader gets the latest HTML). Blocks still waiting carry `opacity:.45` until translated or until the run ends (`generation` stops a replaced run publishing). `ReadingPage` shows `translation.html` / `title` instead of the article's while `showing`; `TranslationBanner` goes under the headline via `Content`'s `afterHeadline` slot; `TranslateController` is the top bar button (tap: translate, stop, or flip original/translation; hold: `TranslateLanguageSheet`). Language in prefs `translate` (default: the phone's). |
| `triage/` | **Triage** (`TriageScreen.kt`, the biggest file): card stack, swipe right read / left save / up open / down skip, undo, auto-advance with a wavy ring, next-group end screen, haptics. A run moves through groups (or feeds, when opened from a feed) in the Feeds order. In a group run the groups sheet is drawn like the Feeds page (tile, count pill, arrow); a group opens to its feeds and picking one calls `TriageSession.startFeedRun`, which turns the run into a run of feeds (state reset, the group kept in `previous` for Undo; the same call turns a feed run back into a group run when a group is picked in the feed run's sheet, which lists the groups with the current feed open; `Saved` also keeps `knownPlaces` and the start totals for that). `TriageSession` keeps the run: visited places, cards left behind per place (`leftIn`), sizes for the run bar, totals, and saved states so Undo can step back into the previous group. Redesigned from the `tr12` mock-ups (see DESIGN.md, Triage): the top bar is the group's icon and name over "N left"; there is no group chip any more, so `TriagePlacesSheet` (jump, skip, mark as read, reopen groups left with cards) opens from `TriageQueueBar` at the bottom (`TriageHero.kt`, tap or drag up). The end screen is `TriageHero` + tiles + `NextCard` (between places) or, when nothing is left to start, one big `TriageHero(grow = true)` with the tiles under it (see "Triage end page, Up next card and Undo" at the end of this file); the run bar under the header is hidden there because the queue bar shows the run. `TriageSession.finishedEarlier` keeps places finished in an earlier run of the other kind (groups before a feed run, and back) so the sheet and the queue bar still show them done; `findNext` / `findLeft` still use `visited` alone. The queue bar and the sheet's strip share `runFills` (one value per place of the run, in order). The Up next card's "batch" tiles (`BatchTiles` in `TriageScreen.kt`) come from `BriefListViewModel.triageBatch` (`TriageBatch`; light queries `BriefArticleDao.queryBatchOfFeed/Group`, reading times from `ListReadingTime`, none for teaser-only feeds). `TriageSummary.kt`: long-press AI summary on a card. |
| `ui/` | `BackPreview.kt` (predictive back like stock Android, scrim 35 % dark / 12 % light), `SharedFilterBar.kt` + `BriefFilterBar.kt` + `BriefAiButton.kt` (the bottom bar drawn once above all screens: a solid tonal Starred/Unread/All toolbar, `Modifier.glass` = `surfaceContainer` + soft `dropShadow`, no outline, no blur (the Haze blur was removed: it recorded every screen, the article WebView included, into a second layer and is the suspected cause of the article-text flicker); on Unread the AI button beside it (toolbar and button are one group, 8 dp apart, centred together as in Material's floating toolbar with a FAB; the toolbar glides back to the middle when the button goes), Material 3's `FloatingActionButtonMenu` with our own button: tap = AI Gist / Triage menu, long press = `AiLongPress` (prefs `ai_button`, set in AI settings); Read You's filter bar style / padding / tonal elevation settings are removed), `InWindowDialog.kt`, `MaterialYouScheme.kt`, `TopBarButtons.kt`, `SharePicture.kt` (share a composable as a PNG: Triage card, monthly recap), `PressFeel.kt` (Triage's press for tiles and cards: squeeze, tighter corners, the cookie turns, spring back, matching Triage's Next card and buttons; used by the Filters and Reading stats tiles, the sort tiles and the recap cards), `Type.kt` (Google Sans Flex). |
| `update/` | **App update download** (GitHub build only). `UpdateDownload.kt`: like the AI model download, a WorkManager job with a progress notification that resumes after drops; saves to `cache/latest.apk` (the FileProvider path Read You already had), checks it's this app and newer, then a notification / the update dialog's Install button opens Android's installer. `UpdateDialog.kt` shows Download → percent → Install. `app/src/github/AndroidManifest.xml` adds `REQUEST_INSTALL_PACKAGES` (not in the Play build). `AppService.checkUpdate` picks the `.apk` asset of the release. `UpdateCheck.kt`: the "Check for updates when the app starts" switch in Tips & support (SharedPreferences, default on; `AndroidApp` respects it). `AndroidApp` no longer deletes `latest.apk` at start (that would remove a downloaded update): `readyApk` removes it only when stale. |
| `webview/` | The article web view (Brief You's copy): `BYWebView.kt` (styles cached with `remember`, one web view per article), `WebViewPool.kt` (a spare web view made at a quiet moment so opening an article doesn't stutter; closed web views freed after the animation), `ImagePlaceholders.kt` (boxes + Expressive shape-morphing loader while pictures load; small pictures centred). |

Other places worth knowing:
- `ui/component/FeedIcon.kt` (Read You file, hooks): emoji icons (`emoji:` prefix) and the
  Saved Articles bookmark (`icon:bookmark`).
- `ui/page/home/flow/FlowPage.kt` (hooks): the article list; contains the "don't scroll if the
  article is still on screen" fix.
- `ui/widget/` (hooks and new files): four Glance widgets: Unread count (`UnreadWidget`), Headlines (`ArticleListWidget`), Article card (`ArticleCardWidget`) and Shortcuts (`ShortcutsWidget`). The first two receivers keep their old class names so placed widgets stay. `WidgetBitmaps` draws the cookie number, the hero background and the card headline into bitmaps (all text in Google Sans Flex through `Typeface.Builder`, copied to the cache; each picture max 600 x 600, so the list keeps 15 headlines; `PictureImage` shows one at its size). `MarkReadAction` and `SyncAction` are `ActionCallback`s using `BriefShortcuts.Dependencies`. `WidgetUpdateWorker` updates all four and sets all four previews on Android 15+. New DAO counts: `queryUnreadTotal*`.
- `domain/service/SyncWorker.kt` (hook): calls `BriefSync` after each sync. It and `WidgetUpdateWorker` reschedule from now when the next run is far beyond the interval (`brief/app/StaleSchedule.kt`; the clock was set ahead and back).
- `app/src/nightly/`: Nightly's own name/icon resources and its manifest (the sample-digest receiver).
- `app/src/main/baseline-prof.txt`: compiles all app code ahead of time on install.

---

## 5. Builds, versions and releases

There is **no local build in the assistant's environment**: GitHub Actions is the compiler. (2 January 2027: the code could be compiled there after all, in a copy outside the repo: Android command-line tools from dl.google.com, `platforms;android-37.1`, then `./gradlew :app:compileGithubReleaseKotlin`, run again whenever a download fails. Good for catching errors before a push; the APK still comes from GitHub Actions.)
(On a computer with Android Studio you can build normally: `./gradlew assembleGithubRelease`,
or `assembleGithubNightly`.)

| Workflow | When | What |
| --- | --- | --- |
| `build.yaml` "Build" | push to `main` (not when a push only changes documents: `.md` files, the README's pictures in `.github/assets` and `.github/readme`, issue templates, FUNDING or LICENSE) | Builds `githubRelease` and publishes a **GitHub release "Brief You 0.16.2.N"**, marked latest. N = this workflow's run number (also the versionCode). Release notes = the **last commit message on main** (so a merge commit with a full changelog becomes the release notes). |
| `test.yaml` "Test build" | push to **any other branch** (not documents-only pushes, same list as build.yaml) | Reuses build.yaml with `nightly: true`: builds **Brief You Nightly** and replaces the single **"nightly" prerelease** (its notes = that commit's message). |
| `readyou-watch.yaml` | Mondays | *Read You changes to look at* Issue (see §3). |
| `clean.yaml` | by hand only | Keeps only the latest of everything: the newest release (and the Nightly), the newest run of each workflow (none of removed workflows), the kept releases' tags, and branches with work not yet in main (merged branches are deleted; never `main`). Starts as a dry run. |

Removed (Nov 2026): Read You's `build_pull_request.yaml` and `testing.yml` (they never ran: Read You update pull requests are opened by a workflow, which doesn't trigger others, and other branches are built by `test.yaml`), and `notification-preview.yml` with its script and the Nightly-only `DigestPreviewReceiver` (a one-off for the digest screenshots; in the git history if notifications change again).

**Size and build time (Nov 2026):** Nightly builds skip `lintVitalGithubNightly` (about a minute;
releases keep it). The APK is English only (`localeFilters += "en"` in `app/build.gradle.kts`; the
Languages entry in Settings is hidden), LiteRT-LM's 22 MB library is compressed in the APK
(`jniLibs.useLegacyPackaging = true`; Android unpacks it on install), stray jars and licence notes
are left out, and the fonts are slimmed by `tools/fonts/slim_fonts.py` (Google Sans Flex's unused
GRAD axis fixed at 0, renders identically; Literata kept to Latin, basic Greek and symbols). If you
update a font, run the script on the new originals. Where the time goes: R8 about 4.7 min, Kotlin
and KSP about 2.4 min, Gradle's own setup about 1 min.

**Version names:** `versionName` + build number: `1.0.9` = Brief You 1.0, build 9 (before the reset the numbers followed Read You's, e.g. `0.16.2.9`).
Each build installs as an update (Obtainium works with the releases).

**Signing:** repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`. Without them
the build stops (Read You's public key is no longer in the repo). **Never lose the keystore**
— without it, future releases can't update installed copies.

**Reading build results from the command line** (what the assistant did):

```sh
gh api "repos/Humorist2601/BriefYou/actions/runs?head_sha=$(git rev-parse HEAD)" \
  --jq '.workflow_runs[] | "\(.id) \(.name) \(.status) \(.conclusion)"'
# Compile errors appear as annotations on the failed job:
gh api repos/Humorist2601/BriefYou/actions/runs/<run id>/jobs --jq '.jobs[] | "\(.id) \(.conclusion)"'
gh api repos/Humorist2601/BriefYou/check-runs/<job id>/annotations --jq '.[] | "\(.path):\(.start_line) \(.message)"'
gh api repos/Humorist2601/BriefYou/releases --jq '.[0:2][] | "\(.tag_name) \(.name) \(.published_at)"'
```

The build also lists Kotlin warnings: **the whole app should have 0 warnings.** Brief You is its
own app now: we no longer take updates from Read You, so its old code is ours to fix and clean
(owner's rule, 22 Nov 2026). Read You's own deprecation markers were removed instead of migrating
every call site; the Locale constructors, redundant code and unchecked casts were fixed.

**README pictures** (the README is now a short picture-led page: cards, screenshot strip, one header + table picture per area; the full text is in FEATURES.md) are SVGs drawn with Google Sans Flex outlines and Material Symbols
(`tools/readme/make_assets.py`: hero, feature tiles, section headers; `tools/readme/make_media.py`:
the Podcasts and videos header and table, and the Listen and watch tile, in the same style). Run
them with an output folder, the Material Symbols rounded SVG folder (npm
`@material-symbols/svg-400`), `app/src/main/res/font/google_sans_flex.ttf` and
`.github/assets/icon-round.png`, then copy only the files you meant to change. The tables
(`t-*.svg`) of the other sections came from an earlier script that wasn't kept; `make_media.py`'s
`table()` draws the same layout.

**Usual flow for a change:**
1. `git checkout -b <topic>` from `main`; make the change; update README.
2. Ask the owner → commit → push → watch the Test build → the owner tries **Brief You Nightly**.
3. When approved: `git checkout main && git merge --no-ff <topic>` with a message like
   *"Brief You 0.16.2.N: …"* followed by a full changelog since the last release → push → watch
   the Build → report the release. Delete the merged branch.

**Planned next (agreed with the owner, November 2026), in this order:**
0. **Done (tested by the owner 16 Nov 2026): player round two, on `player`; merged to main with the approved changelog.**
   - Audio and video share one layout: seek row with the times beside it, then speed · back 30 ·
     play · forward 30 · sleep timer (both get speed and sleep). Audio card shorter (~176 dp:
     44 dp picture, 64 dp play). Video card: picture-in-picture and full screen as a small joined
     pair on the video's top corner, length in the other corner until it starts.
   - The pill keeps its picture; the full-controls sheet for a video shows the video large.
   - Videos keep their own shape: card, picture-in-picture (within Android's limits), full
     screen sideways only for wide videos.
   - Fixes: speed no longer carried from podcasts unless chosen for the video; a failed file
     shows "couldn't play" with Try again and Open in browser (also on the pill); `http://`
     addresses are tried as `https://` first (the app stays https only); opening
     picture-in-picture back into the app no longer pauses (pause only when the small window
     is closed, i.e. the activity is stopped); a finished episode's card no longer says
     "Picks up at" the end; no loading shape while paused.
   - Notifications: tapping the podcast or read aloud notification opens the playing article
     (and check the white overlay seen on the way); the podcast notification gets speed and
     stop like read aloud's.
   - Feed's picture or website icon: a small two-part joined button ("Feed's picture" |
     "Website icon", the one in use lit in `primaryContainer`, like the video player's joined
     buttons) under the address in Add a feed (only when the feed has its own picture; the
     icon at the top follows), and the same two-part button in place of Change icon's last
     button ("Use the website's icon"). Today the website's icon always replaces the feed's
     own picture.
   - Then: changelog approval, README picture for podcasts, merge to main.
1. **Done: one player for podcasts, read aloud and video** (mockups first), built on top of
   `background-loading`: Media3 in the background; podcasts and video get their own media
   notification, read aloud keeps its own (separate notifications, one thing playing at a
   time); the in-app controls and the "now playing" pill are shared; podcast
   episodes (the feed item's audio attachment, and `<audio>` in articles) and video files
   (video attachments, `<video>` in articles; YouTube stays in its own embedded player);
   speed, ±30 s skip, sleep timer, resume where you stopped, mark as read after a set share;
   a floating "now playing" pill above the bottom bar; video full screen and
   picture-in-picture, with Material 3 Expressive controls (wavy progress, shaped play button,
   joined button groups); its settings in *Settings → Usage → Audio and video*. Mockups:
   the "Brief You player mockups" canvas (claude.ai artifact). Fixes on the way: Read You takes a feed item's first attachment as its
   picture whatever its type (a podcast's MP3 became the list picture). Alongside it (from
   Twine, the owner's pick): a Comments button in the reader when a feed item links to its
   comments (RSS `<comments>`), sharing the player's database change. Then merge into `main`
   and release everything together, after the owner approves the changelog.
2. Update the dependencies on a new branch, one step at a time, each step a Nightly the owner
   tries before the next:
   - **A.** Build tools and Compose: Gradle 9.x, Android Gradle Plugin 9.5.x (its built-in
     Kotlin changes the build setup), Kotlin 2.4.x with KSP to match, compileSdk 37.1, Compose
     1.13 (BOM 2026.12.00), Material 3 1.5.0 (Expressive names and behaviour
     changed since alpha18: check every screen).
   - **B.** AndroidX libraries (Room, Paging, Lifecycle, Navigation, WorkManager, DataStore,
     Core, Activity, Browser, Media, Glance, Navigation 3, adaptive), OkHttp 5.x stable (it was
     on 5.0.0-alpha.12), Hilt, Telephoto, LiteRT-LM, Coil 2.7.
   - **C.** The big jumps, one at a time: Coil 3, Retrofit 3, AboutLibraries 15, MaterialKolor 5.
     Raising targetSdk (34) is a separate, tested step (edge-to-edge and back-gesture rules).
3. Optional: automatic update pull requests (Dependabot or Renovate) if the owner agrees. (A
   startup profile already exists: `app/src/main/baseline-prof.txt` covers all of the app's code;
   on a freshly installed Nightly it only takes effect after Android's background compiling.)

---

## 6. Pitfalls already hit (save yourself the time)

- **Feeds with paths instead of addresses** (Chandra's video podcast: item link and enclosure are `/resources/podcasts/...`): `RssHelper.buildArticleFromSyndEntry` completes the item link with the feed's own address (`itemLink`), and `FeedMedia.fromSyndEntry` uses that as the base; before, the media address stayed relative, `WebUrl.of` dropped it and the item showed no video. Already stored articles keep their old data: remove and re-add the feed to test. The same feed types its files `video/x-m4v]` (stray bracket): still read as video by the `video/` prefix.

- **"Plugin … was not found" on `main` (0.16.2.38):** a download hiccup during a release build got
  "not found" saved in `main`'s Gradle cache, and re-running believed it. The build step now
  retries once with `--refresh-dependencies` when a dependency couldn't be resolved. A new commit
  on `main` becomes the release notes, so give a fix-up commit the full changelog.

- **Kotlin trailing lambdas:** adding a parameter *after* a function's last lambda parameter
  breaks every call that uses trailing-lambda syntax (happened twice: `GroupItem`, and
  `backPreviewTransition { … }` → use named arguments).
- **`@Composable` calls inside `remember { }` don't compile** (e.g.
  `colorScheme.surfaceColorAtElevation(...)` is composable in this code base): compute outside.
- **There is no `R.string.app_name`** (the app name comes from the manifest/build). Use
  `context.applicationInfo.loadLabel(context.packageManager)`.
- **Maven Central rate limits** (HTTP 429) can hit dependency downloads from some environments;
  Google's mirror `https://maven-central.storage-download.googleapis.com/maven2/` works.
- **New libraries must match the Compose/Kotlin versions** (Compose 1.13.1 from the stable BOM 2026.12.00, Material 3 1.5.0, Kotlin 2.4.21 with KSP 2.3.14; Kotlin 2.5 waits for Dagger). Compose 1.12+ needs AGP 9.1 and compileSdk 37.
  E.g. the Haze blur library 2.x/1.7.3 needed newer Compose; 1.6.10 was the compatible one.
  (Blur was tried and dropped at the owner's request.)
- **Notifications on Android 16:** InboxStyle shows **6 lines max** and **drops bold spans**;
  MessagingStyle shows only ~3 messages without bold. (A stock-emulator screenshot workflow, `notification-preview.yml`, was used for this; it's in the git history.)
- **Things the owner rejected (don't re-propose without reason):** predictive "card" back
  animation for closing an article (caused issues — closing an article uses the 0.16.2.6
  behaviour), a blurred top/bottom bar, AI preloading, a ranked "daily briefing", stories mode,
  catch-up mode, listen mode, recap/quiz, notebook, a Delete button for saved articles (unstar +
  "Keep archived articles" removes them).
- **Saved articles (Read Later)** are starred, so "Keep archived articles" never removes them
  until they're unstarred and read.
- **A draw modifier that wraps a whole list redraws every row when it changes.** The scrollbar
  thumb (shows on open, moves as rows arrive, fades after 0.8 s) re-recorded the whole article
  list each time: 10–33 ms draw frames when opening a list. The scrolled content now sits in its
  own `graphicsLayer()` under the thumb (`VerticalScrollIndicator.kt`). Anything drawn over a big
  list or page that animates needs the same.
- **The article's web view must never scroll itself.** It sits inside the reading page's scroll at
  the article's full height; while the article grows it can be briefly shorter than its text, and a
  quick fling then scrolled the text inside it, under the heading. `WebViewLayout` puts it back at
  the top and asks for its height again.
- **Never create a value inside `CompositionLocalProvider(X provides …)`.** Read You's list pane
  handed down `Executors.newSingleThreadExecutor()` written in the provider: each recomposition of
  the pane (every tap, slide and back step) made a new executor, a new value for the whole list,
  so every visible row was rebuilt (and a thread was left behind). It's `remember`ed once in
  `ArticleListReaderPage` now. A changed handed-down value disables skipping for everything below
  (rows rebuilt with none of their own inputs changed are the sign of it).
- **Moving pictures inside the article web view are repainted every frame.** The pictures'
  loading shapes (an animated SVG) slowed scrolling and left blank frames on picture-heavy pages;
  they hold still while the page scrolls (`brief-scrolling` class, toggled from `Content`'s scroll
  state in `BYWebView`). They are **CSS animations** (`brief-morph` animating `d: path()`, `brief-turn`
  rotating), so `animation-play-state: paused` freezes each in the shape it has reached and it
  carries on from there 150 ms after the scroll stops. Not SVG/SMIL animations: inline ones don't
  start until the page's load event, which waits for the pictures (the shapes sat on the first
  shape; a still copy swapped in for scrolling also snapped every pause to the same shape).
- **Unsaved read/unread changes (`DiffMapHolder`) are easy to lose.** Triage and the list's swipe only
  put them in the holder's map; the database gets them on leaving Feeds, a manual sync, or when
  the app stops. Two losses were fixed: (1) the account row changes after every sync (its update
  time), and `DiffMapHolder` took that for a different account and emptied the map (and wrote an
  empty cache from another coroutine), so everything read since the last save became unread when a
  background sync finished; now only a different account id starts over, and the cache is written
  from a copy taken at once; (2) the cache was written 2 s after the last change and never on
  leaving, so closing the app at once lost the last swipes; now 0.5 s, `flush()` on pause and
  `commitDiffsToDb()` on stop (`BriefActivity`).
  Two races left in the same place were fixed for Triage: (3) a card loaded for a place (`loadTriage`)
  was filtered by the map after the database was read, so a save in between (it writes, then
  forgets the change) made an article read a moment earlier come back unread; the map is now
  copied *before* reading (`unsavedNow`, `checkIfUnread(article, before)`); (4) Undo while a save
  was writing removed the entry as "the database still holds the old state", leaving the article
  read; the holder now knows which changes a save is writing (`inFlight`) and keeps the taking
  back of one of those as a change of its own. Saves run one at a time (`commitLock`): the first
  version of this fix re-added the opposite change after a save, and two overlapping saves made it
  turn a read article unread.
  Cards a place loads ahead (as a finger goes down in the sheet) are only used when nothing was read, saved,
  opened or taken back since they loaded (`lastChangeAt`), so a stale batch can't list a dealt-with card again.
- **Triage progress is per feed and per group, shared by both kinds of run:** `TriageSession.noteRead` (on every read, save, open, Undo and "mark the rest read") counts the card for its feed and its feed's group; `progressOf` divides by the unread each had at the start (`setStarts`, from `BriefListViewModel.triageStarts`). The queue bar, the sheet's strip and its "N unread · 33% done" lines all use it; skips don't count. It replaced the per-run `placeSizes`/`doneBeforeIn` fills. Opening an article from
  Triage still leaves marking it read to the reader (episodes and videos stay unread by design).
- **Restyling a long article repaints all of it** (100–240 ms frames). A picture colour that
  arrives after the article was handed to its web view only fades the screen around it; the
  article keeps the colours it opened with (`BriefReadingTheme`).
- **The first article after a start is cold.** A list's first three articles are tidied ahead
  (`FeedContent.prepareAhead`, cached by `forReaderInBackground`); tidying a tiny made-up article at
  start didn't warm it enough (removed). Don't warm the spare web view
  by loading a page into it: tried in 0.16.2.119, it flashed white on the first article and made
  its frames slower (99–162 ms), without making the page load sooner.
- **`ModalBottomSheet` opens its own window**; making and tearing it down costs 30–60 ms frames on
  the main thread. Triage's places sheet used an in-window sheet to avoid it; the owner asked for it to
  work like every other sheet, so it is now `brief/ui/BlurSheet.kt`'s `ModalBottomSheet` (page blur
  included). Watch the stutter log when it opens.
- **Lists are prepared on the press.** `FeedsPage` → `FeedsViewModel.warmList` →
  `ArticlePagingListUseCase.prepare(filterState)`: the pager is made (own scope) and its first page
  read while the finger is down; the filter change on tap adopts it when equal, so `LazyPagingItems`
  shows the cached rows on its first composition (Paging 3.3 `cachedPagingData`). A press that isn't
  opened has its scope cancelled. Rows reuse their article when a reload brings an equal one
  (`remember(item.articleWithFeed)` in `ArticleList`), each row is one accessibility node, and the
  long-press menu is built only once opened.
- **Articles are prepared on the press** (`brief/reading/ArticlePress.kt`, called from the row's
  pointer handler in `SwipeableArticleItem`): the view model's `prepareArticle` reads the article
  and tidies its text (taken by `initData` when the same one opens), the top picture is fetched
  into Coil's cache at the page's size, and the picture's colour is worked out (the reading theme
  uses a known colour from its first frame, no fade).
- **Article pictures are answered at once** (`brief/webview/WebViewClient.streamImage`): fetched on
  a small pool and streamed in. Waiting in `shouldInterceptRequest` held up the page's other
  requests (the reading font too: text invisible for seconds on picture-heavy pages).
- **Callbacks made inside a `LazyListScope` builder are new every time** (it isn't a composable,
  so nothing is remembered): every row recomposes. Make them in the composable (`onArticleClick`
  in `FlowPage`).
- **Don't build `Regex(...)` or Coil `ImageRequest`s per row per recomposition** — build once
  (`extractDomain`) / `remember` them (`BYAsyncImage`).
- **Nightly stutter log:** Tips & support → *Copy stutter log* (`brief/perf/PerfLog.kt`): slow
  frames split by part, plus main-thread samples while stuck, plus "what happened" markers
  (`PerfLog.note`: new pager, list rows, row built, slide done, feed colour ready). On Android
  "draw" includes Compose measure/layout and building lazy rows; "wait before" = main thread busy
  before the frame.
  It also gives a **per-screen summary of the whole session** (frames late, slow = 32 ms or more, freezes = 100 ms or more, the worst one and when), garbage
  collection and heap use around each action, the phone's state (refresh rate, battery saver, heat, free memory, animation scale) and the time from
  process start to the first frame. Marked actions now include opening a dialog, a sheet and a menu (to see what the page blur costs).

**Widgets (6 December 2026)**
- A Glance `Image` with `fillMaxSize` inside a box that wraps its content stretches over the whole widget (the first build's chips, pills and rows did). Give such pictures their own size (`PictureImage`) or use a plain coloured box with `cornerRadius`.
- Glance has no custom fonts and no tint for `background(...)`: text and chips are drawn into bitmaps (`WidgetBitmaps`), icons are tinted with `Image(colorFilter = ColorFilter.tint(...))`. The owner wants Google Sans everywhere, so no serif in widgets.
- `actionStartActivity(Intent)` is `androidx.glance.appwidget.action.actionStartActivity`; the one in `androidx.glance.action` only takes a component. `item` in a `LazyColumn` is a member of its scope: do not import it.
- Generated vector drawables: check the size attributes after a script writes them (a comment text once landed in `viewportWidth` and failed the resource step).
- The digest's Mark all read marks the ids saved in `KEY_IDS`; the test notification now saves the ones it lists, or the button had nothing to mark.

---

- **Up next opened another article than it showed** (2 January 2027, from Read You): `load` in `ArticleListReaderViewModel` trusted the article's place in the list over its id, and the list shifts while you read (read articles leave Unread, syncs add some). A place in a list is only a hint; check the id.
- **Long screenshots repeated the top of the page** (2 January 2027): Android's "Capture more" scrolls a Compose page through the `ScrollByOffset` action, which Compose sends as `NestedScrollSource.UserInput`, counting whatever nested scroll connections take as scrolled. Pull to switch article, pull to refresh, Material's sheets and the summary's bounce all take leftover scroll, so the picture repeated the top. Anything that scrolls inside one of those needs `Modifier.longScreenshot(state)` (`brief/ui/LongScreenshot.kt`) before its `verticalScroll`, which scrolls the list directly; `sheetScrollFade` already includes it. It waits a moment after each step (`settleMs`), because a web page or a list's pictures are drawn a little later and came out empty; bars and scroll thumbs are left out with `LocalScrollCaptureInProgress`.

## 7. How to investigate problems (techniques that worked)

- **Picker icons** (`feeds/SymbolIcons.kt`) are Material Symbols (outlined, fill 0), stored as path data in `SymbolPaths.kt` and drawn with `ImageVector.Builder`; the stored `icon:<name>` keys did not change. (The "outlined" Material Icons have solid shapes, such as the paw, globe and note.) The picker has 60 icons, most common first (the order of `SYMBOL_PATHS`); all are Material Symbols. Material has no penguin or dog, so `terminal` stands in for Linux and `pet_supplies` (a bone) replaces the paw (`pets`, so an old `icon:pets` choice is dropped); outline icons from other sets (Phosphor, Tabler, Iconoir) were tried and did not match the line weight. New icons: take the path from the `symbols/android/<name>/materialsymbolsoutlined/<name>_24px.xml` file of google/material-design-icons.
- **Number settings** use `brief/ui/NumberSheet.kt` (− / + stepper, slider, Custom value, Reset; `onReset` for settings that follow another, like the video ones). **Triage auto-advance** settings (action and delay, `TriageAuto` in `triage/TriageAuto.kt`, shown on the Usage page) share the `triage` SharedPreferences with the long-press delay menu; the screen reads the action once when it opens.
- **Reading page picture/video settings in the web view:** `brief/webview/MediaStyle.kt` adds the CSS Read You's `WebViewStyle` doesn't have (Maximize for pictures, the Videos page's corners/padding/maximize; `SAME_AS_IMAGES` = -1 means follow the Images values); subhead alignment is `--subhead-align` in `WebViewStyle`. The video preferences are in `ReadingVideoPreferences.kt` and registered in `DataStoreExt.kt`; the Images and Videos settings share one page (`ReadingMediaPage.kt`). CSS class names: `brief-box` is the picture placeholder (`ImagePlaceholders`), `brief-note` is a newsletter's boxed note — keep them apart.
- **Newsletter tidying** (`EmailContent.kt`) can be tried on a real email's HTML without a phone: copy the file into a small JVM Gradle project with `org.jsoup:jsoup:1.11.3`, stub `Article`, and print `tidy(doc, title)`. HTML of an email: politicalemails.org/messages/<id>/html_body (links are replaced by `#` there). The extras (buttons, boxes, dividers, logo and repeated-headline removal, kept "Read more") only run when the **Tidy newsletters** setting is on (`EmailContent.tidyMore`, loaded in `AndroidApp.onCreate`, switch in `NewsletterSettingItem.kt` on the Reading page). Buttons, bordered boxes and divider lines are noted from the email's styles before they are stripped, then styled by classes in `WebViewStyle.kt`; `forReader(html, link, title)` takes the title to drop a repeated headline.
- **Stutters / animation bugs:** ask the owner for a **screen recording**. Extract frames and
  timestamps with ffmpeg (`ffprobe -show_entries frame=pts_time`), compute frame-to-frame
  differences; a gap of > 12 ms between frames during an animation at 120 Hz is a dropped frame.
  Contact sheets (`ffmpeg -vf "fps=6,scale=160:-1,tile=10x4"`) show what happened when.
  Past causes: building a web view or heavy strings in the first frame of a transition, work on
  the main thread during an animation, three lists built at once, database writes mid-animation,
  stale data swapping in after returning to a screen, a list scroll jump after closing an article.
- **How the lists load (Brief You):** list and Triage queries leave the article text out
  (`'' AS rawDescription, NULL AS fullContent` in `ArticleDao`'s paging queries); the text is
  read by id where it is needed (opening an article in `ArticleListReaderViewModel.initData`,
  `ArticleText.withText`/`withTextOf` for the AI and the newspaper). Never write a list item back
  to the database whole. Reading times are worked out once per article in the background and
  kept in `files/reading_minutes.txt` (`ListReadingTime`). Triage loads 200 cards at a time and
  carries on after the rows used (`TriageSession.rowsUsed`); pressing a place in its sheet or a
  feed/group on the Feeds page starts loading on the finger-down (`brief/ui/FingerDown.kt`).
  The list screen's state is ready from its first frame and never the previous feed's list
  (`ArticleListReaderViewModel.flowUiState`).
- **Database versions:** version 8 adds the `(accountId, isUnread, date)` and
  `(feedId, isUnread, date)` article indexes (`AutoMigration(7, 8)`, built on the first start
  after the update). The list queries use a fixed `ORDER BY date DESC`, with `…Ascending` twins
  for the Unread sort setting, so the indexes can be used. Commit `app/schemas/…/8.json` from a
  local build when one is available.
- **Speed of pure code** (no phone needed): copy the Kotlin file into a small JVM Gradle project
  and time old vs new (done for reading time, FeedContent, the picture-loader CSS).
- **Notifications:** the removed `notification-preview.yml` (git history) ran a stock emulator and took screenshots.
- **Visual previews for the owner:** small HTML mock-ups rendered to PNG with Playwright/Chromium,
  or Claude's design canvas.

---

## 8. Starting a new chat (copy and paste)

> I maintain **Brief You**, an Android RSS reader forked from Read You:
> https://github.com/Humorist2601/BriefYou. Read `HANDOVER.md` and `README.md` in the repository
> first and follow the rules in HANDOVER.md §2 (ask before committing, previews before UI
> changes, keep the README updated, watch every build to the end, plain language).
> The problem / change I want: **[describe it; attach a screen recording or screenshot for
> anything visual]**. My phone: Pixel 9 Pro, GrapheneOS (Android 16), Local account.

The new assistant needs access to the repository (and, to push and watch builds, a GitHub
token or the GitHub CLI logged in as the owner).

## 9. Pending work (the baseline)

Agreed with the owner on 16 November 2026, after Brief You 0.16.2.38 (dependency step A merged).
Work from this list; tick items off here as they are done.

**Dependency plan**
1. **Step B**, on a new branch with a Nightly each: the remaining AndroidX libraries, OkHttp 5.5,
   Telephoto, LiteRT-LM, Coil 2.7 and Media3 (fixes the last two warnings, in `PlayerService.kt`:
   `AcceptedResultBuilder` and an override of a deprecated member). Also split the player file
   into its podcast part (`PlayerUi.kt`) and video part (`VideoUi.kt`), with no visible change.
   *Progress (`deps-b`):* AndroidX done (0.16.2.143). OkHttp 5.5.1 (`okhttp3.coroutines.executeAsync`,
   `isSuccessful`), Coil 2.7.0, Telephoto 0.19.0 and LiteRT-LM 0.19.1 with speculative decoding
   (`SpeculativeDecodingMode.ADAPTIVE` on the engine, loads without it for model files from before
   May 2026; the stutter log notes each answer's speed as "AI answer: …"). Then: Media3's
   two warnings fixed, read aloud's controls on Media3 (the old `androidx.media` library is gone), and the
   player UI split into four files. Step B is then done.
2. **Step C**, one at a time (code changes): Coil 3, Retrofit 3, AboutLibraries 15,
   MaterialKolor 5, then raise targetSdk.
   *Done on `deps-b` (not yet built):* **Coil 3.6.3** (`coil3.*`; the loader fetches through the shared
   OkHttpClient with `OkHttpNetworkFetcherFactory`; Referer via `brief/ui/CoilExtras.kt` `addHeader`;
   painters' `state` is a StateFlow, read with `collectAsState()`; `Precision.AUTOMATIC` is gone, so
   INEXACT). **Retrofit 3.0.0**, **MaterialKolor 5.0.1** (same API),
   **AboutLibraries 15.3.0** (the `.android` plugin generates the list; `export { excludeFields }`;
   the licences page loads it with `produceLibraries()`). **targetSdk 36** (Android 16: edge-to-edge
   and predictive back were already in place; on tablets, the video's forced landscape is ignored).
   Not 37 yet: Android 17 makes a self-hosted server on the local network (FreshRSS at home) need
   the new `ACCESS_LOCAL_NETWORK` runtime permission, and caps widget updates' memory.
3. ~~**Step 8 (optional):** Dependabot or Renovate for small automatic update pull requests.~~ **Done on `deps-b` (not yet built):** `.github/dependabot.yml` (monthly, gradle + GitHub Actions, no major versions, grouped) and `dependency-check.yaml` (only compiles, no signing). Dependabot's branches are ignored by `test.yaml` (a Nightly from one would replace the Nightly being tried), and Dependabot runs cannot read Actions secrets. The file only takes effect once it is on `main`. A suggested update merged into `main` makes a release: try it first in a test branch.

**Tidy-up**
4. Run `clean.yaml` (dry run first): the merged `deps-a` branch, old releases and runs.
5. ~~README screenshots still show the old sheets and dialogs: retake them.~~ Done 6 Dec 2026: new strip from the owner's screenshots (`tools/readme/make_screenshots.py`).
6. ~~HANDOVER header still at 0.16.2.9.~~ Done.
7. ~~Remove the Reading stats diagnosis notes from the stutter log (`ReadingStatsPage.kt`: "stats: …
   top feeds"; `FeedAccent.kt`: "feed colour: none", "feed colour not read"); keep the Triage
   open/close notes.~~ Done (on `deps-b`).
8. ~~Read You's Languages page is unused; leave it so the fork stays close to Read You.~~ Replaced
   by item 19 (Brief You no longer follows Read You).

**Performance (optional)**
9. "Open a group's list": late frames about a second after the list settled (drawing and GPU,
   no app code in the samples): something keeps redrawing there.
10. The first Triage open after an install is a little slower (the phone prepares its graphics).
11. Gradle configuration cache (up to ~1 min per build; needs a cache encryption key secret for
    `setup-gradle`).
12. R8 full mode (`android.enableR8.fullMode`): maybe a smaller app; risky with reflection
    (Rome, Gson), needs careful testing. See P8: the blanket keep rule is the bigger part.

**Performance review of the code (30 November 2026, from reading the code and two stutter logs;
nothing measured on a device).** Ranked; P1–P7 are low risk and change nothing visible, so they go
together as one batch (with the log additions below). Tick off here as done.
- P1. **Sync re-parses every article it already has.** `RssHelper.queryRssXml` builds every entry
  of every feed (a full Readability4J run for a 280-character preview, email and thumbnail regexes,
  media record), then `insertListIfNotExist` drops the ones already stored. Fix: query each feed's
  existing links first and build only the new ones (same results). Optionally a lighter preview text.
  (`RssHelper.kt` `buildArticleFromSyndEntry`, `LocalRssService.kt`.)
- P2. **Sync starts at launch at UI priority.** `initSync()` in `AndroidApp.onCreate` starts a sync
  (sync on start) with 16 feeds in parallel on normal-priority IO threads while the first frame is
  drawn. Fix: background-priority dispatcher, start after the first frame, 4–6 feeds in parallel
  while the app is open. Possible cause of the slow first frame (unproven).
- P3. **Opening an article, main thread work inside the first frame:** `BYWebView` builds the page
  string and runs `ReadingText.looksEnglish` (regex) in `update{}`; `HandlerThread.getLooper` wait.
  Fix: build the page and the English flag in the background (in `FeedContent.prepared`).
- P4. **Home counts not debounced.** `pullImportant` flows re-run on every write to `article` (each
  feed inserted in a sync, each read/unread toggle), copying every feed and redrawing Home; the hero
  flows already wait 500 ms. Fix: debounce them; optionally an index `(accountId, isUnread, feedId)`
  (needs a Room migration).
- P5. **Day separators:** `ArticleFlowItem.insertSeparators` calls `formatAsString` twice per row,
  each building a `DateFormat` and formatting three dates. Fix: once per row, compare day numbers.
- P6. **Startup blocks the main thread:** `runBlocking` DataStore reads in `setContent`
  (`isFirstLaunch`, `initialPage`, `languages`); ~20 singletons injected eagerly into `AndroidApp`
  (OkHttp, Coil, Room…); first reads of several SharedPreferences files on main
  (`EmailContent.load`, `WatchedWords.load`, `brief_migration`, `splash_night_mode`). Fix: `Lazy<>`,
  read the values once preferences have loaded while the splash plays, pre-read prefs off main.
- P7. **Small per-row costs:** `extractDomain` regex per feed icon per recomposition (seen in the
  samples); row strings rebuilt each recomposition (`remember`). Regexes compiled inside functions:
  `FeedContent.kt` ~198, 202, 366, 378 and `StringExt.kt` ~21, 30 (make them top-level vals).
  Also: WorkManager logging level DEBUG in release; `compose-ui-tooling` is not debug-only; the
  sync-only `queryMetadata*` queries sort with `CASE WHEN … ORDER BY` for nothing.
- P8. **R8 cannot optimise the app's own code:** release has `-keep class com.ay.briefyou.** { *; }`,
  `-dontobfuscate` and full mode off. Fix: targeted keep rules (Room/Gson models, workers, JNI,
  reflection) and full mode on. Medium risk (fails only at run time): do it alone, then test every
  feature on the phone.
- P9. **Baseline profile marks everything hot** (wildcards over the app and all of Compose). A
  measured profile (Macrobenchmark in CI) would be better; only if startup is still a concern.
- P10. **Long articles:** the web view is as tall as the page (15,633 px for 8 k characters); GPU
  hand-off cost 84 ms at open and 52–69 ms when the page finished. Structural; a real fix is a big
  redesign.
- P11. **Home groups:** an expanded group composes all its feeds at once; `itemsIndexed` has no key.
  Fixing means flat lazy rows instead of the joined card (changes its structure).
- **Resolved 13 December 2026: the hero's "new since you last opened" state was removed, so the two counts can no longer differ. The note below is history.**
- **Hero "New" count and the notification count differ** (30 November 2026; agreed to fix, as its own
  item, not in the P1–P7 batch because it changes what the hero shows). Today the hero counts
  unread articles whose *published date* is after the last time Home was left (all feeds, drops an
  article once read, shown ~10 s), while the digest counts articles a sync *inserted* (only feeds
  with notifications on, kept until the app is opened or the digest dismissed, backfilled old posts
  included). Fix: a "first seen" timestamp on each article set when a sync inserts it (Room
  migration); both count "inserted since the app was last opened, still unread"; both reset when
  the app is opened; the only difference kept is feeds with notifications off (not in the
  notification; the hero may say "3 from muted feeds"); skip the notification for a feed's very
  first sync. Code: `HeroSignals`, `FeedsViewModel.newSinceOpen`, `ArticleDao.countUnreadSince`,
  `NotificationHelper.notify`.
- **Stutter log additions** (so the next log can be trusted): upload R8's `mapping.txt` as a CI
  artifact and retrace pasted frames (lambda frames and line numbers in the log are unreliable: R8
  merges lambdas, one Triage frame pointed at an import line); add Android's `ApplicationStartInfo`
  (cold/warm start, what started the process) to explain "Process start to first frame"; notes for
  "sync running" and "AI model loading"; capture the frames of dialog and sheet windows.
- Findings from the log that were **wrong, do not chase:** "Settings pages composed behind the back
  gesture" (R8 frame names), "the scroll indicator draws text and a bitmap" (that frame wraps the
  whole list's drawing), "~40 MB per filter swipe" (normal per-frame garbage; collections are short
  and do not block).

**Independence from Read You** (agreed 17 November 2026)
16. ~~**Cut loose from Read You.** Brief You becomes its own app, built on Read You (credit and GPL-3.0
    kept). Replace the daily merge (`sync.yaml`) with a weekly check that opens or updates one Issue,
    "Read You changes to look at": new releases first, then commits touching account syncing
    (FreshRSS, Fever, Google Reader, local feeds), feed parsing, the database or security, then the
    rest briefly (translation-only commits counted, not listed); nothing is merged. Remove the marker
    rule and its check (`fork_check.py`, its use in the build), `copies.txt`, and the 11 replaced
    Read You originals (which drops the Coil 2 `compileOnly` workaround). Update HANDOVER and the
    README to match.~~ Done on `deps-b` (see §3).
17. **Rename the package** `me.ash.reader` → `com.ay.briefyou`, as its own Nightly after step C builds
    and is tested. Safeguards: re-schedule background sync on the first start (WorkManager stores
    the old worker class names); keep the old launcher activity and widget names as aliases (so the
    home-screen icon and placed widgets stay); move Room's schema folders; update R8 rules. Check
    after installing over the previous build: icon, widgets, sync, settings and articles kept.
    *Done on `deps-b` (not yet built, as its own Nightly):* sources moved to `app/src/main/java/com/ay/briefyou`
    (and `src/test`), `namespace` and every import/string rewritten (493 files), Room's schema folders
    renamed (`app/schemas/com.ay.briefyou.…`), R8 rules, baseline profile and the CI paths updated.
    Safeguards: the launcher entry is an `<activity-alias>` named `me.ash.reader.infrastructure.android.MainActivity`
    (it carries MAIN/LAUNCHER), the two widget receivers keep stubs at their old names
    (`app/src/main/java/me/ash/reader/ui/widget/LegacyWidgetReceivers.kt`, plus manifest entries; the real
    receivers are `open`), and on the first start after the update `AndroidApp` cancels all saved
    WorkManager work once (flag `brief_migration/workers_after_rename`) and the usual schedulers
    set it up again. The Read You cleanup (19) is the next Nightly. Check after installing over the
    previous build: icon, widgets, sync, settings, articles, auto backup. Delete the stubs, the alias
    and the keep rule at the 1.0 restart (22).
    *Cleanup, first pass (on `deps-b`, not yet built):* removed `BestIconFinder`, `LanguagesPage` (its route
    and the `navigateToLanguages` parameter too), `LocalSecurityKey`, `FeedWithGroup`, `RemoteCallException`,
    `AnimatedText`, `CanBeDisabledIconButton`, `CurlyCornerShape`, `ViewPager`,
    `ClickableTextWithInlineContent`, `NavGraphBuilderExt`, `RoundedPolygonShape`, `ScrollToPositionFab`,
    `Harmonies`, and Read You's 51 translation folders (`values-xx`; the APK is English only).
    Found by listing top-level names that nothing else mentions (Hilt modules excluded). A second
    pass is needed for what the first leaves unused (strings, helpers only they used).
18. **Leave the GitHub fork network** (the owner, through GitHub Support), whenever convenient.
19. **Remove unused Read You code** over time (the Languages page, old drawers, BestIconFinder…),
    each piece checked to be unused. **The owner's decision: together
    with the package rename (17) remove everything of Read You that is no longer required**, so the
    rename touches as little dead code as possible; each piece still checked to be unused.
20. **targetSdk 37 (Android 17): done on `deps-b` (not yet built).** Changes: `targetSdk = 37`; `ACCESS_LOCAL_NETWORK` declared and asked once (`brief/app/LocalNetwork.kt`, `AccountService.usesLocalNetwork`, `MainActivity`) only when an account server or feed is on a private address; `usesCleartextTraffic` replaced by `res/xml/network_security_config.xml` (http stays allowed); the card widget's picture capped at 600 x 600 (widget memory limit). Checked and fine: no reflection on MessageQueue or static final fields, no background activity launch modes, no content-capture calls, no orientation locks in the manifest (video fullscreen rotation is ignored on tablets). To test on Android 17: a FreshRSS/feed on a 192.168.x address, the permission prompt, sync, widgets, read aloud with the screen off. *Old note:* a self-hosted server on the home network needs
    the new `ACCESS_LOCAL_NETWORK` permission; widget updates get a memory cap.

21. **Fix Read You's Kotlin warnings** (466 in 0.16.2.148): 270 from Read You's deprecated
    `DataStoreKey` (one change in the settings code), 69 unchecked casts, ~100 old Compose/Android
    calls (old text fields, the old Scaffold, `LocalUriHandler`…). Step by step, a Nightly each.
    The build summary already counts them all ("should be 0") with the most common kinds.

23. **DONE (checked in the code on 22 November 2026; the owner confirmed it can be marked done): Settings review, section by section with the owner (22 November 2026).** Decisions so far, to build
    after the review is finished (nothing built yet):
    *Color & style:* remove all four tonal elevation settings (Feeds top bar, Flow top bar, Flow
    list, Reading toolbars, and the dead `FeedsGroupListTonalElevation` preference); merge the
    Feeds and Flow style pages into one **Lists** page (with "Always expand"), previews rebuilt from the
    real components (`TonalCircleButton`, `TopBarButtonGroup`, `FeedsBanner`, `GroupItem`, `BriefFilterBar`
    and AI button; mockup agreed); the duplicates "Sort unread articles", "Pull from bottom" (Flow page)
    and "Pull to switch article" (Reading page) stay only on Interaction; merge the Images and Videos
    pages into **Images and videos**; remove the *Content renderer* setting (WebView only; delete the
    native renderer code in the cleanup); move "AI button long press" to the AI settings page; add
    **Keep screen on while reading** (a Reading background setting was dropped by the owner).
    *Interaction:* nothing removed (all 13 settings verified wired); swipe actions get **Share** and **Open in
    browser**; add **Mark as read when opened** (default on, `markOpened`) and a master **Haptic feedback**
    switch (63 call sites in 30 files); **Hide empty groups** moves to the Lists page.
    *Brief You block (AI, Filters, Stats):* nothing removed; add a **Notifications** page (feeds that notify,
    each switchable, plus a button to Android's notification settings); **Collect reading stats**
    on/off; **Prepare the AI model at start** on/off (today automatic, with battery and power-saver
    guards); Filters unchanged.
    *App block (decided):* rebuild **Tips & support** as Brief You's own (title "Brief You", your GitHub,
    Bug report to your issues (the crash screen too), Tour kept; Telegram, wiki and Sponsor removed; a
    "Based on Read You" credit with its link and GPL licence; the licences page's LICENSE link points
    to Brief You). **Update check from Brief You's releases:** a Nightly app follows the single
    release tagged `nightly` (its name carries the build, e.g. "Brief You Nightly 0.16.2.164"), a stable
    app follows `releases/latest`; today `AppService.checkUpdate` asks Read You (`update_link`), which
    would offer Read You's APK once Read You passes 0.16.2. Remove Troubleshooting's **App preferences
    JSON import/export** (Back up everything already carries `preferences.json`). **No default
    "ReadYou Releases" feed** for a new account (`AccountService.getInitialFeed`). Cleanup list: the
    commented-out Feedly/Inoreader account entries (strings, icons, `AccountType` 5 and 6 branches),
    the commented-out Block list item, the native renderer.
    **Built (one Nightly, three commits):** the new on/off settings are `BriefSwitch` (`infrastructure/preference/BriefSwitches.kt`: booleans/ints in the settings store,
    registered from `entries` in `DataStoreExt.kt`, read as `settings.isOn(...)` or `BriefSwitch.X.isOn()`;
    Haptic feedback is one wrapper of `LocalHapticFeedback` plus `View.isHapticFeedbackEnabled` in
    `SettingsProvider.ProvidesSettings`; Collect stats gates `ReadingStats`; Prepare the AI model gates
    `GemmaSummarizer.onAppForeground`; Mark as read when opened gates `markOpened`). Notifications page:
    `brief/notifications/NotificationsPage.kt`. Lists page: `ui/page/settings/color/lists/`.
    *Order to build (own Nightlies):* 1) the Read You leftovers above (updates, about page, links, default
    feed), 2) removals and merges (Lists page, previews, duplicates, Images and videos, renderer,
    JSON export), 3) the new settings (Keep screen on, swipe Share/Open in
    browser, Mark as read when opened, Haptic feedback, Notifications page, Collect reading stats,
    Prepare AI model at start).

24. **IN PROGRESS (6 December 2026): Settings redesign, page by page with the owner.** Order: main page, then Color & style, then the other sub pages. Nothing built yet; mock-ups only (light and dark). **Main page: the owner approved the seven points, and then (6 December, after two wrong tries) the look: keep the shape tiles, title and live line per row and the same sections, with only a light touch of Home (joined cards, capital primary section labels, the wide title, a top bar with a back circle and a search circle). NO hero card on Settings (tried and rejected twice, together with the 'feeds in groups' style big-value rows and arrow chips). Attention items (update, AI model) are a small joined card of rows at the top, each with one action button.** Original points: (1) every row shows its live state instead of a fixed list of nouns ("Gemma is ready", "4 muted words · duplicates hidden", "3 h 20 min this week"), real values only; (2) no cards on a normal day, the version is a small footer line ("Brief You 1.0.84 · up to date"); an update or a missing AI model becomes a card at the top (replaces the update banner); a row turns red only when really broken (Android blocking notifications, failed syncs); (3) Notifications becomes its own top-level row (leaves Usage); (4) new **Backup and storage** page (back up, restore, auto backup, offline copies, moved out of the account page; decide the details at the Accounts step); (5) sections Reading (Color & style, Usage, Notifications), Briefing (AI model, Filters, Reading stats), Your data (Accounts, Backup and storage), App (Troubleshooting, Tips & support); (6) icon colour follows the section, shapes cycle by position, not by title hash; (7) a search field over all settings (needs a maintained list of every setting). Usage's description should list what it holds (swipes, audio and video, Triage). Also planned: restyle Troubleshooting and Tips & support (mock-ups in the session). **Owner approved the main page mock-ups on 6 December 2026** (dark and light, built from the real font, icons, shapes and sampled colours). **Margins (owner chose, 6 December 2026): cards, top bar and search field 16 dp; the Settings title and the section labels 24 dp (as in the app today; not 30, which was copied from Home's feed row only to line up with its chips).** **Main page and search APPROVED (6 December 2026).** Search: opens from the top bar's search circle (stays lit), the article list's field (`BYTextField2`, hint chip on the edge, close button) slides in under the top bar, results after 250 ms, count line like the article list (bold number + 'settings match', rolling), rows say where each setting lives (Reading › Color & style) with the match highlighted, 'Nothing found' state fading in after a short pause; same motion as the article search. **Settings follows Home only lightly: no hero card; joined cards, capital primary section labels, wide title, the article list's search field and count line.** **Color & style APPROVED (6 December 2026):** top bar + 24 dp title; the cartoon is replaced by a compressed live preview in a `surfaceContainerLow` container (28 dp, 12 dp padding): a ~96 dp Home hero strip (cookie 68 dp, real unread count, 'unread' + oldest sentence, gradient and faint shapes) and two 48 dp one-line group rows (icon, capital label, count, round chip), all from the real Home parts, recolouring live; Wallpaper colors / Basic colors tabs (3 wallpaper options; 4 presets + custom, tiles shrink to fit); section APPEARANCE: one Dark theme control (Device / Light / Dark, so the separate Dark theme page goes away), Black dark theme switch (greyed when Light), App font (was Basic fonts, still a dialog); section STYLE: Lists and Reading page rows with shape tiles and a live line. **Color & style, Lists and Reading page mock-ups approved (6 December 2026, light and dark, built from the real parts and checked against the owner's screenshots).** Color & style: back circle and 24 dp wide title, a compressed live preview in a `surfaceContainerLow` container (Home's hero as a 96 dp strip with the real unread count + two one-line group rows), Wallpaper / Basic colors tabs, then APPEARANCE (one Device / Light / Dark control replaces the Dark theme page, Black dark theme greyed in Light, App font) and STYLE (Lists, Reading page with live lines). Lists: the real-component preview stays (its first article uses a small animated day-cycle picture, ~90 KB, bundled in raw resources) and settings are grouped GROUP LIST / ARTICLE ROW / ARTICLE LIST, plus a new Reading time switch next to Publication time (the "4 min" in the row's time). Reading page: theme cards unchanged, groups LOOK (Reading fonts, Bold characters) / BEHAVIOR (hide toolbars, keep screen on, Tidy newsletters) / DETAILS (Text and headings, Images and videos, with live lines); Title and Text pages merged into Text and headings (shared preview; units hidden: 17, not 17sp); Images and videos gets a preview and one 'Same corners and padding as images' switch for videos (off shows the video's own two rows; Maximize stays separate). Wide titles stay on one line and shrink (22 to 36 sp), as `DisplayText` does. **Usage APPROVED (6 December 2026):** nine sections become six (START, SWIPES AND TOUCH, ARTICLE LIST, READING, TRIAGE, LINKS AND SHARING); Notifications row removed (own top-level page); Haptic feedback joins the touch group; audio/video items merge into READING; the Browser row shows only when an app is picked; no setting added or removed. Its choice dialogs use the shared `ChoiceDialog` (the owner confirmed all settings dialogs share the same code, so no per-dialog mock-ups). **Feed settings APPROVED (6 December 2026; replaces the Notifications page and its main-page row):** the owner pointed out that Full content and Open in browser are per-feed settings, so the page is named Feed settings. Back circle + wide title; FEEDS: All/Notifying chips, then one joined group (an All feeds bulk row, then every feed with icon, group, live line like 'Full content · In browser' and a bell); tapping a feed opens the EXISTING feed options bottom sheet (`FeedOptionDrawer`, the three tiles Full content / In browser / Notify), not a dialog (dialogs are only for choosing one value or a number); a feed that does not notify is listed too (today only notifying feeds are). NOTIFICATIONS section: red 'Notifications are off' row joined as the top of the group (also an attention item on the main page), 'When a new article is tapped' (new: follow the feed's In browser setting or always open the reader; today a notification always opens the reader), Android's notification settings, Send a test. Mock-ups: feeds3 (light and dark). **AI model APPROVED (6 December 2026):** back circle + wide title; the model card stays (cookie icon, name, status, buttons; states: ready = Import another / Remove model, missing = Download / Import a file, downloading = progress + Cancel, failed); **Remove model now asks first** (new confirmation dialog: 'Remove the AI model?', deletes the 2.6 GB file, instructions are kept; today it deletes at once); capital primary labels INSTRUCTIONS / WHEN IT RUNS (Prepare the model at start) / AI BUTTON (Hold the AI button + the hint); instruction rows get short titles (Article summary, Group gist, Triage card), two-line previews and an 'Edited' chip only when changed (no 'Default' chip); the instructions sheet is unchanged except Reset to default greys out while the text is the default; privacy note kept as a quiet card. Mock-ups: ai2, ai2b (light and dark). **Filters APPROVED (6 December 2026):** back circle + wide title; the three stat tiles stay as tabs (Duplicates / Muted / Watched, selected one pink) but shorter (~108 dp); one capital label per tab with a count badge (the repeated tile/label/card title is gone); words are chips with an x to remove and a '+ Add' chip at the end; **Apply now** (filled) and **Reset undone · N** (tonal, only when some articles were undone) are two wide pill buttons side by side at the bottom of the word card, like Clear articles / Delete group in the group sheet (Watched tab: Apply now alone, full width); Duplicates tab: the Hide duplicate stories switch + a short hint; the 4-paragraph note card is split into short per-tab hints (the 'last 3 days' line at the bottom of the Duplicates tab); Recently filtered / Recently watched keep the Kept/Hidden cards, Undo and Earlier months with capital labels. The add-word dialog is unchanged (shared TextFieldDialog). Mock-ups: filters3 (light and dark). **Reading stats APPROVED (6 December 2026):** back circle + wide title; the HERO CARD STAYS (owner asked to keep it) but is redesigned: gradient container with the faint Home shapes, 'THIS WEEK' label, big minutes with a 'min' unit, a pill comparing with last week ('1 min more than last week'), and the ring split into 7 weekday segments (days read are bold) around a cookie with '3/7 days'; the three tiles (min / articles / day streak) still switch the chart; THIS WEEK chart with the unit on the label line; FEEDS YOU READ MOST unchanged; THIS MONTH compares the SAME DAYS of last month ('+4 vs Nov 1–6', label 'first 6 days'; today it compares the unfinished month with the whole of last month; per-day data is kept 400 days, so check at build time that inbox zero and triage cards are stored per day); PAST MONTHS as a joined group; STATS group: Collect reading stats, Monthly recap on home, then **Reset stats as an outlined red pill (the pattern of Remove model), 48 dp, full width, inside the same card** (today a blue text button at the page end); the footnote as a hint. **Confirmation dialogs must be the app's own dialog (DESIGN.md 10.6: 32 dp, surfaceContainerLow, 48 dp cookie on the title line, red for delete/clear, text Cancel + round 48 dp confirm button red when `danger`)**; the Reset stats dialog is blue today and must get `danger = true`. Survey of resets/deletes in the app (for later pages): sheets use tonal / errorContainer 48 dp round buttons at the foot; Remove model = outlined error pill; Accounts' Clear all articles / Delete account = plain rows; Reset undone = row with a description. Mock-ups: stats4 (hero), stats5 (dialogs), stats6 (reset options). **Accounts, Add accounts, account details and the new Backup and storage page APPROVED (6 December 2026):** Accounts list = one joined group (each account with its type/server and 'updated' line, an Active chip on the current one, Add account as the last row), the MORE section for one row is removed, hint 'Switch accounts by tapping the account name on the Feeds page'. Add accounts: capital labels ON THIS DEVICE (Local) / SELF-HOSTED (FreshRSS, Google Reader, Fever), tile per row, Fever shows a 'Deprecated' chip instead of the sentence. Account page: title = the account NAME with a `desc` line ('Local · updated 6 min ago', not the raw date); ACCOUNT (Name) / CONNECTION (server accounts only: Server URL, Username, Password, Client certificate, now a joined SettingGroup instead of loose rows) / SYNCING (Sync interval, Sync once on start, Only on Wi-Fi, Only when charging, hint 'Changes to syncing apply after a restart') / MANAGE card with two round buttons, Clear all articles (tonal) and Delete account (errorContainer), like the group sheet; both open the app's own dialog (DESIGN.md 10.6, red, `danger = true`). Backup, restore, OPML and storage rows leave the account page. New Backup and storage page (top-level row under Your data): ACCOUNT chooser row (backups are per account: BackupSettingItems(accountId), AutoBackupSettingItems), BACKUP (Back up everything, Restore from backup, Export as OPML), AUTOMATIC BACKUP (Frequency, Backup folder, Keep the latest, Back up now with the last backup time), STORAGE (Starred downloads, Keep archived articles + hint). Mock-ups: acc2 (acc2a, acc2b, light and dark). **Troubleshooting APPROVED (6 December 2026):** back circle + wide title; HELP: Bug report as a joined row (open-link icon, same issue tracker) instead of the big Banner; SYNC STATUS: one readable row per worker (Background sync with next run time, Last sync, Article reader) with a state chip (Waiting/Succeeded/Failed), raw tag lists hidden, tap a row copies the technical details (tags, state, next time); SYNC ERRORS (count badge): rows with a readable time title and the first exception line (full stack trace copied on tap, as today), 'No sync errors' row when empty; **Clear sync errors = outlined red pill** (pattern of Reset stats / Remove model), no confirmation dialog (diagnostic logs only; owner may add one). Mock-ups: trb (light and dark). **Tips and support APPROVED (6 December 2026):** back circle (no top-right licence icon); the pink cookie logo stays (tap = check for updates, press-to-morph kept) but smaller (~150 dp); name 'Brief You' with a version chip below ('1.0.95 · up to date' / 'Update available'), no overlapping badge; ABOUT (Source code, Open-source licences, Based on Read You, each a joined row with shape tile); HELP (Take the tour again, Show hints again with a description); UPDATES (Check for updates switch 'When the app starts', new Check now row with last-checked time; GitHub builds only, as today); NIGHTLY ONLY (Copy stutter log, Nightly builds only). Mock-ups: tip (light and dark). **Tour and Open-source licences redesigned (6 December 2026, awaiting final check):** tour keeps the morphing shape, wide title, dots and Skip/Later + Next pills; each page gets joined rows like Settings: Restore = three numbered steps on the old phone, **and the string must change to 'Settings → Backup and storage → Back up everything' (it still names Accounts → your account)**; AI = Nothing leaves your phone, 2.6 GB model downloaded once, the memory check (red when poor); Triage = four swipe rows; Calmer feeds = One digest, Mute words, Watch words, Hide repeats; Hold for more = five rows with real icons (the ✨ emoji is dropped), first run adds a Terms of service row, last button 'Agree and start' (from Settings 'Start reading', no terms). Licences: back circle + wide title with a live library count, THIS APP row (Brief You, GPL-3.0, opens LICENSE; replaces the unlabelled star icon), LIBRARIES as joined rows with name, author, version and a licence chip (data and AboutLibraries list unchanged). Mock-ups: tour, tour2 (light and dark). **Final check before the build (6 December 2026):** the main page row 'Notifications' is now 'Feed settings' (live line '3 feeds notify · 5 in browser'; red 'Blocked' chip with 'Android blocks notifications' when Android blocks them); spelling follows the app's US 'licenses' (the existing string `about_based_on` still says 'licence', owner's wording, left as is). **Owner decisions before the build (6 December 2026):** ONE big build and release for the whole Settings redesign; Clear sync errors has NO confirmation dialog; spelling is US 'license' everywhere, including the Read You credit line (`about_based_on` becomes '...GPL-3.0 license'); the Check now row on Tips & support is REMOVED (the logo tap stays the only manual update check; the UPDATES section keeps just the Check for updates switch). **More owner decisions (6 December 2026):** light mode is built from the Material theme roles and the owner checks it on the phone after the build; the server-account sub-screens (Client certificate, Fever / Google Reader connection) are left as they are (only check they still open); the release is ONE NIGHTLY build (follow the nightly release steps in this file). **SETTINGS REDESIGN: BUILT AND CHECKED WITH THE OWNER, PAGE BY PAGE (6 December 2026, nightlies 1.0.104 to 1.0.109).** Everything listed above is built, including Settings search, Reading time switch, 'When a new article is tapped' (Feed settings switch), Text and headings merge, Images and videos preview/merge, Filters tiles (same size as the stats tiles), Reading stats hero and same-days comparison, Feed settings (icons + three round toggles per feed, four filter chips, lazy rows), Lists animated preview, AI model names/Edited chip, licenses as joined cards, top and bottom edge fades on Settings pages (`BYScaffold`). Not done / left on purpose: server-account sub-screens (Client certificate, Fever / Google Reader forms) unchanged; the Filters 'Recently filtered / Earlier months' lists keep their old layout; Settings search covers a hand-kept list of settings (`hits` in `SettingsPage.kt`; add new settings there); light mode is built from Material roles and still to be checked on the phone. The owner reviewed every page in dark mode and approved it.
**Owner rule (6 December 2026): always check every mock-up closely against the owner's screenshot (rebuild the real screen or part first, compare the pixels, then change it).** **Settings choices are dialogs on purpose** (`RadioDialog` → `ChoiceDialog` in `brief/ui/ChoiceSheet.kt`), never turn them into bottom sheets. Mock-ups must be built from the real app: first rebuild the current screen from the owner's screenshot and check it against it, then change it. American spelling in the app ("colors", "licenses"). Keep the owner's names as on screen ("Color & style", "Tips & support", "Usage").

22. **DONE in code (22 November 2026, `RESET ALL CLAUDE` given; the notes below say what was reset; the new repo and its first build are the owner's follow-up): a full restart ("new beginning")**, once we no longer depend on Read You.
    **Only when the owner writes the exact words `RESET ALL CLAUDE` do you reset anything**; until
    then leave every number and workflow alone. Then, everything starts over: `versionName`
    `1.0` and `versionCode` back to 1 (`app/build.gradle.kts`; the CI build number restarts too, so
    old installs can't update in place: the owner makes a backup and restores it, which is accepted),
    the GitHub run/build counters and Nightly releases and tags (delete the old ones, first Nightly
    `1.0.1`), the User-Agent, README and release-notes mentions of 0.16.x, the CI workflows reset
    to a clean start. **The owner has decided the database version also restarts at 1** (backup and
    restore is how data moves). So at the reset: set `AndroidDatabase` `version = 1`, delete every
    `MIGRATION_*` (incl. `MIGRATION_9_10`) and `allMigrations`, `moveOldDatabase`, the old
    `app/schemas/…/*.json` files (the build regenerates `1.json`; commit it), `GroupIdMigration` and its
    call in `AndroidApp`, `OLD_DEFAULT_GROUP_SALT`, and the `OLD_SYNC_WORK_NAME_PERIODIC` cancel in
    `SyncWorker`; check the backup/restore code does not compare database versions. Do it as one
    planned change, tell the owner the list first. **Also at the reset: a brand-new GitHub repository,
    so Brief You is fully disconnected from the fork network** (a repo made as a fork of Read You stays
    linked to it; a fresh repo is not). Plan it with the owner first: the new repo's name and secrets
    (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`), pushing the code (a clean history or the
    existing one: ask), the README/in-app links and the update checker that point at the repo
    (`Humorist2601/BriefYou`), the Nightly release and tags, the Read You watch workflow, and what
    happens to the old repo (archive it, with a pointer to the new one).
    **The read-aloud card layout change is already in `main`'s code, committed with `[skip ci]` so
    it was never built** (the owner asked for that; release 0.16.2.39 does not contain it): in
    `brief/readaloud/ReadAloudService.kt`, `buttons()` puts **Speed in `CommandButton.SLOT_BACK`**
    and **Stop (`ICON_STOP`, `R.string.player_stop`) in `SLOT_FORWARD`** (no `SLOT_OVERFLOW`), so the
    system media card should show Speed at the start of the progress bar and Stop at its end with no
    empty gaps; `onConnect` already removes the previous/next player commands. The first build of it
    is the next push to `main` (or the reset): then check the card with the owner (option B of the
    sketch; fall back to C, no buttons, if Android ignores custom buttons in those slots). Also still
    open: the podcast card's picture (loaded from the web by Media3's bitmap loader; a Coil-backed
    `BitmapLoader` would use the app's cache).

**Set aside by the owner (only if asked again)**
13. Brandfetch logos: ask Brandfetch about caching, or a live-only "Brand logo" choice in Change
    icon (their terms forbid caching and reading the pixels; a client ID would be public).
14. Website-icon preview in Change icon (the website half is often empty).
15. Look up the website icon from the feed's own RSS `<link>` instead of the feed's address.

---

## Security notes

- **Certificates are checked.** `cachingHttpClient` used to trust every certificate by default (Read You's behaviour); it now checks them normally. A self-hosted sync server with a self-signed certificate needs an option added before it can work again.
- **Scripts inside articles are blocked.** The reading web view's page (`brief/webview/BriefWebViewHtml.kt`) carries a content policy (`script-src 'nonce-…'`) with a new one-time key on each load; only the app's own `<script>` has it. Scripts the app runs from outside (`evaluateJavascript`: picture taps, Translate swaps) are not affected. Inline `onerror` handlers are blocked too, so a picture's fallback address is a `data-fallback` attribute that `ImagePlaceholders.SCRIPT` reads. Anything new that needs a script inside the page must go in that script or in `evaluateJavascript`.
- **Builds never use any public signing key (Read You's was removed from the repo).** `build.yaml` stops when the `KEYSTORE_BASE64` secret is missing.
- **Cloud backup leaves out the database, the AI model and the offline copies** (`res/xml/backup_rules.xml`, `data_extraction_rules.xml`).
- **The AI model download is fixed to one commit and one SHA-256** (`ModelDownload`: `COMMIT`, `SHA256`); the file is checked before it is installed. To use a newer model, change both together.


## Cleanup of Read You leftovers (22 Nov 2026)

Done: the Google Play and F-Droid build types (only `github` is left, with the `release` and `nightly`
build types), `app/src/googlePlay`, the store icons, Read You's unit tests and test libraries, the
`me.ash.reader` launcher alias and widget stubs (home-screen icons and widgets from before the
package rename need adding again), the Ashinch comment headers (other authors' headers stay: GPL),
the public signing keystore, the user agent / Google Reader client name (`BriefYou`), the unused
`read_you` string, the sync work name (`BriefYou`; the old `ReadYou` one is cancelled when work is
set up), and the `RY` prefix of the UI helpers (now `BY`: `BYScaffold`, `BYSwitch`, `BYDialog`,
`BYAsyncImage`, `BYWebView`...). Also changed (0.16.2.176): the default group's id salt `read_you_app_default_group` → `default_group`
(Room `MIGRATION_9_10`, database version 10, plus `brief/app/GroupIdMigration.kt`, which once rewrites
every saved key and text in the SharedPreferences files and the DataStore), and the database file
`Reader` → `BriefYou` (renamed on first open, `AndroidDatabase.moveOldDatabase`). The OPML export file
name starts with `Brief-You-`. Comments no longer name Read You. **The new schema file
`app/schemas/…AndroidDatabase/10.json` comes from the CI artifact `brief-schemas-<sha>`: commit it.**
Kept on purpose: the GPL licence and the README credit (plus the credit link in Tips & support and
the "Based on Read You" line in About), the weekly Read You watch workflow (the owner wants it).


**New repository (22 November 2026):** Brief You now lives in a brand-new repo, `Humorist2601/BriefYou` (not a fork, so
it is no longer in Read You's fork network). It was pushed with the full history of `main` only (no old tags,
releases or issues). Versions are `1.0.N` (`versionName = "1.0"` + the CI run number); the first build is `1.0.1`.
After that build, commit the generated `app/schemas/…/1.json` files (artifact `brief-schemas-<sha>`).
The signing key is new (secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`), so 0.16.x installs can't be
updated in place: back up, install 1.0, restore.

**Clean-up (22 November 2026, owner approved):** removed unused libraries from the version catalog (swipe, compose-bom-alpha, the test libraries), `ic_telegram`, the unused `splashscreenIconColor` colour (and the two v34 colour files that only held it), unused helpers (`combinedFeedbackClickable`, `animateZcamLchAsState`, `LocalImageContentWidth`, `MenuVerticalMargin`, `EmphasizedAccelerate/Decelerate`, `ShapeBottom32`) and every `@Preview` function (Android Studio previews). Not compiled locally: the build checks it.


## Hero card states and the sharp menu row (added 30 November 2026; not yet run on a device)

- All hero states are listed in DESIGN.md §4 (and as the mock-up sheet `hc91_all`). New: while-away wording, watched words, failed feeds named, backlog 500+ (Triage / mark old as read).
- Code: `HomeHero.kt` (`backlogMode`, `tidyMode`, `watchedMode`, `newSentence`, `failedFeeds`), `SyncStatus.failedFeeds`/`feedFailed`, `WatchedWords.hitTotal/hitWords`,
  `ArticleDao.countUnreadBefore`, `FeedsViewModel.oldUnreadCount/markOldAsRead`, `FeedsPage` wiring (Triage uses `BriefShortcuts.pending`).
- Review of 30 November: fixed "since yesterday" after a 20-minute break across midnight (3 h minimum), a dead feed hiding every other sentence for good (failures show ~2 min), counts from the whole database larger than the card's own count (clamped), "over 500" at exactly 500/600, the old-sync chip hidden by backlog chips, watched words changing order between counts, "mark old as read" crashing when a server account is unreachable, the copied menu row lingering over moving rows. Open: the chip can squeeze the greeting on a small phone with large text (check "GOOD AFTERNOON" + "mark 640 as read?"); the first 0.5 s of a 500+ pile shows "triage them" before the old count loads; the chip hides the "synced" age in backlog states; Triage from the chip drops a saved Triage session like the shortcut does.
- Device recording (30 November) found two faults in the sharp row, both fixed in the next build: it was a square block, not the row's rounded card, and fading it out on close flickered against the blurred row below. Still to check: when "mark as read" removes the row in Unread, the whole copy now lingers for the 180 ms of the dim's fade over the rows gliding up.
- Check on a device: (older note) feeds that failed show the red "retry" chip;
  "mark old as read" does not clear the new-articles notification; the sharp row sits at the row's window position (check a row half off screen and the menu's position);
  every row now has an `onGloballyPositioned` that only stores its coordinates (watch scroll smoothness in the stutter log).

## Notifications (30 November 2026; not yet run on a device)

- **Feeds that keep failing (new, 1 Dec):** see the `feeds/ (failing feeds)` row. Check on a device with a feed that really fails (a wrong address gives not found): after three syncs the feed shows the red circle and reason on Home, its group a circle, the hero says "1 feed failing" and opens the sheet; Retry now on a fixed feed clears it; Options opens the feed's sheet (edit address, delete); light and dark; a long feed name; the reasons really are what the status codes say (not found 404/410, blocked 403/451, login 401, site error 5xx, timeout, unreachable, not a feed). Left out: Fever / Google Reader accounts; an Edit-address button of its own (Options has it).
- **Digest in Android's chat layout (5 Dec; replaces the custom cards of 30 Nov and 1 Dec, then the plain-text version of the same day):** see the `notifications/` row. **Why:** the 1 Dec card posted nothing at all on the owner's phone (5 Dec): the restyle passed the count as formatted text to `digest_title`, which still asked for a number (`%1$d`), and the error was thrown before the card's try block, so no notification was ever posted (fixed in ead833de; a string-format mistake like this compiles and passes CI, only a run finds it). Then the owner said the card didn't look part of Android; the plain-text version (4410ac83) showed that Android strips bold and sizes, so every line looked alike; the owner chose the chat layout with group icons (design 3 of `nt32`) and a collapsed line of counts (A of `nt33`). The owner turned down making plain new articles silent (`LOW` importance): the channel stays as it is. **Check on a device (none run):** the test button posts and looks like the mock-up; the avatars (drawing, emoji, picture, folder) in light and dark (they are drawn in the theme's colours at posting time and do not follow a later theme change); **the collapsed line** (see the unverified note in the `notifications/` row); four messages fit (measured on the owner's phone on 5 Dec with a temporary fit test, since removed: groups 5 to 8 of eight showed, so more rows would hide the biggest groups first); three group messages plus "+N groups" fit, two with the watched block; long names and headlines cut with … and nothing wraps; large text; the lock screen's hidden version; whether Android treats it as a chat (priority, cooldown) and what Samsung/Xiaomi do; that Mark all read on a test notification marks nothing (it only knows the real waiting list). Closed by the owner (5 Dec), not to be built: per-feed "only watched words", morning briefing, per-group notifications (mocked as `nt31`), a digest schedule, an undo for Mark all read, unifying the Home and notification counts. Rows show only each group's newest article (space).

- Done: first sync of a feed does not notify (`LocalRssService`, `ArticleDao.countAllByFeedId`; Fever and Google Reader accounts still notify a first sync); the digest opens Unread / the one article with `BriefShortcuts.intent(Unread)` / `CLEAR_TOP` instead of `CLEAR_TASK` (no restart); a digest holding a watched word uses channel `article.watched` (HIGH) and is cancelled and re-posted when it moves between channels so it alerts.
- Check on a device: the tap from a closed app and from the open app; that the first sync of a new feed is silent; that a watched-word digest pops up; that moving back to the quiet channel works. A feed that had no articles at all and later gets its first one is treated as a first sync (that one is not notified).
- Not done, from the same review: morning briefing at a chosen time, image and Mark read / Gist on a single-article notification, per-feed "only watched words", a "sign in again / feeds failing" notice for server accounts, the notification count vs hero count (first-seen item above).

## Triage end page, Up next card and Undo (8 December 2026; in release 1.0.5, run on the owner's phone in Nightly 1.0.129)

What the owner decided, in order (do not bring back what he dropped):
- **The end page (nothing left to start) is one big hero**, version 1 of mock-up `w30`: `TriageHero(grow = true)` fills the free height (`Modifier.weight(1f)`), cookie 148 dp, "Inbox zero" and the streak sentence centred, a small **time-of-day sign-off** at the foot (Home's icons: sun 5–11 h "Good start to the day", cloud 12–16 "Keep the good day going", twilight 17–21 "Nice work today", moon otherwise "Done for tonight"; the hour ranges are ours, not copied from Home's greeting), then the Saved / Skipped / Read tiles and Back to list. The hero itself has **no press animation** (tried and removed twice).
- **The big cookie is a toy** (`grow` only): held, it shrinks to 82 % and turns slowly with one `ContextClick`; let go, it springs back and spins 720° (1.1 s, `FastOutSlowIn`) with a `SegmentTick` for every 40° (one bump of the nine-sided cookie). Only the cookie shape turns; the check stays upright.
- **Dropped by the owner, so removed:** the "This run" card (given back / time spent / opened / marked read, with its charts), the sync cookie and "Checking… / N new / Triage" note, Triage-after-sync (`reopenTriage`, `triageGroupUnread`), `TriageEnd` and the run counters in `TriageSession` (opened, given back, known reads, active time, marked), the **Skip group / Mark all read chips on the Up next card** (with the bulk note, its Undo and the card's slide animation), and about twenty strings.
- **The Up next card's press matches Home's hero:** squeeze 98 %, corners 24 → 18 dp, the arrow cookie turns one bump (40°). Its age line runs **oldest (left) to newest (right)**.
- **Mark as read in the groups sheet** (`markRestRead`) no longer jumps to the next place: it sets `session.index = total`, so the page between places shows. Its cards share a `TriageStep.batch` number, so **one Undo brings all of them back** (`undoStep`). **Skip or picking a place from the middle of a group** is a "jump": `goTo` saves the old place with `Saved.jumped = true`, and Undo on the first card of the new place (`goBack`, `backWasJump`) returns to the card you were on and takes nothing back. Moving on from the end page works as before: Undo takes back the last card of the place before.

Pitfalls from this round:
- **`AnimatedContent` stacks its children** like a `Box`. A state that emits several composables must wrap them in a `Column`, or its lines draw on top of each other (the AI summary sheet's model buttons did; fixed).
- **`awaitEachGesture` and `awaitFirstDown` must be imported** (they are extension functions); a fully qualified call does not compile. CI is the only compiler, so check the first run's `e: file` lines (`gh run view <id> --log-failed`).
- **A push sometimes does not start the Test build.** Another push with a real change starts it (an empty commit did not: nothing changed, so the path filter skipped it). `test.yaml` has no manual trigger.
- `git merge -F -` does not read standard input; write the message to a file. The merge commit's message becomes the release notes.
- **`clean.yaml` always leaves two clean-up runs** (the previous one and itself), and keeps the Dependabot branches that have a commit not in `main` (three at the moment, not reviewed). Run it as a dry run first.
- Mark-as-read and Skip/Undo behaviour above, and the cookie's feel (shrink, spin speed, tick strength), were only run on the phone in Nightly 1.0.129; tell the owner if anything is changed.

Open: the three Dependabot branches (`androidx`, `everything-else`, `kotlin-and-compose`) are replaced by the all-dependencies merge; the clean workflow keeps them until they are closed or deleted.

## Kagi News (2 January 2027; the owner wants this on nightlies, no merge until it is all built)
Agreed order, each step its own nightly, mock-ups first: (1) **story view: built**; (2) one row per event, other angles and the story so far: **built**; (3) ready-made questions in Ask (`suggested_qna`) and source details (`/api/media/{host}`); (4) chaos gauge on the hero (design A, filled) with its drivers and 30-day chart, and the Kagi News settings page; (5) pinned groups, Today's edition card, group colours; (6) On This Day, and Coming Up on Mondays (followed topics only; first week by day, then months, undated events last: proposed, not confirmed). Only Kagi: the owner dropped the other ideas.
- **How it works:** `LocalRssService` -> `RssHelper.fullKagiStories` -> `KagiStories.fill`: a feed item's link (`/world/2027010212/…` = topic, date, edition, story number) finds the story in Kagi's API; `KagiStory.build` writes it as the article's own HTML (starts with `KagiStory.MARK`), so everything that reads articles just works. Requests: one topic list per edition (10 KB, shared) and one per topic (7-120 KB), then never again for that edition; given up after 3 failed syncs. Articles already saved with the feed's text get their story at the next sync.
- **What only the page shows** (publishers, button labels) is in attributes drawn with CSS `content`, so AI and read aloud don't read it.
- **Spoilers:** the story, its picture and its preview are base64 in the guard card; `KagiStories.reveal` saves the article as the story when it is shown. `KagiStory.current(html)` gives the story when a text read before the reveal is used (read aloud, translate).
- **Motion inside an article:** never animate a height in the page. The web view is as tall as the article, so each step laid out the page, the web view and the reading page again, and it stuttered on the phone. `unfold` in `KagiStyle` lays out once and moves only clips, transforms and opacity; `PageGlide` eases the height the reading page sees, so the Up next card follows.
- **One row per event:** Kagi names each story's main story (`main_story`; kept at the end of the saved HTML as `data-main`). After a sync `BriefFilters` groups the last 3 days' stories by it (`KagiStories.repeats`): the main one stays (or the oldest, when you don't follow its topic), the others are marked as read and logged as duplicates with `sameStory`, so Undo and the Filters page work; this doesn't depend on "Hide duplicate stories". `KagiMerged` keeps the "+ Pakistan" labels from that log.
- **The story so far** is fetched with the stories (`/api/stories/{id}/thread`, one request of about 0.3 KB per story). Don't rely on `previous_story`: it is only the same topic's, and was missing for 22 of 35 stories that had earlier parts. **Other angles** are only listed in the saved HTML; `KagiStories.open` makes those in the app cards when the article is opened, the rest chips.
- **`KagiStory.VERSION`** ends every saved story: raise it (and the DAO's `hasStory`) when a story gets something new, and the newest edition is fetched once more.
- **Kagi links** in an article go through `LocalOpenKagiStory`: into the app when the article is there, else the browser.
- **Corrections were left out:** none in 1,033 stories over 16 editions, and checking means fetching a topic again.
- **Licence:** Kagi's data is CC BY-NC 4.0: free with credit (the line at the end of each story), not for a paid app or one with ads.
- **Testing:** `KagiStory` and `KagiStyle` have no Android in them, so they run on a computer with org.json and jsoup, and the page in Chromium. Checked with 208 stories of 27 topics. Not yet run on a phone.

## All dependencies updated (8 December 2026; merged to `main` from `deps/update-all`)

**Done:** the owner installed the Nightly (1.0.132), checked everything and said it was fine, then asked for the merge; it is in a release. Dependabot pull requests 1, 2 and 5 were replaced by it and closed. The text below is how it was tried, and the rollback order if a later release misbehaves.

The owner asked for every dependency at its newest **stable** version, tried as one Nightly before release. Two commits, so Kotlin can be dropped alone:
1. **Libraries and build tools:** AGP 9.5.3, Gradle 9.9.3 (wrapper files taken from Dependabot's branch), Dagger/Hilt 2.61, androidx.hilt 1.4.0, Compose BOM 2026.12.00 (Compose 1.13.1), Material 3 1.5.0, Adaptive 1.3.0, Navigation 3 1.2.2 (`adaptive-navigation3` has its own number, `adaptiveNav3 = 1.3.0`), Lifecycle 2.11.1 (+ its Navigation 3 add-on 2.11.1), Glance 1.2.0, kotlinx.serialization 1.13.0, LiteRT-LM 0.20.1.
2. **Kotlin 2.5.0 and KSP 2.3.15: tried and reverted.** Hilt (Dagger 2.61, the newest) stops with "Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0" (`hiltJavaCompile`). Try Kotlin 2.5 again when a Dagger release supports it (Kotlin stays 2.4.21, KSP 2.3.14).

**Also found by CI:** Compose 1.13 needs `compileSdk` 37.1 (set in `app/build.gradle.kts` with `release(37) { minorApiLevel = 1 }`); 1.12.1 needed only 37.0.

Not checked from the sandbox (their Maven pages were not reachable), so left as they were: OkHttp, Retrofit, Coil, Rome, AndroidSVG, Readability4J, OPML parser, Timber, Material Kolor.

**If the Nightly does not compile or misbehaves, step back in this order, keeping the rest:** (a) the Kotlin commit is already reverted; (b) put the Compose BOM back to 2026.11.01 (Compose 1.13.0), then 2026.09.00 (Compose 1.12.1); (c) Navigation 3 back to 1.0.0 (and `adaptiveNav3` to what it was, the shared 1.0.0); (d) LiteRT-LM back to 0.19.1. Read the errors first: `gh run view <id> --repo Humorist2601/BriefYou --log-failed | grep "e: file"`.

**What to check on a phone after it builds:** the widgets (Glance), wide-screen list and reader layouts (Adaptive), the Expressive buttons, sheets and menus (Material 3), Triage, and the AI summary (the Gemma runtime). (All checked by the owner on the Nightly before the merge.)

**Kotlin 2.5 is ignored in `.github/dependabot.yml`** (Kotlin plugins `2.5.*` and KSP `2.3.15`): Dependabot pull request 6 proposed it and it breaks Hilt (see above), so it was closed. Remove the two ignore entries when a Dagger release reads Kotlin 2.5 metadata, then try it as its own Nightly.

**Dependabot** proposes a pre-release only when the version in use is a pre-release, which is how pull request 1 offered Material 3 1.6.0-alpha01 (the app was on 1.5.0-rc01). With everything on a stable version it should stop; if an alpha is proposed again, close it.
