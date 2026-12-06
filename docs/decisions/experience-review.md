# The experience review of 6 December 2026

The owner asked (after 2.336): "Check every thing for the experience review". Every weak spot found was asked about
with pop-up questions; these are the owner's answers. Build order: see `docs/TODO.md` "Now" (one version per step).
Gen Z chaos stays as 2.312 for all of these unless a line says otherwise (asked separately per feature).

## Dead ends and offline (who: everyone who uses the app on a train, in a shop, in a lift)
- **A shared list deleted while offline** ("Finish it later"): it goes from the phone at once; the app takes it offline
  itself when there is a connection again (kept on the phone, tried again on start and in the background). Before,
  the failure was swallowed and the list stayed online for friends forever.
- **A friend's list you reserved on is deleted or hidden** ("One notification"): one notification, e.g. "Sam's
  “Birthday” wishlist was removed. The 2 gifts you reserved there are free again.", and those gifts leave Gifts I
  reserved. Only when the server says the list is gone, never because the phone is offline.
- **"No thanks" to a group or gift exchange invitation while offline** ("Send it later"): the invitation disappears at
  once, the "No thanks" is sent later and the invitation never comes back.
- **Chat while offline** ("Send them later"): the message shows at once with a small clock and is sent when there is a
  connection (also after the app was closed). If it really can't be sent, a red "Not sent"; a tap gives Try again or
  Delete.
- **Small fixes (all four ticked):** a notification about a deleted own list says "That wishlist was deleted."; a
  friend's list that isn't shared any more says "Ask Sam for the new link." with a "Message Sam" button; a Co-op list
  that's gone uses the calm empty state with "Remove from my menu"; Messages' "Couldn’t reach the server" gets Try
  again, and "Open in shop" with no browser says so instead of doing nothing.

## Theme (who: anyone trying out a look)
- Choosing a theme keeps you on the Theme screen, so you see it at once and can pick another. It closed only when
  choosing Gen Z chaos or leaving it (the whole app is swapped then); that must keep you on Theme too.

## The wish form and the + menu (who: everyone adding wishes)
- **Category in the form:** a "Category" row in Add a wish and Edit, under "More details". The form must stay sleek
  and clear ("the sleekness of the app and smooth pure app experience needs to be uphold at all times"). The wish ⋮ ›
  Category stays.
- **+ menu:** "Import a list" is renamed **"Import wishes"** and swaps places with "New gift exchange", which goes to
  the bottom.

## The shop's description (who: you and friends deciding on a gift)
- The description a shop gives for a product is read when a wish is added (app and web page reading, Rule 2) and kept
  with the wish (a new field, Rule 1; up to about 2,000 characters). **Not in the form.**
- Shown **only on the wish's own page in the app**, for you and for friends ("You and friends"), under "About this
  product": 4 lines, then "More". Never on cards or on the web pages.

## Bought & received and what you saved (who: people who buy their own wishes)
- The page keeps its name "Bought & received". Its tabs always show: **All · Bought myself · Received as a gift**.
- Two buttons at the top: **"Bought myself"** first (mark as bought, with what you paid) and **"Received as a gift"**.
  (Other wordings offered: "Got as a gift", "From someone", "A gift"; the owner chose "Received as a gift".)
- **What you saved** shows always at the top of that page, also at €0 ("Mark wishes as bought to see what you saved",
  with the piggy bank); on Home's grey line once above 0 ("5 wishes · €385.40 · saved €65"); and on each bought wish
  as now.

## Later
- **A Co-op Shopping list:** "Yes, plan it": interview the owner on the details first, then its own version.
  Later the same day: **"Scratch the shopping list for coop lists for now"** (not built, not planned).

## The deep dive of 6 December 2026 (after 2.337)
The owner asked: "Build everything" (no longer one version each) and "what do you see when you really deepdive into the
app as a user … what should be clear, better or removed". Every visible text was read; the owner's answers:
- **A Co-op wishlist is any wishlist built together** (owner: "It's inherently a wishlist you can cooperate on with
  someone and that could be to plan gifts for someone but I'm for example using it with my partner for a household
  wishlist"). Its line "Collaborate on a wishlist with two or more people." stays. Claude's earlier idea that it is only
  for givers was wrong. One name everywhere: **"Co-op wishlist"** (not "shared wishlist", "Our wishlist", "plan gifts
  together"). Rule 4 in CLAUDE.md describes how reservations work on it (everyone on it sees them); unchanged.
- **Who can see a list, the same words everywhere: "Only you" · "Friends" · "Anyone with the link"** (the owner's own
  choice over "Only me / Friends + link"). "Anyone with the link" includes your friends in the app, as before.
- **No technical messages:** everything that said "… needs an update in Supabase first", "this build" or "the app's
  server" says one friendly line: "This isn't available yet. Try again later, or update the app."
- **A wish's ⋮ keeps "Mark as bought" / "Mark as received"** (Claude's recommendation; "Mark" says it's an action,
  and "I bought it" already means something else in Gifts I reserved). The page keeps "Bought myself" / "Received as a
  gift".
- **Wishlist groups stay, explained better:** "Family or friends sharing wishlists in a private group."
- **Gen Z chaos is frozen: Quiet only.** Chaos keeps working as 2.312; new features are built for Quiet only and
  Claude no longer asks "chaos too?"; safety and crash fixes still go to both.
- **Value levels and "You're Iconic" stay as they are.**
- **Small fixes:** only "friends" in lower case mid-sentence ("No friends yet", "Invite friends"; "Friends" stays as
  the tab's name). Not chosen (so not built): "Add a wish" everywhere, a line under Note, no "giftee", one import offer
  on the welcome.

## How 2.338 built it (Claude's choices while building, tell the owner)
- Everything above in one version. The shop's description is the field `about` (online `info`, as `about` is the
  list's own description; Rule 1: app, `SharedWishes`,
  `edit.js`; database 7), read first from the shop's product data, else the page's own description tags, as plain
  text (tags out, no space before a full stop), at most 2,000 characters cut at a word with "…" (Rule 2, same in
  `parse.js`). Imported wishes get it when their page is read. Another link clears it. "More" turns into "Less".
- "… was removed" for givers also stays on the Notifications page (not only as a push) and opens Gifts I reserved.
- A chat message that couldn't go while there was a connection is not retried by itself (it says "Not sent"); one
  that waited for a connection goes by itself. Photos in chat still need a connection (they say so).

## Co-op price history and "Send the shop's page" (6 December 2026, after 2.339)
- After a Baracuta link (and then every link, 2.338's bug, fixed in 2.339) read nothing on the phone, the owner chose a
  report button: when a link can't be read, Add a wish offers **"Send the shop's page"** (the same question and file as
  "Price is wrong?"; the file now always says what each step did: the answer code, where the shop sent the phone, the
  error, the hidden browser), so a shop's failure can be fixed for every shop that does the same.
- **Co-op lists get the same price history as your own lists** (owner: "to avoid patchwork"), kept **on each phone**
  (it starts the day this phone first sees the wish; someone who joins later sees a shorter history, accepted), with
  **your own price alert** (just for you) and "Price is wrong?". Rule 4 in CLAUDE.md changed with it; before, it said:
4. Reservations on **My wishlist** are fetched only by the friends' page and friends' devices; the owner's app never fetches its own list's reservations (surprise). A **shared wishlist** is only for the givers (the person the gifts are for is not on it), so everyone on it sees and makes reservations (app: `Shared.reserved` / `Shared.reserve`, editor: `loadRes` / `reserve`, both with the existing `wl_get_reservations` / `wl_reserve_item` and the device id). Shared lists have no "most wanted", no "got it" and no price history; they do get price-drop checks and alerts on every phone on the list (`SharedPrices.kt`).

## Notes gone; the shop's text for older wishes (6 December 2026, after 2.340)
- The owner asked why a wish showed no description ("I thought we agreed on 4 lines"): the shop's text is only read
  when a wish is added, so wishes from before 2.339 (and every wish added on 2.338, which read no link) had none.
- **The next price check fills in a missing shop text** (owner: "your recommendation"), never over one a wish has,
  only from a product page. **Co-op lists too, for everyone on it**: the first phone that reads it saves only `info`.
- **Note and Note for givers are gone, everywhere** (owner chose "Drop Note altogether", "Drop it too", "Everywhere",
  against Claude's advice to keep your own words): no field in Add a wish, the browser editor, groups or gift
  exchanges ("Note for your Secret Santa" too), nothing on the wish page, cards, the friends' page; search no longer
  looks in them. **Old notes are let go** ("Hide and let them go"): never read back (JSON or the phone's database),
  `desc` is always sent empty (older apps expect the key), `note` never; the database columns stay (Rule 9).
- Rule 1 in CLAUDE.md changed with it; before, it said:
1. A wish is a JSON object with: id, url, title, desc, image, price, old, cur, cat, got, and only when set: star, note, size, by, bin, binBy, chk, priv, qty, exact, recv, paid (`qty` = how many are wanted, 2–99; `exact` = "exact" or "similar"; `recv` = received after the occasion, own lists only, sent with `bin`, see `Reminders.kt`; `priv` = private wish: My wishlist only, kept on the phone and never sent online, so it is NOT in `Shared.*` or `web/`; `paid`: phone only (`Bought.kt`); `bin` = in the bin since, see `Bin.kt`, and every list and page must hide wishes with `bin`; `chk` = when a phone last checked the shop price of a shared wish, see `SharedPrices.kt`). A NEW FIELD must be added in all of: `Wish`, `wishToJson`, `wishFromJson`, `Shared.changedFields`, `Shared.applyFields` (app) and `normWish`, `wishJson`, `FIELDS` in `web/edit.js`; also show it on `web/index.html` if friends should see it.
