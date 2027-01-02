# Wishlist: handoff

The current plan and the last 3 sessions. Everything older (the history since October, every earlier plan) is in
`docs/HANDOFF-ARCHIVE.md`: search it when needed. Limits (stop hook, `tests/notes/limits.sh`): only "Next session"
and "Last sessions"; at most 3 sessions, each at most 5 lines; move the oldest to the archive when adding one.

## Next session
- **START HERE: the overhaul (1 January 2027; `overhaul.md`, "The design book").** Screen by screen: the wish page is
  picked ("Beside the price"); Home too (One leads, Nunito, slim pill); the wishlist is Loose photos; New wishlist is One sheet; holding a wish is picked; wishlist settings are done; menus unfold where you tap; a wish's menu is done; the top of a wishlist is done; sharing, adding a wish the + on Home, editing a wish, the photo editor, price history, price changes, Friends and a friend's page and wishlist, reserving, reserved gifts, Messages, a chat and Notifications are done; wishlist groups is done; gift exchange is done; shops is done; bought, received and the bin is done; importing wishes too; your profile too; App settings too (Gen Z chaos, Green and Black stay); Gen Z chaos in the new design too (everything on tilted cards); the first time too; empty, offline and errors is done; the whole app together is with the owner (one clickable app), then the build; one topic per round. End each round with the ticked list (`overhaul.md`, end). Each step includes its sheets; one build, no test app. Push back when you know better (owner). Then the next screen on the
  route, in the same book page; no rules fixed yet, skip no screen. Build nothing before the whole app is clickable and approved.
- **After 2.366 (23 December 2026, the softer app; `design-reset.md`, last section):** ask how the warm grey feels (not
  brown?), and Home without numbers, people without boxes and the soft + (TODO "Try 2.366"). Gen Z chaos is untouched.
- **After 2.365 (23 December 2026; `design-reset.md`, last section):** ask how the + sheet, the Paste button and the
  message instead of the stamp and piggy bank feel. If the outlined cards feel right, ask whether other "choose what to
  make" moments get them; the ⋮ menus stay calm rows. Always ask with pop-up questions, texts too (owner reminded us).
- **After 2.364 (19 December 2026, the Shopping tab redone; `shopping.md` "Step 3"), pick up here:** built and pushed:
  All shops | My shops, chips, the lazy grid with names and letter strip, saving with the bookmark in a shop or by
  holding a tile (the + was tried and dropped the same day), My shops with faded broken shops, Add shop with "Choose a
  logo" (HeroEditor). Left: the logo hunt (TODO "Every shop a crisp logo"): a "Shop check" run with "Make the logos"
  was started after the push; when it finishes read `tests/shops/review/shops-report.md` ("No logo at all", "Only a
  blurry logo") and the sheet, then hand-pick (`logo`, `wiki`, `si` in `web/shops/shops.json`) and run again. Wikidata
  refuses Claude's sessions ("too many requests"): pick from the sheet and known Commons files. Ask how 2.364 feels.
- **After 2.363 (17 December 2026, every shop a logo; `shopping.md` last section):** a logo run was started with
  the new sources. Read `tests/shops/review/shops-report.md` ("Where the sharp logos came from", "What Wikipedia
  answered") and the sheet (each tile shows its source), and pick a logo by hand for every shop still missing one
  (`logo`, `wiki` or `si` in `shops.json`; TODO). Ask how the Shopping tab (2.362) and Add a wish (2.361) feel.
- **After 2.360 (13 December 2026):** ask whether the GANT and Gestuz polos now show €139.95 / €83.95 (TODO "Try
  2.360"); then `node tests/watch/reports.js list`: new reports now carry "app's notes:" (the cause). The weekly backup
  failed 22 Nov–13 Dec (restore check raced the scratch database's restart); fixed and proven 13 December.
- **Build tools (owner, 11 December 2026):** the next job is updating the build tools in their own session (TODO
  "Update the build tools"); then start Actions > "List the library security alerts" and read its log.
- **After 2.358 (11 December 2026):** ask whether the LEANNE blazer keeps the price of the owner's size (TODO "Try
  2.358"); if it greys "Not checked since …" for days, Zalando's hidden-browser page lacks the size prices: ask the
  owner whether to try reading the size from the page's own size picker (not built; Zalando can't be opened here).
- **After 2.357 (10 December 2026):** ask whether the Larson ring now fills in $349.99 (plainly or "Check this price"),
  and whether the Price field feels right (TODO "Try 2.357"). If "Check this price" shows, the phone sees the page
  differently (euros?): ask the owner to share what the shop's page shows on the phone.
- **After 2.356 (9 December 2026):** ask whether the four Zalando wishes now show the shop's price (TODO "Try 2.356");
  then `node tests/watch/reports.js list` for new reports. Every new report: a hand-made page in `same-answers.json`.
- **Library alerts (8 December 2026):** ask whether the owner switched on Dependabot alerts (TODO). Then look at the
  Security tab's alerts (`gh api repos/AndroidEnthusiast/Wishlist/dependabot/alerts`) and fix any with tests.
- **After 2.352 (never wrong silently, `prices.md` last section):** the owner ran `supabase-reports.sql` (v2) and saved
  the reports password (works, 7 December; MAP "Price reports and shop health"; never the service key); then `node tests/watch/reports.js health` and `list`, fix the
  worst shops in both readers (a hand-made page in `same-answers.json`), add their links to `tests/watch/links.json`.
- **After 2.351:** ask how levels by saving feel (TODO "Try 2.350") and the sizes (TODO "Try 2.351"): did the jacket
  reach €63.99 and does a shared Zalando link fill in the size? If a link has no size, ask for a shared link to see
  whether Zalando's share puts the size in it.
- **GEN Z CHAOS IS THE 2.312 APP (owner, 4 December 2026; `design-reset.md` last section).** Quiet keeps the design
  reset; chaos looks and works as 2.312 on every screen 2.313–2.320 changed. A feature touching those screens: ask the
  owner each time, chaos too or Quiet only? Stage D is for Quiet only.
  Since 6 December 2026 chaos is frozen instead: Quiet only, no more asking (the bullet below).
- **NO PATCHWORK APP (owner, 4 December 2026): every screen must match the design reset.** Stage D in
  `docs/ROADMAP.md` (shared parts, a guard check, the matching round, the same movement everywhere, a picture sweep, a
  journeys polish), decision in `design-reset.md` (last section), every screen's status in `docs/SCREENS.md`. Stage D
  starts once the prototype's parts below are built; until then every screen you touch uses the new parts and gets
  its line in `SCREENS.md` updated. Never skip it, never build a new screen in the old style.
- **After 2.340 (6 December 2026):** ask whether links fill in again (2.339) and whether the Baracuta link reads now;
  if not, ask for the "Send the shop's page" file. Ask how Co-op price history feels (TODO "Try 2.340").
- **NEXT (after 2.349):** the flaky checks, the copy slips and Co-op price history are done (owner: "Fix 1 and 2 in
  one session"). Next recommended: the app's final name (owner's projects, TODO), or a smaller fix from TODO.
- **After 2.341:** ask whether older wishes show "About this product" after a day (or a pull down), and whether
  anyone misses the notes (gift exchanges without a link lost "Note for your Secret Santa"; TODO "Try 2.341").
- **START HERE (6 December 2026, after 2.338): the deep dive is built** (`experience-review.md`, last sections; 2.338
  built all of it in one version, as the owner asked: "Build everything"). Ask how 2.338 works (TODO "Try 2.338"). The
  Co-op Shopping list is scratched (owner). Nothing else from the review is left; then Stage R / Stage 4 of the roadmap.
- **GEN Z CHAOS IS FROZEN (owner, 6 December 2026, the deep dive):** Quiet only from now on; don't ask "chaos too?"
  any more. Safety and crash fixes still go to both apps.
- **2.312 (1 December 2026), read first.** Built: one wish menu for every list, Mark as bought / received, the pink
  piggy bank, Home's "Saved", "Bought & received" (`prices.md`, last section). Ask how it feels (TODO "Try 2.312"),
  then go on with Sold out / back in stock (below).
- **2.311 (30 November 2026, night), read first.** Since added (`prices.md`, last section). Ask how the red drops and
  "−20%" since added look on the phone (all views, Gen Z chaos), and whether the Co-op lists look right after
  everyone updated. Then go on with Sold out / back in stock (below); "Price drop for givers" gets only a drops switch.
- **30 November 2026 (evening), read first.** Built: 2.308 (the to-do fixes), 2.309 (Historic low), 2.310 (a Co-op
  wish opens from a notification also the first time). Next: the other four of `docs/decisions/five-features.md` in
  order, one version each: **Sold out / back in stock** (new wish field, Rule 1 everywhere incl. `web/edit.js`; Fetch +
  parse.js together, Rule 2; two readings), Price drop for givers, Reservations run out (server script), Shopping list.
  Ask how 2.308–2.310 feel (TODO "Try 2.308"). The owner asked "Build everything": go on without asking again.
- **Web pages on hold (owner, 30 November 2026, `roadmap.md` last section):** app only; touch `web/` only to stop a
  break or data loss; add each skipped web part to `docs/TODO.md` "Web pages to catch up". Pages is back on (checked 30 Nov).
- **2.307:** ask whether the top of the screens in Gen Z chaos looks clean now (the status bar strip; not seen here).
- **2.305–2.306:** ask whether the levels page now fits and feels roomy enough on the owner's phone.
- **2.304:** ask whether holding a wish now feels right (ticked at once; moving drags). `wish-cards.md`, last section.
- **2.302–2.303:** ask how the livelier levels page and the lilac twinkle look on the phone (`home-and-kinds.md`, last section).
- **2.301:** Total value always opens the levels page (serendipity, owner). Ask if it feels right below €1,000.
- **2.300 (27 November 2026):** did the owner run `supabase-together.sql` (version 2)? Ask how the levels page, the "You're
  Iconic" pop-up and the three prizes feel (`home-and-kinds.md`, last section: tell what Claude decided while building).
- **2.299 (27 November 2026):** ask how the value levels look on the phone (label, icon, the line's glide) in the owner's
  style, and whether the Home card got too tall (`home-and-kinds.md`, last section).
- **2.298:** ask whether reactions now always show at once and how "+ React" looks.
- **2.297 (27 November 2026):** ask how "Delete wish?" feels (photo, tickbox, the one-time message) and whether the red
  buttons look right. Open risk told to the owner: the browser's gift exchange page deletes a wish without asking or Undo.
- **2.296 (27 November 2026):** ask whether tapping a price summary now opens the right list (`prices.md`, last section).
- **Owner, 26 November 2026: four ideas chosen to plan**: planned on 30 November 2026 (`five-features.md`), see the top.
- **2.295 (26 November 2026):** one "Invite people" sheet everywhere and whole list names (`people.md`, `look.md`,
  last sections). Ask how both feel. Then **sketch and ask** (owner chose all four): group settings, cover photo
  buttons, the gift exchange before the draw, Import; build nothing before the owner picks a sketch.
- **2.292: ask how the animations feel on the phone** (`look.md`, last section). Then ideas 7 and 11 (interview first).
- **Owner, 24 November 2026: ideas 7 and 11 next** (`ideas.md`, last section; `people.md`, last section): interview
  first. Ask how the chat's + and the wishlist card feel on the phone (2.287), and how the padlock animation
  feels (2.288).
- **Next build, owner's choice (23 November 2026, `prices.md` last section): sizes with their own price** (pick and
  track the size, "from €…" + "Choose size" until picked), **two readings within one check**, a grey "Price from 3 days
  ago" note. First ask the owner for the "Price is wrong?" file of the La Vie est Belle page if not sent yet.
- **2.285–2.286 (23 November 2026).** Red ribbon; one tap on "Reserved by you" opens the "Unreserve?" pop-up with an
  opening padlock (2.286 replaced 2.285's two taps). Ask how the pop-up and its padlock feel.
- **2.284 (23 November 2026), read first.** Reservations on the button, new wishes per list with the purple "NEW"
  ribbon, person icons in list pickers (`wish-cards.md`, last section). Ask how the ribbon and the darkened "Reserved"
  look in each theme, and whether the smaller "Reserved by you" on narrow cards reads well.
- **2.283 (23 November 2026), read first.** The shorter Co-op form with "Add friends" (`home-and-kinds.md`, last
  section). Ask how it feels, and whether any other screen still has a plain "+ …" line (owner's rule: none anywhere).
- **2.282 (23 November 2026), read first.** The price tracker after bol.com's false "−20%" (`prices.md`): variants with
  tracking bits, never "from"/lowest prices, rule 5 "same place on the page". Ask whether the pot shows €8.09 now.
- **2.281 (22 November 2026).** New + menu lines (`home-and-kinds.md`, last section). The personal link preview
  is dropped (owner). Ask how the new + menu lines read on the phone.
- **Ask first:** which numbers of the idea list (`ideas.md`, last section) the owner wants to plan; explain gladly.
  Children's lists: later. R7 and the Play Store: "neither yet" (owner, 22 November 2026).
- **2.280 (22 November 2026).** The owner's review (`look.md`, last section): search starts at the last shop, two pages
  with the big title, own buttons, unused code gone, shared row parts (`Rows.kt`), GitHub keeps Robolectric's file.
- **2.279 (22 November 2026), read first.** Every picker is a bottom sheet (`look.md`, last section; `PickSheet.kt`).
  Ask how Move or copy (and ← back from "Move to…") and the other pickers feel, and whether the pop-ups that stayed
  (listed there) are right. Light-mode sheet titles were grey before: ask if any text still looks grey.
- **2.278 (22 November 2026).** Thin lines between rows in every grouped block (`look.md`, last section). Ask whether
  Move or copy and the menus read as separate rows now in dark mode. Open: choices as sheets (TODO, owner skipped).
- **2.277 (22 November 2026), read first.** Search the shops (`docs/decisions/shop-search.md`). Ask: does each shop in
  the row show its own results (the search addresses couldn't be opened from here), does bol.com load or need "Open in
  Chrome", is the fading row clear? Owner said every earlier version has been tried: the "Try …" to-do items are gone;
  the owner reports what they notice. Earning money was discussed, nothing decided (same file): ask before building.
- **2.276 (21 November 2026), read first.** One style guide for the whole app (`docs/STYLE.md`, the owner's page
  https://claude.ai/artifact/CfZBnhRcVPydi8YVtjfV2H, `look.md` last section). Ask how menus as sheets, the ✕ rule,
  buttons sized to their words, empty pages and big titles in Gen Z chaos feel. Every new screen follows the guide.
- **2.275 (21 November 2026), read first.** The owner's style guide page: https://claude.ai/artifact/CfZBnhRcVPydi8YVtjfV2H
  (rules in `docs/STYLE.md`). Ask how Move or copy feels (action first, the wish on top) and how dialogs look in both
  styles now (Gen Z chaos changed most). New screens follow the guide; `DialogRulesTest` guards the dialog rule.
- **2.274 (21 November 2026).** Ask whether tapping a price-drop notification or a chat card now shows the whole wish
  in every view. Open: bol.com refuses the app's built-in browser (Chrome works); options given, owner chose none yet.
- **2.273 (21 November 2026), read first.** Ask how Personal / Co-op reads, Home's tabs (they appear with a second
  kind), and taking chosen wishes out (✕, or untick in the picker) (`home-and-kinds.md`). Lesson from the owner:
  before reporting a feature done, also try changing your mind (undo, remove, go back) and say what's missing.
- **2.271–2.272 (21 November 2026).** Ask how New wishlist feels now (one page, Personal / Shared, the card, Privacy)
  and whether form sheets stay open as wanted (X, pull tab, Back asks). Other forms could also report "something
  typed" for Back (group, exchange, settings, profile): ask (`screens.md`, last section).
- **2.270 (21 November 2026), read first.** Did the owner run `supabase-features.sql` (version 2)? Ask how "Chat
  about this wish" feels on a shared wishlist (the picker, Add friend, one person straight to the chat, offline) and
  whether the names in the title font look right (`wish-cards.md`, `look.md`, last sections).
- **2.269 (21 November 2026), read first.** Ask how sharing a link feels now (name and photo first, "Looking for the
  price…", Save waiting with "Getting the price…"), above all on a slow shop shared twice (the second time should be
  faster), and whether the list summary's numbers now match Home (`look.md`, `screens.md`, last sections).
- **2.268 (20 November 2026), read first.** Every new or changed screen needs a screenshot test with
  `compose.guard(...)` (MAP), so the layout inspector covers it. Ask how the cards look now (all views) and whether "I
  have it" feels right. If GitHub's `layout` job fails, read its report (the job's log) before anything else.
- **2.266 (20 November 2026), read first.** Ask how "Chat about this wish" feels (the card above the typing bar, tapping
  a card in the chat), the Home swipe, and the notifications (no more dead ends). The owner has the list of every
  notification (given in the chat): ask which to change or drop, and build that (`docs/decisions/notifications.md`).
- **2.265 (20 November 2026), read first: Screenshot to wish** (`docs/decisions/screenshots.md`). Ask how it feels:
  share one screenshot, then several (from the gallery, Instagram, a shop app), the mini cards under the photo, Skip,
  "Stop adding?", the "added" notes, and that every wish now needs a name. Open: a link shared with several pictures
  (owner skipped it; ask if it comes up). Then the price-reading findings below.
- **The data rebuild is done (owner, 19 November 2026; 2.256–2.263; `docs/decisions/roadmap.md`, last section).** Ask
  how 2.256–2.263 and the screen rebuild behave on the phone (TODO "Try …"). **Next (owner's choice): the two price
  reading findings as their own version** (TODO "Found while checking Import"): kr/zł on .se/.pl shops get kronor/złoty,
  Amazon …/Name/dp/…/ref=… trimmed to /dp/…; in `FetchText.kt` and `web/parse.js` together, a case each in
  `tests/shared/same-answers.json`; then `FetchSameTest`'s record changes in exactly those lines (re-record, read the
  difference). Then what a team would still do (TODO): real-phone checks, fewer web copies.
- **The rebuild (owner, 18 November 2026; `docs/decisions/roadmap.md`, last section).** Point 2 done: version stamps in
  every script + `server-check.yml` (owner ran all 17; issue closed). Point 1: **Home done in 2.233** (7 small files,
  `HomeModel`, pixel-identical). Ask whether Home behaves the same after a day or two; then the next screen (ask which:
  Friends / Profile (done in 2.235), the open list (done in 2.236), gift exchange (done in 2.237), wishlist groups (done in 2.238), Messages (done in 2.239), the photo editor (done in 2.240; Data.kt waits for its own plan, owner), My shops (done in 2.241), the building blocks (`Styled.kt`, done in 2.242), `Themed.kt` (done in 2.243), the frame (`AppScreen.kt`, done in 2.244), the wish cards (done in 2.245), the wish form (done in 2.246), the styles (`Design.kt`, done in 2.247), a friend's list (done in 2.248), App settings (done in 2.249), covers (done in 2.250), the price page (done in 2.251), gift invitations (done in 2.252), shared list dialogs (done in 2.253), reactions (done in 2.254), Overview (done in 2.255: every screen is done; next the owner tests, TODO "Try the rebuild", then the data part, TODO "Later, remind the owner"), or `ListScreen.kt`), same method: before/after
  screenshots compared pixel by pixel, a state holder, bug fixes only. **2.234: guards** (`ArchitectureTest`: files
  under 400 lines, 29 frozen in ALLOWED; REBUILT screens only draw; `checkup.yml` quarterly). Each rebuilt screen
  joins REBUILT and leaves ALLOWED.
- **2.231–2.232 (18 November 2026).** Home's numbers on a card; card buttons in one order (Reserve left, ⋮ last). **Next, owner's choice:** fix the review points, 1 and 2
  first (split the big files and move screen state out of the shared objects; a version record of the server scripts).
  Interview on the plan before starting (big build, one screen at a time).
- **2.230 (18 November 2026, late night), read first.** Profile as rows, Home blocks + My wishlists | Shared swipe,
  AliExpress shares open Add a wish (`docs/decisions/settings-profile.md`, last section). Ask how they feel. Open: the
  AliExpress photo shows its logo; ask the owner for the page file ("Price is wrong?" on that wish's price page).
- **2.229 (18 November 2026, night), read first.** Compact Reserve pills, Add to my wishlist, one reaction, Import last
  in the + menu (`docs/decisions/people.md`, last section). Ask how they feel on the phone.
- **2.228 (18 November 2026, evening), read first.** Themes now a neutral matched grey with colour on the elements,
  Black mode, Teal, a real Gen Z block; App settings redone as six rows with pages (decisions: `look.md` and
  `screens.md`, last sections). Ask how both feel on the phone; the 2.227 entry below is superseded by this one.
- **2.227 (18 November 2026, later), read first.** Themes made deep (one hue everywhere, light = pastel) and theme
  blocks minimal (`docs/decisions/look.md`, last section). Ask how they feel on the phone in each theme, light and
  dark (colours on a real screen can't be judged here). Then Import step 2 below.
- **2.226 (18 November 2026), read first.** Import step 1 is built (`docs/decisions/import.md`). Ask how it feels on
  the phone (paste a GoWish/Giftful/Amazon link, share one from their app, text from notes) and whether the owner
  made the six PUBLIC test lists yet (TODO, "Import, step 2"). With the links: fill `tests/import/lists.json`, see the
  real pages through the daily check, write one reader per site in `web/import/reader.js` (raise VERSION). This
  session couldn't open gowish.com (blocked here): GitHub's computers can.
- **2.221–2.225 (17 November 2026, evening), read first.** The approved plan (`docs/designs/plan-2026-11-17.md`,
  steps 1–5) is built: centred chip text, My own / With others, the full-width form sheet (+ menu forms, Wishlist
  settings, list menu), the settings sheet, five themes + Gen Z with a Theme screen. Ask how each feels on the phone
  (fonts, tints and sheets can't be seen here). Step 6 left for now. Known limits: the Theme row opens App settings with
  the Theme screen on top (Back then shows App settings); New group / New gift exchange: only their first step is a
  sheet; a form's typed text is lost when switching My own / With others.
- **2.219 (17 November 2026), read first.** Ask whether every dialog's buttons now read well (Share, Move, Profile),
  and how "About me" under the name looks. Then build the agreed collab merge (`docs/decisions/sharing.md`, last
  section), built in 2.220: ask how "Who is it for?" feels, and whether the name should also reach the other members'
  phones (needs a server script).
- **2.214 (16 November 2026), read first.** The owner's review (`docs/decisions/screens.md`, last section): ask how
  "Love it", the tip, dragging (can't be felt here), Move or copy…, the Friends icon, Gen Z settings cards and the
  chat feel. Then the chosen next features: Sold out / back in stock, then Screenshot to wish
  (`docs/decisions/ideas.md`, "Solo use"); interview on risks first. Ask how the wish form (2.216), friend page (2.217) and Home (2.218) feel. Next big one: a wish's own page (TODO).
- **2.213 (15 November 2026), read first.** "♥ Love this" replaced "Top wish" (app and web). Ask how it reads.
- **2.212 (15 November 2026).** Sheets, price page and wish form rebuilt (`docs/styles/identity.md`, last
  section). Ask how they feel; the remaining drop-down menus elsewhere (e.g. a category's menu) could become sheets too.
- **2.211 (15 November 2026).** The owner's first look at 2.210 is fixed (`docs/styles/identity.md`, last
  section). Ask how 2.211 feels; then the open points below.
- **2.210 (15 November 2026).** The app's own character is built (`docs/styles/identity.md`). Ask how it
  feels on the phone, above all the fonts (can't be seen here), the press feel, the large titles and the dialogs. Open:
  the wordmark and app icon (owner: decide later), the warm voice for the remaining texts, the web pages' look.
  "Put back the look of 2.209" = commit `f5a6fc1`.
- **2.209 (15 November 2026), read first.** Ask how the owner's review fixes feel on the phone. Then the brainstorm the
  owner asked for: plan "chip in" and suggestions to improve "gift ideas for others" and "about me for givers" (they
  partly exist, `docs/TODO.md`), interviewing with pop-up questions. Before every push: screenshots of both styles
  with worst-case data (long names, big amounts, no photo), as promised to the owner.
- **2.208 (15 November 2026):** ask the owner whether the profile sheet now reads well in dark mode, then go on below.
- **Quiet polished (14 November 2026, 2.207), read first.** Built to the approved plan (`docs/styles/quiet.md`).
  Ask the owner how it feels on the phone (step 6 of `docs/DESIGN-STYLES.md`) and fix what they send. Then Gen Z
  chaos, the same way, with the partner's input (it is pixel for pixel unchanged so far).
- **Before that (14 November 2026, after 2.206).** The owner was disappointed by the design styles of
  2.199–2.205: 2.206 keeps only **Quiet** and **Gen Z chaos** (others → Quiet; code in git history, `057fe42`). The
  next design style is made **one at a time, to a professional standard**: follow `docs/DESIGN-STYLES.md` step by step,
  with its owner checkpoints (brief, style brief, specification and mock-ups before any code). Don't start without the
  owner's choice of style. Gen Z chaos is saved in `themes/gen-z-chaos/`: ask before changing it.
- **START HERE (12 November 2026, late night, after 2.198).** The review's part 2 is built (2.197, 2.198). Ask how
  2.195–2.198 feel on the phone, then continue the "logical experience" review (owner: "help me discover those")
  or what the owner wants next: show all of `docs/TODO.md` when asked. Known limit: Undo of "Moved to Received gifts"
  brings the wish back to its original list only (its copies on other lists don't come back).
- **Everything open** (the complete to-do list, owner): `docs/TODO.md`. Owner wants a new feature built first.

## Last sessions

### 1 January 2027: the overhaul, rounds 1 and 2 (no app change)
Owner finds screens like a wish's page "just don't hit the spot" and wants the app's own sleek design. Claude looked at
about 20 screens, named seven causes and drew three directions. Owner: none, too alike, be creative. Then GoWish and
Giftful screenshots: round 2 with four structures. Decided: whole shop names stay, the overhaul comes in one version.

### 23 December 2026 (later): the softer app (2.366)
Owner: Giftful's hub feels soft and calm, ours "a bit colder". Mock-ups first, then "Yes, build it like this": warm
grey (a check keeps it from turning brown), Home straight on the lists, numbers and level behind your photo, softer
bottom bar and +, Messages and Friends without boxes, requests first. Panels in light: soft grey with white groups.

### 23 December 2026: the + sheet, Paste, no stamp or piggy bank (2.365)
Owner: + sheet too much text, menus feel "stock"; three rounds of mock-ups, chose A2 "Outlined" (nothing "trying too
hard") and benefit lines by pop-up. Stamp and piggy bank out in both styles, the saving is in the Undo message; found:
Bought & received couldn't show messages (fixed). Paste button in Add a wish replaces the chip. Owner had to remind
Claude to ask with pop-ups.
