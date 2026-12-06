# Decisions: the five features planned on 30 November 2026

Planned with the owner on 30 November 2026 (interview), from the ideas of 26 November 2026 (`ideas.md`, last
section) and Sold out / back in stock (`ideas.md`, "Solo use"). Owner: "All of them should be built". Build order
(Claude's recommendation, owner didn't pick one): Historic low, Sold out / back in stock, Price drop for givers,
Reservations run out, Shopping list by shop. Each its own version, each with checks. Newest at the bottom.

## 1. Historic low
- For you, on your own lists (Co-op lists have no price history, Rule 4).
- **A "Historic low" label on the wish card**, and a price drop alert that reaches a new low says so
  ("Historic low: €X").
- **Only counts after 14 days of watching and at least one higher price before**, so a new wish never gets it.

## 2. Sold out / back in stock
- A grey **"Sold out"** label on the picture; a **"Back in stock"** notification. **No** notification when a wish
  sells out (owner).
- **Own lists and Co-op lists** (owner): a new wish field (Rule 1: `Wish`, `wishToJson`, `wishFromJson`,
  `Shared.changedFields`, `Shared.applyFields`, `web/edit.js` `normWish`/`wishJson`/`FIELDS`).
- **Friends see "Sold out" on your lists in the app** (owner); the web pages later (TODO "Web pages to catch up").
- **Only when the whole product is sold out:** read from the shop's own product data, never from words on the page;
  unsure = not marked; two readings like prices (`PriceWatch.judge` / `SharedPrices`). Not per size or colour.
  `Fetch*.kt` and `web/parse.js` together (Rule 2), with cases in `tests/parse`.

- **Asked while building (owner, 6 December 2026):** the label in **both styles** (Gen Z chaos too, in its colours);
  "Back in stock" **on, with its own switch** in App settings > Notifications; on a Co-op list **every phone on the
  list** gets it; **price drop alerts pause** while sold out (the price still updates; "Back in stock" says the price);
  **at most once a week** per wish (coming back again within 7 days changes only the label); a giver who reserved it
  is **not notified** (only the label); a sold-out wish **stays where it is** in the list; the wish's page gets **one
  grey line** "Sold out at example.com" under the price, "Open in shop" stays.
- **Built in 2.333** (`StockWatch.kt`, `SoldOut.kt`, field `sold`, `web/parse-product.js`).

## 3. Price drop for givers
- **A setting in App settings > Notifications, off by default** ("Price drops on gifts I reserved"), and **a second
  switch for rises** (owner: "drops and rises, but make it a setting"), also off. *(Superseded 30 November 2026: rise
  notifications were removed, so only the drops switch; `prices.md`, "Since added".)*
- **The price comes from the friend's list** (owner, after Claude corrected itself: the wisher's phone checks prices
  in the background every few hours, so the list is usually up to date): the giver's phone watches the list price of
  the gifts it reserved; everyone sees the same price. No shop checks on the giver's phone.
- **Which gifts:** reserved on a Friend's list (app or link), on your gift exchange name's list, on lists in a
  wishlist group. **Co-op lists keep their own alerts** (unchanged, so no drop is told twice).
- **A tap opens the gift on the friend's list**; it is also on the Notifications page.
- **Stops when it's no longer reserved by you** (unreserved, received/owned, in the bin); its notes go too.
- **Asked while building (owner, 6 December 2026):** only **the same drops as own lists** (found by a price check,
  below the price when added; a price typed by hand never counts); told **as long as it is reserved by you**, also
  after the occasion; **one tip, once**: after your first reservation a message "Get told when it gets cheaper?" with
  "Turn on"; **Gifts I reserved shows a red "Now €X, was €Y" line** (also with the switch off), **in both styles**.
  While a gift is sold out no drop is told (as decided for Sold out).
- **Built in 2.334** (`GiverDrops.kt`, called by `FriendWatch.check`; switch "nt_giver").

## 4. Reservations run out
- **Asked on its own 30 days after reserving** "Still buying …?" (on top of today's "someone else asks", which keeps
  its 2 days). **7 days to answer, a reminder on day 5**; no answer = the gift is free.
- **Buttons: Still buying / I bought it / Unreserve** ("Unreserve" as the existing Unreserve; owner). "I bought it"
  stops the questions for that gift for good. "Still buying" asks again after another 30 days.
- **Friends' lists, Co-op lists and wishlist groups**; **not** gift exchanges.
- **Reservations from before the update count from the update**, not from when they were made.
- **Phones on an old app version are never asked automatically** (nothing freed without a real chance to answer).
- Needs a server script (pg_cron timer, like `supabase-together.sql`): the owner runs it.
- The wish's owner never sees any of it (surprise).
- **Asked while building (owner, 6 December 2026):** **not asked once the list's own occasion has passed** (the
  reservation stays; lists without a date or with a yearly one are still asked); many at once (after the update) come as
  **one notification** ("Still buying 4 gifts?") that opens Gifts I reserved, where each question waits; after "I
  bought it" a **small grey "Bought" line** on that gift (only you see it) and "We won't ask about it again"; the
  wording: **"Still buying the AirPods?"**, "You reserved it on Sam's wishlist a month ago. Answer within 7 days, or it
  becomes free for others."
- **Built in 2.335** (`supabase-together.sql` version 3: `wl_ask_auto_run`, `wl_ask_reply`, `wl_ask_auto_on`; app `Asks.kt`, `AskBlock.kt`).

## 5. Shopping list by shop
- What it is (owner didn't remember it, then: "Yes, plan it"): your own open wishes grouped by shop, to order several
  from one shop in one go. Kept from 26 November: a "Shopping list" row on Home for all your lists plus a "By shop"
  view inside a list; one card per shop with ticks and a total; "Order at …" opens the ticked products one by one
  ("Next (2 of 3)"); **an App settings switch, off by default**.
- **Which wishes:** every open wish of all your lists (not got, not in the bin), private ones too; wishes without a
  shop in an "Other" card.
- **"Mark as ordered" = "Got it"** (no new data). On My wishlist first a warning ("A friend may be buying this for
  you."); the owner's "got it" overrules a reservation, the owner never learns it was reserved, and the giver gets the
  existing "is already owned. Tap to pick another gift." (`Alerts.notifyGiftLost`).
- **Totals: one per currency** ("€45.00 + £12.00"), never converted.
- **Offline or a shop that won't open:** the app's own message with Try again / "Open in Chrome", as Search the shops.
- **Asked while building (owner, 6 December 2026), replacing parts above:** ticked wishes are **marked as bought**
  (2.312's "Mark as bought", not the old "Got it"): one sheet with today's prices filled in, then Bought & received
  and the piggy bank. Products open **in Chrome** (your login and basket); back in the app a "Next (2 of 3)" button
  opens the next, after the last "Mark these 3 as bought?". **In the side menu** (your photo), not on Home; inside a
  list in its **⋮ menu** (the same page with only that list). **No switch: always there** (the owner turned down a
  switch in App settings > Prices and on the first App settings page). **Quiet only** (Gen Z chaos stays 2.312).
  **None ticked** at first; a total **only of the prices** (one per currency, wishes without a price left out).
  **Known short links go to their shop** (amzn.to with Amazon), others in "Other"; cards with **most wishes first**,
  "Other" last.
- **Found while building (owner, 6 December 2026):** "Mark as bought" also went online as "received", so a friend
  who had reserved the wish got "Thank you" instead of "already owned". Owner chose **a small "bought" mark**: a
  yes/no field `self` goes online (never what you paid), the friend hears "already owned", and Bought & received
  knows it after a new phone (wishes bought before are marked on this phone by the database update).
- **Built in 2.336** (`ShoppingList.kt`, `ShoppingModel.kt`, `ShoppingScreen.kt`; field `self`; database version 6).
  Claude's own small choices: a ticked wish without a link is only marked (nothing to open); several wishes that
  saved money give one piggy bank (the currency with the most saved); the warning shows on any of your lists that
  is shared online (not only My wishlist), never for a private wish.
