# The shopping tab: 500 shops, full-colour logos (owner, 16 December 2026)

Started from three screen recordings of Giftful (its "Shop online" tiles, the A–Z "All brands" list, a shop opened
inside the app with a yellow + in the middle). Owner: "improve the whole shopping experience … more unique than
giftful … a huge list of brands … all logos need to be super crisp … be critical towards giftful's experience".

## Claude's critique of Giftful (told to the owner)
- Every shop opened under pop-ups (cookie wall, "Shipping somewhere else?", a "Try your luck" game); our "Refuse for
  me" and empty-layer clean-up already do better.
- The brand list is long but US-only (Academy Sports, Aéropostale…): filler for someone in the Netherlands.
- One flat A–Z column, no kinds to browse; a tiny A–Z strip without a letter bubble.
- Searching a shop that isn't listed is a dead end ("No results found").
- "+" / "−" in the list mean "follow", easily confused with the yellow + that adds a wish.
- The small list icons are uneven (blurry or tiny text on a blob).

## Decided
- **Rule 7 is broken for shop logos** (owner: "Break rule 7 for now. I don't want to leave it to chance and show bad
  logos all of them need to be crisp"). Shop logos are collected and kept by us (not loaded live from Google's icon
  service any more). Told once to the owner: Google Play may question other companies' logos; the logos belong to
  those companies. Not to be raised again.
- **Full-colour blocks** (owner, with a screenshot of My shops: "full colour blocks of the logos and not these ugly
  ones … where there's a white rim around it"): the logo fills the whole rounded tile and the tile's background is
  the logo's own colour; no light frame, no white rim.
- **Logo only, like Giftful**: no name under the tiles (the name shows in the A–Z list and search).
- **About 500 shops that ship to the Netherlands** (not a worldwide filler list). Owner: "make absolutely sure each
  webshop works and isn't blocking the in-app browser of my app or whatever could cause the browsing in a shop /
  brand to break".
- **Kept on the web pages, kept on the phone**: the list and the logos live on the GitHub web pages, are downloaded
  once and kept on the phone (offline afterwards); new shops, fixed links and logos need no new app version.
- **Checked on GitHub, daily**: a job opens every shop in a real browser that looks like the app's shop browser,
  flags blocks (access denied, robot checks, errors), fetches each shop's sharpest own logo, trims it and fills the
  tile with its colour, and makes one big picture of all tiles that Claude checks by eye before they ship. Told to
  the owner: GitHub's computers are in the USA, so a shop that blocks only Dutch phones can slip through.
- **A broken shop is hidden until it works again** (the next day; it comes back by itself; GitHub e-mails the owner).
  One of your own shops stays, with "Open in Chrome".
- **A shop you add yourself gets its logo immediately** (owner: "When a shop is added the logo of that shop should
  be added immediately after"). How, when no sharp logo exists: asked next (see below).
- **Extras chosen**: browse by kind (shelves you swipe sideways), search never dead-ends ("Search the web for …",
  "Add it by its link"), and **Recently opened** (owner's own addition). Not chosen: "Shops you wish from", a
  price-drop badge on a shop's tile.
- Quiet only (Gen Z chaos is frozen, 6 December 2026).
- Built in two steps, each its own session: (1) the shop list, logos and the daily check; (2) the new shopping tab.

## Add a wish, the new form (owner, 16 December 2026, a recording and two screenshots of Giftful's form next to ours)
- Owner: Giftful's form "is a bit more intuitive and clean. It all fits in one screen … the labels like title (name),
  price … wouldn't make it better. Is that an ux best practice? … Challenge me". Claude: yes, labels that stay above
  the boxes are the safest layout; ours hides the name and price in a preview you must know to tap.
- **Labels above the boxes**: Name, Price … (replaces "tap the name or price to change them", 2.319).
- **Save to sits next to Price** (owner, instead of Claude's "Save to next to the button"). Quantity stays out of the
  main form (owner: "I don't care much about quantity").
- **No description box** (owner chose Claude's advice): the shop's text stays on the wish's page as "About this
  product"; wishes are stored as before (Rule 1, `desc` stays "").
- **A photo row**: up to 5 of the product's own photos, swiped sideways, then a block with a camera and + last; tapping
  it offers "Take a photo" or "Choose from your photos" (as today's photo menu), and that photo joins the row, chosen.
  Both readers (`Fetch*.kt`, `web/parse.js`) give the same photos (Rule 2).
- Claude noticed: Giftful's one-line title cuts off the start of long names ("mon Align No Line…"); ours wraps.
- **"More details" goes from Add a wish** (owner: "I want adding a wish to be simple and clean"). The owner first
  suggested size in a notes box; Claude pushed back (a typed size can't keep your size's price, 2.351/2.358, and notes
  were removed in 2.341). Chosen: **Size as chips** (S M L XL) only when the shop has sizes, under Price | Save to;
  **How many and Category only in Edit wish**.
- **Private switch under Price | Save to, only when Save to is My wishlist**, worded "Private wish: only visible to
  you" (owner's words).
- **The link box hides when the link is known** (from a shop or a shared link): a small grey "from yest.com" under
  the name instead. Starting empty, the box shows at the top as now.
- **The photo row**: the chosen photo big in the middle with a thin accent ring and a small tick, the others smaller
  at the sides; tap or swipe to choose (Quiet colours and corners).
- Order: photos → Name (wraps to two lines) → Price | Save to → Size chips (when sizes) → Private (My wishlist only)
  → the Add button.
- **Edit wish gets the photo row too** (owner, 16 December 2026): editing a wish with a link reads the shop's photos
  again, so you can swap to a better one later.

## How it works (step 1, built 16 December 2026; nothing in the app yet)
- `web/shops/shops.json`: the shops, one per line (id, name, url, kinds; `logo` = a hand-picked icon address when
  the shop's own icons aren't sharp). 603 candidates written by Claude; the daily check keeps the ones that work.
- `tests/shops/tile.js`: makes the full-colour tile from an icon (cuts away white or grey frames, up to two deep;
  a see-through logo goes on white or near-black with room), ranks a page's icons, spots blocked pages.
  The app's "Add shop" (step 2) must make tiles the same way. Checks: `tests/shops/test.js`, and
  `tests/shops/run-local.js` (the real job against pretend shops on this computer; both in `run-all.sh`).
- `tests/shops/check.js`, run by `.github/workflows/shops.yml` daily at 03:17 UTC: opens every shop as an Android
  WebView (Dutch language and time, `X-Requested-With: com.wishlist.app`), tries a failure again a minute later,
  writes `web/shops/status.json` (ok, why, logo, fill), commits it, asks `build.yml` for the pages only
  (`pages_only`, no new app) and opens or updates the issue "Shops that stopped working".
- Logos: run "Shop check" by hand with "Make the logos" ticked: tiles and `shops-sheet.png` come as the run's
  download (`shop-logos`), never committed by the job. Claude checks the sheet by eye, fixes bad ones (`logo` in
  `shops.json`), then commits `web/shops/logos/*.webp` and the logo facts in a session.

## Rule 7 before this change (CLAUDE.md, word for word)
7. Icons and fonts: only Google's Material Icons (Apache 2.0), icons drawn in our own code, or the phone's emoji; fonts only under the SIL Open Font License. Never copy an icon or picture from the internet. A new open-source part (library, font, icon set) must be credited in `Licences.kt` (App settings > About > Licences).

## The to-do line before the interview (TODO.md, word for word)
- **Picture picker in Add a wish (owner, 16 December 2026, recording of Giftful):** pick one of the product's
  photos sideways, and at the end a block with a camera and + for your own photo. Interview first (not decided yet).

Built in 2.361 (16 December 2026): `WishPhotoRow.kt` (the row), `FetchPhotos.kt` and `productPhotos` in
`web/parse-product.js` (the same photos from both readers, Rule 2; pages in `tests/shared/same-answers.json`),
`WishFormModel.kt` (`photoChoices`, `sizeChips`, `linkKnown`, `loadPhotos` for Edit wish). A chosen photo that can't
load keeps saying "The shop’s picture couldn’t load" (owner, 16 November 2026), now on the big photo in the row.

## The first logo run, and what counts as broken (owner, 17 December 2026)
The first logo run (16 December) said 376 of 603 shops work; 104 "failed" with error 403 (Zara, H&M, bol.com, Albert
Heijn, Adidas…), 8 with 429. Most likely GitHub's data-centre computers are refused, not phones. Owner chose "Keep
them": only clear breaks hide a shop (the page is gone: 404, 410; the address doesn't exist; a wrong certificate;
nobody answers; `breaks` in `tests/shops/tile.js`). A refusal, robot check, slow or empty page keeps the shop shown,
marked `unsure` in `status.json` and listed in the report; its icons are asked for directly (a hand-picked `logo`, the
usual icon addresses). Not chosen: the owner's phone reporting failures (more parts), hiding them anyway.
Owner chose "Commit them to the repo": the logo run commits `web/shops/logos/` and `tests/shops/review/`
(`shops-sheet.png`, `shops-report.md`), because Claude's sessions can't fetch a run's downloads. Not chosen: the owner
downloading and sending the sheet. Claude fixed the list: shops whose page was gone now open the shop's main address
(it sends you to your country), 20 shops whose address doesn't exist or that don't sell here were taken out (583 left).

## Step 2, the shopping tab (owner, 17 December 2026, interview)
- **Shelves + an A–Z page**: search at the top, then the shelves (one per kind, swiped sideways, each with "See
  all"), at the bottom "All shops A–Z (583)" opening a full list with a big letter bubble while dragging.
- **"My shops" goes** (owner chose "Only Recently opened" over Claude's "keep, plus Recently"): no starter shops to
  remove any more. **Recently opened**: the last 5 opened, with a small "Clear" (owner: "Last 5 + clear").
- **"Added by you" shelf** under Recently opened, only once you added a shop; also in A–Z and search. Add shop is a +
  tile at the end of that shelf (or of Recently opened when you have none), and in search when nothing matches. Long
  press your own shop to remove it. Shops people added before step 2 become their "Added by you".
- **A "Popular" shelf** first for a new person (bol.com, Amazon, Coolblue, Zalando, IKEA…); once a shop was opened,
  Recently opened comes first and Popular below it.
- **The tab is called "Shopping"** (owner's own word, instead of Claude's "Shops").
- **Search: shops as you type** (name and kind) at once; under them "Search for 'x' in shops" (today's product
  search); with no match also "Search the web for 'x'" and "Add it by its link".
- **Logos all at once on Wi-Fi** (owner chose this over Claude's "as you scroll"): downloaded once and kept. Until a
  logo is there, the tile shows the shop's name drawn in the shop's own colour; a small line "Logos download on
  Wi-Fi" with "Download now" (mobile data).
- **The shop list comes with the app, plus updates**: a copy is built in (works offline on day one); opening the tab
  fetches the latest list, which shops work, and new or changed logos, at most once a day.
- **A broken shop is hidden in Recently opened too**, and comes back where it was once it works.
- **Tiles about 72 dp, 4½ across**, so the half tile shows there is more.
- **Logos from Wikipedia first** (owner, 17 December 2026, after the second logo run: 261 of 578 sharp, many only a
  letter or symbol): the logo run takes the brand's official logo from Wikidata ("logo image", P154, a drawing on
  Wikimedia Commons, drawn at 1024 px), only from the item whose official website is the shop's own site (so "Only"
  or "Menu" never get another brand's logo; `wiki: "Q…"` in `shops.json` picks one by hand). Then the shop's own
  icons, then the drawn name tile. A logo in one strong colour becomes a block in that colour with the logo in white
  ("set on the brand's own colour"); black or many-coloured logos stay on white or near-black. Not chosen: stricter
  shop icons, name tiles for all.
- **Wikipedia only anonymously** (owner, 17 December 2026): asked whether the check may name the project's public
  GitHub address to Wikipedia (its rules ask tools for a contact), the owner said no: "I don't want companies
  potentially reaching out to me". Of the other sources offered (Simple Icons, an open CC0 set of brand drawings with
  their colours; the logo on the shop's own homepage) the owner chose neither, only "Wikipedia, anonymously". The
  report now says what Wikipedia answered and where the sharp logos came from (the third logo run, 17 December, got
  258 sharp, about as many as before; it didn't yet say where they came from). Never send the owner's or the project's details with these requests.
- **Every shop gets a logo: four more sources** (owner, 17 December 2026, after 2.362: "I want all the logos why
  aren't they there?"). Told: only about 270 of 583 were sharp, because Wikipedia refused 507 lookups (asked too
  fast), the logo run's results were never saved (a clash with the daily check), and many big shops refuse GitHub's
  computers. Both bugs are fixed (Wikipedia is asked slowly, one at a time, and waits when it says "too many"; the
  logo run keeps its own results when the daily check saved first). The owner chose all four extra sources: Simple
  Icons (the open CC0 set of brand drawings with their colours, credited in Licences), Google's logo service (256 px,
  works when a shop refuses GitHub; only sharp ones kept), the logo on the shop's own homepage, and Claude picking the
  rest by hand from the sheet after each run (`logo`, `wiki` or `si` in `shops.json`). Order: a hand pick, Wikipedia,
  the shop's own icons, Simple Icons, the homepage logo, Google; then the name tile. Still crisp only (owner: "all of
  them need to be crisp"): a blurry logo is never shown.

## Step 3, the Shopping tab redone: All shops | My shops (owner, 19 December 2026, interview)
Owner: "I'm not happy with the layout, functionality and user friendliness … the logo should always be shown without
exception … the default view should always be all shops with a search function at the top. And a tab with 'My
shops'. Every shop should have a plus icon … push back". Told: this brings back My shops, removed on 17 December
(step 2) at the owner's choice; and 104 of 583 shops had no sharp logo (Coolblue, Amazon, HEMA…), and many "sharp"
ones were a tiny word on a white block, unreadable at tile size.
- **Two tabs at the top: "All shops | My shops"; All shops opens first, always.** All shops: search at the top, then
  "Recently opened" as one small row, then category chips (All, Fashion, Beauty, Tech…; tapping one filters at once),
  then a grid of every shop. Replaces the shelves, "Popular", "Added by you" and the separate A–Z page.
- **The name under every logo** (owner chose Claude's pushback over the 16 December "logo only"): one line, "…" when
  long. **4 across**, tiles about 72 dp.
- ~~A + on every shop~~ (first chosen over Claude's heart; replaced the same day, below).
- **Saving a shop: a bookmark inside the shop, and holding a tile** (owner, 19 December 2026, after seeing the + and
  tick: "It's as if the user is obligated to do something in either screen. My shops should simply show the shops you
  added"). Claude's critique: a + on 580 tiles asks for action 580 times; long press alone is hidden (STYLE: never only
  behind a long press); the moment of intent is inside the shop. Chosen: no icons on the tiles; the shop's top bar has
  a **bookmark ribbon** (owner chose it; Claude had first suggested a heart, rightly refused: the heart is a wish's
  "Love it", and the star is "most wanted"), outline → filled "Saved to My shops", tap again to take it out; holding
  a tile offers "Save to My shops" / "Remove from My shops" (its sheet). All shops shows **a tiny check mark** on saved
  shops (owner). Empty My shops: "Open a shop you like and tap the bookmark to keep it here." + "Browse all shops".
  Removing: the filled bookmark, or hold the tile; at once, with Undo. Gen Z chaos keeps its "+ Add shop".
- **My shops** = the shops you saved, plus the shops you added by their link (saved by themselves), as a grid.
  Empty: "Tap + on any shop to keep it here" and "Browse all shops". Nothing pre-filled. Kept on the phone and in
  the backup (the "wishlist" preferences). A saved shop that breaks or leaves the list stays, faded, with "Not
  working right now" and "Open in Chrome"; back to normal by itself.
- **About 600 checked shops, quality first** (owner chose this over 1,500 or thousands from a directory): grow only
  with shops that pass the daily check.
- **Every logo crisp, no exceptions; "go above and beyond"**: Claude hunts every missing or weak logo by hand (Wikipedia,
  Simple Icons, the shop's own site, Google). Only if every source fails is the blurry real logo used (owner: "if it
  really really fails and there is only a blurry version, use the blurry version"); this replaces "a blurry logo is
  never shown" (17 December). Not chosen: a drawn wordmark, removing those shops.
- **Adding a shop by its link**: a "+" in the top bar of My shops (owner: "a + sign somewhere else that will show a
  form"), the "Add a shop" tile at the end of My shops, and "Add it by its link" when a search finds nothing. A shop
  of the list typed there is simply saved. Its logo if crisp (its own icons, then Google's logo service), else the
  name tile; and **"Add the logo yourself"** from your
  photos, through the same crop-and-perfect editor as a wish's photo (`HeroEditor`), cut to the square tile.
- Built all in one session (owner: "make sure it's not harder to pick up"): the plan and each finished part are
  pushed on their own, the open steps are in HANDOFF "Next session".
- **A letter strip on All shops** (owner chose it; "make sure that the effect of scrolling is smooth and pure app
  experience"): only with "All" chosen and nothing typed; the grid is lazy, each logo decoded at its tile's size.
  **Search results are the same grid.**
- **Found while building (19 December 2026), fixed for every shop:** 21 tiles were blank (Uniqlo a plain red square,
  Napapijri black…): a picture with nothing on it is never a tile now; Mango's wide logo was cut to "ANGO": a wide
  block is shown whole; a small word in a big block (Primark) is drawn bigger when it stays sharp; wide words get less
  room around them. Both tile makers (`tile.js`, `ShopTiles.kt`) with shared cases in `tile-cases.json`. Most missing
  logos weren't on Commons (not free), but on the shop's Wikipedia article: the logo run now takes that picture when
  the item is the shop's (`logo from the article`), and accepts an item without a website when its name is exactly
  the shop's and it says it is a shop, brand or company. Wikidata refused Claude's session ("too many requests"), so
  hand picks happen from the sheet after the logo run.
