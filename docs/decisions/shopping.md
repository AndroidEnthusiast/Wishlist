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
