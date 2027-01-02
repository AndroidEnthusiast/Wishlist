# Building the overhaul (started 1 January 2027)

The owner approved the whole design book and said: "Build it. We'll improve things as I encounter things that need
improving." One build, in one go, no test app. What was decided: `overhaul.md`. How it looks, its words and what a tap
does: `docs/designs/book/index.html` (open it in a browser). This doc: how it is built and how far it is.

## How
- The new screens are in the package `com.wishlist.app.ui`, next to the current ones. One switch, `NewApp.on` (false),
  decides which app shows, so `main` keeps working while the build is unfinished. Commits before the end carry
  `[skip ci]`: no update reaches the owner's phone until everything works.
- State holders (HomeModel, ListModel, WishFormState, ChatModel, …) and data (Repo, Shared, Friends, Chat, …) are
  reused; only the layouts are new. New files use star imports (`com.wishlist.app.*`).
- A route whose new screen isn't there yet shows the current screen.
- At the end: switch on, take out the switch and the old branches, delete `old/` and the replaced files, give the
  guard tests their new meaning, update STYLE.md, MAP.md, SCREENS.md, `Licences.kt` (Nunito, Bungee, Bricolage
  Grotesque, Caveat), then version, README and release.
- Two styles: `ink` (Ink.kt) has the colours, `block`/`loudCard`/`tilt` (Shapes.kt) the lines, shadows and tilted
  cards of Gen Z chaos. The old chaos is kept in `themes/gen-z-chaos-2.366/`.
- Pictures: `NewAppScreenshotTest.kt` (`-Pwl.screens`; WL_ALL=1 for both styles in light and dark, WL_PICS=a folder
  with 1.png … 7.png for product photos). Compare with the book.

## How far
- Done and compared with the book: Home, a wishlist, its menus, holding, selecting, moving and copying, sharing, settings,
  cover photo, changing the order, a wish's page, price history, +, adding and editing a wish, New wishlist.
- To do: Friends and everything with people, shops, bought/bin, import, profile, App settings, first time; the
  removals; server and web pages; shop logos; switching on.

## Small choices made while building (tell the owner)
- Changing the order: hold a wish and drag it (so the page can still scroll), or tap it for the top or the end.
- A shop's link opens as a browser tab over the app: works for every shop, bol.com too.
- "Not now" on the recovery key card puts it away for good; the key stays in App settings.
- A cover of up to three wishes is kept on the phone; friends see the first wishes. Your own photo is for everyone.
- A target price takes the place of "any drop"; switching the news off forgets the target.
- The seasonal Secret Santa card on Home is left out.
