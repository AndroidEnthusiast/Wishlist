# Every screen of the app until 2.366, word for word (replaced by `SCREENS.md` with the overhaul, January 2027)

# Every screen and sheet, and how far it matches the design reset

The owner's rule "Every screen must match the design reset. No patchwork app." (4 December 2026,
`docs/decisions/design-reset.md`, last section; Stage D in `docs/ROADMAP.md`). Every screen, sheet and pop-up of the app
is listed here, not only the prototype's. **Update this file in the same commit as any change to a screen.**

- **done**: built from the new design (`docs/designs/reset/SPEC.md` + the prototype).
- **partly**: some of it is new, the rest is old (what is missing is said).
- **old**: not touched by the design reset yet.

**Gen Z chaos is the 2.312 app** (owner, 4 December 2026; `design-reset.md` last section): the statuses below are for
Quiet. In chaos, the screens 2.313–2.320 changed are their 2.312 code in `app/.../old/` (`Chaos.kt` says how).

First written 4 December 2026 (after 2.317) from reading the code. The pictures weren't compared yet, so check each
status with a picture when the matching round reaches that screen. Gen Z chaos follows the Quiet status unless a line
says otherwise. The shared parts exist since 2.323 (Stage D1, `docs/STYLE.md` "Shared parts"); a list and a friend's list
use them. Other "done" screens still have to move onto them in the matching round (D3). Since D2 `OldPartsGuardTest`
fails when a screen uses an old part; its known exceptions are the screens below, and they may only shrink.

## Home and your own lists
| Screen or sheet | Code | Status |
|---|---|---|
| Home (tabs, list blocks, notices) | `Home.kt`, `HomeTop.kt`, `HomeNotices.kt`, `HomeBlocks.kt` | done (2.316; 2.366: no numbers on top, rounder covers) |
| A list's ⋮ sheet on Home, Rename, Delete list | `HomeMenus.kt` | done (checked in the big round (5 December 2026): the ⋮ sheet is rows in white groups with bare icons and the red row apart; Rename and Delete are the app's own pop-ups; pictured) |
| The + sheet: menu and Add a wish in one sheet | `PlusSheet.kt`, `PlusMenu.kt`, `AddWishParts.kt` | done (2.365: outlined cards, Paste button; 2.319; 2.337: "Import wishes" above gift exchange, Category under More details; 2.340: "Send the shop’s page" under the field when a link can't be read, a small `TextButton`, then the same question as "Price is wrong?"; 2.341: no Note field under More details; 2.357: a Price field under the message when no sure price was read, or for a wish without a link, and "Check this price on the shop’s page." in grey; 2.361: the new form, `docs/decisions/shopping.md` "Add a wish, the new form": photo row `WishPhotoRow.kt`, labels above, Price | Save to, size chips, Private switch, no More details) |
| New wishlist sheet | `NewWishlist.kt` | done (big round: Privacy as rows with a tick, as wide as the fields; chaos keeps its round buttons) |
| Your own list (top, cards) | `ListScreen.kt`, `ListTop.kt`, `CoverViews.kt` | done (2.315; cards 2.313) |
| A list's tools (category chips, sort, view) | `ListTools.kt`, `Browse.kt` (`SortButton`), `ListScreen.kt`, `Friend.kt` | done (2.325: white pills, the category sheet like the sort sheet, the same on friends' lists) |
| A list's settings | `ListSettings.kt`, `ListSettingsParts.kt`, `ListSharing.kt` | done (2.327: a calm form, "Who can see it" as rows with a tick, the occasion as one sheet with two steps; Gen Z chaos keeps `old/ListSettings.kt`) |
| Share a list (own and Co-op) | `ShareSheet.kt`, `ShareModel.kt`, `ShareCard.kt` | done (2.320) |
| A wish card (grid, rows, compact) | `ListWishItem.kt`, `CompactCard.kt`, `WishCardParts.kt`, `ListLayout.kt` | done (2.313; the Moodboard of 2.343 removed in 2.347) |
| A wish's page | `WishPage.kt`, `WishPageBody.kt`, `WishPageAbout.kt`, `SharedDetails.kt` | done (2.314; 2.338: "About this product" under the details, the shop's description in 4 lines with More / Less, the title `titleMedium`, More a small `TextButton`; not pictured; 2.341: no Note or Note for givers rows any more) |
| A wish's ⋮ sheet | `WishSheet.kt`, `MenuSheet.kt`, `WishCategory.kt` | done (2.324: bare icons, the name in ink; Delete row 2.313, Category row 2.319) |
| Add / edit a wish (form), also Screenshot to wish's form | `AddWish.kt`, `AddWishParts.kt`, `WishFormModel.kt` | done (2.319); its photo sheet, crop and Save to picker old |
| Move or copy to…, pickers | `Move.kt`, `MoveChoose.kt`, `PickSheet.kt` | done (2.326: checked against the design; "+ New wishlist" bare like the other rows) |
| How many (quantity), occasion and date pickers | `ReserveCountSheet.kt`, `QuantityUi.kt`, `OccasionUi.kt`, `DayMonthPicker.kt` | done: "How many will you buy?" a sheet (2.326); a list's occasion and its date one sheet with two steps (2.327, `OccasionSheet`); the birthday (`ProfileEdit.kt`) and exchange date (`ExchangeNew.kt`) pickers come with their screens; all pictured in the big round, the app's own sheets with a tick |
| Delete wish? (shared lists only), Undo bar | `DeleteUi.kt`, `ThemedSheets.kt` | done (Undo bar 2.318; checked in the big round (5 December 2026): the pop-up is the app's own with the wish's photo, red Delete; pictured) |
| Import sheet | `ImportUi.kt` | done (big round: "Add to" as rows with a tick, grey shapes while reading, no spinner) |
| Screenshot to wish | `ShotsFlow.kt` | done (form 2.319; checked in the big round (5 December 2026): choosing screenshots is a sheet with ticked tiles, grey lines while loading, no spinner; pictured) |
| Collab (shared) wishlist screens: manage, people, chat about a wish | `SharedUi.kt`, `SharedManage.kt`, `ChatPeople.kt` | done (checked in the big round (5 December 2026): share sheet, leave/delete/new-link pop-ups and the people to chat with are the app's own sheets and rows, grey shapes while waiting; pictured) |

## Prices, money and the bin
| Screen or sheet | Code | Status |
|---|---|---|
| Price changes | `Prices.kt` | done (big round: one white group, biggest drops first, the alert only in the price sheet; chaos: `old/Prices.kt`) |
| Price history sheet | `PriceHistory.kt`, `PriceChart.kt` | done (big round: clean step chart without grid, slide to read a price and let go for today, only lowest and highest; chaos: `old/PriceHistory.kt`, `old/PriceChart.kt`; 2.340: also on Co-op wishes, from the ⋮ and the wish page, kept on each phone) |
| Mark as bought | `Bought.kt` | done (2.365: no piggy bank, the saving in the Undo message; big round: checked, already the app's own pop-ups; nothing changed) |
| Bought & received | `Reminders.kt`, `BoughtMyself.kt` | done (big round: the screen top, underline tabs, one white group, tap a row for Put back; chaos: `old/Reminders.kt`; 2.337: savings always on top, "Bought myself" / "Received as a gift" buttons, the tabs always) |
| The Bin | `BinUi.kt` | done (big round: one white group, Restore on each row, tap for more, grey shapes while waiting; chaos: `old/BinUi.kt`) |
| Value levels page, "You're Iconic" pop-up | `LevelsScreen.kt`, `IconicViews.kt` | done (big round: the app's screen top, still no title; the pop-up was already the app's own; chaos: `old/LevelsScreen.kt`) |
| Shopping tab (Quiet; replaces My shops) | `ShopTabScreen.kt`, `ShopTabGrid.kt`, `ShopTabParts.kt`, `ShopTabModel.kt` | done (2.364, redone: `docs/decisions/shopping.md` "Step 3": `UnderlineTabs` All shops / My shops with a swipe, the search box, Recently opened row, `FilterChip` categories, a lazy grid of 4 with names, letter strip and bubble, a tile's sheet (`DropdownMenu`), `EmptyState` for My shops; the bookmark in the shop's top bar; pictured `shops_*`) |
| My shops (Gen Z chaos only since 2.362; its Add shop pop-up is used by the Shopping tab too) | `ShopsScreen.kt` | done (checked in the big round (5 December 2026): a main tab with its one-line bar like Home (bell and you), shops as tiles, Add shop the app's own pop-up; pictured) |
| A shop's page inside the app (My shops, Import) | `ShopBrowser.kt` | done (checked in the big round (5 December 2026): ✕, the shop and Open in the browser in a one-line bar, Add wish the app's button; the thin loading line under the bar stays on purpose; the page itself can't be pictured here) |

## Friends, chat, groups and gift exchanges
| Screen or sheet | Code | Status |
|---|---|---|
| The Friends tab | `FriendsTab.kt`, `FriendsRows.kt` | done (big round: the screen top with the big title, since 2.366 requests, friends, Add a friend and your code, no boxes; chaos: `old/FriendsTab.kt`, `old/FriendsRows.kt`) |
| Add a friend | `AddFriend.kt` | done (big round: checked, already the app's own pop-up with the code boxes) |
| A friend's page | `FriendPage.kt`, `PeopleParts.kt` | done (2.317) |
| A friend's list | `Friend.kt`, `FriendTop.kt`, `FriendCards.kt` | done (2.317) |
| "Reserved by you" button, unreserve with Undo | `WishCardParts.kt` | done (2.317) |
| Shopping list | `ShoppingScreen.kt` | done (2.336, new: the screen top with the big title, one white group per shop, the order bar at the bottom; Quiet only) |
| Gifts I reserved | `Reserved.kt` | done (2.328: the screen top with the big title, per list a heading and one group of gifts with their photos, checked online without a spinner; Gen Z chaos keeps `old/Reserved.kt`) |
| Stuck reservations asks | `Asks.kt` | done (2.328: "Still buying …?" a calm white block on Gifts I reserved, its buttons wrap with large text; Gen Z chaos keeps its card) |
| Messages | `MessagesList.kt` | done (big round: the screen top with the big title, the chats straight on the page since 2.366, the new-chat pencil in the bar; chaos: `old/MessagesList.kt`) |
| A chat, reactions | `ChatScreen.kt`, `ChatBubbles.kt`, `ChatCards.kt`, `ChatParts.kt`, `ReactionViews.kt` | done (big round: calm bubbles, grouped, the time under the last; dates as words; wishes and invitations as white cards; the one-line bar with their picture kept on purpose; menus checked; chaos: `old/ChatBubbles.kt`). Send goes pale while sending, no circle; 2.338: a message waiting to be sent has a small clock under it, one that couldn't go a red "Not sent. Tap to try again." (48 dp tap, then Try again / Delete in a sheet); not pictured |
| Block and report | `Safety.kt` | done (checked in the big round (5 December 2026): the app's own pop-ups, reasons as rows with a tick, red Block; pictured) |
| Wishlist groups: a group, join, bring a list, settings | `GroupScreen.kt`, `GroupJoin.kt`, `GroupListPick.kt`, `GroupSettings.kt` | done (big round: the screen top with the big title; Group settings the calm form of a list's settings, saved as you go, "Delete group" a red row; busy buttons say "Joining…"/"Saving…"; chaos: `old/GroupScreen.kt`, `old/GroupSettings.kt`) |
| Gift exchanges: list, one exchange, new, settings, dialogs, its chat | `ExchangesList.kt`, `ExchangeScreen.kt`, `ExchangeNew.kt`, `ExchangeSettings.kt`, `ExchangeDialogs.kt`, `ExchangeRows.kt`, `ExchangeChat.kt` | done (big round: the screen top with the big title, exchanges and people as rows in white groups, Remove in red words, an invitation a white block; the new-exchange form and settings pop-ups checked in the code (the app's own pop-ups, busy words), not pictured; chaos: `old/ExchangesList.kt`, `old/ExchangeScreen.kt`) |
| A gift exchange invite | `GiftInviteViews.kt` | done (big round: grey shapes while it loads, "Joining…" while joining; checked in the code) |
| Share a group or a gift exchange (the people sheet) | `InvitePeople.kt` | done (big round: a sheet with people as rows, grey rows while loading; pictured) |
| Home's gift exchange cards | `HomeCards.kt` | done (big round: an invitation a white block with Join / No thanks, Secret Santa a one-line notice; pictured) |

## You, settings and the app
| Screen or sheet | Code | Status |
|---|---|---|
| The account panel (you and your settings) | `Account.kt`, `YourNumbers.kt` | done (big round: you on top, your numbers under it since 2.366, then rows in two groups with bare icons; chaos: `old/Account.kt`) |
| Profile and its small sheets | `Profile.kt`, `ProfileEdit.kt` | done (big round: the screen top with the big title on Profile and Keep your lists safe, delete as a red row; chaos: `old/Profile.kt`, `old/ProfileEdit.kt`) |
| App settings and its pages (Notifications, Prices, New wishlists, Iconic, About) | `Settings.kt`, `SettingsPages.kt` | done (cuts 2.315; big round: the screen top with the big title, bare icons; chaos: `old/Settings.kt`) |
| Licences, app info, calls per day | `Licences.kt`, `AppInfo.kt`, `Calls.kt` | checked in the code (big round): no old parts; not looked at in pictures yet |
| Notifications | `NotificationsScreen.kt` | done (big round: one white group under the screen top, swipe to delete, Delete all in the bar; chaos: `old/NotificationsScreen.kt`) |
| Recovery key, restore, backup file | `RecoveryKey.kt`, `Restore.kt`, `Backup.kt` | checked in the code (big round): the app's own pop-ups, no old parts; not looked at in pictures yet |
| Delete my profile and data | `DeleteMe.kt` | done (big round: a red row at the bottom of Profile, grey lines instead of the circle while it looks, hand-overs as rows with a tick) |
| Theme and style pickers | `Themed.kt`, `Themer.kt`, `ThemedSheets.kt`, `ThemedControls.kt` | done (big round: the Theme page has the screen top with the big title, the same in both styles) |
| Background price checks (battery) | `Background.kt` | checked in the code (big round): no old parts |
| Welcome steps | `Welcome.kt` | done (checked in the big round (5 December 2026): the app's buttons and fields, Skip as words; pictured) |
| Name gate | `NameGate.kt` | done (checked in the big round (5 December 2026): the app's own pop-up; checked in the code, not pictured) |
| Rescue (database can't be opened) | `Rescue.kt` | done (checked in the big round (5 December 2026): one main button and two second ones; pictured) |

## Movement (Stage D step D4)
| What | Status |
|---|---|
| Screens slide in from the right, the screen behind moves back and dims, back follows the finger (routes and places inside a tab) | done (2.318) |
| The bottom bar stays still; screens without it slide over it | done (2.318) |
| Press give on cards and main buttons | done (2.318 for wish cards, list blocks, friends' covers and rows, the main buttons; after 2.329 the last ones: Home's exchange tiles, a card in a chat, the wrapped gift, a shop tile; every tappable card is checked by `MovementTest.everyTappableCardGives`). Rows in white groups shade, as rows do |
| Sheets: the prototype's dim; rising and pulling down are Android's own | done (2.318) |
| Undo bar, a wish leaving / arriving, heart pop, padlock drop, pulling a wish's page down | done (2.318) |
| Grey shapes while waiting | done (big round): grey shapes on every page and pop-up that waits; a busy button's words change ("Saving…", "Joining…") and it goes pale, no spinner (owner, 5 December 2026). Only a shop's web page in My shops keeps the thin loading line under its bar; Gen Z chaos keeps its spinners (`old/Spinners.kt`) |
