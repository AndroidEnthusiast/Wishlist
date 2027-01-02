### 17 December 2026: the Shopping tab (2.362)
Owner: "Start building the shopping tab while you wait"; chose (`shopping.md` "Step 2"): shelves + A–Z, Recently opened
(last 5 + Clear), Popular, Added by you, search as you type, logos all at once on Wi-Fi, name tiles until then, broken
shops hidden, logos from Wikipedia only anonymously. Built 2.362: `ShopTab*.kt`, `ShopCatalog.kt`, `ShopTiles.kt` (the
`tile.js` port, `tile-cases.json`), `ShopOwnLogo.kt`. Pictures checked: an address search and black tiles fixed.

### 17 December 2026 (later): lines replaced when every shop got more logo sources (word for word)
- **After 2.362 (17 December 2026, the Shopping tab; `shopping.md` "Step 2"):** ask how the tab feels (TODO "Try
  2.362"). Push nothing to `shops.json` without a logo run: start Actions > "Shop check" with logos on, then read
  `tests/shops/review/shops-report.md` ("Where the sharp logos came from", "What Wikipedia answered") and the sheet,
  and fix every logo that isn't crisp (`logo` in `shops.json`). Wikipedia only anonymously (owner). Ask how 2.361 feels.
- **Shopping tab, step 1 (shops and logos; `docs/decisions/shopping.md`, last section):** built: 583 shops, the
  full-colour tile maker and the daily "Shop check". Owner chose (17 December): refused shops stay shown, only clear
  breaks hide one; the logo run commits the logos and `tests/shops/review/shops-sheet.png`. Left: Claude starts the
  logo run again, checks the sheet by eye, fixes every logo that isn't crisp (`logo` in `shops.json`).

### 16–17 December 2026: flaky check fixed; shopping tab step 1; the new Add a wish (2.361)
Fixed TODO's flaky `t4.js` check. Owner showed Giftful's shops; decided (`shopping.md`): Rule 7 broken for shop
logos, full-colour blocks, ~500 NL shops, kinds. Built step 1 (`shops.json` 603, tile maker, daily `shops.yml`); first
logo run: 376 work; 403s were GitHub being refused: owner chose to keep those shops shown (17 Dec, `shopping.md`). Built 2.361, the new Add a wish: photo row,
labels above, Price | Save to, size chips, Private; photos read by both readers (`same-answers.json`).

### 17 December 2026: lines replaced when the Shopping tab was built (word for word)
- **Shopping tab (17 December 2026, `docs/decisions/shopping.md` last section):** a logo run was started; read
  `tests/shops/review/shops-report.md` and look at `shops-sheet.png` (committed by the run), fix every logo that isn't
  crisp (`logo` in `shops.json`) and addresses still hidden; then step 2, the tab itself (TODO). Ask how 2.361 feels.
- **Shopping tab, step 2 (the new tab, its own session):** full-colour logo blocks without names, shelves by kind
  (10 kinds), A–Z with a big letter bubble, search that never dead-ends, Recently opened, broken shops hidden,
  "Add shop" makes its logo at once (the shop's own icon, a drawn name tile if none is sharp). Quiet only.

### 11 December 2026: a size's price (2.358); library alerts (2.359)
Owner: "Fix the price error". Report #9: the LEANNE blazer read Zalando's "Vanaf € 84,43" (cheapest size) in the
hidden browser. Owner: expected their size's price; chose "keep my size's price". Both readers skip a "from" price
when the wish has a size (`Near.now`, `isNow`); three pages in `same-answers.json`. Alerts: `alerts.yml` + osv.dev;
only jsoup ships (updated, 2.359); 56 build-tool alerts wait for their own session (`sharing.md`).

### 16 December 2026: a handoff line replaced once the owner answered (word for word)
  commit the logos; then step 2, the tab itself (TODO). Then the new Add a wish (TODO; decided, one question left).

### 16 December 2026: handoff lines replaced later the same day (word for word)
  commit the logos; then step 2, the tab itself (TODO). Then the picture picker (TODO; interview first).
Reports password missing here. Owner also wants Giftful's picture picker in Add a wish (TODO, not interviewed).

### 16 December 2026 (first part): the flaky web check fixed (no new app version)
Owner: "Anything to fix?" All GitHub runs green, no open issues. Fixed TODO's flaky `tests/e2e/t4.js` check: it read
the occasion line before the refresh after the save had arrived. Now the pretend server refreshes slowly on purpose
and the check waits for the line. Reports couldn't be read: the reports password isn't on this session's environment.

### 10 December 2026: typing a price in Add a wish (2.357)
Owner: a Larson ring's price wasn't filled in and couldn't be typed. Read the page here (host allowed): $349.99, check
ok; the phone saw it otherwise (not seen here). Owner: fill a doubted price in, marked; a Price field when no price;
code prices aren't the price. Built in `WishFormModel` + `PriceField`; `prices.md`, last section.

### 7 December 2026: before 2.351 (moved from HANDOFF)
- **After 2.350:** ask how levels by saving feel (TODO "Try 2.350") and whether the Zalando jacket reads €63.99.

### 7 December 2026: rounded corners while the photos fly (2.348)
Owner's recording: the cards "flicker as though they have rectangle corners". Frames showed it: a flying photo is drawn
outside its card, which gave it its rounding. `ListMorph.kt` `Inside` now clips each photo with the card's squircle,
corners moving from the old view's shape to the new (`photoCorners`, in step with the glide). Check:
`MorphTest.flyingPhotosKeepRoundedCorners`, frames re-checked. Not checkable here: the feel on a phone.

### 7 December 2026: done in 2.349 (moved from TODO and HANDOFF)
- **A check that sometimes fails on GitHub only** (the `ListStoreTest` and `DialogInkTest` ones were fixed in 2.342):
  once (5 December 2026, 2.326): `WishlistSheetTest.formOrderLinkFirstWhenAdding` (in `NavigationTest.kt`), "Reading a
  state that was created after the snapshot was taken": the test only reads a file, so it comes from the screen started
  before it (`NavigationBase`) on a busy machine. Passes here every time.
  Once more (7 December 2026, 2.344, full run with pictures): `FriendChatMenuTest.rows`, the screen was changed from a
  background thread ("Only the original thread that created a view hierarchy"), likely the same cause; passed 3 times
  on its own and in the next full run.
- Price history of a Co-op wish stays on the phone after the wish or the list is deleted (small; 2.340, `CoopHistory`).
- **Copy slips found 22 November 2026** (for the copy project): "Invite Friends" vs "Invite friends"; "No Friends yet.
  Add Friends on the Friends tab, or send the invite link."
- **NEXT (after 2.348):** the owner tried the view switch: "Looks good" (7 December 2026); Try 2.346–2.348 are done.
  Ask what to do next from TODO (recommended: the two flaky checks, then the app's final name).
### 7 December 2026: the Moodboard removed (2.347)
Owner: "remove the entire moodboard functionality… keep the smooth view change". Gone: `BoardCard.kt`, `PhotoShapes`
(its saved shapes are cleared on start), the staggered list in `ListLayout.kt`, its icon and tests. The button is Rows ↔
Grid again; a saved "board" opens as Grid. The morph (`ListMorph.kt`) and 2.346's speed-ups stay.
Checks: `ViewButtonTest.theMoodboardIsGone`, morph frames re-checked. Not checkable here: the feel on a phone.

### 7 December 2026: done after the owner said "Looks good" (moved from TODO and HANDOFF)
- **Try 2.348 (rounded corners):** switch Rows ↔ Grid a few times: do the photos keep their rounded corners while
  they fly, with no flicker?
- **Try 2.347 (no more Moodboard):** the view button only switches Rows ↔ Grid, with the same smooth morph; if your
  phone was on the Moodboard, your lists open in Grid.
- **Try 2.346 (view switching):** tap the view button on your list, a Co-op list and a friend's list: does it change
  every time? Do the photos fly smoothly, any stutter (it can't be measured here)? 2.344's button often did nothing.
  2.346 makes the app ready-to-run when installed: give it a minute after installing; if still stuttery, say so (the
  next step would be shrinking the app, R8, which needs its own careful check).
- **NEXT (after 2.348):** ask whether the flying photos look right now (rounded corners) and how the Rows ↔ Grid switch
  feels (TODO "Try 2.348"). Then Stage 6 (Google Play) when the owner wants.

### 7 December 2026: before 2.348 (moved from HANDOFF)
- **NEXT (after 2.347):** the Moodboard is removed (owner); ask how the Rows ↔ Grid switch feels on the phone (TODO
  "Try 2.346", "Try 2.347"). Then Stage 6 (Google Play) when the owner wants.
### 7 December 2026: light on the phone (2.346)
Owner: "smooth without being heavy on a phone". The release APK had Compose's own speed-up file but none for the app's
code: `app/src/main/baseline-prof.txt` now has the whole app compiled ahead at install. Morph: scopes kept, one clip
path per photo (no garbage per frame). R8 shrinking stays off (risky: Room, Crashlytics); ask the owner if still slow.
Checks: `MorphTest.theMorphStaysLight`. Not checkable here: real frame times on a phone.

### 7 December 2026: notes about the Moodboard before it was removed in 2.347 (moved from TODO and HANDOFF)
- **Try 2.343:** tap the view button until the Moodboard shows (Rows → Grid → Moodboard), on your list, a Co-op list
  and a friend's list: is every photo whole, do tiles jump while scrolling, does hold and drag still work? Tell
  Claude whether "+ React" and the Reserve button under each tile on a friend's Moodboard feel too busy.
- **The Moodboard (2.343, `views.md`):** the web pages have only their own cards, no Moodboard.
- **NEXT (after 2.346):** ask how the Moodboard and the view switch feel on the phone (TODO "Try 2.343", "Try 2.346"), and
  whether "+ React" / Reserve under each Moodboard tile is too busy. Then Stage 6 (Google Play) when the owner wants.
### 7 December 2026: the view button fixed, a lighter morph (2.345)
Owner's recording: the button did nothing (Co-op and friend's lists) and the switch wasn't smooth. Cause: `ListScroll`
wrote screen state during composition, so the screen never passed the new view down; no check had tapped the button
(`ViewButtonTest` now does). The real screen's frames (`ViewMorphScreenshotTest`) showed whole cards jumbling: now only
photos fly (`morphPhoto`), the rest fades. Not checkable here: smoothness on a phone.

### 7 December 2026: the morph (2.344)
Views switch with a morph (`ListMorph.kt`: `SharedTransitionLayout` + `AnimatedContent` in `WishLazy`, `morphCard` on
each card, each view its own lazy state in `ListScroll`). Owner chose: Remove animations = at once, fade where they
stand, taps never held. Frame check found and fixed: old view drew new cards, photos covering the title, a blink.
Checks: `MorphTest`, `viewChangeMorphs`. Not checkable here: smoothness on a real phone.

### 7 December 2026: the "Next session" line before 2.346 (moved)
- **NEXT (after 2.345):** ask how the Moodboard and the view switch feel on the phone (TODO "Try 2.343", "Try 2.345"), and

### 7 December 2026: the Moodboard (2.343)
A third view: two packed columns (`LazyVerticalStaggeredGrid` in `ListLayout.kt`, `WishLazy`/`WishCells`/`ListScroll`
shared by own, Co-op and friends' lists), `BoardCard.kt` (photo whole in its shape 2:3–3:2, shape kept in
`PhotoShapes`). Button cycles Rows → Grid → Moodboard. Checks: `MoodboardTest`, board in the card stress pictures.
Asked the owner (TODO "Try 2.343") whether "+ React"/Reserve under each tile is too busy. Next: the morph.

### 7 December 2026: "Next session" and the to-do note before 2.345 (moved)
- **NEXT (after 2.344):** ask how the Moodboard and the morph feel on the phone (TODO "Try 2.343", "Try 2.344"), and
  whether "+ React" / Reserve under each Moodboard tile is too busy. Then Stage 6 (Google Play) when the owner wants.
- **Try 2.344 (smooth view switching):** tap the view button on a long list, at the top and halfway down: do the
  cards glide smoothly to their new place, does the title stay still, do you stay at the same wishes? Any stutter on
  your phone (it can't be measured here)?

### 7 December 2026: the flaky checks fixed (2.342); views planned
`ListStoreTest` failed ~1 in 200: a background job ended just as a save started (the flag lowered, nothing queued yet),
so `ListStore.flush` now always waits its turn on the screen's thread; `RecoveryKey` state made at app start. Owner
decided smooth view switching (cards morph) and a third view, Moodboard (`docs/decisions/views.md`): not built yet.
Owner: links work again on 2.339; `supabase-together.sql` was run.

### 6 December 2026: notes gone, the shop's text for older wishes (2.341)
Owner asked why a wish had no description: only new wishes got the shop's text. Owner chose: the price check fills it in
(Co-op too, only `info`), and Note and Note for givers dropped everywhere, old ones let go (against Claude's advice;
Rule 1 changed, `experience-review.md` last section). Checks: `NotesGoneTest`, `PriceCheckTest`, web e2e updated. Not
checkable here: a real phone, the real price check on shops.

### 7 December 2026: the plan for the morph, as it stood before 2.344 (moved from "Next session")
- **NEXT: the morph of `docs/decisions/views.md`** (owner, 7 December 2026; the Moodboard is built, 2.343): the morph (`SharedTransitionLayout` + `AnimatedContent` over the
  views, each view its own lazy state, scroll position carried over, title and pills still; replaces `fadeThroughOn`).
  Each view already has its own lazy state (`ListScroll`, `ListLayout.kt`). Screenshots before and after.

### 7 December 2026: the plan for views.md, as it stood before 2.343 (moved from "Next session")
- **NEXT: build `docs/decisions/views.md`** (owner, 7 December 2026), one part per version: first the Moodboard (a
  `LazyVerticalStaggeredGrid`, photo shapes remembered on the phone, `reorderGesture` on `ScrollableState`, cycle in
  `ViewMenuButton`, `RepoPrefs` view "board"), then the morph (`SharedTransitionLayout` + `AnimatedContent` over the
  views, each view its own lazy state, scroll position carried over, title and pills still; replaces `fadeThroughOn`).
  `ListScreen.kt` is at 386 lines: move the grid out first. Screenshots before and after.

### 6 December 2026: links fixed (2.339), Co-op price history (2.340)
2.338 broke reading every link on phones: `(?U)` in `shopText` is not in Android's regex (passed here on the JVM); 2.339
fixed it, `CodeHealthTest.noRegexThatAndroidCannotRun` guards it. 2.340 (owner's choices): "Send the shop's page" when a
link can't be read (the report file says each step), Co-op price history and your alert on each phone (`CoopHistory`,
Rule 4 changed; `CoopHistoryTest`). Not checkable here: a real phone, the Baracuta link on the phone (likely 2.338's bug).

### 6 December 2026: the deep dive, 2.338
Owner decided the wording (Only you / Friends / Anyone with the link, "Co-op wishlist", the groups line, lower-case
friends, one friendly line for server errors; `WordingTest`), chaos frozen, the Co-op Shopping list scratched. Built:
offline delete and "No thanks" sent later, chat sent later (clock, "Not sent"), "list removed" for givers, the shop's
description (`about`, Rule 1/2, database 7; `LaterTest`). Not checkable here: the real server, the look on a phone.

### 6 December 2026: the experience review, 2.337
Owner decided every finding (`experience-review.md`). Built: Theme stays open to/from Gen Z chaos (`Deep.Theme`), + menu
"Import wishes" above gift exchange, Category in the form, Bought & received ("Bought myself" first, tabs and savings
always, "saved €…" on Home's line), no dead ends (deleted list, friend's list gone, Co-op gone, Messages Try again, no
browser). Checks: `ExperienceReviewTest`, `ThemeStaysTest`. Not checkable here: the real phone, Chrome missing.

### 6 December 2026: Shopping list by shop, 2.336
Owner chose: Mark as bought (not "Got it"), products open in the browser with "Next (2 of 3)" back in the app, in the
side menu and a list's ⋮, no switch, Quiet only, none ticked, totals of prices only, short links to their shop. Found
and fixed: Mark as bought told a reserving friend "Thank you" (new field `self`, Rule 1, database 6). Checks:
`ShoppingListTest`, `SelfBoughtTest`. Not checkable here: Chrome and the shops on a phone, the look on a real phone.

### To-do item of 6 December 2026, done in 2.338 (moved here from `docs/TODO.md`)
- **Experience review (owner, 6 December 2026; `docs/decisions/experience-review.md`), one version each:**
  built in 2.337: the theme, the + menu, Category in the form, Bought & received, the small fixes (Quiet only; ask the
  owner whether Gen Z chaos should get the + menu, Category and Bought & received changes too). Still to build: a
  shared list deleted offline, "list removed" for givers, "No thanks" offline (2.338); chat sent later (2.339); the
  shop's description (2.340); then interview the owner on a Co-op Shopping list.

### Next-session plan of 6 December 2026 (after 2.337), replaced after 2.338 (moved here)
- **START HERE (6 December 2026, after 2.337): the experience review is decided** (`experience-review.md`); 2.337
  built its first part. Ask how 2.337 works (TODO "Try 2.337"), then build the rest in order, one version each (TODO
  "Now", first line): a shared list deleted offline, "list removed" for givers and "No thanks" offline (2.338), chat
  sent later (2.339), the shop's description (2.340, Rule 1 everywhere), then interview the owner on a Co-op Shopping
  list. Ask "chaos too?" for each one that touches a screen.

### 6 December 2026: Reservations run out, 2.335
Owner chose: not after the list's own occasion, many at once as one notification, a grey "Bought" line, "Still buying
“AirPods”?". Server: `wl_ask_auto_run` in the 10-minute timer, `wl_ask_reply`, `wl_ask_auto_on` (only phones that can
answer), checks `tests/sql/auto_asks_test.sql`. App: `AutoAsksTest`, `AskBlock.kt` split out. Not checkable here: the
real server, real pushes, 30 days passing on a phone.

### Next-session plan of 6 December 2026 (after 2.336), replaced after 2.337 (moved here)
- **START HERE (6 December 2026, after 2.336): all five features are built** (`five-features.md`; Shopping list by
  shop is 2.336). First ask whether the owner ran `supabase-together.sql` version 3 (TODO "Waiting on the owner"), then
  how 2.333–2.336 work ("Try 2.333" … "Try 2.336"), then ask what's next (TODO "Owner's next projects").

### 6 December 2026: Price drop for givers, 2.334
Owner chose: own lists' drop rules, told as long as it is reserved (also after the occasion), one tip once, a red
"Now €X, was €Y" line on Gifts I reserved in both styles. `GiverDrops.kt`, called by `FriendWatch.check`; switch
"nt_giver" off by default. Found and fixed: chaos lacked 2.333's switch and called "Back in stock" a rise. Not
checkable here: a real phone, the notification, a friend's phone checking prices over days.

### Next-session plan of 6 December 2026 (after 2.335), replaced after 2.336 (moved here)
- **START HERE (6 December 2026, after 2.335): Reservations run out is built** (2.335, `five-features.md` part 4;
  `supabase-together.sql` version 3). First ask whether the owner ran that script (TODO "Waiting on the owner"), then
  how 2.333–2.335 work ("Try 2.333/2.334/2.335"), then the last of the five: **Shopping list by shop**.

### Next-session plan of 6 December 2026 (after 2.334), replaced after 2.335 (moved here)
- **START HERE (6 December 2026, after 2.334): Price drop for givers is built** (2.334, `five-features.md` part 3).
  Ask how 2.333 and 2.334 work (TODO "Try 2.333", "Try 2.334"), then the next feature: **Reservations run out**
  (a server script for the owner), then Shopping list by shop.

### 6 December 2026: Sold out / back in stock, 2.333
Owner chose: both styles, a switch (on), everyone on a Co-op list, price alerts wait while sold out, at most once a
week, givers only see the label, the wish stays where it is, one grey line on the wish page. Only the shop's own data,
whole product, two readings (`StockWatch`); new field `sold` (Rule 1, database 5). `web/parse.js` split
(`parse-product.js`). Not checkable here: a real phone, real shops over time, the notification itself.

### Next-session plan of 6 December 2026 (after 2.333), replaced after 2.334 (moved here)
- **START HERE (6 December 2026, after 2.333): Sold out / back in stock is built** (2.333, `five-features.md` part
  2). Ask how it looks and works (TODO "Try 2.333"), then the next feature: **Price drop for givers** (only a drops
  switch, see 2.311 below), then Reservations run out, then Shopping list.

### 6 December 2026: Stage D finished, 2.330–2.332
2.330: the last tappable cards press in (`MovementTest`). 2.331: the picture sweep, 465 pictures; dark shop tiles wait
as grey shapes, Screenshot to wish's "Save to" a pill. 2.332 (D6): the owner tried 2.329–2.331, all fine; chose
sheet titles on the left (not "Wishlist name" without the *). Check `PictureSweepTest`. Not checkable here: the phone.

### 5 December 2026: the big round, every screen calm, 2.329
Owner: all screens at once, one version at the end; chose calm grouped chat bubbles, dates as words, white cards,
rows in groups for you and settings, bare icons, rows with a tick, grey shapes and busy words instead of spinners,
Group settings like a list's settings, exchanges as rows. Checks `*LookTest`, `BusyWordsTest`, `OldPartsGuardTest`.
Not checkable here: the real phone; Licences, Recovery and the Name gate only checked in the code.

### Next-session plan of 6 December 2026 (after 2.332), replaced after 2.333 (moved here)
- **START HERE (6 December 2026, after 2.332): Stage D is done** (D1–D6; the owner tried 2.329–2.331, all felt fine;
  D6 put every sheet's title on the left, 2.332). Ask how 2.332 looks (TODO "Try 2.332"), then the next feature:
  **Sold out / back in stock** (the 30 November bullet below, `docs/decisions/five-features.md`).

### 5 December 2026 (evening): D3, Gifts I reserved, 2.328
Owner chose groups per list, a quiet update without a spinner, "Still buying …?" as a calm white block. Found in
the pictures: groups vanished on the grey page in light (fixed, `pageGroupFill`) and the answer buttons squeezed
with large text (they wrap now). Check `ReservedLookTest`. Gen Z chaos's page compared: unchanged.

### Next-session plan of 5 December 2026 (after 2.328), replaced the same evening (moved here)
- **START HERE (5 December 2026, after 2.328): Stage D3, the four journeys' old screens are done** (a wish's ⋮
  sheet 2.324, a list's tools 2.325, pickers 2.326, a list's settings 2.327, Gifts I reserved 2.328). Next: the rest of
  D3 (`docs/ROADMAP.md`, `SCREENS.md` rows "old"): **ask the owner which screens come next** (pop-up, recommended
  first), interview each screen, lower its numbers in `OldPartsGuardTest`. Ask how 2.320–2.328 feel (TODO "Try …").

The plan after 2.331 (D6 then done in 2.332):
- **START HERE (5 December 2026, after 2.330): D3 and D4 are done, every screen is calm** (`SCREENS.md`: all done or
  checked in the code; 2.330 gave the last tappable cards the press). Ask how 2.329–2.331 feel on the phone (TODO
  "Try 2.329"), fix what the owner finds, then D6 (D5, the picture sweep, done in 2.331).

### 5 December 2026 (late night): D3, a list's settings, 2.327
Owner chose a calm form (fields, then grouped rows), who can see it as rows with a tick, the occasion as one sheet
with two steps (day, then month, with ←). Gen Z chaos keeps its screen (`old/ListSettings.kt`). New pictures
`ScreenshotTest.listSettings`, `PickersScreenshotTest.occasion`; check `ListSettingsLookTest`. Not checkable here:
the occasion sheet over the settings sheet on a real phone (the test phone draws it underneath).

To-do items done 6 December 2026 (moved from `docs/TODO.md`; the owner tried 2.329–2.331, all felt fine; Stage D finished):
- **Try 2.329 (every screen calm):** in Quiet, light and dark, open each: Price changes and a price history (slide along the chart), Notifications, the Bin (Restore on a row), Bought & received (tap a row), Messages (pencil top right) and a chat (bubbles grouped, "Today", a wish as a white card), Friends, your photo (the panel), Profile, App settings, a group and its Group settings (change the name, tick Members can invite), Gift exchange (the list, an exchange, Remove in red). Anything still looking old or cut off? Tap Save or Join on a slow connection: do the words change and the button go pale? Press a gift exchange tile on Home, a wish card in a chat, a shop tile (2.330): does each give a little? My shops in dark: grey tiles while the icons load, no white flash (2.331)? Screenshot to wish: "Save to" a small pill (2.331)? Then switch to Gen Z chaos: unchanged?
- **Stage D, no patchwork app (owner, 4 December 2026):** after the prototype's parts (movement, the + sheet,
  Share), every screen onto the shared parts: `docs/ROADMAP.md` Stage D, `docs/SCREENS.md`. Owner (4 December 2026):
  D1 + D2 first, then the screens of the four journeys (`decisions/roadmap.md`, last section).

The plan after 2.330 (D5 then done in 2.331):
- **START HERE (5 December 2026, after 2.330): D3 and D4 are done, every screen is calm** (`SCREENS.md`: all done or
  checked in the code; 2.330 gave the last tappable cards the press). Ask how 2.329–2.330 feel on the phone (TODO
  "Try 2.329"), fix what the owner finds, then D5 (the picture sweep; the first run was stopped halfway) and D6.

The plan after 2.329 (D4 then done in 2.330):
- **START HERE (5 December 2026, after 2.329): D3 is done, every screen is calm** (`SCREENS.md`: all done or checked
  in the code). Ask how 2.329 feels on the phone (TODO "Try 2.329"), fix what the owner finds, then Stage D's last
  steps in `docs/ROADMAP.md` (the same movement everywhere, the journeys polish) before new features.

The plan before the big round (done in 2.329):
- **START HERE (5 December 2026, after 2.328): the rest of D3, every old screen, in ONE version at the end** (owner;
  `design-reset.md`, last section). Work is committed locally on `main` and pushed only when all of it is done (a push
  publishes the app). If this session was lost, `git log origin/main..` is empty: start again from `SCREENS.md`.
  Order: prices (ask about the chart), notifications, your things, friends and chat (ask about the bubbles), you and
  settings, groups and exchanges, the rest; then the picture sweep, `OldPartsGuardTest` at zero, one version.

### 5 December 2026 (night): D3, the pickers, 2.326
Owner: "How many will you buy?" as a sheet with big numbers and a Reserve button; occasion and date pickers wait for a
list's settings. Found "+ New wishlist" still in a tinted square (missed in 2.324), fixed. New pictures
`PickersScreenshotTest`. Checks: `PickSheetRulesTest`, `BareIconsTest`. Not checkable here: the real phone.

### Next-session plan of 5 December 2026 (after 2.327), replaced after 2.328 (moved here)
- **START HERE (5 December 2026, after 2.327): Stage D3 goes on with the four journeys' old screens**
  (`decisions/roadmap.md` and `design-reset.md`, last sections). Done: a wish's ⋮ sheet (2.324), a list's tools
  (2.325), Move or copy and "How many" (2.326), a list's settings with its occasion sheet (2.327). Next: **Gifts I
  reserved** (`Reserved.kt`). Interview each screen first; lower its numbers in `OldPartsGuardTest` when it moves.
  Ask how 2.320–2.327 feel (TODO "Try …"). A flaky check on GitHub: TODO "Known gaps".

### Next-session plan of 5 December 2026 (after 2.326), replaced after 2.327 (moved here)
- **START HERE (5 December 2026, after 2.326): Stage D3 goes on with the four journeys' old screens**
  (`decisions/roadmap.md` and `design-reset.md`, last sections). Done: a wish's ⋮ sheet (2.324), a list's tools
  (2.325), Move or copy and "How many" (2.326). Next: **a list's settings together with its occasion and "Pick a day"
  pickers** (owner), then Gifts I reserved. Interview each screen first; lower its numbers in `OldPartsGuardTest` when
  it moves. Ask how 2.320–2.326 feel (TODO "Try …"). A flaky check on GitHub: TODO "Known gaps".

### Next-session plan of 5 December 2026 (after 2.325), replaced after 2.326 (moved here)
- **START HERE (5 December 2026, after 2.325): Stage D3 goes on with the four journeys' old screens**
  (`decisions/roadmap.md` and `design-reset.md`, last sections). Done: a wish's ⋮ sheet (2.324), a list's tools (2.325).
  Next: pickers (Move or copy, quantity, occasion), a list's settings, Gifts I reserved. Interview each
  screen first; lower its numbers in `OldPartsGuardTest` when it moves. Ask how 2.320–2.325 feel (TODO "Try …").

### 5 December 2026 (evening): D3, a list's tools, 2.325
Owner chose: pills as in the design (white, no outline), the category sheet like the sort sheet (count at the right),
the same pills on friends' lists. New pictures `ScreenshotTest.listTools` (category and sort sheets). Check:
`ListToolsLookTest`. Not checkable here: the real phone.

### 5 December 2026 (later still): D3 begins, a wish's ⋮ sheet, 2.324
Owner chose bare icons in every sheet (Quiet) and the wish's name dark and bold. Found and fixed my own flaw: the
picture comparison only looked at transparency; redone in colour, D1 still holds (67 identical, 1 chart off by ≤3/255).
Check: `BareIconsTest`. Not checkable here: the real phone.

### 5 December 2026 (later): Stage D2, the guard check (no new app version)
Owner: "Let's continue". `OldPartsGuardTest`: an own top bar, the old tabs, a banner card, circled icons or a spinner
fails, with today's old screens as exceptions that only shrink; it was proven to fail on an old part added on purpose.
It found `ShopBrowser.kt` and `InvitePeople.kt` missing from `SCREENS.md` (added). Not checkable here: nothing visible.

### Next-session plan of 5 December 2026 (after 2.324), updated after 2.325 (moved here)
- **START HERE (5 December 2026, after 2.324): Stage D3 goes on with the four journeys' old screens**
  (`decisions/roadmap.md` and `design-reset.md`, last sections). Done: a wish's ⋮ sheet (2.324). Next: a list's tools
  (chips, sort sheet), pickers (Move or copy, quantity, occasion), a list's settings, Gifts I reserved. Interview each
  screen first; lower its numbers in `OldPartsGuardTest` when it moves. Ask how 2.320–2.324 feel (TODO "Try …").

### 5 December 2026: Stage D1, the shared parts, 2.323
Owner: "continue while it builds". Built with no visible change: `ScreenTop` (←, fading name, icons, ⋮ sheet, search),
`BigTitle`, `UnderlineTabs`, `OneLineNotice`; a list and a friend's list use them. Pictures before and after compared
pixel by pixel (list, friend's list, Home, tabs). Check: `ScreenPartsTest`. Not checkable here: the real phone.

### Next-session plan of 5 December 2026 (after D2), replaced after 2.324 (moved here)
- **START HERE (5 December 2026, after D2): Stage D3, the four journeys' old screens first** (`decisions/roadmap.md`,
  last section): a wish's ⋮ sheet, a list's tools (chips, sort), pickers (Move or copy, quantity, occasion), a list's
  settings, Gifts I reserved. Interview each screen's details first (the prototype doesn't show most of them). When a
  screen moves, lower its numbers in `OldPartsGuardTest`. Ask how 2.320–2.323 feel (TODO "Try …").

### 4 December 2026 (night, very last): the competitor reviews, 2.322
Owner sent 5,486 reviews of GoWish, Giftful, Listful: grouped all, read ~1,950 in full (`decisions/reviews.md`). Chosen:
friends' birthdays on by default, the screenshot hint when a page can't be read (both styles), turning the phone keeps
the screen (`android:configChanges`). Shop-link checks skipped. Stage D answered: D1+D2, then the four journeys.
Checks: `TurnPhoneTest` (fails without the fix), `SettingsModelTest`, `AddWishSheetTest`. Not checkable here: a real phone turning.

### Next-session plan of 5 December 2026 (after 2.323), replaced after D2 (moved here)
- **START HERE (5 December 2026, after 2.323): Stage D, D2 the guard check** (`decisions/roadmap.md`, last section):
  D1 is done (`docs/STYLE.md` "Shared parts"); D2 makes a check fail when a screen uses an old part, with the screens
  still old in `SCREENS.md` as known exceptions (the list may only shrink). Then the four journeys' old screens. Ask
  how 2.320–2.323 feel (TODO "Try …"). Shop-link checks were skipped by the owner (`decisions/reviews.md`).

### 4 December 2026 (night, last): Gen Z chaos back as 2.312, leaving a wish's page, 2.321
Owner regretted changing Gen Z chaos: exactly as 2.312, behaviour too, one version, Display back in chaos, later
features ask each time (Claude warned: two apps). Built: the 2.312 files in `old/`, `Chaos.kt`, `chaosApp` guards.
Owner's recording: leaving a wish's page left a faded ghost; now 300 ms, fading as it lands. Checks: `ChaosIsOldTest`,
`WishPageCloseTest`. Not checkable here: the real phone, how closing feels.

### Next-session plan of 4 December 2026 (after 2.322), replaced after 2.323 (moved here)
- **START HERE (4 December 2026, after 2.322): Stage D, D1 then D2** (owner answered: `decisions/roadmap.md`, last
  section): D1 the shared parts and D2 the guard check, no visible change; then the old screens of the four journeys.
  Interview on D1's details first (which parts, names). Ask how 2.320–2.322 feel (TODO "Try …"). Shop-link checks were
  skipped by the owner (`decisions/reviews.md`): don't build them.

### 4 December 2026 (late night, last): the design reset, part 8, Share, 2.320
Owner: 2.319 "Good, go on"; Share is the last prototype part. Interview: Send to a friend is a chat message (row only
with friends, recent chats first), ask before letting friends or a link see a list, sending waits and says so, Co-op
the same sheet with in-app invites, pictures kept with More ways. Built: `ShareSheet.kt`, `ShareModel.kt`; old share
card gone. Checks: `ShareSheetTest`. Not checkable here: the real phone, real sending, the question's window order.

### Next-session plan of 4 December 2026 (after 2.321), replaced after 2.322 (moved here)
- **START HERE (4 December 2026, after 2.321): every prototype part is built (Quiet); Gen Z chaos is 2.312 again.**
  Ask how 2.320 Share and 2.321 feel (TODO "Try 2.321": chaos as before, leaving a wish's page). Then Stage D for
  Quiet (`docs/ROADMAP.md`, "no patchwork app"; `docs/SCREENS.md`) step by step, interview first: the owner hasn't yet
  answered how to start it (D1+D2 with first screens?, which screens first?, pictures before building?): ask again.
  Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh.

### 4 December 2026 (late night, later): the design reset, part 7, 2.319
Owner: 2.318 "Good, go on"; next the + / Add a wish sheet. Interview: tap the preview to change name and price, More
details exactly the prototype, Description becomes Note, Category in the ⋮ (and from the filter), Edit the same, + in a
list straight to Add, can't-read said in the preview, chaos and screenshots the same. Built: `AddWish.kt`,
`AddWishParts.kt`, `PlusSheet.kt`, `WishCategory.kt`. Checks: `AddWishSheetTest`. Not checkable here: the real phone, pasting.

### Next-session plan of 4 December 2026 (after 2.320), replaced after 2.321 (moved here)
- **START HERE (4 December 2026, after 2.320): every prototype part is built; now Stage D** (`docs/ROADMAP.md`,
  "no patchwork app"; `design-reset.md` last sections; `docs/SCREENS.md`). Built: 2.313 cards, 2.314 a wish's page,
  2.315 a list's top, 2.316 Home, 2.317 a friend's page, 2.318 movement, 2.319 the + sheet and Add a wish, 2.320 Share.
  Ask how 2.320 feels (TODO "Try 2.320"; above all whether "Let them see it?" shows on top of the sheet: the test
  picture stacks the windows the wrong way round). Then Stage D step by step, interview first.
  Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh.

### 4 December 2026 (late night): no patchwork app (notes), then movement, 2.318
Owner: every screen must match the design reset: Stage D in the roadmap, `docs/SCREENS.md`. Then 2.317 "Good, go on";
movement in one big version; older phones play the slide; chaos the same; the bar stays still (Claude first described
the prototype wrongly and corrected it). Built: `Moving.kt`, `Waiting.kt`, bar under every screen. Checks:
`MovementTest`. Not checkable here: how it feels on the phone, the back swipe's drag (Android 14+ only).

### Next-session plan of 4 December 2026 (after 2.319), replaced after 2.320 (moved here)
- **START HERE (4 December 2026, after 2.319): the design reset goes on, one part per version** (owner;
  `look.md` "The design reset" parts 1–2, then `design-reset.md`; build exactly as `docs/designs/reset/SPEC.md` and the
  prototype's source next to it). Built: 2.313 cards, 2.314 a wish's page, 2.315 a list's top, 2.316 Home, 2.317 a
  friend's page, 2.318 movement, 2.319 the + sheet and Add a wish. Ask how 2.319 feels (TODO "Try 2.319"), then the last
  prototype part: **Share** (interview first). After it: Stage D. Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh.

### 4 December 2026 (night): the design reset, part 5, 2.317
Owner: 2.316 "Good, go on"; next a friend's page. Interview: one list inline (covers for more), birthday always, count
only on a friend's list, Message stays, ⋮ for Remove, chaos the same, unreserve at once with Undo, note under Message.
Built: `FriendTop.kt`, `FriendCards.kt`, `FriendScreen` draws the one-list page. Found and fixed: the Undo was cancelled
as the button changed. Checks: `FriendPageTest`. Not checkable here: the real phone, real photos.

### Next-session plan of 4 December 2026 (after 2.318), replaced after 2.319 (moved here)
- **START HERE (4 December 2026, after 2.318): the design reset goes on, one part per version** (owner;
  `look.md` "The design reset" parts 1–2, then `design-reset.md`; build exactly as `docs/designs/reset/SPEC.md` and the
  prototype's source next to it). Built: 2.313 cards, 2.314 a wish's page, 2.315 a list's top, 2.316 Home, 2.317 a
  friend's page, 2.318 movement. Ask how 2.318 feels (TODO "Try 2.318"), then **ask which part next** (pop-up): the
  + / Add a wish sheet, Share. After those: Stage D. Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh.

### 4 December 2026 (evening): the design reset, part 4, 2.316
Owner: 2.315 "Good, go on"; next Home. Interview: level tag at the end of the grey line, keep the list ⋮, tabs scroll
sideways, one notice (safety, then Santa), chaos gets it too, safety only from 5 wishes or a Co-op list, the All wishes
and all-lists pages dropped, Saved on the Bought tile. Built: `HomeTop.kt`, `HomeNotices.kt`. Checks: `HomeTopTest`.
Not checkable here: the real phone, the underline's glide while swiping.

### Next-session plan of 4 December 2026 (after 2.317), replaced after 2.318 (moved here)
- **START HERE (4 December 2026, after 2.317): the design reset goes on, one part per version** (owner;
  `look.md` "The design reset" parts 1–2, then `design-reset.md`; build exactly as `docs/designs/reset/SPEC.md` and the
  prototype's source next to it). Built: 2.313 cards, 2.314 a wish's page, 2.315 a list's top, 2.316 Home, 2.317 a
  friend's page. Ask how 2.317 feels (TODO "Try 2.317"), then **ask which part next** (pop-up): movement and gestures,
  the + / Add a wish sheet, Share. Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh.

### 4 December 2026 (later): the design reset, part 3, 2.315
Owner: 2.314 "Good, go on"; next the list's top. Interview: no level on the grey line, friend's list later, "No wishes
yet", cover above the name, occasion on its own line, Co-op gets the line, tap opens Price changes, no circles in any
top bar, Display page removed now. Built: `ListTop.kt`, settings cuts, prices every 6 hours. Checks: `ListTopTest`.
Not checkable here: the real phone, the name fading into the bar while scrolling.

### 30 November 2026 (night): Since added, 2.311
Owner's question (discount from the price when added?) became an interview: the old price is now the starting
price on own and Co-op lists, drops red like a sale, rises grey and never notified (switch gone), every drop below the
start told (`prices.md`, "Since added"). Checks: `PriceStartTest`, `PriceCheckTest`. Not checkable here: the real
phone, real notifications, colours on a real screen; the web pages still show the old colours (TODO).

### Next-session plan of 3 December 2026, replaced by "one part per version" (2.313; moved here)
- **START HERE (3 December 2026): build the design reset** (`look.md`, the last four sections; the eight principles
  (a later wording also said: "build the design reset exactly as the prototype", `docs/designs/reset/SPEC.md`
  first, with the prototype's source next to it)
  at the top of `docs/STYLE.md`; the approved prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh, its
  `Prototype.dc.html` shows every screen and movement). Owner wants **one big version** with everything: calmer cards
  (Grid + Rows, Large cards go), tap = the wish's own page (empty fields hidden) with photo zoom, delete at once with
  Undo (asks only for shared / reserved), the Delete row in ⋮ and a one-time tip, the list's top (one line, search
  icon, Share + ⋮), Home (one line, notices one at a time, safety card when there is something to lose), Display page
  and price interval removed, the prototype's movement, and **gestures that follow the finger everywhere**. Quiet only;
  Gen Z chaos keeps today's screens. It takes several sessions. **First ask the owner how to keep work safe between
  sessions** (asked 3 December, not answered yet; recommended: push each finished part behind a "new design" switch
  that stays off, then turn it on at the end = one version). Then the first start for new people: prototype first.

### 30 November 2026 (evening): 2.308–2.310 built
To-do fixes (kr/zł, Amazon codes, price notes lost while closed: background jobs now wait for their saves, summaries
open Notifications, Open in Chrome icon, link with several pictures, chaos text, S2.5 comparing start, pages v4),
Historic low (2.309), Co-op wish focus on first tap (2.310, from the owner's recording). A new check was flaky on
GitHub (leftover database); fixed. Not checkable here: the real phone, real notifications, real shop pages.

### 29–30 November 2026: repository public again, web pages on hold (notes only)
The owner made the repository private (fear of idea theft); told what breaks (Pages, APK download, minutes) and it
is public again. Web pages on hold: app only, web touched only to stop breakage, skipped parts listed in `TODO.md`.
Pages back on, build and publish passed. No app or web change, no build.

### 27 November 2026: the levels page and the Iconic prize (2.300)
Badge tap opens the levels page; "You're Iconic" once with three prizes (ring, glowing reactions, holo share card),
App settings › Iconic with personal previews. Server: `supabase-together.sql` v2 (owner runs it). Web: glow on every
page, holo edge on the friends' page. Not checkable here: the real phone, two real phones seeing each other's ring.

### 27 November 2026: value levels built (2.299)
Two more previews: gradients (no green/red), drawn icons on top (sun, star, bolt, crown), Iconic holographic, a line
under the amount gliding three times. Only your own Home and list totals; Display > Value levels. 2.298's first
build stopped on the web size rule (together.js shrank: limit lowered), rebuilt fine.



### Next-session plan of 27 November 2026, done in 2.303 (moved here)
- **Levels page starter icon (open):** before the first level the page has no top icon; owner wants a "starter level" icon
  that shows some progress and turned down many ideas (`home-and-kinds.md`, last section). Ask with new ideas.

### 30 November 2026: the to-do list gone through, five features planned (notes only)
Owner ticked off 2.277–2.282, the server script, web pages, R7, R8 and S2.5; chose fixes for this session (TODO
"Build in this session") and moved styles and post-rebuild jobs to Later. Interview: Historic low, Sold out (own +
Co-op), Price drop for givers, Reservations run out, Shopping list (`five-features.md`). No app change, no build.

### 1 December 2026: bought and saved, one wish menu (notes only)
Owner: the wish sheet feels different on Co-op and own lists; wants a "total saved". Interview: one sheet shape,
"Mark as bought" / "Mark as received", "What did you pay?", a pink piggy bank, saved total on Home only, "Bought &
received" page, paid price on the phone only; built as 2.312 (database 4). Not checkable here: the real phone, the feel.

### Next session plan of 3 December 2026 (replaced on 4 December 2026)
- **START HERE (3 December 2026, after 2.313): the design reset goes on, one part per version** (owner changed
  "one big version" to "one by one"; `look.md`, "The design reset, part 1"; build exactly as
  `docs/designs/reset/SPEC.md` and the prototype's source next to it, owner). Part 1 is built (2.313: calmer cards,
  Delete in ⋮, delete at once with Undo, Grid ↔ Rows, the tip). Ask how it feels (TODO "Try 2.313"), then **ask which
  part next** (pop-up): the list's top + settings cuts, a wish's own page with zoom, Home, movement and gestures (the
  phone's back swipe follows the finger; owner's choice). The approved prototype:
  https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh (`Prototype.dc.html`). Gen Z chaos keeps its look; removals apply
  to it too (owner). Then the first start for new people: prototype first.

### 3 December 2026: why it doesn't feel sleek (notes and mock-up only)
Owner: the app is good but not "sleek" like Giftful. Looked at screenshots, named six causes; interview: cards, Home,
colour in that order, mock-up first, Quiet first, heart + ⋮ on cards, Delete into the ⋮ sheet, a one-time tip,
Reserve unchanged. Then a design reset: eight principles, a cut list decided, Gen Z chaos paused. Mock-up on a
Design canvas, then a clickable prototype. Not checkable here: the real phone, real fonts and photos.

### Next session plan of 4 December 2026 (after 2.314; replaced after 2.315)
- **START HERE (4 December 2026, after 2.314): the design reset goes on, one part per version** (owner; `look.md`,
  "The design reset", parts 1 and 2; build exactly as `docs/designs/reset/SPEC.md` and the prototype's source next to
  it). Built: part 1 (2.313, calmer cards, delete with Undo) and part 2 (2.314, a wish's own page). Ask how 2.314 feels
  (TODO "Try 2.314") and tell the owner Claude's small choices (`look.md`, "Built in 2.314"), then **ask which part
  next** (pop-up): the list's top + settings cuts, Home, movement and gestures (back swipe and pulling the page down
  follow the finger). Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh. Gen Z chaos keeps its look.

### 3 December 2026: the design reset, part 1, 2.313
Owner chose one part per version (not one big version), cards + delete first, the phone's own back swipe for
gestures, removals in Gen Z chaos too. Built: Quiet cards with only photo, name, price, heart, ⋮; Delete as the red last
row in ⋮; delete at once with Undo (a shared list asks); Large cards and One-tap delete gone; the ⋮ tip. Checks:
`CalmCardsTest`. Not checkable here: the real phone, how the cards look and feel.

The plan before 2.316 (moved from the handoff's Next session):
- **START HERE (4 December 2026, after 2.315): the design reset goes on, one part per version** (owner;
  `look.md` "The design reset" parts 1–2, then `design-reset.md`; build exactly as `docs/designs/reset/SPEC.md` and the
  prototype's source next to it). Built: 2.313 cards, 2.314 a wish's page, 2.315 a list's top + settings cuts. Ask how
  2.315 feels (TODO "Try 2.315"), tell Claude's small choices (`design-reset.md`, "Built in 2.315"), then **ask which
  part next** (pop-up): Home, or movement and gestures; then the friend's page (its list top waits for it).
  Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh. Gen Z chaos keeps its look.

### 4 December 2026: the design reset, part 2, 2.314
Owner: 2.313 "Good, go on"; next a wish's page. Interview: details shown when filled, reactions under the price, Gen Z
opens it too, grow + shrink now, no-link and Co-op rules, notifications and chat cards open it, shimmer and offline.
Built: `WishPage*.kt`, photo zoom per the spec; found and fixed a message cancelled as the page closed. Checks:
`WishPageTest`, `WishPageScreenshotTest`. Not checkable here: the real phone, the movement's feel, real photos.

The plan before 2.317 (moved from the handoff's Next session):
- **START HERE (4 December 2026, after 2.316): the design reset goes on, one part per version** (owner;
  `look.md` "The design reset" parts 1–2, then `design-reset.md`; build exactly as `docs/designs/reset/SPEC.md` and the
  prototype's source next to it). Built: 2.313 cards, 2.314 a wish's page, 2.315 a list's top, 2.316 Home. Ask how
  2.316 feels (TODO "Try 2.316"), then **ask which part next** (pop-up): movement and gestures, the friend's page (its
  list top waits for it), the + / Add a wish sheet, Share. Prototype: https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh.

### SCREENS.md row before 2.347 (moved)
| A wish card (grid, rows, compact, Moodboard) | `ListWishItem.kt`, `CompactCard.kt`, `WishCardParts.kt`, `BoardCard.kt`, `ListLayout.kt` | done (2.313; Moodboard 2.343) |

### 7 December 2026: flaky checks, Co-op history tidy (2.349) (moved from HANDOFF on 7 December 2026, 2.352)
`StateObjects.kt`: all 35 objects with screen state made in `WishlistApp.onCreate` (`StateObjectsTest` finds new
ones); file-only check moved out of the app (`AddWishOrderTest`); `FriendChatMenuTest` waits for the app's start.
`CoopHistory.forget`: history and alert go on leave/delete/deleted for good, unless the wish is elsewhere. Copy slips
were already fixed in 2.338 (`CopySlipsTest`). The second flake's full error is lost: not reproduced in 4 busy runs.

### 7 December 2026: before 2.352 (moved from HANDOFF and prices.md)
- **BUILD NEXT (owner, 7 December 2026): a price checker that is never wrong silently** (`prices.md`, last section;
  TODO "Build"): start with (1) unconfirmed prices marked, then (2) learn each shop. Interview the risks first.
## A price checker that is never wrong silently (owner, 7 December 2026; planned, not built)
- **Build: a price checker that is never wrong silently** (owner, 7 December 2026; `prices.md`, last section), one
  session each, in this order: (1) unconfirmed prices marked on card and page, (2) learn each shop + cross-checks,
  (3) reports without files, (4) shop health list, (5) watch shops daily.

### 7 December 2026: lines replaced when the service key gave way to a reports password (owner)
- **After 2.352 (never wrong silently, `prices.md` last section):** check the owner ran `supabase-reports.sql` and saved
  the secret key (MAP "Price reports and shop health"); then `node tests/watch/reports.js health` and `list`, fix the
- **Save the Supabase secret key for Claude** (2.352): when Claude asks, paste the project's Secret key (Supabase:
  Project Settings, API Keys) into the secure form, never into the chat. Then Claude can read reports and shop health.
- Claude reads them: `node tests/watch/reports.js health | list | page <id> <dir>` (pages in the scratchpad only: the
  repo is public). The SECRET key (Supabase: Project Settings, API Keys) is the environment's network secret for
  `aspnmvmsvwbezdltykgx.supabase.co`, header `apikey`, no prefix (request_credential); never in chat or the repo.

### 7 December 2026: done the same evening (moved from TODO)
- **Run `supabase-reports.sql`** (2.352) in Supabase, then install 2.352: without it "Price is wrong?" can't send.
- **Save the reports password for Claude** (owner: no service key): run `supabase-reports.sql` (version 2), copy the
  long code under the editor, tell Claude "done", paste it into the secure form Claude opens (never the chat).
- **After 2.352 (never wrong silently, `prices.md` last section):** check the owner ran `supabase-reports.sql` (v2) and
  saved the reports password (MAP "Price reports and shop health"; never the service key); then `node tests/watch/reports.js health` and `list`, fix the

### COPY.md row before 2.354 (moved)
| P6 | Price page, report (2.182) | Price is wrong? (Saving the shop’s page…) · **Report a wrong price** This saves the shop’s page, as your phone reads it, to a file you can send to the app’s maker. Nothing is sent by itself. If you’re signed in to this shop inside Wishlist, the page can show your name. · Save and share · Couldn’t save the shop’s page. Check your connection. · Share sheet title: Send the shop’s page |
Then: reads via a password function, not the service key (saved, works); 2.353 reports send in the background.

### 7 December 2026: levels by what you saved + Zalando's sizes (2.350)
Levels count `savedFor` (only drops the app saw, capped by what you paid): €50/€200/€500/€1,000, one number for the line,
piggy and page; badge at the right end of Home's line; Iconic reset once (`Iconic.resetForSavings`). Zalando's report:
`sizesPrice` + `mayBe` in app and web (`prices.md`, last section). Web flake t4 noted in TODO.

### 7 December 2026: sizes with their own price (2.351)
Second Zalando report (blazer, sizes at two prices) + "pull down didn't fix it". Rule 5 let a wrong first reading from
the page's words lock in: the shop's own data now replaces it (`PriceWatch.OWN_DATA`). Sizes: the wish's size picks
its price, the link's size fills it in, "Choose size" on the wish's page (`ShopSizes`, `WishPageSize.kt`). `prices.md`.

### 8 December 2026: vibe-coding worries checked, library alerts
Owner asked what's wrong with vibe-coded apps. Point 2 (access rules) tested live as a stranger: nothing readable
(`sharing.md`, last section). Dependabot alerts only: `dependencies.yml` + `tests/deps/test.js`; the owner still
switches the alerts on (TODO). Article links couldn't be opened (network), read via web search instead.

### 7 December 2026: a price checker that is never wrong silently (2.352)
All five parts in one build (owner): greyed "Not checked since …" / "Choose size" (`PriceTrust`), the cross-check by
the product's name + learn each shop (`nameCheck`, `ShopPlaces`; doubted = never changes a wish), reports sent online
(`PriceReport.send`, `supabase-reports.sql`), shop health counts (`ShopHealth`), daily shop watch (`shop-watch.yml`).
Then: reads via a password function, not the service key (saved, works); 2.353 reports send in the background; 2.354 "Report wrong price".
Then (8 Dec): 3 Zalando reports → 2.355 the price by the name, old-price labels never taken (`prices.md`).

### 9 December 2026: stuck and wrong prices after 2.355 fixed (2.356)
Owner: "prices work worse than before". 4 Zalando reports read via `reports.js`: "Vanaf" read nothing, the name's price
ran into a recommended jacket (€39.99), a price taken for typed never changed, rule 5 never let the name replace data.
Owner: "the shop's price always wins", "take the from price". Built in both readers + `judge` + a steadier hidden
browser (`prices.md`, last section). Zalando can't be opened here or from GitHub (403), so the fix rests on the reports.

### Replaced notes, 16 December 2026 (after 2.361; kept word for word)
  `shop-logos` (`gh api`), look at `shops-sheet.png`, fix every logo that isn't crisp (`logo` in `shops.json`),
  commit the logos; then step 2, the tab itself (TODO). Then the new Add a wish (TODO; all decided).
### 16 December 2026 (latest): flaky check fixed; shopping tab step 1 (no new app version)
Fixed TODO's flaky `t4.js` check (a race with the refresh). Owner showed Giftful's shops; decided: Rule 7 broken for
shop logos, full-colour blocks without names, ~500 shops that ship to NL, kinds, hidden when broken
(`shopping.md`). Built step 1: `web/shops/shops.json` (603), `tests/shops/` tile maker, daily `shops.yml`.
Reports password missing here. Then decided the new Add a wish (Giftful-like labels, photo row; `shopping.md`, TODO).
  shops, the full-colour tile maker and the daily "Shop check" on GitHub. Left: the logo run ("Make the logos"),
  Claude checks `shops-sheet.png` by eye and fixes every logo that isn't crisp, then commits the logos.
  labels above the boxes, a row of up to 5 product photos + a camera block, Price | Save to, size chips, Private for
  My wishlist only, no More details, the link box hidden when known; Edit wish gets the photo row too (owner).
  Both readers give the photos (Rule 2). Its own session; screenshots before and after.
- **Shopping tab (16 December 2026, `docs/decisions/shopping.md`):** download the "Shop check" logo run's
- **The new Add a wish (owner, 16 December 2026; `docs/decisions/shopping.md` "Add a wish, the new form"):** decided:

### Replaced notes, 17 December 2026 (kept word for word)
- **Shopping tab (16 December 2026, `docs/decisions/shopping.md`):** first ask the owner about the logo run's result
  (TODO "Shopping tab, step 1": 403s from GitHub's computers, the download host); then fix the 404 / unknown
  addresses, check the sheet, commit the logos; then step 2, the tab itself (TODO). Ask how 2.361 feels (TODO).
### 16 December 2026 (latest): flaky check fixed; shopping tab step 1; the new Add a wish (2.361)
logo run: 376 work, but 104 403s look like GitHub being blocked (ask). Built 2.361, the new Add a wish: photo row,
- **Shopping tab, step 1 (shops and logos, 16 December 2026; `docs/decisions/shopping.md`):** built: 603 candidate
  shops, the full-colour tile maker and the daily "Shop check" on GitHub. The first logo run (16 December) said 376 of
  603 work, 167 of those without a sharp logo; 104 "failed" with error 403 (Zara, H&M, Bol.com, Albert Heijn…): most
  likely GitHub's data-centre computers are blocked, not phones. Ask the owner how to tell (not hide them on that
  alone); 52 gave 404 and 17 an unknown address: wrong addresses in the list, fix. The `shop-logos` download is on a
  host this session can't reach: ask the owner how Claude gets `shops-sheet.png`, then fix logos and commit them.

### 13 December 2026: confirmed prices win; reports fix; the backup works again (2.360)
Owner: wrong prices again ("ALWAYS correct"), and backup error e-mails. Reports #10–11: right reading, wrong price kept.
Owner chose: a confirmed price (data + name agree) always wins; a report fixes the wish at once; reports carry the
app's notes (`PriceFix.kt`, `prices.md`). Backups (Wishlist-backups): failing since 22 Nov, fixed, run proven.

### The plan at the start of the 19 December 2026 session (done in 2.364)
- **Shopping tab step 3 (19 December 2026, `shopping.md` last section), in progress; pick up here.** Steps, each
  pushed on its own: (1) decisions written ✔; (2) the tab: All shops | My shops, chips, grid with names, + / tick with
  Undo, My shops greyed broken shops, Recently opened row; (3) "Add the logo yourself" (HeroEditor, square);
  (4) the logo hunt: every shop without a sharp logo or with an unreadable one gets a hand pick (`logo`, `wiki`, `si`
  in `web/shops/shops.json`), then the "Shop check" run with "Make the logos", read the sheet, repeat. Tick each step.

### 23 December 2026: the + sheet, mock-up only
Owner compared the + sheet with Giftful's: too much text, and the app's menus feel "stock". Claude: a choice deserves
cards, a ⋮ menu calm rows. Made a mock-up with three versions, dark and light. Owner: the stamp and the piggy bank go
(noted, not removed yet). No app code changed.
Next session, as it stood then:
- **After the + sheet mock-up (23 December 2026; `design-reset.md`, last section):** the owner picked A2
  "Outlined"; once the lines under Wishlist and Group are confirmed, build it. Also ask what replaces the "Got it!" stamp and the piggy bank (both go) and if the padlock stays.

### 17 December 2026 (later): every shop a logo (2.363)
Owner: "I want all the logos why aren't they there?" Found: Wikipedia refused 507 lookups (asked too fast), the logo
run's results were lost (it started from an old commit and clashed with the daily save), and one missing logo stopped
a phone's download. All fixed; owner chose all four extra sources (Simple Icons, Google, homepage logo, Claude's hand
picks). Pretend shops check each source (`run-local.js`, 19 checks).

### 23 December 2026: line replaced when the softer app was built (word for word)
- **First: the softer app (23 December 2026; `design-reset.md`, last section):** warm grey and the
  details are picked; the owner looks at round 2 ("Your choices") of the mock-up. After their yes: build it.
- **Say yes to the softer look (mock-up, 23 December 2026):** https://claude.ai/artifact/PDXsyd5j5XMreP56GeFMkG, page
  "Your choices"; then Claude builds it.

### 19 December 2026: the Shopping tab redone (2.364)
Owner unhappy with the tab; interviewed: All shops | My shops, chips, names under logos, ~600 checked shops, every logo
crisp (blurry real logo only as a last resort). Built; then the owner dropped the + on every tile ("obligated to do
something"): a bookmark in the shop + hold a tile, a tiny check mark. Found and fixed: 21 blank tiles, Mango cut off,
tiny words; logos from Wikipedia articles. Logo run started for the hunt.

## The plan during the design rounds (moved 2 January 2027)
- **START HERE: the overhaul (1 January 2027; `overhaul.md`, "The design book").** Screen by screen: the wish page is
  picked ("Beside the price"); Home too (One leads, Nunito, slim pill); the wishlist is Loose photos; New wishlist is One sheet; holding a wish is picked; wishlist settings are done; menus unfold where you tap; a wish's menu is done; the top of a wishlist is done; sharing, adding a wish the + on Home, editing a wish, the photo editor, price history, price changes, Friends and a friend's page and wishlist, reserving, reserved gifts, Messages, a chat and Notifications are done; wishlist groups is done; gift exchange is done; shops is done; bought, received and the bin is done; importing wishes too; your profile too; App settings too (Gen Z chaos, Green and Black stay); Gen Z chaos in the new design too (everything on tilted cards); the first time too; empty, offline and errors is done; the whole app together is with the owner (one clickable app), then the build; one topic per round. End each round with the ticked list (`overhaul.md`, end). Each step includes its sheets; one build, no test app. Push back when you know better (owner). Then the next screen on the
  route, in the same book page; no rules fixed yet, skip no screen. Build nothing before the whole app is clickable and approved.

## "Next session" until the overhaul (2.265 to 2.366), moved here with version 3.0
- **START HERE: building the overhaul (`docs/decisions/build.md`: how, and how far).** The owner approved the whole design
  book on 1 January 2027: build it all in one go, no more rounds, no test app; they give feedback on the finished app.
  Everything stays behind `NewApp.on` (false) and `[skip ci]` until it is complete.
- **After 2.366 (23 December 2026, the softer app; `design-reset.md`, last section):** ask how the warm grey feels (not
  brown?), and Home without numbers, people without boxes and the soft + (TODO "Try 2.366"). Gen Z chaos is untouched.
- **After 2.365 (23 December 2026; `design-reset.md`, last section):** ask how the + sheet, the Paste button and the
  message instead of the stamp and piggy bank feel. If the outlined cards feel right, ask whether other "choose what to
  make" moments get them; the ⋮ menus stay calm rows. Always ask with pop-up questions, texts too (owner reminded us).
- **After 2.364 (19 December 2026, the Shopping tab redone; `shopping.md` "Step 3"), pick up here:** built and pushed:
  All shops | My shops, chips, the lazy grid with names and letter strip, saving with the bookmark in a shop or by
  holding a tile (the + was tried and dropped the same day), My shops with faded broken shops, Add shop with "Choose a
  logo" (HeroEditor). Left: the logo hunt (TODO "Every shop a crisp logo"): a "Shop check" run with "Make the logos"
  was started after the push; when it finishes read `tests/shops/review/shops-report.md` ("No logo at all", "Only a
  blurry logo") and the sheet, then hand-pick (`logo`, `wiki`, `si` in `web/shops/shops.json`) and run again. Wikidata
  refuses Claude's sessions ("too many requests"): pick from the sheet and known Commons files. Ask how 2.364 feels.
- **After 2.363 (17 December 2026, every shop a logo; `shopping.md` last section):** a logo run was started with
  the new sources. Read `tests/shops/review/shops-report.md` ("Where the sharp logos came from", "What Wikipedia
  answered") and the sheet (each tile shows its source), and pick a logo by hand for every shop still missing one
  (`logo`, `wiki` or `si` in `shops.json`; TODO). Ask how the Shopping tab (2.362) and Add a wish (2.361) feel.
- **After 2.360 (13 December 2026):** ask whether the GANT and Gestuz polos now show €139.95 / €83.95 (TODO "Try
  2.360"); then `node tests/watch/reports.js list`: new reports now carry "app's notes:" (the cause). The weekly backup
  failed 22 Nov–13 Dec (restore check raced the scratch database's restart); fixed and proven 13 December.
- **After 2.358 (11 December 2026):** ask whether the LEANNE blazer keeps the price of the owner's size (TODO "Try
  2.358"); if it greys "Not checked since …" for days, Zalando's hidden-browser page lacks the size prices: ask the
  owner whether to try reading the size from the page's own size picker (not built; Zalando can't be opened here).
- **After 2.357 (10 December 2026):** ask whether the Larson ring now fills in $349.99 (plainly or "Check this price"),
  and whether the Price field feels right (TODO "Try 2.357"). If "Check this price" shows, the phone sees the page
  differently (euros?): ask the owner to share what the shop's page shows on the phone.
- **After 2.356 (9 December 2026):** ask whether the four Zalando wishes now show the shop's price (TODO "Try 2.356");
  then `node tests/watch/reports.js list` for new reports. Every new report: a hand-made page in `same-answers.json`.
- **After 2.352 (never wrong silently, `prices.md` last section):** the owner ran `supabase-reports.sql` (v2) and saved
  the reports password (works, 7 December; MAP "Price reports and shop health"; never the service key); then `node tests/watch/reports.js health` and `list`, fix the
  worst shops in both readers (a hand-made page in `same-answers.json`), add their links to `tests/watch/links.json`.
- **After 2.351:** ask how levels by saving feel (TODO "Try 2.350") and the sizes (TODO "Try 2.351"): did the jacket
  reach €63.99 and does a shared Zalando link fill in the size? If a link has no size, ask for a shared link to see
  whether Zalando's share puts the size in it.
- **GEN Z CHAOS IS THE 2.312 APP (owner, 4 December 2026; `design-reset.md` last section).** Quiet keeps the design
  reset; chaos looks and works as 2.312 on every screen 2.313–2.320 changed. A feature touching those screens: ask the
  owner each time, chaos too or Quiet only? Stage D is for Quiet only.
  Since 6 December 2026 chaos is frozen instead: Quiet only, no more asking (the bullet below).
- **NO PATCHWORK APP (owner, 4 December 2026): every screen must match the design reset.** Stage D in
  `docs/ROADMAP.md` (shared parts, a guard check, the matching round, the same movement everywhere, a picture sweep, a
  journeys polish), decision in `design-reset.md` (last section), every screen's status in `docs/SCREENS.md`. Stage D
  starts once the prototype's parts below are built; until then every screen you touch uses the new parts and gets
  its line in `SCREENS.md` updated. Never skip it, never build a new screen in the old style.
- **After 2.340 (6 December 2026):** ask whether links fill in again (2.339) and whether the Baracuta link reads now;
  if not, ask for the "Send the shop's page" file. Ask how Co-op price history feels (TODO "Try 2.340").
- **NEXT (after 2.349):** the flaky checks, the copy slips and Co-op price history are done (owner: "Fix 1 and 2 in
  one session"). Next recommended: the app's final name (owner's projects, TODO), or a smaller fix from TODO.
- **After 2.341:** ask whether older wishes show "About this product" after a day (or a pull down), and whether
  anyone misses the notes (gift exchanges without a link lost "Note for your Secret Santa"; TODO "Try 2.341").
- **START HERE (6 December 2026, after 2.338): the deep dive is built** (`experience-review.md`, last sections; 2.338
  built all of it in one version, as the owner asked: "Build everything"). Ask how 2.338 works (TODO "Try 2.338"). The
  Co-op Shopping list is scratched (owner). Nothing else from the review is left; then Stage R / Stage 4 of the roadmap.
- **GEN Z CHAOS IS FROZEN (owner, 6 December 2026, the deep dive):** Quiet only from now on; don't ask "chaos too?"
  any more. Safety and crash fixes still go to both apps.
- **2.312 (1 December 2026), read first.** Built: one wish menu for every list, Mark as bought / received, the pink
  piggy bank, Home's "Saved", "Bought & received" (`prices.md`, last section). Ask how it feels (TODO "Try 2.312"),
  then go on with Sold out / back in stock (below).
- **2.311 (30 November 2026, night), read first.** Since added (`prices.md`, last section). Ask how the red drops and
  "−20%" since added look on the phone (all views, Gen Z chaos), and whether the Co-op lists look right after
  everyone updated. Then go on with Sold out / back in stock (below); "Price drop for givers" gets only a drops switch.
- **30 November 2026 (evening), read first.** Built: 2.308 (the to-do fixes), 2.309 (Historic low), 2.310 (a Co-op
  wish opens from a notification also the first time). Next: the other four of `docs/decisions/five-features.md` in
  order, one version each: **Sold out / back in stock** (new wish field, Rule 1 everywhere incl. `web/edit.js`; Fetch +
  parse.js together, Rule 2; two readings), Price drop for givers, Reservations run out (server script), Shopping list.
  Ask how 2.308–2.310 feel (TODO "Try 2.308"). The owner asked "Build everything": go on without asking again.
- **2.307:** ask whether the top of the screens in Gen Z chaos looks clean now (the status bar strip; not seen here).
- **2.305–2.306:** ask whether the levels page now fits and feels roomy enough on the owner's phone.
- **2.304:** ask whether holding a wish now feels right (ticked at once; moving drags). `wish-cards.md`, last section.
- **2.302–2.303:** ask how the livelier levels page and the lilac twinkle look on the phone (`home-and-kinds.md`, last section).
- **2.301:** Total value always opens the levels page (serendipity, owner). Ask if it feels right below €1,000.
- **2.300 (27 November 2026):** did the owner run `supabase-together.sql` (version 2)? Ask how the levels page, the "You're
  Iconic" pop-up and the three prizes feel (`home-and-kinds.md`, last section: tell what Claude decided while building).
- **2.299 (27 November 2026):** ask how the value levels look on the phone (label, icon, the line's glide) in the owner's
  style, and whether the Home card got too tall (`home-and-kinds.md`, last section).
- **2.298:** ask whether reactions now always show at once and how "+ React" looks.
- **2.297 (27 November 2026):** ask how "Delete wish?" feels (photo, tickbox, the one-time message) and whether the red
  buttons look right. Open risk told to the owner: the browser's gift exchange page deletes a wish without asking or Undo.
- **2.296 (27 November 2026):** ask whether tapping a price summary now opens the right list (`prices.md`, last section).
- **Owner, 26 November 2026: four ideas chosen to plan**: planned on 30 November 2026 (`five-features.md`), see the top.
- **2.295 (26 November 2026):** one "Invite people" sheet everywhere and whole list names (`people.md`, `look.md`,
  last sections). Ask how both feel. Then **sketch and ask** (owner chose all four): group settings, cover photo
  buttons, the gift exchange before the draw, Import; build nothing before the owner picks a sketch.
- **2.292: ask how the animations feel on the phone** (`look.md`, last section). Then ideas 7 and 11 (interview first).
- **Owner, 24 November 2026: ideas 7 and 11 next** (`ideas.md`, last section; `people.md`, last section): interview
  first. Ask how the chat's + and the wishlist card feel on the phone (2.287), and how the padlock animation
  feels (2.288).
- **Next build, owner's choice (23 November 2026, `prices.md` last section): sizes with their own price** (pick and
  track the size, "from €…" + "Choose size" until picked), **two readings within one check**, a grey "Price from 3 days
  ago" note. First ask the owner for the "Price is wrong?" file of the La Vie est Belle page if not sent yet.
- **2.285–2.286 (23 November 2026).** Red ribbon; one tap on "Reserved by you" opens the "Unreserve?" pop-up with an
  opening padlock (2.286 replaced 2.285's two taps). Ask how the pop-up and its padlock feel.
- **2.284 (23 November 2026), read first.** Reservations on the button, new wishes per list with the purple "NEW"
  ribbon, person icons in list pickers (`wish-cards.md`, last section). Ask how the ribbon and the darkened "Reserved"
  look in each theme, and whether the smaller "Reserved by you" on narrow cards reads well.
- **2.283 (23 November 2026), read first.** The shorter Co-op form with "Add friends" (`home-and-kinds.md`, last
  section). Ask how it feels, and whether any other screen still has a plain "+ …" line (owner's rule: none anywhere).
- **2.282 (23 November 2026), read first.** The price tracker after bol.com's false "−20%" (`prices.md`): variants with
  tracking bits, never "from"/lowest prices, rule 5 "same place on the page". Ask whether the pot shows €8.09 now.
- **2.281 (22 November 2026).** New + menu lines (`home-and-kinds.md`, last section). The personal link preview
  is dropped (owner). Ask how the new + menu lines read on the phone.
- **Ask first:** which numbers of the idea list (`ideas.md`, last section) the owner wants to plan; explain gladly.
  Children's lists: later. R7 and the Play Store: "neither yet" (owner, 22 November 2026).
- **2.280 (22 November 2026).** The owner's review (`look.md`, last section): search starts at the last shop, two pages
  with the big title, own buttons, unused code gone, shared row parts (`Rows.kt`), GitHub keeps Robolectric's file.
- **2.279 (22 November 2026), read first.** Every picker is a bottom sheet (`look.md`, last section; `PickSheet.kt`).
  Ask how Move or copy (and ← back from "Move to…") and the other pickers feel, and whether the pop-ups that stayed
  (listed there) are right. Light-mode sheet titles were grey before: ask if any text still looks grey.
- **2.278 (22 November 2026).** Thin lines between rows in every grouped block (`look.md`, last section). Ask whether
  Move or copy and the menus read as separate rows now in dark mode. Open: choices as sheets (TODO, owner skipped).
- **2.277 (22 November 2026), read first.** Search the shops (`docs/decisions/shop-search.md`). Ask: does each shop in
  the row show its own results (the search addresses couldn't be opened from here), does bol.com load or need "Open in
  Chrome", is the fading row clear? Owner said every earlier version has been tried: the "Try …" to-do items are gone;
  the owner reports what they notice. Earning money was discussed, nothing decided (same file): ask before building.
- **2.276 (21 November 2026), read first.** One style guide for the whole app (`docs/STYLE.md`, the owner's page
  https://claude.ai/artifact/CfZBnhRcVPydi8YVtjfV2H, `look.md` last section). Ask how menus as sheets, the ✕ rule,
  buttons sized to their words, empty pages and big titles in Gen Z chaos feel. Every new screen follows the guide.
- **2.275 (21 November 2026), read first.** The owner's style guide page: https://claude.ai/artifact/CfZBnhRcVPydi8YVtjfV2H
  (rules in `docs/STYLE.md`). Ask how Move or copy feels (action first, the wish on top) and how dialogs look in both
  styles now (Gen Z chaos changed most). New screens follow the guide; `DialogRulesTest` guards the dialog rule.
- **2.274 (21 November 2026).** Ask whether tapping a price-drop notification or a chat card now shows the whole wish
  in every view. Open: bol.com refuses the app's built-in browser (Chrome works); options given, owner chose none yet.
- **2.273 (21 November 2026), read first.** Ask how Personal / Co-op reads, Home's tabs (they appear with a second
  kind), and taking chosen wishes out (✕, or untick in the picker) (`home-and-kinds.md`). Lesson from the owner:
  before reporting a feature done, also try changing your mind (undo, remove, go back) and say what's missing.
- **2.271–2.272 (21 November 2026).** Ask how New wishlist feels now (one page, Personal / Shared, the card, Privacy)
  and whether form sheets stay open as wanted (X, pull tab, Back asks). Other forms could also report "something
  typed" for Back (group, exchange, settings, profile): ask (`screens.md`, last section).
- **2.270 (21 November 2026), read first.** Did the owner run `supabase-features.sql` (version 2)? Ask how "Chat
  about this wish" feels on a shared wishlist (the picker, Add friend, one person straight to the chat, offline) and
  whether the names in the title font look right (`wish-cards.md`, `look.md`, last sections).
- **2.269 (21 November 2026), read first.** Ask how sharing a link feels now (name and photo first, "Looking for the
  price…", Save waiting with "Getting the price…"), above all on a slow shop shared twice (the second time should be
  faster), and whether the list summary's numbers now match Home (`look.md`, `screens.md`, last sections).
- **2.268 (20 November 2026), read first.** Every new or changed screen needs a screenshot test with
  `compose.guard(...)` (MAP), so the layout inspector covers it. Ask how the cards look now (all views) and whether "I
  have it" feels right. If GitHub's `layout` job fails, read its report (the job's log) before anything else.
- **2.266 (20 November 2026), read first.** Ask how "Chat about this wish" feels (the card above the typing bar, tapping
  a card in the chat), the Home swipe, and the notifications (no more dead ends). The owner has the list of every
  notification (given in the chat): ask which to change or drop, and build that (`docs/decisions/notifications.md`).
- **2.265 (20 November 2026), read first: Screenshot to wish** (`docs/decisions/screenshots.md`). Ask how it feels:
  share one screenshot, then several (from the gallery, Instagram, a shop app), the mini cards under the photo, Skip,
  "Stop adding?", the "added" notes, and that every wish now needs a name. Open: a link shared with several pictures
  (owner skipped it; ask if it comes up). Then the price-reading findings below.
- **The data rebuild is done (owner, 19 November 2026; 2.256–2.263; `docs/decisions/roadmap.md`, last section).** Ask
  how 2.256–2.263 and the screen rebuild behave on the phone (TODO "Try …"). **Next (owner's choice): the two price
  reading findings as their own version** (TODO "Found while checking Import"): kr/zł on .se/.pl shops get kronor/złoty,
  Amazon …/Name/dp/…/ref=… trimmed to /dp/…; in `FetchText.kt` and `web/parse.js` together, a case each in
  `tests/shared/same-answers.json`; then `FetchSameTest`'s record changes in exactly those lines (re-record, read the
  difference). Then what a team would still do (TODO): real-phone checks, fewer web copies.
- **The rebuild (owner, 18 November 2026; `docs/decisions/roadmap.md`, last section).** Point 2 done: version stamps in
  every script + `server-check.yml` (owner ran all 17; issue closed). Point 1: **Home done in 2.233** (7 small files,
  `HomeModel`, pixel-identical). Ask whether Home behaves the same after a day or two; then the next screen (ask which:
  Friends / Profile (done in 2.235), the open list (done in 2.236), gift exchange (done in 2.237), wishlist groups (done in 2.238), Messages (done in 2.239), the photo editor (done in 2.240; Data.kt waits for its own plan, owner), My shops (done in 2.241), the building blocks (`Styled.kt`, done in 2.242), `Themed.kt` (done in 2.243), the frame (`AppScreen.kt`, done in 2.244), the wish cards (done in 2.245), the wish form (done in 2.246), the styles (`Design.kt`, done in 2.247), a friend's list (done in 2.248), App settings (done in 2.249), covers (done in 2.250), the price page (done in 2.251), gift invitations (done in 2.252), shared list dialogs (done in 2.253), reactions (done in 2.254), Overview (done in 2.255: every screen is done; next the owner tests, TODO "Try the rebuild", then the data part, TODO "Later, remind the owner"), or `ListScreen.kt`), same method: before/after
  screenshots compared pixel by pixel, a state holder, bug fixes only. **2.234: guards** (`ArchitectureTest`: files
  under 400 lines, 29 frozen in ALLOWED; REBUILT screens only draw; `checkup.yml` quarterly). Each rebuilt screen
  joins REBUILT and leaves ALLOWED.
- **2.231–2.232 (18 November 2026).** Home's numbers on a card; card buttons in one order (Reserve left, ⋮ last). **Next, owner's choice:** fix the review points, 1 and 2
  first (split the big files and move screen state out of the shared objects; a version record of the server scripts).
  Interview on the plan before starting (big build, one screen at a time).
- **2.230 (18 November 2026, late night), read first.** Profile as rows, Home blocks + My wishlists | Shared swipe,
  AliExpress shares open Add a wish (`docs/decisions/settings-profile.md`, last section). Ask how they feel. Open: the
  AliExpress photo shows its logo; ask the owner for the page file ("Price is wrong?" on that wish's price page).
- **2.229 (18 November 2026, night), read first.** Compact Reserve pills, Add to my wishlist, one reaction, Import last
  in the + menu (`docs/decisions/people.md`, last section). Ask how they feel on the phone.
- **2.228 (18 November 2026, evening), read first.** Themes now a neutral matched grey with colour on the elements,
  Black mode, Teal, a real Gen Z block; App settings redone as six rows with pages (decisions: `look.md` and
  `screens.md`, last sections). Ask how both feel on the phone; the 2.227 entry below is superseded by this one.
- **2.227 (18 November 2026, later), read first.** Themes made deep (one hue everywhere, light = pastel) and theme
  blocks minimal (`docs/decisions/look.md`, last section). Ask how they feel on the phone in each theme, light and
  dark (colours on a real screen can't be judged here). Then Import step 2 below.
- **2.226 (18 November 2026), read first.** Import step 1 is built (`docs/decisions/import.md`). Ask how it feels on
  the phone (paste a GoWish/Giftful/Amazon link, share one from their app, text from notes) and whether the owner
  made the six PUBLIC test lists yet (TODO, "Import, step 2"). With the links: fill `tests/import/lists.json`, see the
  real pages through the daily check, write one reader per site in `web/import/reader.js` (raise VERSION). This
  session couldn't open gowish.com (blocked here): GitHub's computers can.
- **2.221–2.225 (17 November 2026, evening), read first.** The approved plan (`docs/designs/plan-2026-11-17.md`,
  steps 1–5) is built: centred chip text, My own / With others, the full-width form sheet (+ menu forms, Wishlist
  settings, list menu), the settings sheet, five themes + Gen Z with a Theme screen. Ask how each feels on the phone
  (fonts, tints and sheets can't be seen here). Step 6 left for now. Known limits: the Theme row opens App settings with
  the Theme screen on top (Back then shows App settings); New group / New gift exchange: only their first step is a
  sheet; a form's typed text is lost when switching My own / With others.
- **2.219 (17 November 2026), read first.** Ask whether every dialog's buttons now read well (Share, Move, Profile),
  and how "About me" under the name looks. Then build the agreed collab merge (`docs/decisions/sharing.md`, last
  section), built in 2.220: ask how "Who is it for?" feels, and whether the name should also reach the other members'
  phones (needs a server script).
- **2.214 (16 November 2026), read first.** The owner's review (`docs/decisions/screens.md`, last section): ask how
  "Love it", the tip, dragging (can't be felt here), Move or copy…, the Friends icon, Gen Z settings cards and the
  chat feel. Then the chosen next features: Sold out / back in stock, then Screenshot to wish
  (`docs/decisions/ideas.md`, "Solo use"); interview on risks first. Ask how the wish form (2.216), friend page (2.217) and Home (2.218) feel. Next big one: a wish's own page (TODO).
- **2.213 (15 November 2026), read first.** "♥ Love this" replaced "Top wish" (app and web). Ask how it reads.
- **2.212 (15 November 2026).** Sheets, price page and wish form rebuilt (`docs/styles/identity.md`, last
  section). Ask how they feel; the remaining drop-down menus elsewhere (e.g. a category's menu) could become sheets too.
- **2.211 (15 November 2026).** The owner's first look at 2.210 is fixed (`docs/styles/identity.md`, last
  section). Ask how 2.211 feels; then the open points below.
- **2.210 (15 November 2026).** The app's own character is built (`docs/styles/identity.md`). Ask how it
  feels on the phone, above all the fonts (can't be seen here), the press feel, the large titles and the dialogs. Open:
  the wordmark and app icon (owner: decide later), the warm voice for the remaining texts, the web pages' look.
  "Put back the look of 2.209" = commit `f5a6fc1`.
- **2.209 (15 November 2026), read first.** Ask how the owner's review fixes feel on the phone. Then the brainstorm the
  owner asked for: plan "chip in" and suggestions to improve "gift ideas for others" and "about me for givers" (they
  partly exist, `docs/TODO.md`), interviewing with pop-up questions. Before every push: screenshots of both styles
  with worst-case data (long names, big amounts, no photo), as promised to the owner.
- **2.208 (15 November 2026):** ask the owner whether the profile sheet now reads well in dark mode, then go on below.
- **Quiet polished (14 November 2026, 2.207), read first.** Built to the approved plan (`docs/styles/quiet.md`).
  Ask the owner how it feels on the phone (step 6 of `docs/DESIGN-STYLES.md`) and fix what they send. Then Gen Z
  chaos, the same way, with the partner's input (it is pixel for pixel unchanged so far).
- **Before that (14 November 2026, after 2.206).** The owner was disappointed by the design styles of
  2.199–2.205: 2.206 keeps only **Quiet** and **Gen Z chaos** (others → Quiet; code in git history, `057fe42`). The
  next design style is made **one at a time, to a professional standard**: follow `docs/DESIGN-STYLES.md` step by step,
  with its owner checkpoints (brief, style brief, specification and mock-ups before any code). Don't start without the
  owner's choice of style. Gen Z chaos is saved in `themes/gen-z-chaos/`: ask before changing it.
- **START HERE (12 November 2026, late night, after 2.198).** The review's part 2 is built (2.197, 2.198). Ask how
  2.195–2.198 feel on the phone, then continue the "logical experience" review (owner: "help me discover those")
  or what the owner wants next: show all of `docs/TODO.md` when asked. Known limit: Undo of "Moved to Received gifts"
  brings the wish back to its original list only (its copies on other lists don't come back).

### 23 December 2026: the + sheet, Paste, no stamp or piggy bank (2.365)
Owner: + sheet too much text, menus feel "stock"; three rounds of mock-ups, chose A2 "Outlined" (nothing "trying too
hard") and benefit lines by pop-up. Stamp and piggy bank out in both styles, the saving is in the Undo message; found:
Bought & received couldn't show messages (fixed). Paste button in Add a wish replaces the chip. Owner had to remind
Claude to ask with pop-ups.
