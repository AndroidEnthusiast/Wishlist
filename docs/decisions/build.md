# The overhaul as it was built (version 3.0, 1 and 2 January 2027)

The owner approved the whole design book and said: "Build it. We'll improve things as I encounter things that need
improving." One build, in one go, no test app. What was decided: `overhaul.md`. How it looks, its words and what a tap
does: `docs/designs/book/index.html` (open it in a browser). This doc: how it is built, and what Claude filled in.

## How
- The screens are in the package `com.wishlist.app.ui` (list: `docs/SCREENS.md`), the data and state holders in the folder
  above (`docs/MAP.md`). The old screens, `old/` and the switch `NewApp.on` are gone; they are in git history before commit `104bf1a`.
- Two styles: `ink` (Ink.kt) has the colours, `block`/`loudCard`/`tilt` (Shapes.kt) the lines, shadows and tilted
  cards of Gen Z chaos. The old chaos is kept in `themes/gen-z-chaos-2.366/`.
- Pictures: `NewAppScreenshotTest.kt` (`-Pwl.screens`; WL_ALL=1 for both styles in light and dark, WL_PICS=a folder
  with 1.png … 7.png for product photos). Compare with the book.
- Checks of the new rules: `NewScreensRulesTest`, `RestoreListTest`, `NavigationTest` (and the classes in it), `NewLookTest` (colours,
  words, own parts), `WordingTest`, `ArchitectureTest.screensOnlyDraw`.

## Small choices made while building (the owner hasn't judged these yet)
- **Changing the order:** hold a wish and drag it (so the page can still scroll), or tap it for the top or the end. Once you made an
  order, friends start with it too ("Their own order"), also in the browser.
- **A shop's link** opens as a browser tab over the app: works for every shop, bol.com too.
- **Recovery key card:** "Not now" puts it away for good; the key stays in App settings. Left out: a seasonal card for a gift exchange.
- **Cover of up to three wishes:** kept on the phone; friends see the first wishes. Your own photo is for everyone.
- **Price alerts:** a target price takes the place of "any drop"; switching the news off forgets the target. Several drops at once
  open Notifications. After buying, the message still says what you saved.
- **Adding and editing:** the category only when editing; a link added offline fills itself in later on your own wishlists only.
- **Chats:** the nameless ones are called "The person you're buying for" and "The person buying for you". Deleting a message and removing
  someone from a group wait for Undo. Reactions are off on the wishlist of the person you drew (they would give you away).
- **Connecting a new wishlist** to a group or gift exchange: you name it there. No extra question for "Only me" wishlists when joining.
  No confetti when joining.
- **Gift exchange:** our own calendar for the date; its notifications never name who you're buying for.
- **Shops:** a bookmark instead of "Save this shop?"; search again in a shop through the search of Shops; a shop page that doesn't load says
  so; shops starting with a number come last; 64 shops show their name instead of a wrong logo.
- **Deleting a wishlist** has Undo, and the bin puts it back whole (with a new link, visible to My friends, without its own cover photo).
- **First time:** a friend's link opens their wishlist straight away; Android's own questions (notifications) come later.
- **App settings:** the update is shown there too; holding the version shows the server calls of today.
- **Notifications:** Join opens the app; Accept, Decline and Reply work without opening it. A question about a reserved gift shows its photo.
- **Birthdays, dates and hearts** saved earlier stay saved but show nowhere.

## Not seen or not finished
- Nothing was seen on a real phone: how holding, dragging, zooming, the keyboard and the camera feel is for the owner to say.
- A gift on "Reserved gifts" can't change its number from there (open the wish instead).
