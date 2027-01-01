# Flow AAOS fork: rules and customisations

> Fork-owned file (the parent project does not have it, so parent updates never overwrite it). Sections marked **(shared)** are word for word the same in the Flow and Nuvio forks: change them in both repos in the same change. Everything else is specific to this app. If reality changes, fix this file in the same change.

## 1. What this repo is

The owner's fork of [Flow](https://github.com/A-EDev/Flow), a YouTube client, customised so it is readable and usable on the owner's Polestar 3 running Android Automotive OS (AAOS). It reaches the car only through Google Play **Internal testing**. The sister fork is Nuvio, next to this repo in the Development folder.

| Fork fact | Value |
| --- | --- |
| Parent project (upstream) | https://github.com/A-EDev/Flow, branch `main` (the only parent branch ever synced) |
| Our fork (origin) | https://github.com/metaljay/Flow_AAOS, branch `main` |
| Play application ID (release) | `com.JF_Flow` |
| Code namespace | `io.github.aedev.flow`, the parent's (never confuse it with the application ID) |
| Debug and nightly builds | `com.JF_Flow.debug` and `com.JF_Flow.nightly`: emulator only, never on the car |
| Release facts | `AAOS_RELEASE.md` (module, build variant, version file, last upload) |
| Parent update facts | `AAOS_UPSTREAM_SYNC.md` (last merged parent commit, checks, hotspots) |

## 2. The jobs (shared)

The owner is the only user (Play Internal testing) and every change goes to their car, so the owner has exactly two jobs, both started by pasting a prompt from `README.md`, and both always end in a release:

| Job | Recipe | Ends with |
| --- | --- | --- |
| Update from the parent | `.github/skills/aaos-sync/SKILL.md` | the approval report in `AAOS_UPSTREAM_SYNC.md`, the owner's `approve sync`, then the release stage |
| Improve or fix the app for the car | `.github/skills/aaos-tweak/SKILL.md` | the release stage |

The release stage (`.github/skills/aaos-release/SKILL.md`) and recording the upload (`.github/skills/aaos-uploaded/SKILL.md`) are run by the agent as the last steps of both jobs; the owner never needs to start them. An agent may run the release stage on its own only to finish or retry an interrupted release.

The recipes are plain instructions any AI agent can follow. Claude Code and GitHub Copilot also list them as `/aaos-sync`, `/aaos-tweak`, `/aaos-release` and `/aaos-uploaded`.

## 3. Terminology (shared)

| Term | Meaning |
| --- | --- |
| upstream, parent | The original project this fork follows (section 1). Read-only to us. Only the parent branch named in section 1 is ever synced. |
| origin | The owner's GitHub fork (section 1). |
| `main` | Parent code plus our customisations. The only long-lived branch; always buildable and releasable. |
| sync branch | Temporary `sync/upstream-<date>` branch used to review a parent update before it reaches `main`. Deleted afterwards. |
| customisation | A deliberate change we keep. Each has an ID (C1, C2, ...) in section 7 and a detail block in Part 2. Every customisation must survive every parent update unless the owner decides otherwise. |
| Play version code | The number Play Console requires to rise on every upload. Independent of the parent's version. See `AAOS_RELEASE.md`. |
| release bundle | The signed `.aab` file uploaded to Play. |
| debug build | Emulator-only. Never installed on the car. |

## 4. Golden rules (shared)

1. The only target is the owner's Polestar 3 (AAOS), delivered via Play Internal testing. Android Auto (phone projection) is out of scope; do not add Android Auto metadata.
2. `main` is the only long-lived branch. Parent updates go through a `sync/` branch first (`AAOS_UPSTREAM_SYNC.md`).
3. Never push to the parent. Parent changes flow in one way.
4. Port, don't replay: redo each customisation in the parent's current code instead of cherry-picking old commits.
5. Keep edits to parent-owned files as small as possible (fewer merge conflicts). Fork-only additions go in clearly separate places or files.
6. Every release build raises the version automatically (`AAOS_RELEASE.md`); the parent's version numbers are ignored.
7. Before touching the manifest, the media card, how the app launches, or anything near the screen edges, read `AAOS_CAR_NOTES.md` (facts learned on the real car).
8. If a product decision is unclear (for example removing a customisation), ask the owner instead of guessing.

## 5. Permissions and safety rails (shared)

Agents may edit files, build, run tests, commit, push to `origin/main` once the work is verified, create and delete `sync/` branches, and create, comment on, label and close issues on the fork (`docs/agents/issue-tracker.md`). Agents must **never**:

- force-push or rewrite history on `main`;
- push to the parent or merge anything towards it;
- commit, print, copy or paste `Key.jks`, any keystore, `local.properties` contents or any password;
- delete branches other than `sync/*`;
- change the application ID, namespace or signing setup unless asked;
- say something is "verified" without stating exactly what was run and what was not (compiled / unit-tested / emulator / real car);
- put personal names, usernames, emails or absolute paths into any file, commit message or log.

Commit with small, clear messages (`type(scope): description`). Stage files by name; do not use `git add -A`. If a pull request is ever merged on GitHub, merge it with `gh pr merge --author-email "$(git config user.email)"`: otherwise GitHub stamps the merge commit with the account's main email.

## 6. Talking to the owner (shared)

The owner has no coding experience, copy-pastes messages between chats, and depends on the agent to do and check the work. Therefore:

1. Never tell the owner to run a command unless you give the complete command in a copy-paste code block with every value filled in. No placeholders such as <date> or <file>: look the value up yourself first.
2. Run commands yourself wherever you can. Ask the owner to act only for things only they can do: sign the bundle in Android Studio, upload in Play Console, test on the car, change GitHub settings, or approve a decision.
3. Offer decisions as copy-paste replies, for example: reply `approve sync` or `cancel sync`. One decision at a time.
4. Explain results in plain English. Explain any jargon in one short phrase (for example: "merge means combining the parent's changes with ours").
5. End every task with a report in this order: What I did / What I checked (the exact commands and results) / What I did NOT check / What you need to do next (the exact message to paste, or "nothing").
6. If something fails, stop and say what failed in plain English. Give the owner one message to paste back to you or to another AI assistant. Do not attempt risky fixes.
7. Do not ask the owner to read raw code, diffs or logs; summarise them. Offer the raw output only if asked.

## 7. Customisations (must survive every parent update)

| ID | Customisation | In one line |
| --- | --- | --- |
| C1 | Play identity | Release application ID stays exactly `com.JF_Flow`; namespace stays the parent's. |
| C2 | AAOS manifest | Automotive features, car launcher entry and automotive app descriptor stay; every activity carries `distractionOptimized`. |
| C3 | Camera optional | Both camera features stay `required="false"` so the car can install the app. |
| C4 | Bottom navigation | Navigation stays at the bottom at every window size and on search, tabs spread evenly across the bar, icons 32 dp and labels a step larger; no side rail. |
| C5 | Calm car layout | A few car changes: 3 simple video tiles a row (picture, a two-line title and a small grey views and age line), Nuvio's margins and gaps, no wide list rows mid-feed, bigger player buttons, small floating-tile buttons, a seek bar that is easy to grab. |
| C6 | Display safe area | Touch targets at least 16 dp from the left and right window edges. |
| C7 | Launcher icon | Red YouTube play mark, 48 x 32 dp on the 108 dp grid. |
| C8 | Car media card | The car's home screen card shows Flow's last video or song; `androidx.car.app.launchable` only on two twin services (one on at a time) where the car can redirect to Flow; the first play after a force-stop or update swaps twins so the card reconnects; Play on the card opens Flow where the car allows it. |
| C9 | Bundle packaging | ABI-split workaround for bundle tasks stays. |
| C10 | Fork docs | README, AGENTS fork block, agent entry points, recipes, agent-skill docs and `AAOS_*.md` files stay. |
| C11 | Whole-app size scale | Everything in the app is drawn 1.5 times larger for the car touchscreen; the other changes above only reshape or resize particular parts. |
| C12 | Pause video on leaving the screen | On the car a video (including a Short) pauses when Flow leaves the screen, whatever the Background play setting says, and there is no Play in background button; Flow Music keeps playing. |
| C13 | One-command Play release | `scripts/aaos/release.sh` tests, signs (upload key from the Mac's Keychain), uploads and releases to Internal testing only; the owner can still sign by hand in Android Studio. |

C4, C5, C6 and C11 are the look of the app (C12 is one hook in the player's lifecycle policy). They are written as two fork-only files, `utils/CarDisplay.kt` (is this a car, and the one size scale) and `ui/utils/CarLayout.kt` (every car-only size and rule), plus one-line hooks in the parent's files, each tagged `// AAOS C4`, `// AAOS C5`, `// AAOS C6` or `// AAOS C11`. `git grep -n "// AAOS C"` lists every hook. Off the car (phones, unit tests) each hook hands back the parent's own value, so the parent's tests run unchanged. Do not enlarge controls by hand outside `CarLayout.kt`: the scale already does it, and doing both made the app cramped (redone 2026-11-16). The few hand-sized exceptions (bottom tab icons, player buttons, tile text) are listed under C4 and C5.

Each one has a detail block in Part 2: what and why, where it lives, how to redo it after a parent update, and how to check it.

## 8. Deliberately NOT customised

- **Video quality defaults**: Flow's own defaults apply (1080p Wi-Fi, 480p cellular) and users can change them in settings. An earlier "maximum resolution" default was removed because the Polestar 3 display cannot show it. Never raise the defaults and never overwrite a saved user choice (`data/local/PlayerPreferences.kt`; stream selection stays bounded by the streams actually available).
- **Target SDK and architecture**: follow the parent (currently target SDK 36). The old SDK 35 downgrade is not a requirement.
- **Media3 player wiring**: do not change it as part of display-size work.

## 9. README contract (shared)

`README.md` is written for the owner, a person with no coding experience. Every merge or refresh keeps these sections, in this order:

1. Banner: `🚗 Android Automotive OS (AAOS) Fork`, the app's logo and name, and links to the parent project and the license.
2. **What this is**: an AAOS fork of the parent app for the owner's Polestar 3, not Android Auto.
3. **What's different in the car**: an accurate plain-English summary, one row per customisation, each linking to its Part 2 block in `AAOS_FORK.md`.
4. **Getting it on the car**: Google Play Internal testing only; no public downloads.
5. **What do you want to do?**: the two jobs in section 2, each with a copy-paste prompt and what happens next; the release both end with; and help for when something goes wrong.
6. **Behind the scenes**: which file holds what, for the curious.
7. **License**.

Keep code, file paths and jargon out of sections 1 to 5 apart from the prompts. Only use screenshots of this fork that exist and are accurate. On a README conflict in a parent update, keep ours (the parent's README describes the parent app).

## 10. Keeping these docs current (shared)

- **After every verified change**: record what was done and checked in the session log (below); if a customisation was added, changed or removed, update section 7, its Part 2 block, the hotspot table in `AAOS_UPSTREAM_SYNC.md` and, if the owner would notice it, the README summary; after a confirmed upload, update "Last uploaded to Play" in `AAOS_RELEASE.md`. The recipes make these updates.
- **One home per fact.** Rules and customisations live here; release facts and steps in `AAOS_RELEASE.md`; parent-update steps and the approval report in `AAOS_UPSTREAM_SYNC.md`; car facts in `AAOS_CAR_NOTES.md`; history in the session log. Other files link to these instead of repeating them.
- **Both repos together.** Flow and Nuvio share the same car and the same doc skeleton. Car facts go into `AAOS_CAR_NOTES.md` in **both** repos in the same change (the file is identical in both). A change to a **(shared)** section, the README layout or a recipe is made in both repos too.
- **Session log.** History lives in the owner's private session log on the Mac (`handover/SESSION-LOG.md`, excluded from git; entries before 2026-10-12 are in `handover/archive/`). Agents that have it record their work there; agents without it report the same details in the chat instead. Never commit it. A release-preparation record is at most three lines.
- **No contradictions, no stale text.** When a number or a rule changes, search `README.md`, `AGENTS.md`, the recipes and every `AAOS_*.md` file for the old wording and update every mention. Delete obsolete text rather than adding a correction next to it.

## 11. Environment notes

Shared (both repos):

- Builds run on the owner's Mac with Android Studio. Both repos sit side by side in the owner's code folder (outside iCloud), with the `Play Console` folder beside them (outside git): the release key `Key.jks`, the signed bundles (one folder per app) and the store artwork.
- Emulator used for checks: `Automotive_Large_Portrait` (1280 x 1606). It does not prove Polestar 3 behaviour. If `adb` or the emulator is unavailable, say so; never claim device verification from a compile.
- If tests fail with "Unsupported class file major version 71", the default Java is too new: rerun with Android Studio's bundled Java (`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` in front). It is an environment problem, not real failures.

Flow only:

- `AGENTS.md` below the fork block holds the parent's own coding rules (Material 3, no "AI slop" UI, performance, file structure). Follow them too.
- `graphify` (mentioned in those rules) may not be installed; if it is missing, say so and carry on.

---

# Part 2: Customisation details

Each block uses the same four headings. **After a parent update** is what the sync recipe must do to keep the customisation working in the parent's new code; **Check** is how to prove it.

### C1. Play identity

- **What and why:** the car installs Flow from our existing Play listing, which only accepts updates carrying the application ID `com.JF_Flow`. The code namespace stays the parent's `io.github.aedev.flow`.
- **Where:** `app/build.gradle.kts` (`applicationId`, version code and name).
- **After a parent update:** keep our application ID and version numbers on any conflict. Component names follow the namespace; runtime package lookups use the application ID. Do not conflate them when porting code.
- **Check:** the merged **release** manifest shows `com.JF_Flow` (debug and nightly suffixes are expected on other variants).

### C2. AAOS manifest

- **What and why:** lets the car recognise Flow as a car app, list it in the car's app grid and run its screens under the car's driving rules.
- **Where:** `app/src/github/AndroidManifest.xml` (the Discord login activity's `distractionOptimized` line); `app/src/main/AndroidManifest.xml` (automotive feature declarations, car launcher entry, MediaBrowser metadata, `distractionOptimized="true"` on every activity and activity alias, and the explanatory `KEEP` note); `app/src/main/res/xml/automotive_app_desc.xml`.
- **After a parent update:** keep every AAOS entry and the `KEEP` note. **Rule (owner, 2026-11-16): every activity and activity alias in our manifest files (`app/src/main/` and `app/src/github/`) carries the `distractionOptimized` metadata, launcher or not.** Give any activity or alias the parent adds the same line. Activities that libraries add by themselves (Media3's Bluetooth check, Glance's two invisible widget helpers) are not in our files and are left alone.
- **Check:** in the merged release manifest the automotive feature is optional, the automotive app descriptor and car launcher entry are present, and the only activities without `distractionOptimized` are the three library ones named above.

### C3. Camera optional

- **What and why:** QR sync may ask for the camera, but a camera must not be a Play requirement, otherwise the car cannot install the app.
- **Where:** `app/src/main/AndroidManifest.xml`: `android.hardware.camera` and `android.hardware.camera.any` with `android:required="false"`.
- **After a parent update:** keep both optional, including on any camera feature the parent adds.
- **Check:** merged release manifest.

### C4. Bottom navigation at every window size

- **What and why:** the car window is wide, and the parent switches to a side rail on wide screens. On the car we keep Home, Shorts, Music, Subscriptions and Library at the bottom, at the parent's own bar height. The tab icons are 32 dp (parent 24, the More item too) and the label one typography step larger (`labelLarge`), so they fill the bar; both numbers are in `CarLayout`. The tabs share the bar's full width equally (the parent groups them in the centre on wide windows) and stop short of the window edges (C6). The overflow destination still works when more tabs are enabled than fit. The Search tab keeps the bar too (the parent hides it there).
- **Where:** hooks tagged `// AAOS C4` in `ui/components/layout/navigation/FlowNavigationChrome.kt` (no rail), `FlowNavigationBar.kt` (equal spread, edge insets, icon size, label style) and `ui/NavigationDestinations.kt` (`showsNavigationBar`, with the parent's `onSearch` flag; the side rail is switched off in `flowUsesNavigationRail`, v3.0.5 also gives landscape phones a rail); the same tag marks the 56 dp touch and 32 dp icon on the top bars' icon buttons in `ui/components/layout/topbar/FlowTopBar.kt` (back arrow), `FlowTopBarActions.kt` (Notifications, Settings, overflow), `ui/components/profiles/ProfileSwitchSheet.kt` (the v3.0.5 profile button, 56 dp touch; its avatar is already 32 dp), `ui/components/search/SearchTopBar.kt` and Home's search in `ui/screens/home/HomeScreen.kt` (see C5).
- **After a parent update:** the parent's adaptive side rail must not come back on the car; re-apply the tagged hooks to the parent's new navigation code. The parent's navigation tests stay as the parent wrote them.
- **Check:** emulator: navigation at the bottom on every screen including search results; tabs evenly spread with none touching a window edge.

### C5. Calm car layout

- **What and why:** the car screen should look calm and uncluttered, like youtube.com: the parent's own type, bars, buttons and spacing, enlarged only by the C11 scale. An earlier version also enlarged text and controls by hand; with the scale on top that made every screen cramped, so those hand sizes were removed (2026-11-16). The few car changes that remain:
  - **Video tiles (Nuvio-style, 2026-11-18):** 3 a row (`CarLayout.FEED_COLUMNS`; set it to 4 to try four, nothing else changes) with a 200 dp minimum tile width, so a narrower window drops a column instead of shrinking tiles. A tile is a thumbnail, a title of up to two lines (`titleSmall` at 12 sp, 18 px on screen), and one small grey line of views and upload age (the parent's detail line without the channel name, `bodySmall` at 10.5 sp, 16 px); no channel picture, no three-dot button (a long press on the tile opens the same menu); the duration badge and watched bar stay on the picture. The gap under the thumbnail is 8 dp (parent 12). Text and spacing match YouTube for cars' 3-a-row grid (2026-12-06): thumbnails start 16 dp (24 px) from the window edge, the closest the C6 rule allows (`CarLayout.feedMargin`; YouTube's is 21 px), and sit 15 dp (22 px) apart, from a card inset of 7.5 dp (`CarLayout.cardInset`, parent 12) that every card and row shares, so each thumbnail is about 396 × 223 px. On the car a tile is tapped on its picture and text, not on the inset around them (`CarLayout.tileTapInsideInset`, C6), so the first column's tap area also starts 24 px in; full-width rows in these grids (list-view videos, playlist rows, the Continue Watching header) are drawn in by one inset before their tap area for the same reason (`CarLayout.rowTapInset`). The grid sizes are shared, so Subscriptions, Channel, Categories, Library, the list under the player and the Shorts grids get the same margin and gap. A run of videos that does not fill a row stays tiles on the car (`partialRows` is empty); the parent turns it into wide list rows. Continue Watching tiles on Home are the same width as the feed's tiles. The wide rows in search results are the parent's.
  - **Floating video tile:** its play and close buttons use the parent's compact (phone) sizes instead of the wide-window ones.
  - **Button standard (2026-11-18), shared with Nuvio's car build:** before the 1.5 scale, play/pause is 103 dp (about 154 px) with the icon filling the button (parent 62 and 54), track skip 84 dp (about 126 px) with an 80 dp icon (parent 48 and 36), and every other icon button is 56 dp (84 px) with a 32 dp icon (parent 40 and 24). The 56 and 32 pair covers the player's top row (the minimise chevron is a thin glyph, so its icon box is 48 dp, `CarLayout.collapseIconSize`), its bottom-row icon buttons (comments, fullscreen), the lock-mode unlock button, and the top bar's back arrow, Notifications, Settings, overflow and Home's search, plus the search bar's back, voice, filter and layout buttons and the Channel page's layout and share buttons (`CarLayout.iconButtonModifier` and `iconSize` for the top bars, `overlayButtonSize` and `overlayIconSize` for the player; the same values). Each size is a tagged `CarLayout` hook on the parent's constant or on the button's size modifier; nothing app-wide (no minimum touch size, no theme value) changes. Chips, list and settings rows, primary buttons, Home tiles, the bottom bar, the Home profile avatar and the other screens' own action buttons keep the parent's size. Flow Music's full-screen play and skip are a weighted row of wide 68 dp pills with inline icon sizes, not round buttons, so matching the standard would mean reshaping that screen; they were left as they are.
  - **Seek bar:** easier to grab under the video: a 40 dp touch strip (60 px on screen, YouTube for cars' is 60; parent 14), track 7 dp at rest and 12 dp while dragging (parent 5 and 10). It works like YouTube (owner, 2026-12-07): while a video plays with the controls hidden, the line under the video is a plain red progress line on the video's bottom edge with no dot, and a tap on it brings up the controls like a tap anywhere on the video instead of seeking (`CarLayout.seekStripTouchable`, passed as the parent's `interactive` flag in `PlayerIdleProgressStrip.kt`). With the controls up, the bar to drag runs its line through the middle of the strip, as in YouTube for cars, so a finger that lands a little below the line still grabs it (`seekLineAtStripBottom`; the parent puts the whole strip above the line), and a solid red dot about 17 dp across sits on it at rest (`seekThumbAtRest`, `seekThumbRestScale`, `seekThumbFill`; the parent shows its dot only while touched). Under a finger the dot grows to about 22 dp with a soft ring (`seekThumbActiveScale`, `seekThumbHaloAlpha`). The unplayed part of the line is the player's see-through white (`seekTrackOverVideo`), because the theme's grey is dark in day mode and vanished over dark video. Shorts keep their bar draggable with no dot at rest, and the lock-mode bar is a plain line like the one with the controls hidden. The full-screen seek bar is the parent's.
- **Where:** every size and rule is in `ui/utils/CarLayout.kt`. Hooks tagged `// AAOS C5` in `ui/components/FeedGridLayout.kt`, `shared/FeedGridPlan.kt`, `shared/card/MediaVideoCard.kt` (card inset), `shared/card/VideoCardStacked.kt`, `ui/screens/home/HomeFeedGrid.kt`, `videoplayer/MiniPlayerControls.kt`, `videoplayer/controls/PlayerTransportControls.kt`, `PlayerControlsOverlay.kt`, `PlayerBottomBar.kt`, `PlayerLockedControls.kt`, `VideoPlayerTopBar.kt` (minimise chevron), `videoplayer/controls/PlayerSeekbarRow.kt`, `shared/MediaSeekBar.kt`, `shared/MediaSeekBarEdgeAligned.kt`, `shared/MediaSeekTrackDrawing.kt`, `videoplayer/controls/PlayerIdleProgressStrip.kt`, `PlayerTopBarMetrics.kt` (the top row's button size) and `ui/screens/channel/ChannelScreen.kt` (layout and share buttons, tagged C4 like the top bars). `CarLayoutTest.kt` checks the tiles per row and that every helper hands back the parent's value off the car.
- **After a parent update:** re-apply the tagged hooks; change sizes only in `CarLayout.kt`. If something looks cramped or wrong on the emulator, add one hook for it rather than resizing by hand in the parent's file.
- **Check:** emulator (1280 px wide): 3 video tiles a row on Home with two-line titles and one grey views and age line, the first thumbnail and its tap area 24 px from the screen edge, about 22 px between thumbnails, thumbnails about 396 px wide, titles about 18 px and the views and age line about 16 px, a short last run still tiles; a long press on a tile opens its menu; the player's play button is about 154 px across with a glyph about 88 px tall, skip about 126 px with a glyph about 60 px, and the top row, bottom-row icon buttons, top-bar icons and back arrows 84 px with 48 px glyphs, and each still works; with the controls hidden the line under a playing video sits on the video's bottom edge (about y 786–795) with no dot, and a tap on it brings up the controls without moving the video; with the controls up the line is mid-strip (about 30 px above the video's bottom edge) with a red dot about 30 px across, dragging the dot moves the video and the dot grows to about 38 px; Shorts show no dot until touched; `CarLayoutTest` passes. (In the player a plain `adb input tap` is not always seen as a tap; use `input swipe x y x y 100`.)

### C6. Display safe area

- **What and why:** the Polestar 3 screen's rounded corners and bezel cover the outer edge of the app window (`AAOS_CAR_NOTES.md`). Every touch target sits at least 16 dp from the left and right window edges. The parent's bars pad their buttons 4 dp from the edge, so on the car the shared top bar, the search bar, the bottom tabs and the video player's top row of buttons each get 12 dp more (`CarLayout.EdgeInset`), which also lines them up with the feed's thumbnails. The seek bar under the in-page video has no padding of its own (the parent runs it edge to edge), so on the car it keeps at least 16 dp from each side (`CarLayout.seekbarEdgePadding`, `EdgeClearance`); a larger padding picked in the player settings still wins. The full-screen player already sits further in. The settings cog was only partly tappable at 4 dp (owner report 2026-10-05). These sizes are before the C11 scale.
- **Where:** `ui/utils/CarLayout.kt` (`EdgeInset`, `EdgeClearance`, `edgeInsets`, `edgePadding`, `seekbarEdgePadding`). Hooks tagged `// AAOS C6` in `ui/components/layout/topbar/FlowTopBar.kt`, `ui/components/search/SearchTopBar.kt`, `videoplayer/controls/PlayerControlsOverlay.kt`, `shared/card/VideoCardStacked.kt` (tiles tapped inside their inset), `shared/card/VideoCardRow.kt`, `ui/components/PlaylistCard.kt` and `ui/components/home/ContinueWatchingShelf.kt` (rows drawn in before their tap area) and `ui/components/videoplayer/DraggablePlayerLayout.kt` (the floating mini player rests at the grid margin, 16 dp, instead of 8 dp; 2026-12-17); the bottom tabs' inset is the C4 hook in `FlowNavigationBar.kt`.
- **After a parent update:** re-apply the tagged hooks; check new or moved top bars, side buttons and player controls against the rule.
- **Check:** emulator screenshot (1280 px wide): the Home logo starts about 28 px from the left edge and the profile button ends about 36 px from the right; the search bar's back button and the player's minimise arrow sit the same distance in; the seek bar under the in-page video runs from x 24 to x 1256, with or without the controls showing.

### C7. Launcher icon

- **What and why:** the owner wants the traditional red rounded YouTube play mark with a white triangle, the same visual size as Nuvio's icon. It uses the official mark's curves and triangle proportions, scaled by 0.706 to 48 x 32 dp on the 108 dp viewport.
- **Where:** `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_launcher_dynamic_foreground.xml`, theme colours. Adaptive and dynamic assets stay consistent.
- **After a parent update:** keep ours.
- **Check:** emulator app grid: one red Flow icon, about the size of Nuvio's.

### C8. Car media card

- **What and why:** the car's home screen card (bottom left) shows what Flow is playing, with title, channel and picture. AAOS only treats an app as a media source if it exposes a `MediaBrowserService`, and the card reads the session that service hands out. Flow plays videos and music in two separate sessions, so one session mirrors whichever played last and forwards the car's controls to that player. The last item (kind, title, channel or artist, artwork, position, duration) is saved and restored as paused (never `STATE_NONE`, which hides the card). The card only shows artwork from a local `content://` address, so a provider serves the saved picture. Pressing play with Flow closed or off screen: music resumes its saved queue through the parent's `Media3MusicService.onPlaybackResumption`; a video does not play off screen: Play opens Flow first where the car allows it, and otherwise changes nothing (see "Play opens Flow" below). A video plays from the card only while Flow is on screen (`ProcessLifecycleOwner` at least STARTED) and then through `EnhancedPlayerManager.play()`, never the raw player, which used to resume a parked video with sound only (2026-12-19; decision in fork-only `service/FlowCarMediaPolicy.kt` `playAction`, tested in `FlowCarMediaPolicyTest`).
- **Refill after a restart (2026-11-17, worked on the car in Flow 47):** without `androidx.car.app.launchable` the card stays blank after a full car restart; with it alone the Polestar's app icon opened the car's media screen instead of Flow (`AAOS_CAR_NOTES.md`). So there are three media services and exactly one is on. `FlowCarLaunchableMediaService` and its identical twin `FlowCarLaunchableMediaServiceB` (both switched off in the manifest) carry `launchable` and `androidx.car.app.media.CalMediaActivityComponent` = `${applicationId}/io.github.aedev.flow.MainActivity`, which makes the car's media app open Flow instead of its own screen. At start-up `FlowCarMediaServices.apply` keeps whichever twin is on (twin A on a first install) and the plain `FlowCarMediaBrowserService` off, only when the car reports `android.software.car.templates_host.media`; without the feature both twins stay off and the plain service stays default. The session names the twin that is on. **Never** put `launchable` on the always-on service.
- **Card after a force-stop or update (2026-11-18, new, tried on the emulator only):** a force-stop or update kills the launcher's link to Flow's media service, and Google's `CarMediaService` only rebuilds it when the media *source* changes, which for one app means a playing session naming a *different, switched-on* media service in the extras `android.media.session.BROWSE_SERVICE`. Hence the twins: `FlowCarMediaBrowserService.onGetRoot` calls `FlowCarMediaServices.onRootClient`, which sets a process-wide flag only when the client is the home-screen app (the default HOME package, or any client offering a HOME activity), never Flow itself and never anything else: not a phone's `com.android.bluetooth` (2026-12-19: it used to count, so the switch was probably skipped on the car), and not `com.android.car.media`, which binds when the car's app icon opens Flow through it while the launcher's card link can still be dead (Nuvio counts it; Flow does not); `onRootClient` also keeps the last 6 clients with times in the `flow_car_media_card` preferences; `FlowCarMediaSession.onPlayerUpdate` calls `relinkBeforeFirstActive` just before the first time this process publishes a playing or buffering state; if the car has not linked, `FlowCarMediaServices.relinkIfNeeded` switches on the other twin, the session extras are renamed to it (and an already active session is toggled), then the old twin is switched off. `relinkIfNeeded` saves its outcome ("ran", or skipped with the reason) in the same preferences and `restoreIfEmpty` saves when it refilled the card; `FlowCarMediaSession.statusText` turns all that into a read-only "Car media card" block at the end of Settings, About, shown only when the device reports `FEATURE_AUTOMOTIVE` (an English diagnostic to photograph in the car; it sends nothing; marked `// AAOS` in `AboutScreen.kt`, with its title in `aaos_car_media_strings.xml`). Once per process, never at start-up (the car may be binding then). After a car restart the car binds whichever twin was last used, so the refill keeps working. A needless swap (Flow plays while another app owns the card, or the launcher's link was in fact alive) is harmless. To undo it, ship a build that resets all **three** services to `COMPONENT_ENABLED_STATE_DEFAULT` (twins and plain; the switched state survives updates), with the manifest's two twins staying `enabled="false"`.
- **Where:** `service/FlowCarMediaSession.kt` (observes `GlobalPlayerState.currentVideo`, `EnhancedPlayerManager.playerState`, `EnhancedMusicPlayerManager.currentTrack` and `playerState`); `service/FlowCarMediaBrowserService.kt` and its launchable twins `FlowCarLaunchableMediaService` and `FlowCarLaunchableMediaServiceB` in `service/FlowCarLaunchableMediaService.kt` (with the `FlowCarMediaServices` switch and swap), all three declared **before** `Media3MusicService` in `app/src/main/AndroidManifest.xml` with the `android.media.browse.MediaBrowserService` intent filter so the car picks it; `service/FlowCarMediaArtworkProvider.kt` (authority `com.JF_Flow.carmediaart`, and the picture download and address helpers); `res/drawable/ic_car_forward_30.xml`; one `FlowCarMediaSession.startObserving` call in `FlowApplication.onCreate`; texts in `res/values/aaos_car_media_strings.xml`; saved state in shared preferences `flow_car_media_card` and `files/car_media_card_artwork.png`, declared as device-wide in the parent's `store_inventory.tsv` and `BackupRulesTest` test lists.
- **Bottom strip text and probes (2026-12-19, new, emulator only):** the car's small bottom strip showed Flow's picture and play button but no text. The cause cannot be read from code (a title was already sent), so one build tries the likely fixes and probes (`AAOS_CAR_NOTES.md`, "Bottom media strip"). `publishMetadata` never publishes a blank title (the last saved title, else the app name), always fills ARTIST, DISPLAY_SUBTITLE and ALBUM (channel, else the app name) and publishes a one-item queue with the active queue item id; `restoreIfEmpty` goes through the same code. The "Car media card" block in Settings, About now also lists what is being sent (title's first 40 characters, subtitle yes/no, picture file/bitmap/none, state, queue yes/no), the last 6 transport commands with the sending package (`MediaSession.getCurrentControllerInfo()`), when Flow last left the screen and what it did, and the last play from the car while off screen with its result. All in fork-only `service/FlowCarMediaProbes.kt` (it now also builds the block's existing lines; `FlowCarMediaSession.statusText` delegates to it), stored in `flow_car_media_card`, sent nowhere; one tagged `// AAOS C8` line in `MainActivity.handleBackgroundPlaybackOnStop` records leaving.
- **No Stop button for the strip (2026-12-20, Flow 57):** on the car (56) the bottom strip showed only a picture and two buttons, no text, for every source including the car's radio (Volvo's design; `AAOS_CAR_NOTES.md`, "Bottom media strip"), and with Stop listed its second button was Stop. `FlowCarMediaPolicy.carActions` now builds the list without `ACTION_STOP` (songs keep previous and next, videos play/pause and seek), so a song should get Next there. `onStop` still runs when the car sends Stop on switching apps. The "Sending now" line in the status block also names the buttons listed (`FlowCarMediaPolicy.buttonNames`). Tests in `FlowCarMediaPolicyTest`.
- **A forward 30 s button for videos (2027-01-01, emulator only, not yet seen on the car):** for a video (never a song) the session offers one custom action of its own, `io.github.aedev.flow.car.SKIP_FORWARD_30` with the icon `res/drawable/ic_car_forward_30.xml` (the standard buttons are unchanged, so a song keeps previous and next). It moves the loaded video 30 s on and never starts it: off screen the player is paused first, and the jump stops 1 s short of the end, because reaching the end would start the next video. For a video the player has not loaded it does what Play does; a press while a song plays, or with nothing saved, is ignored. "Sending now" in the About block lists the extra button, and "Last commands" records it as `forward 30 s`.
- **Play opens Flow (2027-01-01, emulator only, not yet seen on the car):** the card only ever shows the item and its buttons: no prompt and no other text. When Play (or forward 30 s) arrives for something that cannot play where it is (a video with Flow off screen or not loaded, nothing saved, or a failed music resume), Flow opens itself and then plays, if it is on screen or holds "Display over other apps" (`Settings.canDrawOverlays`); otherwise nothing changes, neither metadata nor playback state. Android refuses a background app's `startActivity` without that permission and throws nothing. The launch intent carries `open_video_player` while the process still has the video, else the saved `video_id` (both handled by the parent's `ui/IncomingIntents.kt`); with `open_video_player` the play waits for `ON_START`, at most 5 s. Settings, About, Car media card says whether it is allowed and which screen of the car grants it (the app's own page, else the general one), and has a row, "Let Play on the card open Flow", that opens that screen. Whether the Polestar offers the switch is not yet known. **No media error is sent (2027-01-01, after Flow 58):** an error with a button made the car's home card read "Log in to Flow" (`AAOS_CAR_NOTES.md`). Never send an error that carries a button unless the user really must sign in. The same permission would let the parent's picture-in-picture button, on a device without picture-in-picture, open its floating video player over other screens; on the car that is blocked (C12).
- **Car readout:** nobody can read logs off the car, so Settings, About, Device Info starts with a "Car media support" group on the car only: whether the car reports the features `templates_host.media` and `templates_host`, and which apps (with version) are its home screen and its media screen. It only reads and displays. Fork-only `utils/CarReadout.kt`, hooked by one line tagged `// AAOS C8` in the parent's `utils/DeviceDetails.kt`.
- **After a parent update:** if the parent renames the observed players or states, re-point the observers; keep the service order in the manifest, all three service entries and their meta-data, the `onGetRoot` → `onRootClient` line, the marked "Car media card" group (status text, `// AAOS C8` row and re-read on resume) in `ui/screens/settings/about/AboutScreen.kt`, the `relinkBeforeFirstActive` call in `onPlayerUpdate`, the `startObserving` call (it also runs the switch) and the tagged readout line, the `playAction` and `skipAction` decisions and `openApp` (its extras must still be what `ui/IncomingIntents.kt` reads), the never-blank card text, the queue and the probe calls (`FlowCarMediaPolicy`, `FlowCarMediaProbes`). Keep the custom action in `publishPlaybackState`, `onCustomAction` in the session callback and the drawable `ic_car_forward_30`.
- **Check:** follow "Testing like the car" in `AAOS_CAR_NOTES.md`: open Flow from the app grid (the emulator lists Flow twice; both entries must open Flow, never the car's media screen), play something, check the card, restart the emulator (`emu kill`, then a cold start), check the card shows the last item before opening Flow, then tap the card and both entries; then `am force-stop` the app, open it, play, go home: the card must show the item (blank before the twins), and the enabled twin must have changed. Repeat after `adb install -r`. `FlowCarMediaServicesTest` and `FlowCarMediaPolicyTest` pass. With Flow off screen and `appops set --user <user> <package> SYSTEM_ALERT_WINDOW default`, press play on the card for a video: `dumpsys media_session` shows the same title, subtitle and `PAUSED` state before and after, Flow stays in the background and the About block says "not allowed to open the app, nothing changed". With `allow`, play brings Flow to the front on that video and it plays, both with the process alive and after an emulator restart. A video also lists the custom action `SKIP_FORWARD_30` (actions 1798), and using it moves the position 30 s without playing; a song has none (actions 1846).

### C9. Bundle packaging

- **What and why:** with ABI splits on, App Bundle builds fail (AGP "multiple shrunk-resource" error). The workaround turns the splits off for bundle tasks only; APK builds keep their per-ABI and universal outputs, and Play delivers the right ABI from the bundle anyway.
- **Where:** `app/build.gradle.kts`.
- **After a parent update:** keep it; re-test before removing.
- **Check:** `./gradlew :app:bundleGithubRelease` passes.

### C10. Fork docs

- **What and why:** these files are the memory that survives between agent chats and the owner's only way to steer agents.
- **Where:** `README.md` (contract in section 9); the fork block at the top of `AGENTS.md`; `CLAUDE.md`, `GEMINI.md`; `.claude/skills` (a link to `.github/skills`); `.github/skills/aaos-*`; `docs/agents/`, plus `CONTEXT.md` and `docs/adr/` once they exist; every `AAOS_*.md` file.
- **After a parent update:** keep ours; in `AGENTS.md` keep our block at the top and take the parent's text below it. The parent's `.gitignore` ignores `.claude/` and `claude.md`; these are tracked anyway, never delete them.
- **Check:** the files exist and the README banner is intact.

### C11. Whole-app size scale

- **Touch floor (2026-12-18):** `FlowTheme` also gives every Material button, chip, switch and checkbox a 56 dp minimum tap area on the car (`CarLayout.minTouchTarget` into `LocalMinimumInteractiveComponentSize`, `// AAOS C11`), so screens that arrive with a parent update are no smaller than the top bars. Only the tap area grows, not the drawn size.

- **What and why:** Flow's buttons were hard to tap in the car (owner report 2026-11-02). Google's car guidance asks for touch targets of at least 76 x 76 dp (64 x 64 dp for parked video apps), 24 dp margins and 24 dp text; it is guidance only, as the app is never sent for review. One setting makes every screen 1.5 times larger on the car, including new parent screens, instead of resizing each control. It is the only thing that enlarges the whole app; the few controls sized by hand are listed in C4 and C5. The dp numbers elsewhere in this file are before this scale, so 16 dp draws at 24. The same file records whether the app is on a car at all (`CarDisplay.isCar`), which every C4, C5 and C6 hook reads; off the car there is no scale.
- **Where:** `utils/CarDisplay.kt` (the 1.5 lives here); one `applyOverrideConfiguration` call tagged `// AAOS C11` in `MainActivity.attachBaseContext` and the same call in `LockScreenPlayerActivity.attachBaseContext` (added 2026-12-17).
- **After a parent update:** keep the `MainActivity` call. If the parent adds another user-facing activity, give it the same call.
- **Check:** emulator: Home, search, video player, Music and Settings are larger than the parent's with nothing cut off, and three video tiles a row become four only because of C5.

### C12. Pause video on leaving the screen

- **What and why:** the parent keeps a video playing when you leave the app if its *Background play* setting is on, and ships it on. On the car that means a video keeps playing, with no picture, after you open another app (owner report 2026-11-18). Nuvio's fork pauses video whenever the app leaves the screen, so Flow now does too. The setting is ignored on the car; since 2026-12-19 that includes a video started with the parent's explicit *Play in background* option (the owner heard video sound carry on after leaving), so that button is hidden on the car and Shorts pause too; Flow Music still keeps playing (a separate player, like a radio app; the owner's choice). Off the car nothing changes. Since v3.0.5 the parent also starts picture-in-picture by itself when you leave a video (setting on by default); on the car that is off too (2026-12-17).
- **Where:** `player/BackgroundPlaybackPolicy.kt` `shouldKeepPlaybackInBackground` and `shouldEnterAutoPip`: an `isCar` parameter (default `CarDisplay.isCar`) and one tagged line in each, all `// AAOS C12`. The pause rule's two callers are in `MainActivity` (`handleBackgroundPlaybackOnStop`, `onDestroy`); the picture-in-picture rule (`shouldEnterAutoPip`) is called from `MainActivity.onUserLeaveHint` and `ui/screens/player/effects/PipModeHandler.kt`. Shorts' own picture-in-picture (`shortsPipEnabled`) is blocked on the car by `CarLayout.shortsPipAllowed` (one tagged line in `MainActivity`, added 2026-12-18, closes OI-11); the "Lock-screen player" setting is hidden on the car (`PlaybackSections.kt`, `// AAOS C12`). `shouldKeepPlaybackInBackground` now returns false on the car even for the explicit flag (`!isCar`, tagged); the "Play in background" button is skipped on the car in `ui/components/videoplayer/info/VideoActionRow.kt` (both the normal and the device-file action rows, `// AAOS C12`); `MainActivity.onStop` pauses Shorts on the car whatever the Shorts background setting says (`// AAOS C12`). The strip's play button cannot start a video off screen (C8). The parent's floating video player (its stand-in for picture-in-picture, which needs "Display over other apps", the permission C8 asks the owner to switch on) never opens on the car: one tagged line in `player/PictureInPictureHelper.kt` `requestPlayerPipMode` (2027-01-01), so the picture-in-picture button does nothing there unless the car has real picture-in-picture. Tests are in the fork-only `CarLayoutTest.kt`, so the parent's `BackgroundPlaybackPolicyTest.kt` is untouched.
- **After a parent update:** re-apply the two tagged lines to the parent's new `shouldKeepPlaybackInBackground` and the tagged line in `requestPlayerPipMode`; if the parent adds another place that keeps video alive in the background (or another "Play in background" button), give it the same rule.
- **Check:** emulator: play a video, press Home: `dumpsys media_session` shows Flow paused and the Flow log shows `handleBackgroundPlaybackOnStop pause` even with Background play on; the video page has no Play in background button; a video in the floating mini player and a Short pause on Home too; play a song in Flow Music, press Home: it keeps playing. `CarLayoutTest` passes.

### C13. One-command Play release

- **What and why:** a release took five hand-offs (build, owner signs in Android Studio, file the bundle, owner uploads in Play Console, owner confirms). On the owner's go, `scripts/aaos/release.sh` now does all of it: lint and unit tests, a bundle signed with the upload key read from the login Keychain (service `flow-release`), upload and release to Internal testing, then files the bundle and mapping in the Play Console folder and makes the local tag `play-<code>`. Only Internal testing is ever written (`ALLOWED_TRACKS` in `play-upload.mjs`), a used version code is refused, and any failure discards the draft. The owner stores the key details once with `scripts/aaos/setup-release.sh` and puts the Play service-account key at `~/.config/claude-car-play/key.json` (shared with the car app). The agent never reads, prints, types or moves any of these. The Android Studio route stays as the fallback.
- **Where:** fork-only folder `scripts/aaos/` (`release.sh`, `play-upload.mjs`, `setup-release.sh`, `test/play-upload.test.mjs`; the parent owns `scripts/neuro/` and `scripts/profiles/`), and one block at the very end of `app/build.gradle.kts` tagged `// AAOS C13`. The block only does anything when `AAOS_KEYCHAIN_SIGNING=1` (set by `release.sh` for the bundle step) and all four Keychain items exist; it adds a signing config `aaosUpload` on the `release` build type. The parent's own signing code and the `nightly` build type are untouched.
- **After a parent update:** keep `scripts/aaos/` and the end block of `app/build.gradle.kts`. If the parent changes the bundle task name, the output path or the build flavours, update `release.sh` to match.
- **Check:** `node --test scripts/aaos/test/`; `./gradlew ktlintCheck`; `:app:bundleGithubRelease` without the switch still prints "Building UNSIGNED"; `scripts/aaos/release.sh --check` signs in to Play and lists the tracks.


### 2026-12-18 additions to C4, C5 and C6 (car sizing of the v3.0.5 screens)

- **C4:** `iconButtonModifier()` plus `iconSize(24.dp)` added to the Music tab search, Subscriptions buttons, Notifications, Music search back/mic, recent-search Remove (`FlowSuggestionRow`), Profiles "more", Play on and cast buttons, Continue Watching remove, Channel search close, lyrics sync.
- **C5:** `musicIconSize` / `overlayButtonSize` on the music mini bar, the full player's second row and More button, lyrics sheet buttons and the queue header.
- **C6:** Music search bar, Channel filter bar, recent searches (`listRowInset`) and the "Clear search history" header sit 16 dp in; Home chips and the video page details use `feedMargin`. The floating video mini player shows only where the bottom tab bar shows (`CarLayout.miniPlayerAllowed`, hook in `FlowPlayerOverlays`).
