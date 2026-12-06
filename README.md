<div align="center">
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/hero-dark.svg"><img alt="Brief You: a calm, private RSS reader for Android, with AI that runs on your phone." src=".github/assets/readme/hero-light.svg" width="100%"></picture>
<p>
<a href="../../releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/badges/download-dark.svg"><img alt="Download APK" src=".github/assets/badges/download-light.svg" height="56"></picture></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Humorist2601/BriefYou"><picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/badges/obtainium-dark.svg"><img alt="Get it on Obtainium" src=".github/assets/badges/obtainium-light.svg" height="56"></picture></a>
</p>
<p>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/badges/ai-dark.svg"><img alt="On-device AI" src=".github/assets/badges/ai-light.svg" height="36"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/badges/private-dark.svg"><img alt="Private" src=".github/assets/badges/private-light.svg" height="36"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/badges/android-dark.svg"><img alt="Android 8.0+" src=".github/assets/badges/android-light.svg" height="36"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/badges/license-dark.svg"><img alt="GPL-3.0" src=".github/assets/badges/license-light.svg" height="36"></picture>
</p>
</div>

<p align="center">
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/card-ai-dark.svg"><img alt="On-device AI: summaries, group gists and Ask, all private" src=".github/assets/readme/card-ai-light.svg" width="32%"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/card-triage-dark.svg"><img alt="Triage: swipe through a backlog, card by card" src=".github/assets/readme/card-triage-light.svg" width="32%"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/card-listen-dark.svg"><img alt="Listen and watch: read aloud, podcasts and videos, with speed and a sleep timer" src=".github/assets/readme/card-listen-light.svg" width="32%"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/card-calm-dark.svg"><img alt="Calmer feeds: one digest, muted words, no duplicates" src=".github/assets/readme/card-calm-light.svg" width="32%"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/card-stats-dark.svg"><img alt="Reading stats: your week, streaks and a monthly recap" src=".github/assets/readme/card-stats-light.svg" width="32%"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/readme/card-backup-dark.svg"><img alt="Full backup: everything in one file" src=".github/assets/readme/card-backup-light.svg" width="32%"></picture>
</p>

Brief You is a calm, private RSS reader for Android. Its AI runs **entirely on your phone**, so your articles and questions never leave it. Read your feeds on their own or through FreshRSS, Miniflux, Fever, the Google Reader API and more, in a Material 3 Expressive design that follows your wallpaper colors. It installs as its own app (`com.ay.briefyou`); move your feeds over with OPML.

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/screenshots-dark.png"><img alt="Brief You screenshots: feeds, reading, a podcast, a video, Triage, AI gist, Filters and Reading stats" src=".github/assets/screenshots.png" width="100%"></picture></p>

## Install

1. Download the APK from the [latest release](../../releases/latest), or add the repository to [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Humorist2601/BriefYou) to get updates as they come.
2. Open it and follow the first-run tour (the AI model is optional and comes later).
3. Needs Android 8.0 or newer on a 64-bit ARM phone. Brief You Nightly (`com.ay.briefyou.nightly`) is the test build; it has its own data and installs next to the stable app.

Updates also download inside the app: the update dialog fetches the new version in the background and then opens Android's installer.

## What it does

**Home.** One calm card shows how many articles are waiting, how old the oldest is and what is new since you last looked, with a greeting that follows the time of day. Groups and feeds sit below in joined cards, with their own colors and icons.

**AI on your phone.** Tap the sparkle in an article for 3 key points and why they matter, get a gist of the newest unread articles in a group, ask questions about what you are reading, or translate an article into your phone's language. It runs Google's Gemma through LiteRT-LM and nothing is sent to a server. See [Setting up the AI](#setting-up-the-ai).

**Triage.** Swipe through a backlog card by card: right to read, left to save, up to open, down to skip. Long-press a card for its summary, undo your last choice, and see how far each group has come.

**Reading.** The page takes its colors from the article's picture. Starred articles keep their pictures and text for offline reading, *Read later* saves any shared link, and an article can be shared as a newspaper front page.

**Listen and watch.** Read articles aloud with speed and a progress ring. Podcasts and videos play under the title in one compact player, with a sleep timer, picture-in-picture and a now-playing pill that stays while you browse.

**Calmer feeds.** One digest notification per sync (a chat bubble per group, with Mark all read and Triage buttons), muted words, watched words that stand out and are never muted, and duplicate stories hidden.

**Widgets and shortcuts.** Four home-screen widgets: *Unread count*, *Headlines* (mark a row read with its check button), *Article card* and *Shortcuts*. Long-press the app icon for Triage, AI gist, Unread or Sync now.

**Your reading.** Reading stats show your week, streaks and top feeds, with a recap of last month (and of last year each January).

**Your data.** One backup file holds your feeds, groups, starred articles, icons, settings and AI instructions, and can also be saved to a folder automatically. Restoring adds everything back on any phone.

Every detail, setting and tip is in [**FEATURES.md**](FEATURES.md).

## Setting up the AI

1. Open **Settings → AI model** and tap **Download** (or **Set up AI** in the first-run tour). A quick check shows whether your phone has the memory and room for it, and warns on mobile data.
2. Gemma 4 E2B (about 2.6 GB) downloads from Hugging Face in the background, with a notification; it carries on if you leave the app and picks up where it stopped if the connection drops.
3. Tap ✨ on any article. The first answer takes a few seconds while the model loads.

Already have the file? **Import** picks a `gemma-4-E2B-it.litertlm` you downloaded yourself.

## About this project

- **A personal project.** Brief You is made by one person for their own use and shared as is. It isn't affiliated with, endorsed by or supported by Read You or its authors, so please don't report Brief You's problems to them; open an issue [here](../../issues) instead.
- **Built with AI.** The code, the design work and this README are written with the help of an AI assistant (Claude, by Anthropic), directed, reviewed and tested by the owner. Expect the occasional mistake, and report what you find.
- **The AI inside the app is separate.** Summaries, gists and Ask come from Gemma running on your phone; nothing is sent to a server.

## Building

Open the project in [Android Studio](https://developer.android.com/studio) and run it, or build from the command line with `./gradlew assembleGithubRelease` (Nightly: `./gradlew assembleGithubNightly`). How the project is organised, built and released is in [HANDOVER.md](HANDOVER.md).

## Credits and license

Brief You is built on [**Read You**](https://github.com/ReadYouApp/ReadYou) by [Ashinch](https://github.com/Ashinch) and its contributors, and keeps its GPL-3.0 licence. All credit for the original app goes to them; if you like Brief You, consider [supporting Read You](https://ash7.io/sponsor). Brief You is now its own app and no longer follows Read You's development.

Free software under the [**GNU GPL 3.0**](LICENSE). Gemma is provided under Google's Gemma terms; Brief You doesn't include the model, you download it yourself. The README's pictures use [Material Symbols](https://github.com/google/material-design-icons) (Apache 2.0) and Google Sans Flex.
