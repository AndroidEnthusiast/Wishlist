# To-do list: everything that is still open

The one complete list (owner, 12 November 2026: "when I ask something along the lines of what's on my to-do list,
all of the open things should be listed there"). When the owner asks what is open, next or on the list: show **all of
it**, grouped as below, with a recommendation. Add every new open item here the moment it appears (a bug found, a
"later", a check that waits on the owner); remove an item only when it is done (say so in the session summary).
Details of each item are in the doc named after it.

## Now
- **Run the script, then install 3.0:** `supabase-exchange.sql` in Supabase (the link and the steps are in Claude's last message),
  then the new app. Without the script only "Remind them to draw a name" in a gift exchange doesn't work yet.
- **Try 3.0, the new app, everywhere.** Claude never saw it on a real phone, only in pictures of its parts. Tell Claude anything that
  feels off; a screenshot helps most. Good to look at first: scrolling and tapping on Home and a wishlist; holding a wish (menu,
  Select, Change the order); adding a wish by link; a friend's page and reserving; a chat; your gift exchange; Shops and a shop
  inside the app; Gen Z chaos; dark mode; your phone's large letters.
- **Small choices Claude made while building:** `docs/decisions/build.md`, last section. Say which ones you want differently.
- **The cover of a wishlist "made of up to three wishes" is only on your phone** (friends see the first wishes): saving it online needs a
  server change. Ask the owner if it bothers them.
- **Put back a deleted wishlist:** it gets a new link, is visible to "My friends" and loses its own cover photo. Ask if that is a problem.
- **Watch more shops** (2.352): Claude adds real product links of the shops people use to `tests/watch/links.json`
  from the reports and the health list (links only). Check the issue "Shop pages that read wrong" when it comes.
- **Import, step 2 (owner, 18 November 2026; `docs/decisions/import.md`):** the owner makes a small PUBLIC test list on
  GoWish, Giftful, Amazon, bol.com, Etsy and Pinterest (3–4 wishes: one with a price, one without a photo, one marked
  favourite) and sends the links. Then: put them in `tests/import/lists.json`, look at each real page through the
  daily check's browser, write a reader per site in `web/import/reader.js` (raise VERSION) and check it on GitHub.
- **Update the build tools (owner, 11 December 2026; `sharing.md`, "Working through the alerts")**, in its own
  session: the Android build tools (8.11.1), Kotlin (2.1.21), KSP and Gradle to the newest releases, step by step with
  all checks, so the 56 build-tool alerts go. Then run Actions > "List the library security alerts" to see what's left.

## Waiting on the owner (things only the owner can do)
- **Turn on Dependabot alerts** (8 December 2026): on GitHub, the repository's Settings > Code security (or
  "Advanced Security") > Dependabot alerts > Enable. Then Actions > "Tell GitHub which libraries the app uses" should
  show a green tick. Claude couldn't switch it on (GitHub refuses that setting from a session).
- **Crashlytics:** check that version 2.194 shows up (it said "Latest release 2.182" on 12 November); if not, crash
  reports may have stopped after 2.191. Close the two old 2.154 issues ("issues" = the crash groups listed on
  Crashlytics' page; owner asked "What issues?" on 30 November 2026: steps given in the chat).
- **R4, real shop pages:** whenever a price reads wrong, tap "Price is wrong?" and send the file (ongoing).

## Shop logos to fix (looked at all 569 by eye, 2 January 2027)
- **64 shops show their name instead of a logo**, because the one found was one plain colour, cut off or another company's
  (`noLogo` in `web/shops/shops.json` says why; the 23 plain ones are tried again by the next logo run). Each needs a hand-picked
  `logo` link, then "Shop check" with "Make the logos". Well-known ones first: Apple, Wehkamp, Uniqlo, Swatch, Xenos, Mango, Vinted.

## Parking lot (owner, 1 January 2027: implement it better later)
- **Most wanted:** a better way to show which wishes you want most. The heart goes in the overhaul
  (`docs/decisions/overhaul.md`). Claude's idea: your own order could say it, the top wish is wanted most.
- **View options** (rows, two per row, large…): the overhaul has one look; the owner thinks they're useful, later.
- **A chat in a wishlist group** (owner, 2 January 2027): new server part; locking messages for people without the app is hard.

## Later (owner said "leave it for now")
- **An iPhone app** (owner, 26 November 2026): after Google Play (`ideas.md`, last section).
- **"How many people in the world added this wish"** (owner, 26 November 2026): after Google Play (`ideas.md`).
- **Lists for your children** (owner, 22 November 2026: "build later, remember it"): a parent makes and manages a
  child's wishlist. Interview first. The full idea list of that day (35 ideas): `docs/decisions/ideas.md`, last section.
- **Long press on things that aren't wishes:** lists on Home and friends open a menu (same as their ⋮), a group
  member's Remove is only behind a long press (no ⋮), groups and exchanges on Home have no ⋮ at all.
- **After the rebuild (owner, 30 November 2026: later):** checks on a few real phones (P23), and fewer copies of app
  logic in `web/` (e.g. `parse.js` beside `Fetch.kt`). Interview first on each.
- **Choose the next design style** (owner, 14 November 2026), when you want one: it is made one at a time, to a
  professional standard, following `docs/DESIGN-STYLES.md` (your references and three words for the feeling first;
  a style brief and a specification with mock-ups for you to approve before anything is built).
- **Polish Gen Z chaos the way Quiet was polished, with your partner** (`docs/DESIGN-STYLES.md`; kept from the
  "Try Quiet (2.207)" item, removed 22 November 2026 when the owner said every version was tried).

## Clean-up (owner: later, after the feature)
- **Split the very large files** (gift exchange 1,400 lines, Friends 1,270, groups 1,070, chat 1,020): no change
  on screen, screenshots identical before and after. About one session.
- **Data out of the big shared objects** (`Repo`, `Shared`, `Friends`, `Groups`, …) into proper layers (ViewModels):
  the slimmer route, area by area when a feature lands there; a full rewrite would be 3–5 sessions (owner: remind
  later). `WishFocus` (the wish that glows) is the last screen-state global.
- **Update the roadmap's "Honest state"** (it still describes the state before 12 November evening).

## Web pages to catch up (on hold since 30 November 2026, `docs/decisions/roadmap.md`)
One line per app feature whose web part was skipped.
- **The deep dive (2.338, `experience-review.md`):** the web pages keep their old words ("Only me", "Gift list",
  technical messages) and their own offline behaviour; `edit.js` and `parse.js` already read and keep the shop's
  description (`info`), but no web page shows it (the owner chose: app only).
- **Bought by the owner (2.336, `five-features.md` part 5):** `edit.js` keeps the new field `self`; the web pages have no Shopping list and no several-at-once "Mark as bought" (app only).
- **Sold out (2.333, `docs/decisions/five-features.md`):** the friends' page (`web/index.html`) and the editor's cards should show the grey "Sold out" label (the field `sold` is already kept by `edit.js`).
- **Delete with Undo (2.313, `docs/decisions/look.md`, "The design reset, part 1"):** the browser editor (`edit.js`)
  still asks "Delete wish?" with its One-tap delete tickbox; it should delete at once with Undo on own lists (a
  shared wishlist keeps asking), and the cards on the web pages should get the calmer look.
- **Match the new design (owner, 4 December 2026, `docs/decisions/design-reset.md`, last section):** every web page
  (`web/index.html`, `web/edit.js` and the others) gets the design reset's look, as the app does in Stage D.
- **Since added (2.311, `docs/decisions/prices.md`):** `web/index.html` and `web/edit.js` (`isDrop`/`isRise`) should
  show only a drop below the old price (now the price when added), in red, and no rises.

## Owner's next projects (in this order)
1. **The app's final name** (also the package name and maybe an own web address; permanent once on Google Play).
2. **The copy project:** every text rewritten (`docs/COPY.md`).
3. **Google Play** (Stage 6 in `docs/ROADMAP.md`): Play App Signing with the existing key, the store's forms, a
   closed test with 12 testers for 14 days, a test channel, maybe a robot test on real phones.

## Known gaps (small, no date)
- **A web check that failed twice in one GitHub run** (5 December 2026, 2.328, also on the retry): `tests/e2e/t5.js`
  "replaced picture: old one deleted, new one there" (the old picture was still listed). Passed in every run since;
  look into it if it comes back.
- Two prices of one wish recorded within the same second are one row in the database (its key is the wish and the
  second): after a restart only one is left (found 19 November 2026; practically never happens).
- Reports of abuse have no alert yet (owner: find a better way than a failing backup).
- Photos of a group or exchange deleted with its organiser's profile stay as unreachable files.
- Collab wishlist pictures stay in Storage when the list is deleted by "Delete my data".
- A restored copy may miss changes from the old phone's last hour.
- The web pages ask for news every 20 seconds instead of being told (P-list in `docs/ROADMAP.md`).
- No automatic test on a real or pretend phone (P23).

## Ideas for later (not decided)
- Predictive back (the peek while swiping back from the edge; owner: not now, 12 November 2026).
- The welcome screen redesign; "chip in" (several people pay for one gift: needs P24 first, prices stored as whole
  cents and safer wish ids). More: `docs/decisions/ideas.md`.
- **Brainstorm with the owner (15 November 2026, next to plan, nothing built yet):** "chip in" together (owner wants
  it worked out); improve "Gift ideas for others" (today: collab wishlists for someone) and "About me for givers"
  (today: "I like…" and "My sizes" in Profile): the owner asked for suggestions, even if they change what exists.
- Gen Z chaos: the coloured circles behind text on other screens than settings (settings got solid cards in 2.214;
  ask if another screen is hard to read).
- Buttons: one rule for the whole app (main = filled, secondary = tonal, minor = text, one height and shape); today
  at least six kinds. The owner kept the three buttons on wish cards (15 November 2026).
- Shared wishlists: "Hide reservations" for collaborators, on by default (plan step 6, `docs/designs/plan-2026-11-17.md`): left for now (owner, 17 November 2026).
