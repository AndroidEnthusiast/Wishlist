# The map of the app until 2.366, word for word (the code parts were replaced with the overhaul, January 2027)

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

All in `app/src/main/java/com/wishlist/app/` (each item as it was listed in `CLAUDE.md`).

### Frame, screens and moving between them
- `MainActivity.kt` (only sets up the app and reads Intents, since 2.163)
- `AppScreen.kt` (`App`: routes, bottom bar; rebuilt in 2.244) + `AppPopups.kt` (app-wide pop-ups) + state holder `AppModel.kt` (`AppState`: which pop-up is open, `go(Deep)`, opening lists, groups, exchanges, friends and notifications, `startUp`; `AppSaved` keeps the pop-ups over Android closing the app)
- Movement (design reset part 6, 2.318): `Motion.kt` (the numbers), `Moving.kt` (`Moving` for places inside a screen with back following the finger, `Back`;
  `MovingLayer`, the dim and the left-edge shadow of every screen), `Nav.kt` `screen(…)` / `WithBar` / `LocalBarSpace`
  (the bottom bar lies still under every screen), `Waiting.kt` (grey shapes instead of spinners), `Feel.kt` (press to
  96.5 %), `CardMotion.kt` (a deleted wish leaving, Undo arriving with the blue ring), `WishPage.kt` (`WishPagePull`).
  Check: `MovementTest`.
- `Deep.kt` (every way into the app: notifications, links, shared text → `deepOf` → `App.go`)
- `Places.kt` (since 2.193: where you are inside the tabs, owned by `App` with `rememberSaveable` and read as `LocalPlaces`; `FriendCache`, a friend's loaded lists; `ChatOnScreen`, the chat on screen for the message check, 2.194). Screens open other screens with `LocalGo` (`Deep.kt`, 2.192).
- `Nav.kt` (screens as routes, Navigation Compose: Profile, App settings, Bin, Notifications, Received gifts, Gifts I reserved, Price changes, a list's settings, a list opened from its link, the tabs Messages/My shops/Friends, a wishlist group, Gift exchanges, Home, the open list: every screen since 2.160; ROADMAP Stage 1). The app's checks never reach the real server (`Cloud.noServerInChecks`) and run with animations off
- `KeepPlaces.kt` (an open chat, a friend's page, a gift exchange and Home's page come back after Android closed the app; new screen state goes in the route or `rememberSaveable`, never in a new global object) *(Removed in 2.193: where you are inside a tab now lives in `Places.kt`, owned by the screen; moving between screens goes through `LocalGo` in `Deep.kt`, 2.192.)*

### Your lists and wishes
- `ListScreen.kt` (the open list; rebuilt in 2.236: layout only) + `ListModel.kt` (its state holder: category, search, selection, open dialog, Reserve, Love, view, sort; `shownWishes`, `keptOrder`) + `ListWishItem.kt` (one wish's card and buttons) + `ListDrag.kt` (drag to reorder) + `ListViewButtons.kt` (view switch, a wish's ⋮); checks `ListModelTest`
- `Overview.kt` (`WishFocus`: a wish opened from elsewhere scrolls into view and glows, `GlowBox`, `Placed`); the page of all your wishes (`OverviewScreen.kt`, `OverviewModel.kt`, `placedWishes`, `ProfileSummary`) went in 2.316
- `WishCards.kt` (wish cards; split in 2.245: `CompactCard.kt` the grid, `RowCard.kt` Rows (`WishCard.kt`, Large cards, removed in 2.313), `CalmCard.kt` (Quiet's hearts, design reset), `MoreTip.kt` (the ⋮ tip), `ListTop.kt` (a list's bar, big name and grey line, 2.315), `WishPage.kt` + `WishPageBody.kt` + `WishPageModel.kt` + `WishPageSources.kt` (a wish's own page, 2.314; the host sits in `AppScreen.kt`), `WishCardParts.kt` (`CardButtons`, `cardIcon`), `WishPriceLine.kt`; `WishCards.kt` keeps the shared bits: `Reserving`, `reserveButton`, `priceRose`)
- `CardLabels.kt` (2.268: the labels of every wish card: `PictureTopRow`, `StatusLine`, `PriceAndOld`, `PriceThenButtons`); checks `CardLayoutTest`
- `AddWish.kt` (Add/Edit wish, 2.319) + `AddWishParts.kt` + `PlusSheet.kt` + `PlusMenu.kt` + state `WishFormModel.kt`; ⋮ Category: `WishCategory.kt`; checks `AddWishSheetTest`, `WishFormModelTest`, `WishFormScreenshotTest`
- Chat about this wish (2.266): `ChatWish` in `Chat.kt` (the wish inside a text message, `"w"`; wish cards carry `code` and `id`), `Deep.WishIn` → `AppState.openWishIn`, the ⋮ row "chat" in `WishSheet.kt` (`FriendScreen(chatWith = …)`); checks `ChatAboutTest`
- Home's swipe under the divider: `HomeSwipe.kt` (`swipesPager`); checks `HomeSwipeTest`
- Screenshot to wish (2.265, `docs/decisions/screenshots.md`): `Deep.Shots` (pictures shared in, at most 10) → `ShotsFlow.kt` (pick screen, then `HeroEditor` and `WishDialog` with `step`/`onSkip`) + state holder `ShotsModel.kt` (`ShotsState`); the editor's live mini cards and "added" note in `HeroEditorPreview.kt`; checks `ShotsModelTest`, `ShareEntryTest`, screenshots `ShotsScreenshotTest`
- Your own data (`Repo`; split into parts in 2.256, the data rebuild, owner 19 November 2026; nothing on screen changed):
  `Wish.kt` (`Wish`, `wishToJson`/`wishFromJson`, `money`), `Data.kt` (`Repo`: the front door; `load`, `persist`,
  `memory`), `RepoLists.kt` (`OwnLists`: your lists), `RepoCopies.kt` (`OwnCopies`: one wish on several lists),
  `RepoBin.kt` (`OwnBin`: bin, Undo, Received gifts), `RepoCats.kt` (categories), `RepoPrefs.kt` (`AppPrefs`: App
  settings, the look, cover picture, recently opened), `RepoFriendLists.kt` (`FriendLists`). Everything else goes
  through `Repo.…` (guard: `ArchitectureTest.ownDataOnlyThroughRepo`). Checks: `DataSameTest` (a whole phone saved and
  loaded, compared word for word with `app/src/test/resources/data-same.txt`, recorded before the rebuild; re-record
  only for a meant change to saved data, and read the difference), `RepoPartsTest`, `CopiesTest`, `LookTest`.
- `Db.kt` + `DbMove.kt` + `ListStore.kt` (the Room database: since 2.171 the only source of your lists, wishes, bin, price history, friends' lists and notifications; the settings store keeps an untouched old copy and is written again only if the database can't be read; ROADMAP Stage 2)
- A list's cover photo: `Covers.kt` (`ListCovers`, kept on the phone, own lists also online) + `CoverViews.kt` (the cover with its ⋮, `ListSummaryCard`, `CoverSection`, `CoverPreview`; rebuilt in 2.250) + state holder `CoverModel.kt` (with `rememberCoverPickers`); checks `CoverModelTest`, screenshots `CoverScreenshotTest`
- `ListSettings.kt` (list settings) + App settings: `Settings.kt` (main page, rows; rebuilt in 2.249) + `SettingsPages.kt` (Notifications, Prices, About, currency) + state holder `SettingsModel.kt`; checks `SettingsModelTest`
- Home, the start screen: `Home.kt` (layout only), `HomeModel.kt` (its state holder: list blocks, a list's ⋮ via `homeActions`, the open dialog, rename/delete/leave), `HomeHero.kt` (the wordmark), `HomeTop.kt` (the underline tabs), `YourNumbers.kt` (behind your photo), `HomeNotices.kt` (one notice at a time: recovery key, Secret Santa), `HomeBlocks.kt` (list blocks, grid, titles), `HomeMenus.kt` (a list's ⋮ sheet, Visibility, the dialogs), `HomeCards.kt` (gift exchange cards), `NewWishlist.kt`; checks `HomeModelTest`, `HomeTopTest` + `MyLists.kt` (several wishlists of your own: the open one lives in Repo's fields, the others are stored)
- `ListSharing.kt` (who can see a list, `ListVisibility`)
- `MostWanted.kt` ("Top wish": the star, its gold label and effect)
- `ValueLevels.kt` + `ValueLevelViews.kt` (value levels on your own Total value) + `LevelsModel.kt` + `LevelsScreen.kt` (the levels page) + `Iconic.kt` + `IconicLook.kt` + `IconicViews.kt` + `IconicCard.kt` (the Iconic prize: ring, glow, holo share card; server in `supabase-together.sql`; web `iconic.js`); checks `ValueLevelsTest`, `IconicTest`
- `Delete.kt` + `DeleteUi.kt` + `Trash.kt` (at once with Undo since 2.313; "Delete wish?" with the photo only on a shared wishlist; web: `deleteask.js`, still the old question)
- `Bin.kt` + `BinUi.kt` (the bin, 30 days, and the "reserved gift moved to the bin" alert)
- `Private.kt` (private wishes, the eye icon)
- `Sorting.kt` + `Browse.kt` + `ListOrder.kt` (a sort per list and "My order": hold and move a wish to drag it, in `ListScreen.kt`)
- `LoveTip.kt` (the one-time "Tap ♡ on what you love most" card)
- `Totals.kt` (Total value)
- `Categories.kt` (Edit categories, from the wish form)
- `Sizes.kt`
- `Owned.kt` ("Wish marked as owned")
- `Occasion.kt` + `OccasionUi.kt` (a list's occasion, "Birthday · in 3 weeks"; same rules as `web/occasion.js`)
- `Quantity.kt` + `QuantityUi.kt` ("2×", reservations with a number, the wish form's How many / Exactly this; same rules as `web/reserve.js`)
- `AddToMine.kt` ("Add to my wishlist" on someone else's wish, 2.229)
- `Move.kt` (Move to… and selecting several wishes; reservations move along with `wl_move_item`) + `MoveAcross.kt` (to and from collab wishlists, 2.181: leaving one asks Move or Copy, Move goes through that list's bin, a wish reserved by someone else stays)
- `Import.kt` + `ImportUi.kt` (Import a list, 2.226: text from notes, list links read by `web/import/reader.js` in a hidden browser (built in as `assets/import/reader.js`, kept the same by `tests/import/test.js`, downloaded fresh by `ImportReaders`), `ImportFill` fills photos and prices afterwards; daily check `.github/workflows/import-check.yml` + `tests/import/live.js` on `tests/import/lists.json`; `docs/decisions/import.md`). Split in 2.262 (the data rebuild, moved whole, nothing changed): `Import.kt` (the rules),
  `ImportReaders.kt`, `ImportFill.kt`; checks `ImportSameTest` (against `import-same.txt`, recorded before),
  `ImportPartsTest`, `ImportTest`
- `Rescue.kt` (the stop screen when the lists can't be opened, `ListStore.stale`: Get my lists back with `wl_mine_get`, Try again, Import)

### Prices and shops
- `SharedPrices.kt` (price checks for shared lists)
- `Fetch.kt` + `Browser.kt` (reading product pages). Split in 2.263 (the data rebuild, moved as they were): `Fetch.kt`
  (fetching, `Meta`, `ReaderUpgrade`), `FetchPage.kt` (`parsePage`), `FetchProduct.kt` (the shop's product data, the
  shown price, other products left out), `FetchText.kt` (links, numbers, currencies, `CurrencyChoice`, names). Rule 2
  covers all four. Checks: `FetchSameTest` (every saved page and rule against `fetch-same.txt`, recorded before),
  `FetchPartsTest`, `SameAnswersTest` + `tests/shared/test.js` (app and web agree)
- `History.kt` + `PriceHistory.kt` (a wish's price page; rebuilt in 2.251) + `PriceChart.kt` + state holders `PriceModel.kt` (`PriceDialogState`, `TargetState`, `targetError`) + `ChartMath.kt`; checks `PriceModelTest`
- `PriceWorker.kt` + `Alerts.kt` + `Background.kt` (background checks). Notifications (split in 2.261, the data
  rebuild; none changed): `Alerts.kt` (front door: channels, whose ids carry the owner's Android settings; schedule;
  settings shortcuts), `AlertsPrices.kt` (drops, rises, the summary: `PriceAlertQueue`), `AlertsLists.kt` (your lists
  and gifts), `AlertsPeople.kt` (friends, birthdays, groups, exchanges, messages); bundling and pace: `NotifyPace.kt`.
  Checks: `AlertsSameTest` (every notification word for word against `alerts-same.txt`, recorded before the split),
  `AlertsPartsTest` (same text and place, channels kept, grouping and pace, schedule)
- `PriceReport.kt` ("Price is wrong?" on a wish's price page: the shop's page as the phone reads it, saved to a file for the share sheet; a file the owner uploads goes into `tests/shared/same-answers.json` → `pages` with the fix in both readers)
  - Since 2.352 it is sent online, no file (`PriceReport.send`, see "Price reports and shop health" below).
- Never wrong silently (2.352; `prices.md`, last section): `PriceTrust.kt` (greyed prices), `ShopPlaces.kt` (learn each
  shop; `nameCheck` in `FetchProduct.kt` / `parse-product.js`), `ShopHealth.kt`
- `PriceWatch.kt` (when a price check believes what it read, 2.178: two readings that agree, a quiet first look, typed prices stay; its notes per wish are the database table `price_watch`)
- The Shopping tab (2.362, redone in 2.364; `shopping.md` "Step 3"): `ShopCatalog.kt` (the list from the web pages `shops/shops.json` + `status.json`, a built-in copy in `app/src/main/assets/shops/`, checked equal by `tests/shops/test.js`; search, Recently opened, logos on Wi-Fi), `MyShops.kt` (your saved shops, in the backup), `ShopTiles.kt` (the exact port of `tile.js` `plan`, kept in step by `tests/shops/tile-cases.json`), `ShopOwnLogo.kt` (your own shop's logo: its site, Google or your picture), `ShopLogoPick.kt`, state holder `ShopTabModel.kt`, layouts `ShopTabScreen.kt` (My shops), `ShopTabGrid.kt` (All shops), `ShopTabParts.kt`; the bookmark is in `ShopBrowser.kt` / `ShopsModel.kt` (`toggleSaved`); checks `ShopCatalogTest`, `ShopTabModelTest`, `ShopTilesTest`, screenshots `ShopsScreenshotTest`
- `Shops.kt` (Find a gift: your shops and their icons; rebuilt in 2.241) + `ShopsScreen.kt` (My shops page, Add shop, `ShopIcon`) + `ShopBrowser.kt` (a shop inside the app with Add to wishlist; in a search, the row of search shops, `Shops.searchShops`, 2.277) + state holders `ShopsModel.kt` (`ShopsModel`, `ShopBrowserState`); checks `ShopsModelTest`, screenshots `ShopsScreenshotTest`; `CONSENT_JS` refuses cookie questions

### Collab wishlists (gift lists in the code; on screen since 2.220 "wishlists for someone else", made from "New wishlist")
- Shared wishlists' data (split in 2.258, the data rebuild; nothing on screen, on the server or in `web/` changed):
  `Shared.kt` (the front door `Shared`: lists on this phone, the open list, its offline copy, refresh, the save engine
  `write`), `SharedMembership.kt` (make, join, leave, invite link, names), `SharedWishes.kt` (saving field by field,
  Rule 3; bin and Undo; pictures; moving across), `SharedDetails.kt` (name, note, occasion, categories),
  `SharedReservations.kt`. Guard: `ArchitectureTest.ownDataOnlyThroughRepo`. Checks: `SharedSameTest` (with
  `PretendSharedServer`, which writes only the fields sent and can be offline or slow: word for word against
  `shared-same.txt`, recorded before the split), `SharedPartsTest` (two people one wish, failed save undone, old
  answer ignored, offline / gone / left).
- `SharedUi.kt` (shared lists' screens; the dialogs rebuilt in 2.253: `SharedUi.kt` make and join, `SharedManage.kt` new link, leave, delete, gone, new owner; state holder `SharedListModel.kt`; checks `SharedListModelTest`, screenshots `SharedListScreenshotTest`)
- `ShareSheet.kt` + `ShareModel.kt` (Share sheet, 2.320; `ShareSheetTest`), `ShareCard.kt` (picture)
- `Members.kt` (gift list members and a new owner)
- `CollabPeople.kt` (the people circles on a collab wishlist's block; `supabase-collab.sql`)
- `GiftInvites.kt` (inviting Friends to a gift list, and `News`: the server's news for this phone, pushed at once; `supabase-together.sql`) + `GiftInviteViews.kt` (Invite Friends, the invitation, its chat card; rebuilt in 2.252) + state holders `GiftInviteModel.kt`; checks `GiftInviteModelTest`, screenshots `GiftInviteScreenshotTest`
- `Asks.kt` (stuck reservations: "Is it still being bought?")
- `Reserved.kt` ("Gifts I reserved", side menu)

### Your lists online and syncing
- `Cloud.kt` (my own list online)
- `MineSync.kt` (your own lists online in small saves: fingerprints of what the server has, `wl_mine_put`)
- `Live.kt` (live updates through Supabase Realtime, polling as fallback)
- `Pulse.kt` (the half-hourly check asks `wl_pulse` what changed first); all four ROADMAP Stage 3
- `supabase-sync.sql`. On screen "gift lists" are called **Collab wishlists** (since 2.146); in the code they are still `Shared`/gift list.

### Friends, chat, groups and gift exchanges
- Friends' data (split in 2.257, the data rebuild; nothing on screen or on the server changed): `Friends.kt` (the front
  door `Friends`: your profile online, requests, the Friends tab's state, private notes), `FriendsPhotos.kt`
  (`FriendPhotos`), `FriendsAbout.kt` (`FriendAbout`: birthday, About me, birthday reminders), `FriendsVisible.kt`
  (`FriendVisibility`: lists friends can see), `FriendsLinks.kt` (codes and links). Others go through `Friends.…`
  (guard: `ArchitectureTest.ownDataOnlyThroughRepo`). Checks: `FriendsSameTest` (with the pretend server
  `Cloud.pretendServer`: what is sent, saved and notified, word for word against `friends-same.txt`, recorded before
  the split), `FriendsPartsTest` (told once, offline switch goes back, photos kept, old saved tab still reads).
- Friends and Profile (rebuilt 2.235 from `FriendsUi.kt`): `FriendsTab.kt` (the tab), `FriendsRows.kt` (code card, request and friend rows), `FriendPage.kt` (a friend's page, their wishes, private note), `AddFriend.kt` (+ the code boxes), `Profile.kt` + `ProfileEdit.kt` (rows, edit sheets, Keep your lists safe), `DayMonthPicker.kt`, `PeopleParts.kt` (Avatar, PersonHero, chips); state holder `PeopleModel.kt`. A friend's list (reserving on it): `Friend.kt` (`FriendScreen`, rebuilt 2.248; also draws a friend's page with one list, 2.317), `FriendTop.kt` (its bar, the count line, the heading on a friend's page), `FriendCards.kt` (one wish on it) + state holder `FriendListModel.kt` (`FriendListState`); checks `FriendListModelTest`, `FriendPageTest`, screenshots `FriendListScreenshotTest`
- `FriendWatch.kt` ("a gift you reserved is no longer on the list")
- `Chat.kt` + the screens (rebuilt in 2.239 from `Messages.kt`): `MessagesList.kt` (the conversations), `ChatScreen.kt` + state holder `ChatModel.kt` (one chat), `ChatBubbles.kt`, `ChatParts.kt` (typing bar, wish picker, photos); screenshots `ChatScreenshotTest` (encrypted chat) + `ChatPhotos.kt` (photos in chat, locked with their own key) + `Push.kt` (instant message notifications, Firebase)
- Groups' data (split in 2.259, the data rebuild; nothing on screen, on the server or on `web/group.html` changed):
  `Groups.kt` (front door: your groups, invites, background check, news), `GroupsMembership.kt` (make, join, leave,
  settings, invites, your list in a group), `GroupsPhotos.kt` (`GroupPhotos`), `GroupsLinks.kt` (links, takeover).
  Checks: `GroupsSameTest` (pretend server, word for word against `groups-same.txt`, recorded before the split),
  `GroupsPartsTest` (Only me stays private, told once, offline, a wrong My link).
- `Groups.kt` + the screens (rebuilt in 2.238 from `GroupsUi.kt`): `GroupsParts.kt` (Home's invitation cards and group blocks, shared bits), `GroupListPick.kt` (the list you bring, also for exchanges), `GroupNew.kt`, `GroupJoin.kt` (join, browser member moves to the app), `GroupScreen.kt`, `GroupMembers.kt`, `GroupSettings.kt` (settings, delete, leave); state holder `GroupModel.kt` (wishlist groups: people who each bring one wishlist; `supabase-groups.sql`); screenshots `GroupScreenshotTest`
- Gift exchanges' data (split in 2.260, the data rebuild; nothing on screen, on the server or on `web/exchange`
  changed): `Exchange.kt` (front door: loading, dates and budget helpers), `ExchangeTypes.kt` (data shapes),
  `ExchangeNews.kt` (news, messages, reminders, told once), `ExchangeMembership.kt` (make, join, settings, invites,
  photo: `ExchangePhotos`), `ExchangeDraw.kt` (rules, draw, reveal, chats, links). Checks: `ExchangeSameTest`
  (pretend server; dates written relative to today), `ExchangePartsTest` (only your own pair, told once, offline,
  anonymous chats); the draw's secrecy itself: `tests/sql/exchange_test.sql`.
- `Exchange.kt` + the screens (rebuilt in 2.237 from `ExchangeUi.kt`): `ExchangesList.kt`, `ExchangeNew.kt` (start / join), `ExchangeScreen.kt` + `ExchangeDialogs.kt`, `ExchangeRows.kt`, `ExchangeSettings.kt`, `ExchangeChat.kt`, `ExchangeParts.kt`; state holder `ExchangeModel.kt` (Gift exchange / Secret Santa: draw on the server, rules, anonymous chats; `supabase-exchange.sql`); screenshots `ExchangeScreenshotTest`
- `Reactions.kt` (reactions on wishes, `LocalWishDeco`; emoji names in `assets/emoji.txt`) + `ReactionViews.kt` (`ReactionBar`, the emoji picker; rebuilt in 2.254) + state holder `ReactionModel.kt` (`ReactionBarState`); checks `ReactionModelTest`, screenshots `ReactionScreenshotTest`

### Notifications, reminders and background work
- `NotifyPace.kt` (every notification goes through it: bundles, one buzz per 3 minutes, stacked)
- `NoteCheck.kt` (2.266: before a notification opens a wish or list, is it still there? gone / in the bin with Restore / moved; deleted-for-good wishes take their notifications along); checks `NoteCheckTest`
- `Reminders.kt` (the givers' 7-day reminder, "What did you get?", Received gifts)

### Look, text and fonts
- `I18n.kt` (`tr`, English only)
- `Fonts.kt` (font choice)
- `Settings.kt` (App settings since 2.228: six rows opening small pages; the Theme screen is its own route `Route.THEME`, `Themer.kt`)
- `Theme.kt` + `Design.kt` + `Styled.kt` + `Themer.kt` (themes and the themed buttons, dialogs, icons; `Design.kt` split in 2.247: `Design.kt` (styles, accents, `Look`, `lookFor`), `DesignType.kt` (type scale), `DesignShapes.kt` (shapes, card colours, `hardShadow`, `edgeLine`, `lookSurface`, `lookCard`, `lookChip`, `lookBackdrop`); `Styled.kt` split in 2.242 by kind: `StyledButtons.kt` (buttons, switch, `ownInk`, `DangerFill`), `StyledBars.kt` (`AlertDialog`, `TopAppBar`, `IconButton`, `ScreenTitle`, badges), `AppIcons.kt`, `StyledPhotos.kt` (`SavedFeedback`, `WishImage`, `PhotoStage`, `PhotoCard`), `Styled.kt` (`showToast`, `AppSnackbarHost`, `SwipeAway`, `FitText`); older notes saying `Styled.kt` mean these)
- `PickSheet.kt` (every picker as a bottom sheet: `PickSheet`, `PickNote`, `PickHeading`, `PickWishPhoto`; 2.279, `PickSheetRulesTest`) + `Rows.kt` (the parts rows share: `IconTile`, `ValueRow`, `RadioRow`; 2.280) + `MenuSheet.kt` (menus as sheets, `RowLines`: the thin lines between rows, 2.278)
- Design styles: Quiet and Gen Z chaos only since 2.206 (the others are in git history, commit `057fe42`); how a new
  one is made: `docs/DESIGN-STYLES.md` (one style at a time, to a professional standard); Quiet's specification:
  `docs/styles/quiet.md` (polished in 2.207: `quietType`, `photoSurface`, `QuietPhoto`, `SegmentedTabs`); speed rules:
  `PerformanceRulesTest`; every top bar's title is `ScreenTitle` (`StyledBars.kt`)
- `Themed.kt` (2.199; split by kind in 2.243 into `Themed.kt` (`lookPage`, `Scaffold`), `ThemedFields.kt`, `ThemedControls.kt` (menus, ticks, chips, `SegmentedTabs`, spinners, sliders), `ThemedSheets.kt` (bottom panels, message bar, `FormSheet`); older notes saying `Themed.kt` mean these): the themed text fields, menus, tick boxes, choice circles, chips, spinners, progress bars, dividers, sliders, bottom panels, message bar and `Scaffold` (the style's drawing behind every screen); checks `LookTest`, `PartsScreenshotTest`
- `themes/`: frozen copies of themes the owner wants to be able to bring back (Gen Z chaos, 13 November 2026; 2.366, before the overhaul, 2 January 2027), each with a README on putting it back; checked by `tests/themes/check.sh`

### Server, accounts, safety and app health
- `AppInfo.kt` (the "new version is ready" bar on Home and the "Please update" screen; reads `app.json` from the site, which the `pages` job writes: `min` in `web/app.json` is the oldest versionCode that still works, raise it only when an old app would really break)
- `Crash.kt` + `WishlistApp.kt` (crash reports, Firebase Crashlytics, started first)
- `Calls.kt` (server calls counted per day, App settings > About)
- The photo editor (rebuilt in 2.240 from one `HeroEditor.kt`): `HeroEdit.kt` (what an edit is, `renderCover`, `renderWishPhoto`), `HeroPicture.kt` (a cover in its frame), `HeroEditor.kt` + state holder `HeroEditorState.kt`, `HeroEditorParts.kt` (text, colours, tool buttons); checks `HeroEditorStateTest`, screenshots `HeroEditorScreenshotTest`
- `PeoplePhotos.kt` (profile, group and exchange photos as files in the Storage bucket `people-photos`, ROADMAP S4.1: a new random address per photo, the server hands out the address or an older embedded photo)
- `RecoveryKey.kt` (the recovery key: Profile, the welcome's step 4 and a Home card; the locked copy of the Export plus chat keys in `wl_vaults`, `supabase-vault.sql`; the key never goes online)
- `Opened.kt` ("the app was opened", once a day, for the clean-up of `supabase-cleanup.sql`; lists removed online after a year come back by themselves)
- `ServerNotice` in `Cloud.kt` ("Please try again in a moment" when `supabase-limits.sql` refuses: limits against abuse, ROADMAP S4.2; run that script after all the others)

## Web pages
- `web/index.html` + `friends.js`: the friends' page and the invite page (styled with `edit.css` plus `wishlist.css`, same look as the editor and the app). `web/edit.html`, `edit.js`, `edit.css`: the browser editor (its Bin can only restore, by the owner's choice). `web/parse.js` (+ `parse-product.js`, loaded first): reads a product page. `web/occasion.js`: a list's occasion line (friends' page and editor). `web/reserve.js`: quantity labels and "How many will you buy?" (friends' page and editor). `web/i18n.js`: `T()` (English only) and the light/dark switch. `web/join/` and `web/list/`: link pages with their own preview pictures for invites and (older) friends' links of shared lists. `web/group.html` + `group.js` + `group.css` (+ `web/group/`, its link preview): a wishlist group for people without the app. `web/exchange.html` + `exchange.js` + `exchange.css` (+ `web/exchange/`, its link preview): a gift exchange for people without the app (organising is app-only). `web/together.js` (+ `web/emoji.js`, loaded only when the picker opens): reactions and "Is it still being bought?" on the friends' page, the group page and the editor (styles in `edit.css`).

## How a screen is built (owner, 19 November 2026; guarded by `ArchitectureTest`)
- **A layout file that only draws** (like `Home.kt`): it reads what to show from its state holder and calls the
  holder's functions when you tap. It never changes shared data itself (Repo, Shared, Friends, Groups, Exchanges,
  ListVisibility, Occasions, MyLists: no set…/add…/delete…/leave… calls); `ArchitectureTest.REBUILT` checks this for
  every rebuilt screen, and each newly rebuilt screen joins that list.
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
- `docs/SCREENS.md`: every screen and sheet and how far it matches the design reset (ROADMAP Stage D).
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
