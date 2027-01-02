# Every screen, sheet and menu, and its code

Since the overhaul (January 2027) every screen follows `docs/decisions/overhaul.md` and the clickable design
`docs/designs/book/index.html`. All files are in `app/src/main/java/com/wishlist/app/ui/`; what a screen shows and does is in
its state holder (`docs/MAP.md`). **Update this list in the same commit as a new or removed screen.** The screens before:
`docs/SCREENS-2.366-ARCHIVE.md`.

## Frame and parts
| Code | What |
|---|---|
| `App.kt` | The app's frame: the pages (Nav.kt's routes), the floating bar over the four tabs, what lies over a page (Layers.kt) and messages |
| `Stops.kt` | what stands before everything: an app that is too old, a phone you moved away from, lists that can't be opened |
| `FirstTime.kt` | the first time: photos and "Get started", then only your name |
| `TabBar.kt` | the floating bar and its room |
| `Popups.kt` | The sheets and questions that can come up over any page: what opens them is in [AppState] |
| `Layers.kt` | sheets, questions, menus and whole pages that lie over a page |
| `Fold.kt` | Menus that unfold where you tapped, and questions |
| `Hold.kt` | holding something (a wish, a message, a friend): it lifts up, the rest blurs, a small menu beside it |
| `Select.kt` | The bar on top while selecting: stop, how many, all or none |
| `Toasts.kt` | Messages at the bottom ("3 wishes moved to the bin · Undo") and the line that says you're offline |
| `Backdrop.kt` | The page behind a screen: plain in the calm style; chaos's dots and three circles |
| `Ink.kt` | The colours and letters of the overhaul: one set for the calm style, one for Gen Z chaos |
| `Shapes.kt` | The shapes of the overhaul: soft and lineless in the calm style, ink lines and hard shadows in Gen Z chaos |
| `Text.kt` | Words on screen (the overhaul): Nunito, or Gen Z chaos's Bungee, Bricolage Grotesque and Caveat |
| `Icons.kt` | One drawing of the app's own icons (our own line drawings, CLAUDE.md Rule 7), 24 by 24, in a thin and a bold line |
| `Buttons.kt` | Buttons and icons of the overhaul: slim pills, at least 48 dp to tap |
| `Parts.kt` | Rows, choices and bars of the overhaul |
| `Fields.kt` | Places to type in the overhaul |
| `Photos.kt` | photos without a frame; white backgrounds melt into one soft colour. Chaos: loud frames |
| `Wall.kt` | Two columns of loose photos ("Loose photos"), each in its own shape, with [top] above them |
| `Pages.kt` | the recovery key's page |

## Your wishlists and wishes
| Code | What |
|---|---|
| `Home.kt` | Home: your wishlists, the one notice, groups and exchanges |
| `ListPage.kt` | An open wishlist, yours or one you make together: loose photos; holding one lifts it with its menu |
| `ListBits.kt` | small parts only the wishlist's page uses |
| `ListMenus.kt` | the words and icons of the wishlist's and the wish's menus, in one place |
| `ListSettings.kt` | Wishlist settings (⋮): the cover, the name, the description, who can see it, and leaving or deleting |
| `Arrange.kt` | "Change the order": hold and drag a wish, or tap it for the top or the end |
| `NewWishlist.kt` | New wishlist, "Who can see this wishlist" |
| `Covers.kt` | a wishlist's cover: your own photo, up to three wishes you chose, or the first wishes |
| `ShareList.kt` | Sharing one of your wishlists ([mineId]), or inviting people to one you make together ([coop]): the wishlist as a card, your friends' faces to tick, a link and other apps |
| `ShareWish.kt` | sharing one wish |
| `Moving.kt` | Moving or copying wishes to another wishlist: one sheet (docs/decisions/overhaul.md) |
| `WishForm.kt` | Adding and editing a wish, in one sheet: one box first ("Paste a link or type a name"), then the wish as it will be |
| `WishFormSteps.kt` | the steps inside the sheet of a wish: photo, wishlist, link, category |
| `PhotoEditor.kt` | moving and cutting a photo, for a cover or a wish |
| `WishBody.kt` | a wish's own page |
| `WishBits.kt` | a shop's name and small parts of a wish |
| `FullPhoto.kt` | The zoom of a photo on the whole screen: up to 4×, a double tap 2.5×, let go below 1.05× and it springs back |
| `PricePage.kt` | A wish's price over time and when to tell you it got cheaper |
| `BoughtPage.kt` | Bought and received: loose photos by year, what you saved, and a wish you can put back |
| `BinPage.kt` | the bin: deleted wishlists first, then the wishes |
| `Shots.kt` | screenshots shared into the app become wishes one by one |
| `ImportPage.kt` | importing wishes: where they are now, how to get the link, what was found |
| `ImportCheck.kt` | The last two steps of importing: choosing from what was found, and what came in with a card to share it |

## People
| Code | What |
|---|---|
| `FriendsPage.kt` | the Friends tab: requests, your friends with their newest wishes, wishlists from a link |
| `AddFriend.kt` | Adding a friend: an invite first, then their code; your own code behind a row at the bottom |
| `PersonMenu.kt` | What you can do with a person: chat, a private note, report, block, unfriend |
| `TheirPage.kt` | Someone else's wishes: a friend, someone in a group, the person you drew, or a wishlist opened with a link |
| `Reserving.kt` | Reserving: one tap reserves, with Undo; "Reserved by you" opens a small menu |
| `GiftsPage.kt` | "Reserved gifts": everything you reserved, per person, with what is still to buy |
| `Asking.kt` | The two questions about a gift someone else reserved (Asks.kt), with the gift's own photo |
| `MessagesPage.kt` | Messages: friends and the nameless chats of gift exchanges |
| `ChatPage.kt` | A chat with a friend, and the nameless chats of a gift exchange |
| `ChatMessages.kt` | the messages of a chat |
| `React.kt` | Reacting with an emoji: five of them above the menu of a held wish or message, and all of them behind + |
| `NotesPage.kt` | Notifications: questions first, answered right here; then New and Earlier |
| `Invited.kt` | invitations to a shared wishlist, and choosing who to chat with about a wish |

## Groups and gift exchanges
| Code | What |
|---|---|
| `GroupPage.kt` | A wishlist group: everyone with their wishes as loose photos in a row |
| `GroupSheets.kt` | A wishlist group's sheets: invite, connect another wishlist, settings, leave, new and join |
| `Connect.kt` | Connecting one of your wishlists to a wishlist group or a gift exchange, and inviting people to one of them |
| `ExchangePage.kt` | A gift exchange: who you buy for leads, the rest is rows under it |
| `ExchangeForm.kt` | The date and budget of a gift exchange, its giving box, and the words for them |
| `ExchangeSheets.kt` | the sheets everyone has: invite, wishlist, people, reminder, draw, leave |
| `ExchangeSettings.kt` | A gift exchange's settings (organiser), a new one, and joining one |
| `GiftBox.kt` | The box with the name in it (our own drawing) |

## Shops, you and settings
| Code | What |
|---|---|
| `ShopsPage.kt` | Shops: search, your shops, all shops with their kinds |
| `ShopSheets.kt` | The sheets of Shops: adding a shop of your own, a shop that doesn't work now, and your own logo |
| `ShopInside.kt` | a shop inside the app, with "Add wish" |
| `ProfilePage.kt` | your profile, and Edit profile |
| `DeleteProfile.kt` | deleting your profile: who takes over, then what goes |
| `SettingsPage.kt` | App settings: most of it on one page; notifications on a page of their own |
| `Licences.kt` | App settings > Licences |
