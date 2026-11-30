# To-do list: everything that is still open

The one complete list (owner, 12 November 2026: "when I ask something along the lines of what's on my to-do list,
all of the open things should be listed there"). When the owner asks what is open, next or on the list: show **all of
it**, grouped as below, with a recommendation. Add every new open item here the moment it appears (a bug found, a
"later", a check that waits on the owner); remove an item only when it is done (say so in the session summary).
Details of each item are in the doc named after it.

## Now
- **Build in this session (owner, 30 November 2026, going through this list), each with a check:**
  1. *Price reading:* a price in kronor or złoty ("1.299,00 kr" on a .se shop, "20 zł" on a .pl shop) gets the
     phone's own currency; an Amazon link written as …/Some-Name/dp/B0…/ref=…?th=1 keeps its "ref" part (duplicates
     may not be spotted). Shared price reading (`Fetch.kt` + `web/parse.js`, Rule 2), cases in `tests/parse`.
  2. *Price notifications:* a summary of several price changes opens the Notifications page, not the list
     (`docs/decisions/notifications.md`); and find why groups of price changes found while the app was closed are
     missing from the Notifications page (owner: "the app was closed"; it is not because of Co-op lists).
  3. *Search the shops:* "Open in Chrome" for every shop, also a tapped shop tile (bol.com refusing is a dead end),
     and the "Open in Chrome" button in the row of shops becomes only an icon (owner: "very big in that row").
  4. *Screenshot to wish:* a link shared together with several pictures: the link fills in the wish, the pictures
     stay as its photos (`docs/decisions/screenshots.md`).
  5. *Gen Z chaos, coloured text:* a darker shade of the accent (Orange, Green, Pink in light mode) so it reads at
     4.5 : 1 (`docs/decisions/look.md`).
  6. *GitHub's "Publish the web page" step:* failed now and then until 23 November ("No artifacts named
     github-pages were found"); owner: fix it anyway (`.github/workflows/build.yml`, e.g. the newer
     upload-pages-artifact).
  7. *S2.5:* both phones run a new version (owner, 30 November 2026), so the old storage code can be removed
     (`docs/ROADMAP.md`).
- **Plan the four ideas chosen on 26 November 2026** (`docs/decisions/ideas.md`, last section): price drop for
  givers (a setting, any reserved gift), reservations run out (server script), Shopping list by shop (own wishes,
  App settings switch off by default), Historic low. Interview on details and risks first; plan Sold out / back in stock
  (chosen 16 November 2026, `docs/decisions/ideas.md` "Solo use") together with them (owner, 30 November 2026).
- **Import, step 2 (owner, 18 November 2026; `docs/decisions/import.md`):** the owner makes a small PUBLIC test list on
  GoWish, Giftful, Amazon, bol.com, Etsy and Pinterest (3–4 wishes: one with a price, one without a photo, one marked
  favourite) and sends the links. Then: put them in `tests/import/lists.json`, look at each real page through the
  daily check's browser, write a reader per site in `web/import/reader.js` (raise VERSION) and check it on GitHub.
- **A wish's own page** (owner, 16 November 2026: "yes, plan it"; 30 November 2026: after the four ideas; `docs/decisions/screens.md`, last section): interview
  on the details first (what goes on it, own vs friends vs gift lists, the web pages), then build in its own session.
- **Continue the "logical experience" review** (owner, 12 November 2026: "help me discover those"; 30 November
  2026: after the four ideas, these areas): Friends, chat and groups; Lists and wishes; Settings and profile.

## Waiting on the owner (things only the owner can do)
- **Crashlytics:** check that version 2.194 shows up (it said "Latest release 2.182" on 12 November); if not, crash
  reports may have stopped after 2.191. Close the two old 2.154 issues ("issues" = the crash groups listed on
  Crashlytics' page; owner asked "What issues?" on 30 November 2026: steps given in the chat).
- **R4, real shop pages:** whenever a price reads wrong, tap "Price is wrong?" and send the file (ongoing).

## Later (owner said "leave it for now")
- **An iPhone app** (owner, 26 November 2026): after Google Play (`ideas.md`, last section).
- **"How many people in the world added this wish"** (owner, 26 November 2026): after Google Play (`ideas.md`).
- **Lists for your children** (owner, 22 November 2026: "build later, remember it"): a parent makes and manages a
  child's wishlist. Interview first. The full idea list of that day (35 ideas): `docs/decisions/ideas.md`, last section.
- **Copy slips found 22 November 2026** (for the copy project): "Invite Friends" vs "Invite friends"; "No Friends yet.
  Add Friends on the Friends tab, or send the invite link."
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
One line per app feature whose web part was skipped. Nothing yet.

## Owner's next projects (in this order)
1. **The app's final name** (also the package name and maybe an own web address; permanent once on Google Play).
2. **The copy project:** every text rewritten (`docs/COPY.md`).
3. **Google Play** (Stage 6 in `docs/ROADMAP.md`): Play App Signing with the existing key, the store's forms, a
   closed test with 12 testers for 14 days, a test channel, maybe a robot test on real phones.

## Known gaps (small, no date)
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
