# Decisions: the price tracker's accuracy

Index: `docs/DECISIONS.md`. Earlier price decisions: `screens.md` ("Prices"), `PriceWatch.kt` (rules 1–4, 10 November
2026). Add new decisions about reading prices and price checks here. The meaning of the old price and of price
notifications: "Since added" (last section).

## The false "−20%" on bol.com (owner, 23 November 2026; built in 2.282)
- Owner: an Elho pot on bol.com showed "−20%" (€7.50 → €6.01) while the shop showed €8.09; "the price tracker is a USP
  of the app … it needs to be flawless … the accuracy of a surgeon's scalpel"; "learn from it and upgrade the price
  tracker"; the owner gladly sends "Price is wrong?" files.
- **What happened** (the owner's file): the page is one family of 13 sizes and colours (a ProductGroup). The link ended
  in `?cid=…` (bol.com's tracking), so no variant matched; the reading then took the family's "from" price
  (AggregateOffer lowPrice €6.01 = a Mini 9 in white, another product). It read that twice, so rule 1 believed it.
- **Owner chose:** "same place on the page" and "never the lowest seller" (not chosen: "Not right?" on the alert,
  comparing with the page you see in the app).
- **Built (app `Fetch*.kt` and `web/parse.js` together, Rule 2):**
  - A family's variant is found by its address with tracking bits ignored (cid, utm_…, gclid, fbclid, ref, tag, …),
    every detail of the variant's link (size=m) also in the page's link; two equally good: unsure = no price.
  - No match: only a price every variant shares; never the family's "from" price or the first variant's.
  - Never the lowest seller: an AggregateOffer counts only when lowest = highest (or one seller); a list of offers only
    when all ask the same. Otherwise no price from the product data (the later tries may still find the shown price).
  - Prices per unit ("€ 19,98 per kg", "/l", "per stuk", unit-price / base-price classes) are never the price.
  - Every reading says where it came from (`Meta.src`: tags, amazon, data, micro, rawdata, shown, text).
  - `PriceWatch` rule 5, **same place on the page**: the place of the believed price is kept (`price_watch.src`,
    database step 2 → 3). A different price from another place is "couldn't be read", never a change; another place
    that agrees is learnt. Notes from before 2.282 have no place: their first different price is taken quietly (no
    alert) and recorded in the history, so the owner's wish corrects itself to €8.09 without a false "rise".
- Checks: `PriceWatchTest` (rule 5), `tests/shared/same-answers.json` (the real bol.com page, cut to its product data,
  and six more cases), `parse_test.js`, `FetchSameTest` re-recorded (no existing page changed its price except the
  reversed "several sellers" case).
- **Known limits, told to the owner:** co-op wishlists' price checks (`SharedPrices`) get the better reading but not
  rule 5 (that would need the server); a page whose price is read wrongly from the very first look (and the same way
  every time) still needs "Price is wrong?"; shops change their pages without warning, so 100% doesn't exist; the aim
  is no false alerts.

## Sizes with their own price, two readings in one check, an old-price note (owner, 23 November 2026; (1) built in 2.351, see the last section)
- Found: Zalando perfumes (30/50/100 ml) whose link names no size: since 2.282 no "from" price is taken, so the check
  read nothing and the old €79.95 stayed silently while the shop said "Vanaf €59,95" (the co-op list "Ola, Paulina,
  Zuza": La Vie est Belle, Alien, My Way). Zalando's page lists every size with its own price (JSON-LD
  `ProductGroup.hasVariant[].size` + `offers.price`, seen on the Barbour page).
- **Owner's choices:** (1) **pick the size and track it**: when a link has sizes with different prices the wish asks
  "Which size?" (each with its price), the size is remembered (the wish's existing `size` field) and every check reads
  that size's price; a wish without a size shows "from €59.95" with a "Choose size" tap until someone picks one.
  (2) **read twice within one check**: each check opens the page twice a few seconds apart and changes the price at once
  when both agree (still two readings, Rule 8). (3) **a check that can't read a price** keeps the last price and, after
  more than a day without a reading, shows a small grey "Price from 3 days ago" line.
- Waiting for: the owner's "Price is wrong?" file of the La Vie est Belle page (Zalando can't be opened from Claude's
  computer), to build and check against the real page. App (`Fetch*.kt`, `PriceWatch`, `SharedPrices`) and web
  (`parse.js`, `edit.js`) together, with cases in `same-answers.json` and `PriceWatchTest`.

## Tapping a notification about several price changes (owner, 27 November 2026, 2.296)
- Found (owner's screen recording): "2 wishes got cheaper" about two Co-op wishes opened Price changes, which only
  shows your own lists, so only an unrelated wish of your own was there.
- **Owner's choices:** (1) **one notification per list**: drops on a Co-op list and on your own list in the same check
  are separate notifications (the list's name sits next to the app's name at the top). (2) **2 or more changes on the
  same list open that list**, for Co-op lists **and** your own lists (before: Price changes). One change still opens
  as before: your own wish its price page, a Co-op wish its list on that wish. Check: `AlertsPartsTest`
  (`priceSummariesComeOnePerListAndOpenThatList`).

## Since added: discounts, colours and price notifications (owner, 30 November 2026, 2.311)
- Owner asked whether a discount is measured from the price when the wish was added ("when a user was first interested
  in it"); it was the price before the last change. Owner: "guide me towards the best strategy" (interview).
- **The crossed-out price is the price when the wish was added** (the "starting price"), **on your own lists and Co-op
  lists alike** (owner: "I need uniformity"). Kept in the existing old price (`oldPrice`, "old"): no new field; a check
  sets it at the first change and never overwrites it (`PriceStart.kt`, `startPrice`).
- **Shown only when the wish is cheaper now than its starting price** (`priceDropped`, "−20%"); the same or dearer shows
  the plain price. No rises on cards.
- **Drops are red everywhere, like a shop's sale** (owner; was green): card price, badge, Notifications page, price
  history, the Historic low label. **Rises are the calm grey** of other secondary text (price history, older entries).
  Red has one meaning on prices. Gen Z chaos's badge is a pastel red block.
- **Typing a price by hand starts again** (the typed price is the new start; as before, it clears the old price).
- **Notifications: every drop that ends below the starting price** (owner: no minimum percentage; "notify every drop,
  bounces too"); a drop that is still dearer than when added (€100 → €110 → €105) is **not** told (`tellDrop`). The
  notification's "was" and percentage are the starting price's, as on the card. Co-op lists the same.
- **Rise notifications removed everywhere** (owner): no rise notification, no rise entries on the Notifications page,
  the "Price increases" switch left App settings. Rises stay in each wish's price history. This replaces the rise
  switch planned for "Price drop for givers" (`five-features.md`, 3: only the drops switch).
- **Existing wishes** (owner): your own lists start from the first point of their price history (kept on the phone
  since the wish was added; `Repo.startPricesOnce`, once); Co-op wishes keep the old price they had as their start
  (no history there), or today's price without one.
- Not chosen: a 5% or 10% minimum drop; "only below the lowest price already told"; rises on cards; a new "first
  price" field for Co-op lists.
- **Known limits, told to the owner:** a friend on an older app version can still overwrite a Co-op wish's old price
  with "the price before the last change" until they update; a wish's history whose first point was a wrong reading
  (corrected quietly later) starts from that reading; the web pages still show drops green and rises red against the
  old price (on hold, `TODO.md` "Web pages to catch up").
- Checks: `PriceStartTest` (start, tellDrop, cards, Co-op newPrice and drops, existing wishes), `PriceCheckTest` (kept
  through changes, −29% on the Notifications page, rises never told, bounces told again).

## Bought and saved, and one wish menu for every list (owner, 1 December 2026; built in 2.312)
- Owner: the wish's ⋮ sheet on a Co-op list and on your own list "don't feel the same and look different"; and a
  "total saved" when you buy a wish for less than when you added it, which needs marking as bought to be clear.
- **One shape for the wish sheet on every list**: the main action alone on its own card at the top (Reserve on Co-op
  and friends' lists; on your own lists "Mark as bought" and "Mark as received"), then Edit · Share · Move or copy… in
  that order, then the extras of that list (own: Private, Price history; others: Add to my wishlist, Chat about this
  wish). Replaces the 2.210 groups (`WishSheet.kt`, `sheetGroups`).
- **Wording** (owner: short, exact UX copy, no hint lines under rows): "I have it" becomes two rows, **"Mark as
  bought"** and **"Mark as received"** (the words "Mark as received" already used on Received gifts). Bought asks
  **"What did you pay?"** with today's price filled in and Save. Received works as "I have it" does now (the "Got it!"
  stamp, Undo). Not chosen: "I got it" (vague), one row with a question after it, hint lines.
- **Saved** = the starting price (the crossed-out old price, `prices.md` "Since added"; today's price without one) minus
  what you paid, only when above 0. **No saving** (same price or dearer): no piggy, the usual move message with Undo;
  the total never goes down.
- **(Taken out in 2.365, owner 23 December 2026: `design-reset.md`, last section.) The piggy bank** (owner's idea, Claude's labels added): after Save with a saving: the wish's picture left, a pile of
  coins in the middle (the starting price above it), a **pink** piggy bank right (owner: "as you'd expect", not gold).
  Most coins slide into the picture ("Paid €39.95" under it), the rest hop into the piggy, which wiggles, and "Saved
  €65.00" counts up under it; then Done. A rare-moment exception to "under a second": about 1.5 s, tap to skip, one
  vibration, the end picture with Remove animations. A new member of the object family (`look.md`, little real objects).
- **Where the total shows: Home only** (Claude pushed back on a second total per list: two different numbers with the
  same label confuse), under Total value in its block. **Tapping it** shows every wish you ever bought with what you
  saved on each.
- **"Received gifts" is renamed "Bought & received"** (owner; not chosen: "Wishes come true", "Ticked off", "Wishes
  granted": fun but vague).
- **The paid price stays on your phone and in your backup / recovery key**, never sent to friends (like `priv`); friends
  see a bought wish leave the list, as with a received one. **Own lists only**; a giver's "Bought" after "Reserved"
  (`ideas.md`, 17) may come later. **Wishes received before** stay received and count €0 saved.
- Not chosen: a "Did you buy it?" bar after visiting the shop (owner: intrusive), "Each visit" reminders, a "Buy it now
  and you'd save" hint. Other reward animations: reserve already has the padlock and received the stamp (owner).
- **Built (2.312), Claude's choices where nothing was decided, told to the owner:** the piggy pop-up's title "Worth the
  wait"; Bought & received gets All · Bought · Received tabs (only once something was bought; Home's "Saved" opens it on
  Bought); a wish marked "Owned" before keeps its "I have it" switch; Save with the field empty counts as bought at the
  starting price (no saving); the rows' icons: a bag (bought), the gift (received). Files: `Bought.kt`, `Piggy.kt`,
  `WishSheet.kt`, `HomeHero.kt` (`SavedLine`), `Reminders.kt` (the page); database version 4 (`paid`). Checks:
  `BoughtTest`, `WishSheetTest`, `DbMigrationTest`, `BoughtScreenshotTest` (frames).

## Sizes in a link, and only the shop's own prices (owner's price report, 7 December 2026; built in 2.350)
- Zalando's TOM TAILOR bomber (sizes S and M €63.99, XXL €59.99) showed €39.99: the shop's data has a price per size,
  they differ, so no price came from the data and the page's words gave another product's "Normale prijs: € 39,99".
- **The sizes a link names** (`?selectedsizes=S,M,36,38`, any detail, any case) pick their variants in the shop's data;
  when those share one price, that is the price (`sizesPrice`). **A guard for every shop:** when the shop's data lists
  prices it couldn't choose between, a price read anywhere else on the page (microdata, a shown price, the words) only
  counts when it is one of those (`mayBe`). Without sizes in the link the jacket now reads one of its own prices
  (can be the XXL one). App and web alike (Rule 2); checks in `same-answers.json` (the report page, trimmed) and
  `parse_test.js`.
- **Saved** (see "Bought and saved" above) counts only a drop the app saw since 7 December 2026: `home-and-kinds.md`,
  last section.

## Sizes with their own price, built (owner, 7 December 2026, after a second Zalando report; built in 2.351)
- Report 2: Pepe Jeans LEANNE blazer, XS €103.95, S–XL €129.90, link without a size: 2.350 read no price (right: no
  guess), the wish kept an old €89.95. Report 1 again: after a pull down the jacket still showed €39.99.
- **Why the pull down didn't help:** rule 5 ("same place on the page") kept the wrong first reading from the page's
  words and called the shop's data "couldn't be read". **Fix:** the shop's own data (`PriceWatch.OWN_DATA`: data, tags,
  amazon, micro) may replace a price learnt from the page's words, after two agreeing readings, quietly.
- **Owner's choices (pop-ups):** "Which size?" offers **the shop's own sizes** (XXL, 38, 50 ml…), each with its price;
  it is asked **only on the wish's page** ("The price depends on the size, from €103.95." + "Choose size"; with a
  size: "Price for size S" + "Change size"); **a size already on the wish is matched** (any case); on Co-op lists
  **anyone** may choose; "Choose size" uses **the sizes from the last check** (kept on the phone, `ShopSizes`, so it
  works offline). The card keeps the price of the wish's size; **a size in the shared link fills in the wish's size by
  itself** (owner: "when I share a link from Zalando it should have the size in the link").
- **How:** the wish's size picks its variant first, then the link's own variant, then a price all sizes share, then the
  sizes named in the link (`ldProduct(d, url, size)`, `parse-product.js` the same); `Meta.sizes` / `Meta.size` (the
  one shop size the link names). Checks pass the wish's size (`PriceCheck.reader`); own lists fill an empty size from
  the link; the add form fills it too and says "The price depends on the size. Choose a size on the wish's page after
  saving." Picking a size: the wish gets that size and price, no crossed-out price; own lists note it as read from the
  shop's data (`PriceWatch.noteRead`). Files: `ShopSizes.kt`, `WishPageSize.kt`. Checks: `ShopSizesTest`,
  `PriceCheckTest`, `PriceWatchTest`, `same-answers.json` (the blazer page, trimmed), screenshots `wishpage_choose_size`,
  `wishpage_which_size`. Not built: the web editor's size picker (web pages on hold).
- Claude's choices (tell the owner): the add form's own Size field still offers XS–XL (a size from the link shows in
  it as it is); a check never changes a size someone set.

## A price checker that is never wrong silently (owner, 7 December 2026; built in 2.352)
- Owner: "if no price at all is read why does it show a price at all" (the blazer kept an old €89.95) and "how can I
  make sure the price checker will always get the correct price … our app should adapt to those changes". Claude's
  push-back: "always" can't be promised when a page has no single price (no size chosen); what can be promised is
  **never showing an unconfirmed price as fact** and **fixing itself when a shop changes**.
- **Owner's choices:** (1) **an unconfirmed price stays, marked**: card and wish page grey it with "Not checked since
  5 Dec" (or "Choose size" when it depends on the size), instead of only the Price history line. (2) **Learn each
  shop**: a confirmed reading teaches where that shop puts its price, used for all its products; every reading is
  cross-checked (shop data, the price next to the product name, the buy button); when they disagree the price is
  marked, never guessed. App and web reader together (Rule 2). (3) **Reports without files**: "Price is wrong?" sends
  the shop's page online (only that page), for Claude to turn into a fix and a check; a Supabase script, size and rate
  limits, row level security. (4) **Shop health list**: phones note which shops failed to read (the shop's name only).
  (5) **Watch shops daily**: a list of real product links of the most used shops read every day on GitHub (the phone
  if a shop blocks GitHub); a break fails the same day.
- Not chosen: the "Is this price right?" tap, official shop feeds. Each build is its own session; interview the risks
  first (privacy of reports, storage limits, shops blocking, old app versions).
- **Owner, later the same day: "Do everything in one session one build"**, with the risk answers: Claude reads the
  reports and the health list with the project's secret key (saved as a session network secret, never in chat or the
  repo); a report sends the shop's page trimmed (no scripts or styles, the shop's data kept), at most 300 KB, its link,
  the wish's price, what the app read and the app's version, nothing about the person, at most 10 a day per phone,
  deleted after 60 days; the watch links are picked by Claude from reports and the health list (links only, the
  project is public), plus the two Zalando pages, and a shop that blocks GitHub is "blocked", not broken; when the
  cross-check disagrees the price is marked and not changed, and the shop goes on the health list.
- **How (2.352):** (1) `PriceTrust.kt`: "Not checked since 5 Dec" when your own wish's notes say reading failed for a
  day (kept after every check, so cards don't read the database) or a Co-op wish's `chk` is over a day old; "Choose
  size" when the shop sells sizes with their own price and the wish has none it sells; the price is greyed, never a
  drop colour (`WishPriceLine.kt`, `WishPageBody.kt`). (2) The cross-check `nameCheck` (`FetchProduct.kt`, `parse-product.js`
  the same): the prices printed right after the product's name (h1, up to 4 blocks up, 160 characters); `Meta.check`
  "ok" / "differs" / "". `ShopPlaces.kt` learns per shop where a confirmed price sits; a reading that differs, or one
  from the page's words when the shop gives it in its own data, is doubted: `PriceWatch.judge` says UNREADABLE (marked
  after a day), Co-op lists don't write it, the add form doesn't fill it in. (3) `PriceReport.send` (no files any
  more; both "Price is wrong?" and "Send the shop's page"), `supabase-reports.sql` (`wl_price_report`,
  `wl_shop_health_add`, locked tables). (4) `ShopHealth.kt` counts per shop and day, sends the earlier days once a day.
  (5) `.github/workflows/shop-watch.yml` + `tests/watch/` (issue "Shop pages that read wrong"); Claude reads with
  `tests/watch/reports.js`. Checks: `PriceTrustTest`, `ShopPlacesTest`, `ShopHealthTest`, `PriceReportTest`,
  `same-answers.json` (cross-check pages), `tests/sql/reports_test.sql`, `tests/watch/test.js`.
- Claude's choices (tell the owner): the server limit is per internet address (scrambled, as all limits), not per
  phone, since no phone id is sent, plus 200 reports a day in all; the hidden browser's page is never sent (it can
  show your name when you're signed in to the shop), only what it read; the add form says "We couldn't be sure of the
  price on that page" instead of filling a doubted price; the watch only marks a link "wrong" when what it should read
  (a price, or sizes) is missing or the cross-check differs.
- **Owner, after 2.352: "Don't use the service key: make a read-only reports function with its own password."** The
  server makes the password (a long random code) when `supabase-reports.sql` runs (version 2) and shows it once; only
  its sha256 is kept; the owner saves it as Claude's network secret (header `x-reports-key`). `wl_reports_read` only
  reads the reports and the health list; 10 wrong guesses an hour per internet address.
- **Owner: "After clicking price is wrong I want to continue using the app without interrupting the sending" (2.353).**
  `PriceReport.sendInBackground`: the app's own scope, not the screen's; "Sending the shop's page. You can carry on."
  first, then "Sent. Thank you!" or the error, as a short message wherever you are. Not after the app is closed.
- **Owner: "change Price is wrong? to Report wrong price" (2.354)** on the price page (both styles).
- **Owner, 8 December 2026: "Fix wrong prices"** (three Zalando reports). Found: Zalando refuses the plain request
  (403), and its hidden-browser pages had no product data, so readings came from the page's words, which took a
  "Recommended retail price". Built (2.355): a new place `name` (the first price right after the product's name
  without an old-price label, `namePrice` / `pricesNearName` in `FetchProduct.kt`, `parse-product.js`), before the
  page's words; `OLD_LABEL` (original, was, recommended, adviesprijs, normale, gemiddelde, vanaf, from, …) and crossed-out
  prices are never the price, not in the words and not in the cross-check; `PriceWatch.rank`: data > name > the rest,
  so a better place corrects a worse one quietly. Reports now carry the hidden browser's words right after the name
  (only those: the rest of that page can show the person's name). The jacket's €59.99 was the old reading from the
  page's words; the reader now gets the shop's data (€62.99) and the next checks correct it. Why safer: the service key
  opens and changes the whole database, this password only reads two tables with nothing about people.

## The shop's price always wins; "from" prices; another product's price (owner, 9 December 2026; built in 2.356)
- Owner: "Can you fix the prices? It somehow seems to work worse than before." Four Zalando reports from 2.355: polo
  €99.95 (shop's data €159.95, cross-check ok), jacket €39.99 (yesterday €59.99; shop €62.99; owner: not typed),
  perfume €39.95 and blazer €124.99 (the page only says "Vanaf € 59,95" / "Vanaf € 129,90", no product data).
- Found: (1) 2.355 put "vanaf/from" among the old-price labels, so a size-priced page read nothing and the wish kept
  an outdated price. (2) The price by the name read on into a recommended product (VILA jacket, "€ 39,99") when the
  product's price wasn't on the page yet. (3) The notes kept a price the app took for typed ("A price typed by hand
  stays"), so every check said all was well. (4) Rule 5 never let the name replace a place learnt from the shop's data.
- **Owner's choices (pop-ups):** "Take the from price" (right after the name only; the chosen size still gives its own
  price); **"I didn't enter the price manually. The shop's price always wins."**
- **How (2.356):** `FROM_LABEL` (vanaf, from, ab) is not an old label right after the name (`pricesNearName`; the page's
  words keep it as old, bol.com's other sellers, 2.282). `words(e, other)` writes a stop where a `foreign` element
  starts (a link to another page, a recommended block) and the words after the name end there (both readers). `judge`:
  no typed exception; a wish showing another price than the believed reading takes it quietly; a learnt place that
  gave nothing believable for a day (`failSince`) is replaced by `name` or the shop's data, quietly, two readings.
  The hidden browser waits until the page stops changing (`steadyPage`, under 2% between looks; at most `SETTLE_MAX_MS`
  6 s). Checks: `PriceWatchTest` (shop wins, old typed notes, stuck place), `FasterReadTest`, `same-answers.json`.
- Claude's choices (tell the owner): a price typed in the form is now replaced at the next check when the shop's
  page reads another one twice (the owner's rule); "ab" (German) counts as "from" too.

## Typing a price in Add a wish; a doubted price is filled in and marked (owner, 10 December 2026; built in 2.357)
- Owner: a Larson Jewelers ring said "We couldn't be sure of the price" though the page shows $349.99, and "even if I
  want to add the price myself I can't" (the price could only be typed by tapping the preview, and after clearing
  the link the name was gone too, so there was nothing to tap). From here (a US connection) both readers read $349.99
  from the shop's data, cross-check ok, also in a browser; the phone's page likely showed other prices (euros for the
  Netherlands?), not seen here.
- **Owner's choices (pop-ups):** a doubted price is **filled in, with "Check this price on the shop's page."** (the
  shop's data price); a price only with a code ($280 with GIFT20) is **not** the price ($349.99 is); **a Price field
  when no price** could be filled in.
- **How (2.357):** `WishFormState.priceAsked` / `checkPrice` / `askPrice` / `priceToCheck`; `PriceField` in
  `AddWishParts.kt` under the message (`AddWish.kt`). Not when the price depends on the size (chosen on the wish's
  page). Clearing the link clears its message. Later checks still treat a doubted reading as unreadable (2.352).
- Claude's choices (tell the owner): the Price field also shows for a wish without a link (nothing to fill in, but a
  price can be typed at once); a page that can't be read at all keeps "Tap to add the name and price" in the preview.

## A wish with a size keeps its size's price, never a "from" price (owner, 11 December 2026; built in 2.358)
- Report #9 (2.356): the Pepe Jeans LEANNE blazer showed €89.90; the hidden browser's page had no price for the
  wish's size and only "Vanaf € 84,43 … gemiddelde prijs € 129,90 Tot -35%" by the name, so the check read €84.43
  ("from name", cross-check ok). Owner: they expected **the price of their size**.
- **Owner's choice (pop-up): "Keep my size's price."** With a size on the wish, a "from" price by the name is never
  its price; nothing is read, the wish keeps its size's last price, and after a day it greys as "Not checked since …"
  (2.352) like any shop that can't be read. Without a size, the "from" price stays the price (9 December 2026).
- **How:** `Near.from` / `Near.now(sized)` (`FetchProduct.kt`), `isNow` (`parse-product.js`); `namePrice` and
  `nameCheck` get `sized` (a "from" price no longer marks a size's own data price as "differs"). Checks: three blazer
  pages in `same-answers.json` (size S without data: none; without a size: €84.43; with data: size S €89.90).

## A confirmed price always wins; a report fixes the price (owner, 13 December 2026; built in 2.360)
- Reports #10 and #11 (2.359): GANT polo €54.99 and Gestuz polo €70 on the wishes, while the phone read €139.95 and
  €83.95 from Zalando's data with the cross-check "ok". The reading was right; the notes kept the wrong price (a place
  learnt from a wrong first reading, rule 5, or a currency learnt before, rule 3). The notes stay on the phone, so the
  exact cause couldn't be seen. Owner: "prices should ALWAYS be correct, no exceptions". Told plainly: no app can
  promise that for shops it doesn't control (bot checks, changed pages, sizes); what it can promise is never to keep a
  wrong price knowingly, and to grey a price it can't confirm.
- **Owner's choices (pop-up, all three):** (1) **a confirmed price always wins**: the shop's own data and the price by
  the name agree (`PriceWatch.confirmed`, `Reading.confirmed`), so it overrides the learnt place and a learnt currency,
  after two readings in the same check (Rule 8), quietly when it corrects (rule 6 in `PriceWatch.kt`); Co-op lists too
  (`SharedPrices.currencyMove`, writes `cur`). (2) **Report wrong price also fixes it**: after sending, that wish gets
  a check of its own at once (`PriceFix.fix`: `PriceCheck.mine(only)` or `SharedPrices.check(force)`), with "Fixed: the
  price is now €…" when it changed. (3) **Reports carry the app's notes** ("app's notes:" line, `PriceFix.notes`), and
  the hidden browser's reading counts as the report's reading when the plain request is blocked.
- Checks: `PriceWatchTest` (rule 6), `PriceCheckTest` (one check fixes it; one wish alone), `PriceReportTest`,
  `PriceStartTest` (Co-op currency move). Not built: the web editor (web pages on hold).

## (Moved from docs/MAP.md, 16 December 2026) Price reports and shop health (owner, 7 December 2026; 2.352)
- `supabase-reports.sql`: `wl_price_report` (trimmed page, link, prices, app version; 300 KB, 10 a day per internet
  address, 200 in all, 60 days) and `wl_shop_health_add` (per shop and day; 60 days). Locked tables.
- Claude reads them only through `wl_reports_read` (read-only, own password; no service key, owner):
  `node tests/watch/reports.js health | list | page <id> <dir>` (pages: scratchpad only, the repo is public).
  The password is the environment's network secret for `aspnmvmsvwbezdltykgx.supabase.co`, header `x-reports-key`,
  no prefix (request_credential); never in chat or repo. New one: `select wl_reports_pass_new();`.
- Daily watch: `shop-watch.yml` runs `tests/watch/watch.js` on `tests/watch/links.json` (links only), issue "Shop
  pages that read wrong". A fix: a hand-made page in `same-answers.json`, both readers (Rule 2).
