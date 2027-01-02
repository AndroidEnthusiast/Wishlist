# Map: where things are and how they are built

The details that used to be in `CLAUDE.md` (moved here on 12 November 2026, notes tidy-up). Read only the part for the
area you work on: `CLAUDE.md` says which. Nothing here overrides `CLAUDE.md`.

## What this is
An Android wishlist app (Kotlin, Jetpack Compose, Material 3, package `com.wishlist.app`) plus web pages on GitHub Pages plus a free Supabase backend.
- Repo `AndroidEnthusiast/Wishlist`; site `https://androidenthusiast.github.io/Wishlist/`; Supabase URL and the public publishable key are in `app/src/main/java/com/wishlist/app/Config.kt` and at the top of `web/index.html` and `web/edit.js` (they are meant to be public).
- Lists are link-only (never public). Friends open `?c=CODE` and can reserve gifts. The owner and invited editors never see who reserved what.
- Shared lists: an invite link `?j=KEY` lets people edit together and reserve gifts, in the app or in the browser (`web/edit.html`). It is the only link of a shared list (since 2.35).
- No iOS app is planned. iPhone and computer users edit shared lists in the browser editor (`web/edit.html`).

## How it is built and published
- ONE workflow, `.github/workflows/build.yml`, runs on every push: job `build` (Gradle `testReleaseUnitTest assembleRelease`: the app's own checks first, a failing one stops the update; signed, then replaces the GitHub release `latest` with `Wishlist.apk`) and job `pages` (publishes the `web/` folder; Settings > Pages > Source must be "GitHub Actions"). The invite page links to that APK. Workflows that only run on a schedule (never on a push): `import-check.yml` (daily, 2.226: the Import reader on the owner's test lists, opens an issue "Import check failed" when a site broke), `keep-awake.yml` (every 2 days, one tiny read so the free Supabase project never pauses) The weekly backup lives in the PRIVATE repository `AndroidEnthusiast/Wishlist-backups` since 11 November 2026 (database + pictures, restored into a throw-away database as a check, locked with `BACKUP_PASSWORD`, kept 60 days; restoring: `docs/BACKUPS.md`); it is not in this repository any more.
- Three bullets of this section (the `?v=dev` links and the pages' Content-Security-Policy, the old zip, the signing key) moved word for word to `docs/MAP-ARCHIVE.md` on 7 December 2026 (this file's size limit).
- **Push only to `main`, always** (the owner's standing instruction, unless they say otherwise in that session). This also applies when the session was started with its own branch (for example `claude/...`) or its instructions say to develop on one: work and commit on any local branch you like, but run `git push origin HEAD:main` and never push to another branch, create branches on GitHub, or open pull requests. Every push to another branch starts the workflow there, its `pages` job is refused (GitHub Pages only deploys from `main`) and the owner gets a "build failed" e-mail. At the start of every session, work on a local branch called `main`: run `git fetch origin main && git checkout -B main origin/main`. The session's stop hook compares the local branch with the GitHub branch of the same name, so on a `claude/...` branch it keeps asking to push there (the owner asked for this to stop, 1 November 2026); on `main` it is satisfied once you have pushed.
- Change flow (the owner's choice): commit and push straight to `main`. No pull requests and no test builds unless the owner asks. Each push to `main` updates the app download and the web pages. **After every update, give the owner a changelog: a bullet list of everything that changed** (owner's standing instruction, 4 November 2026: "so I know what's changed"). Tell the owner what you changed and when the build is ready, with the words **App available for [download](https://github.com/AndroidEnthusiast/Wishlist/releases/download/latest/Wishlist.apk)** in bold as the very last line of your message once the app build has succeeded (the word "download" is a link straight to the newest APK, so the owner can install it from the chat) (poll `https://api.github.com/repos/AndroidEnthusiast/Wishlist/actions/runs?per_page=1`). **Always end a message about a finished build with that download line** (owner, 11 November 2026: "always end a build by sending me a link to the build"; this replaces the rule of 8 November to leave it out during the roadmap), right after the guidance on what to test and do next.
- Supabase scripts (`supabase-*.sql`) and the edge function are run by the owner by hand in the Supabase dashboard. If you change one, say so clearly and give the exact steps, **always with a direct link to each script on GitHub** (owner, 6 November 2026), for example [supabase-features.sql](https://github.com/AndroidEnthusiast/Wishlist/blob/main/supabase-features.sql), in the order they must be run (the page's copy button copies the whole script). The SQL files are safe to run again. Tell the owner the order every time: **run the script first, then install the new app** (the scripts only add things, so the old app keeps working). If a Supabase connector is attached to the session, still show the SQL and ask before running it.
- Bump `versionName`/`versionCode` in `app/build.gradle.kts` when app code changes, and add one bullet per version to `README.md` in the same style.

## App code, by area
Two packages in `app/src/main/java/com/wishlist/app/`: **`ui/` draws** (every screen with its file: `docs/SCREENS.md`), **the
folder above keeps and decides** (data, state holders, background work). Rebuilt with the overhaul (`docs/decisions/build.md`).
The map of the app before, with the history of each part: `docs/MAP-2.366-ARCHIVE.md`.

### Frame and moving between screens
- `MainActivity.kt` (starts, reads Intents) → `ui/App.kt` (routes, floating bar, pop-ups) + `AppModel.kt` (`AppState`: which pop-up is open,
  `go(Deep)`, `startUp`). `Deep.kt`: every way into the app (notifications, links, shared text). `Nav.kt`: screens as routes.
  `Places.kt`: where you are inside the tabs. `StateObjects.kt`: everything that keeps state is made once at the start.
- Movement: `Motion.kt` (numbers), `Moving.kt` (places inside a screen, Back follows the finger), `Feel.kt` (press), `CardMotion.kt`
  (a wish leaving, Undo arriving). Check: `MovementTest`.

### Your wishlists and wishes
- Data behind one front door, `Data.kt` (`Repo`): `Wish.kt`, `RepoLists.kt`, `RepoCopies.kt`, `RepoBin.kt`, `RepoBack.kt` (a deleted
  wishlist back whole), `RepoCats.kt`, `RepoPrefs.kt`, `RepoFriendLists.kt`; guard `ArchitectureTest.ownDataOnlyThroughRepo`.
  Database: `Db.kt`, `DbMove.kt`, `ListStore.kt` (Rule 9), `SafeStore.kt`. Checks: `DataSameTest` (a whole phone saved and loaded
  against `data-same.txt`; re-record only for a meant change and read the difference), `RepoPartsTest`, `RestoreListTest`.
- State holders: `HomeModel.kt`, `ListModel.kt`, `WishFormModel.kt` + `WishFormWords.kt` (the sheet of a wish), `WishPageModel.kt` +
  `WishPageSources.kt`, `ShareModel.kt`, `ShotsModel.kt`, `PriceModel.kt`, `SettingsModel.kt`.
- Order: `Sorting.kt`, `ListOrder.kt` ("Your order", also what friends start with: `own` in the list's content). Who can see a
  wishlist: `ListSharing.kt`. Private wishes: `Private.kt`. Delete and the bin: `Delete.kt`, `Trash.kt`, `Bin.kt`. Move and copy: `Move.kt`,
  `MoveAcross.kt`, `MoveChoose.kt`, `AddToMine.kt`. Bought: `Bought.kt`. Covers: `Covers.kt` (photo), `CoverPicks` in `ui/Covers.kt`
  (the three wishes you chose, this phone only). Photos: `ImageStore.kt`, `HeroEdit.kt` (cutting). How many: `Quantity.kt`.
- Import: `Import.kt`, `ImportState` in `ui/ImportPage.kt`, `ImportReaders.kt`, `ImportFill.kt`, `web/import/reader.js` (also `assets/import/reader.js`, kept equal by
  `tests/import/test.js`). Lists that can't be opened: `Rescue.kt`.

### Prices and shops
- Reading a page: `Fetch.kt`, `FetchPage.kt`, `FetchProduct.kt`, `FetchText.kt`, `FetchPhotos.kt`, `Browser.kt` (Rule 2). Checks: `FetchSameTest`,
  `FetchPartsTest`, `SameAnswersTest` + `tests/shared/test.js`.
- Believing a price: `PriceWatch.kt` (Rule 8), `PriceTrust.kt`, `ShopPlaces.kt`, `ShopHealth.kt`, `PriceReport.kt`, `PriceFix.kt`, `StockWatch.kt` (sold out),
  `SharedPrices.kt` (shared wishlists). Background: `PriceWorker.kt`, `Background.kt`. History: `History.kt`, `ChartMath.kt`, `CoopHistory.kt`,
  `PriceStart.kt`, `HistoricLow.kt`. "Tell me when it gets cheaper": `DropAlerts.kt` (any drop), `Targets.kt` (your price), `GiverDrops.kt`.
- Shops: `ShopCatalog.kt` (from the web pages `shops/shops.json` + `status.json`, a copy in the app; `tests/shops/test.js`), `MyShops.kt`, `Shops.kt`,
  `ShopLinks.kt`, `ShopSizes.kt`, state holders `ShopTabModel.kt`, `ShopsModel.kt`.

### Shared wishlists (still `Shared` or gift list in the code)
- `Shared.kt` (front door, save engine, Rule 3), `SharedMembership.kt`, `SharedWishes.kt`, `SharedDetails.kt`, `SharedReservations.kt`, `SharedPeople.kt`, `Members.kt`.
  Checks: `SharedSameTest`, `SharedPartsTest`. Invitations: `GiftInvites.kt`, `GiftInviteModel.kt`. `Asks.kt` ("Are you still buying it?").

### Your lists online and syncing
- `Cloud.kt` (the server, and `Cloud.pretendServer` for the checks), `Share.kt`, `MineSync.kt` (small saves), `Live.kt`, `Pulse.kt`, `Unpublish.kt`
  (deleted while offline), `supabase-sync.sql`.

### Friends, chat, groups and gift exchanges
- Friends: `Friends.kt` (front door), `FriendsPhotos.kt`, `FriendsAbout.kt`, `FriendsVisible.kt`, `FriendsLinks.kt`, `FriendNews.kt`, `FriendWatch.kt`, `Gifts` in
  `ui/GiftsPage.kt` (Reserved gifts), `Reactions.kt`; state holders `PeopleModel.kt`, `FriendListModel.kt`. Checks: `FriendsSameTest`, `FriendsPartsTest`.
- Chat: `Chat.kt`, `ChatModel.kt`, `ChatCrypto.kt`, `ChatOutbox.kt`, `ChatPhotos.kt`, `NamelessTalks` in `ui/MessagesPage.kt`, `Push.kt`.
- Groups: `Groups.kt`, `GroupsMembership.kt`, `GroupsPhotos.kt`, `GroupsLinks.kt`, `GroupModel.kt`. Checks: `GroupsSameTest`, `GroupsPartsTest`.
- Gift exchanges: `Exchange.kt`, `ExchangeTypes.kt`, `ExchangeNews.kt`, `ExchangeMembership.kt`, `ExchangeDraw.kt`, `ExchangeModel.kt`, `supabase-exchange.sql`. Checks:
  `ExchangeSameTest`, `ExchangePartsTest`; the draw's secrecy: `tests/sql/exchange_test.sql`. `Leaving` in `ui/GroupPage.kt`: removing waits for Undo; `Declines.kt`: Decline while offline.
- Block and report: `Safety.kt`. Delete my profile: `DeleteMe.kt`.

### Notifications and background work
- `Alerts.kt` (front door: channels), `AlertsPrices.kt`, `AlertsLists.kt`, `AlertsPeople.kt`, `NotifyPace.kt` (bundles, one buzz per 3 minutes), `PushButtons.kt`
  (Accept, Join, Decline, Reply on the notification), `Show.kt` (which ones you get), `Notifications.kt` (the page's data), `NoteCheck.kt`
  (is it still there?). Check: `AlertsSameTest`, `AlertsPartsTest`, `NewScreensRulesTest`.

### Look and text
- `ui/Ink.kt` (colours), `ui/Text.kt`, `ui/Shapes.kt`, `docs/STYLE.md`; the key of each style and accent: `Design.kt`, `Theme.kt`, `Fonts.kt`. Check: `NewLookTest`.
  Text: `I18n.kt` (`tr`).
- `themes/`: frozen copies the owner wants to be able to bring back (Gen Z chaos of 13 November 2026 and of 2.366), `tests/themes/check.sh`.

### Server, accounts, safety and app health
- `AppInfo.kt` (a newer version; `app.json` on the site, `min` in `web/app.json` = the oldest versionCode that still works: raise it only when an
  old app would really break), `Crash.kt` + `WishlistApp.kt`, `Calls.kt` (server calls per day: hold the version in App settings), `PeoplePhotos.kt`,
  `RecoveryKey.kt` + `Restore.kt` + `Backup.kt`, `Opened.kt`, `ServerNotice` in `Cloud.kt`, `NotYet.kt`.

## Web pages
- `web/index.html` + `friends.js`: the friends' page and the invite page (styled with `edit.css` plus `wishlist.css`, same look as the editor and the app). `web/edit.html`, `edit.js`, `edit.css`: the browser editor (its Bin can only restore, by the owner's choice). `web/parse.js` (+ `parse-product.js`, loaded first): reads a product page. `web/reserve.js`: quantity labels and "How many will you buy?" (friends' page and editor). `web/i18n.js`: `T()` (English only) and the light/dark switch. `web/join/` and `web/list/`: link pages with their own preview pictures for invites and (older) friends' links of shared lists. `web/group.html` + `group.js` + `group.css` (+ `web/group/`, its link preview): a wishlist group for people without the app. `web/exchange.html` + `exchange.js` + `exchange.css` (+ `web/exchange/`, its link preview): a gift exchange for people without the app (organising is app-only). `web/together.js` (+ `web/emoji.js`, loaded only when the picker opens): reactions and "Is it still being bought?" on the friends' page, the group page and the editor (styles in `edit.css`).

## How a screen is built (owner, 19 November 2026; guarded by `ArchitectureTest`)
- **A layout file that only draws** (like `ui/Home.kt`): it reads what to show from its state holder and calls the
  holder's functions when you tap. It never changes shared data itself (Repo, Shared, Friends, Groups, Exchanges,
  ListVisibility, MyLists: no set…/add…/delete…/leave… calls). `ArchitectureTest.screensOnlyDraw` checks every file in `ui/`;
  the few that still do are in its `DIRECT` map with a number that may only go down.
- **A state holder** (like `HomeModel.kt`, a plain class remembered by the screen; no new library): what the screen
  shows, which dialog is open, and the actions (rename, delete, …). Decisions in small plain functions the checks test
  on their own (like `homeActions`).
- **Small files**, each about one thing, every file under 400 lines (`ArchitectureTest.everyFileStaysSmall`). Files
  that were bigger on 19 November 2026 are in `ArchitectureTest.ALLOWED` with their size then: they may only shrink,
  leave the list once under the limit, and nothing is ever added to it.
- **Debt can't grow** (owner, 24 November 2026): silent catches and objects keeping app-wide changing data only go
  down (`CodeHealthTest`, numbers in `app/guard-baseline.txt`); web files the same 400-line rule (`tests/size/test.js`).
- **Proof it looks the same** when rebuilding: screenshots before and after (`-Pwl.screens`, Quiet and Gen Z chaos,
  light, dark, large text) compared pixel by pixel; all identical, or the difference is explained.
- **A check-up every three months** (`.github/workflows/checkup.yml`): a GitHub issue with the biggest files and how
  many are still on the allowed list, so drift is fixed while small.

## Server script versions (owner, 18 November 2026)
- Every `supabase-*.sql` ends with a version stamp: it records its name and number in the locked table `wl_versions`
  (read only through `wl_script_versions()`: names and numbers, nothing about people). Raise the number with every
  change to a script. `tests/sql/stamps.js` checks each script stamps itself once (in `run-all.sh`) and, with
  `--server`, asks the live server read-only; `.github/workflows/server-check.yml` runs that daily and opens the issue
  "Server scripts to run" (links, in the order to run) when the server is behind, and closes it when caught up.
  `tests/sql/versions_test.sql` checks the table is locked.

## Shopping tab shops (16 Dec 2026): `docs/decisions/shopping.md` "How it works"

## Price reports and shop health (2.352): moved to `docs/decisions/prices.md`, last section

## Server helpers
- `supabase/functions/fetch-page/index.ts`: the helper that loads a shop page for the browser editor and the group page (the browser may not load other sites itself; it accepts a gift list's edit key or a group link). `supabase/functions/push/index.ts`: wakes a friend's phone for a new message, and (2.129) for an anonymous gift-exchange message (`{gx: id}`) (needs the secret `FCM_SERVICE_ACCOUNT`, Verify JWT off).

## Checks (tests)
- `tests/`: automated checks for everything under `web/` and the helper (see below); `tests/shared/same-answers.json` is answered by both the app and the web pages. `app/src/test/`: the app's own checks (JUnit).

## The notes themselves
- `docs/SCREENS.md`: every screen and sheet and its code.
- Undoing the notes tidy-up: `docs/MAP-ARCHIVE.md` (moved 7 December 2026).
- Moved from CLAUDE.md "Which doc for which task" (14 November 2026, to make room for the challenge rule):
- **Texts:** `docs/COPY.md`. **Backups:** `docs/BACKUPS.md`.
- `tests/notes/limits.sh`: the notes' size limits (`CLAUDE.md` "Keeping the notes small"); `.claude/settings.json` runs it as the session's stop hook (`--hook`: exit 2 keeps the session from finishing while a limit is passed or the notes are not pushed to `main`).
- `tests/notes/moved.py <commit>`: proves a tidy-up lost nothing (every removed line exists word for word elsewhere).

## Testing, in full
(Two older lines of this section, Playwright on Ubuntu 24.04 and four test classes at a time: `docs/MAP-ARCHIVE.md`.)
The full testing rule (from CLAUDE.md, 6 December 2026):
- Before every push that changes app code: `bash tests/android-setup.sh` once, then `gradle testReleaseUnitTest` (also
  compiles); `gradle assembleDebug` when resources or libraries change. Screenshots (`-Pwl.screens`) before and after
  changing a screen.
- GitHub runs `tests/run-all.sh` too (job `web-checks`, owner 10 November 2026), with a throw-away PostgreSQL so the database checks (`tests/sql/run.sh`) and the page suites that need the real scripts run as well, and only publishes the web pages when it passes; if that job is red, fix it before anything else. A changed `supabase-*.sql` script: run `bash tests/sql/run.sh` here with `WL_PG` first (start a PostgreSQL as the user `postgres` in a folder under `/tmp`, see `tests/README.md`).
- Run before every push that touches `web/` or the helper: `cd tests && npm install && rm -rf node_modules/playwright node_modules/playwright-core && bash run-all.sh` (in Claude Code on the web, use the Playwright and Chromium already installed; elsewhere use `npx playwright install chromium` instead of the `rm`). All suites must say passed. Add or update checks together with changes. Details in `tests/README.md`.
- **Checks on 4 GitHub computers** (owner, 20 November 2026): `build.yml` job `checks` runs `-Pwl.shard=1/4` … `4/4` at once (the app's checks and the inspector); quarters are balanced with `app/test-times.txt` (class and seconds; a new class goes by its name until the file is renewed: after a full timed run, write each class's time from `app/build/test-results`). `build` only makes the APK; `publish` waits for both.
- **The layout inspector** (2.268, owner): `app/src/test/…/LayoutGuard.kt` (`compose.guard(name)` before every screen picture; `-Pwl.guardReport` lists everything in `app/build/layout-report.txt` instead of stopping); its own check `LayoutGuardTest`; the hardest cases in `CardStressScreenshotTest.kt` (friends' and own lists, every view, narrow + 130 % text). On GitHub the `layout` job runs it (`testDebugUnitTest -Pwl.screens`) and `publish` waits for it. A new screen gets a screenshot test with `compose.guard(...)`, so the inspector sees it.
- Android (owner, D1, 8 November 2026: on for the rebuild, Stages 1–3): the session environment "Wishlist" allows `dl.google.com`. Run `bash tests/android-setup.sh` (about 1 minute), then `gradle testReleaseUnitTest` before every push that changes app code (it also compiles the app), and `gradle assembleDebug` when resources or libraries change. The GitHub build runs the same checks before making the APK. Screenshot tests only with `-Pwl.screens` when the owner asks. Still check the build result yourself after pushing (a red cross means: open the failed job, or ask the owner to paste the error lines).
- Earlier sessions also ran local Kotlin harnesses (real `Shared.kt`, delete/undo, sorting, categories) with stand-ins for Android; they are not in this repo.

## What can and can't be checked, in full
- Can: the real Supabase, read-only. Can't (say so, never claim it works): writing to it, the database, real shops,
  iPhone/Safari, how screens feel on a phone, App Links, real notifications. Full lists: MAP.
  (Moved here from CLAUDE.md on 19 November 2026 for its size limit.)
### Can be checked here (since 8 November 2026)
- The real Supabase, read-only: the environment "Wishlist" allows `aspnmvmsvwbezdltykgx.supabase.co` (owner offered it). Use only the public key, and only GET calls to `/rest/v1/rpc/...` (they run read-only, so a write is refused) or functions with a wrong key. Checked on 8 November 2026: every `supabase-*.sql` script is installed (only trigger functions don't show, by design) and the helper `fetch-page` is deployed with its JWT check off (it answers `bad_request` itself).

### Cannot be checked here (say so, don't claim it works)
- Writing to the real Supabase (never done without asking), the database itself (no password here), the real shops (Amazon often blocks server requests), a real iPhone/Safari, or how the Compose screens look and feel on a phone.
- The browser editor's picture upload sends the headers `x-edit-key` and `cache-control` to Supabase storage from another website. If a real browser refuses, the wish is saved without the picture and says so; check Supabase storage CORS.
- App Links: Android only opens our links in the app after it has checked `https://androidenthusiast.github.io/.well-known/assetlinks.json` (repository AndroidEnthusiast.github.io, a copy is in `docs/app-links/`). This sandbox can't reach github.io, so check it in a browser. The fingerprint is the release key's (read from the published APK); never change the key.
- The helper function must be deployed and have its JWT check switched off (function Settings, "Verify JWT with legacy secret" off, then Save). Without it, link auto-fill in the browser editor shows "Couldn't read that page".

## Older wording, kept word for word
The reading order before the tidy-up, how to undo the tidy-up, and the earlier short wording of CLAUDE.md moved to
`docs/MAP-ARCHIVE.md` on 20 November 2026 (this file's size limit).
