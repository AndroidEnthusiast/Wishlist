# The design reset, later parts

The design reset's start, its cut list and parts 1–2 are in `docs/decisions/look.md` ("The design reset" and the
sections after it). This file continues with the parts after 2.314 (look.md reached its size limit).

## The design reset, part 3: a list's top + the settings cuts (owner, 4 December 2026; interview before 2.315)
- Owner tried 2.314: "Good, go on". Next part chosen: **the list's top** (as in the prototype and `designs/reset/SPEC.md`).
- **One grey line** "5 wishes · €276.39" under the list's big name, instead of the summary card. **No value-level label**
  on it (levels stay on Home only). Empty list: "No wishes yet"; no wish with a price: only the count ("3 wishes"),
  never "€0.00".
- **Tapping the line opens Price changes** (not the value levels any more; they stay on Home's Total value).
- **The occasion** ("Birthday · in 3 weeks") gets its own grey line under it, only when the list has one.
- **Co-op lists get the same line** (count and total), not only the occasion.
- **A friend's list keeps its top for now**: it changes with the friend's page part (prototype: photo, birthday,
  About me, then the list), so it changes once.
- **The cover photo stays above the big name** and scrolls away with the list.
- **Top-bar icons without circles on every screen** (replaces Quiet's round top-bar buttons of 2.210): one look.
- From the cut list and the prototype (already decided): ← … Search, Share, ⋮ (List settings, Select wishes, Price
  changes); search turns the bar into a search field with the keyboard up; "All ▾" "Newest ▾" chips and the Grid/Rows
  switch; App settings › Display removed (its "List summary" switch goes with the card); the price check interval
  choice goes (every 6 hours for everyone); the currency stays.
- **Display page now** (owner): removed at once; Home summary, Tabs on Home and Value levels are always on (saved
  choices reset to on, `Show.FIXED`). If a tester misses a switch, it can come back.
- **Built in 2.315.** Claude's small choices while building (tell the owner; change on request): the bar's ⋮ is called
  "More options" for screen readers; "Select wishes" with nothing ticked shows no Move/Delete bar until a wish is
  ticked; the chips are pills on your own and Co-op lists only (a friend's list changes with its own part); the
  filters row still stays pinned under the bar while scrolling (owner, 2.111). Found while testing: the "You're Iconic"
  pop-up was cut off at big text on a small phone; its words now scroll.

## Part 4: Home (owner, 4 December 2026; built in 2.316)
- 2.315 feels good; Home is next (owner's pick over movement, a friend's page, the + sheet).
- **The level goes at the end of the grey line**: "8 wishes · €388.39 · ✦ Gold" (the small level tag); tapping the line
  opens the levels page, as Total value did. The big photo, your name and the three numbers go (cut list).
- **A list's cover keeps a small ⋮** next to its name (rename, share, delete, leave: nothing lost; the prototype has none).
- **Tabs: plain words with a blue underline that glides**; when four don't fit (small phone, big text) the row
  **scrolls sideways**, keeping the chosen tab in sight; the words never shrink.
- **One notice at a time under the lists: only the safety card and Secret Santa**, each one line with ✕ (safety
  first). "A new version is ready", group invitations and gift exchange cards stay as they are.
- **Gen Z chaos gets the same new Home** in its own colours and fonts (one Home to keep up).
- **Safety card rule:** shown once you have 5 or more wishes in total or are on a Co-op list, and the key isn't saved
  yet; ✕ hides it as today. Always in Profile.
- **All your wishes / Top wishes page: dropped** (owner, over Claude's two-taps idea): the lists are on Home anyway.
- **The page of all your lists (behind "1 Wishlist"): dropped**: Home's tabs show them all.
- **"Saved €65.00" with the piggy moves to the Bought & received tile** in your photo's panel.
- **Built in 2.316.** Claude's small choices (tell the owner; change on request): a soft fade at the tab row's edge
  when more tabs are behind it; in Gen Z chaos the underline is the style's ink line; the underline moves to a tab as
  soon as a swipe heads there; the notices' ✕ reads "Not now" for screen readers; "Draw names" opens New gift exchange
  (as "Start a gift exchange" did); the line counts the same wishes as the old Total value (not received, not in the
  bin).

## Part 5: a friend's page (owner, 4 December 2026; built in 2.317)
- 2.316 feels good; a friend's page is next (owner's pick over movement, the + sheet, Share).
- **One list: its wishes right on the page** under a heading "Birthday · 4 wishes" (just the wishes; a › on the heading
  opens the full list with search and sorting). **Two or more lists: covers as today**; a tap opens the list.
- **Birthday always, when they shared it**: "Birthday · 24 December", plus "· in 3 weeks" / "· tomorrow" / "· today"
  within 2 months (was: only in the 2 weeks before).
- **A friend's list gets the new top; its grey line is the count only** ("4 wishes"): a friend's total isn't useful to
  a giver and can feel like judging them.
- **Message stays as the pill under About me.**
- **A friend's list bar: ← … Search, ⋮**; ⋮ holds "Remove this list" (only when it can be removed); no loose bin icon.
- **Gen Z chaos gets the same layout** in its own look.
- "Reserved by you" as a dark button with the gold padlock (prototype; one of its "still open" points): built as in the
  prototype, told to the owner.
- **Unreserving: at once, with Undo** (owner, 4 December 2026; replaces the "Unreserve?" pop-up of 23 November 2026):
  tapping the dark "Reserved by you" button unreserves, and an Undo bar (about 4 s) reserves it again.
- **The private note goes under the Message pill** when a friend's one list is on their page.
- **Built in 2.317.** Claude's small choices (tell the owner; change on request): the photo is 96 dp as in the
  prototype; "in 3 weeks" from 14 days, "in 5 days" below that, nothing past about two months; About me in ink (it was
  grey); on the page the wishes load with the list's usual spinner and its offline message under the person; the list's
  cover photo isn't on the page (only in the whole list); the "Unreserve?" pop-up stays only as a fallback where no
  message bar exists (never in the app's own screens); Undo after unreserving a wish wanted 2× asks how many again.

## Every screen matches: no patchwork app (owner, 4 December 2026, after 2.317)
The owner's words: "Every screen must match the design reset. No patchwork app." Planned as Stage D in
`docs/ROADMAP.md` (it comes after the prototype's own parts) and kept at the top of `docs/HANDOFF.md`; no later session
may skip it. The seven points:
1. **Shared building blocks.** The new design becomes parts every screen uses: the screen top (big title, one grey line,
   the bar's icons with no circles, search inside the bar); tabs with the gliding underline; the one-line notice with ✕;
   the calm cards; the dark "Reserved by you" button; sheets, the Undo bar, empty pages and the grey loading shapes. A
   screen built from them looks right on its own, and a change to a part reaches every screen.
2. **A list of every screen.** Every screen and sheet in the app, not only the prototype's, each marked done (new
   design), partly done or old: `docs/SCREENS.md`, kept up to date in the same commit as each change.
3. **A matching round after the prototype parts.** Every screen still old or partly done moves onto the shared parts,
   a few per version, among them Messages and a chat, the Friends tab, My shops, gift exchanges, wishlist groups, App
   settings and its pages, Price changes, Notifications, the Bin, Gifts I reserved, Bought & received, the welcome
   steps and every pop-up. A picture before and after each screen.
4. **The same movement everywhere.** Once the movement part is built, every screen and sheet moves the same way:
   screens slide in from the right, sheets rise, back follows the finger, buttons and cards give a little when pressed.
   No screen keeps the old movement.
5. **A check that guards it.** An automatic check fails when any screen uses an old part (an old top bar, the old
   tabs, a big banner card, circled icons, a spinner instead of grey shapes), so a later session can't add an
   old-style screen by mistake.
6. **A picture sweep at the end.** Every screen in Quiet light, Quiet dark, big text and Gen Z chaos, compared side by
   side; fix whatever sticks out; then one polish pass through the owner's four journeys: adding a wish, browsing my
   wishes, sharing, and a friend reserving.
7. **Gen Z chaos gets the same layouts** in its own look on every screen. The web pages stay on hold; "match the new
   design" is on the web catch-up list in `docs/TODO.md`.

## Part 6: movement and gestures (owner, 4 December 2026; built in 2.318)
- 2.317 feels good; movement is next (owner's pick over the + sheet and Share). Build as `docs/designs/reset/SPEC.md`
  "Movement" and the prototype's `<style>`.
- **One big version** (owner's choice over two, told a problem is harder to trace): screens sliding, back following
  the finger, tabs, press, sheets, the dark Undo bar, a wish leaving / arriving, heart and padlock, grey loading shapes,
  pulling a wish's page down.
- **Phones before Android 14** (no finger-following back there): the same slide, played at once on Back.
- **Gen Z chaos gets the same movement** (one way of moving in the whole app), in its own colours and fonts.
- **The bottom bar stays still** (owner, after Claude corrected a wrong description of the prototype): on a list, a
  friend and the tabs the bar stays put while the screen slides in underneath it, as in the prototype; a screen
  without the bar (a chat, Profile, App settings, the Bin…) slides in over everything, bar included, so the bar never
  moves on its own (replaces the bar sliding away by itself, 12 November 2026).
- **Built in 2.318.** Claude's small choices (tell the owner; change on request): sheets keep Android's own rise and
  pull-down (the owner's rule "keep Android's own parts"), only their dim is the prototype's; the screen behind dims
  together with the bar under it; the padlock keeps its shackle swinging shut while it drops in, and the heart keeps
  its sparkles; a wish's page shrinks halfway towards its card as you pull a third of the screen down and closes past
  halfway of that or with a flick; a friend's page opened from a chat goes back to the chat without the drag; open
  search or a selection on a list still closes first with Back; grey shapes replace the spinner on a friend's list and
  page, Friends, Messages, a chat, Gift exchanges and the Bin (small spinners inside busy buttons and pop-ups stay
  until the matching round, Stage D). Not done: the list scrolling to the top when a new wish arrives, and the + menu ⇄
  Add a wish swap (comes with the + sheet part).

## Part 7: the + sheet and Add a wish (owner, 4 December 2026; built in 2.319)
- 2.318 feels good; the + / Add a wish sheet is next (owner's pick over Share). Build as SPEC "+ (sheet)" and the
  prototype: + opens the menu, Add a wish swaps in inside the same sheet (← back to the menu, ✕).
- **Name and price: tap the preview to change** (the name, price and shop next to the photo box; a tap turns the name or
  price into a small field). One field "Link or name".
- **More details: exactly the prototype** (size, how many, note, private). Love it is only the heart (card, wish's page);
  Category leaves the form. **Description becomes "Note"** (the same field).
- **Category: a "Category" row in the wish's ⋮**, and a wish added while a category filter is on gets that category.
- **Edit uses the same new layout** (More details open when something in it is filled in).
- **+ inside a list goes straight to Add a wish** for that list (16 November 2026 kept): only ✕, "Save to" shows that
  list. From Home + opens the menu first.
- **A page that can't be read** (offline, a shop that blocks it): the preview says so and the name and price can be
  typed; the link is kept and the price is fetched later as today.
- **Gen Z chaos and the screenshot flow** get the same layout ("Wish 2 of 5", Skip, "Save and next" stay).
- **Built in 2.319.** Claude's small choices (tell the owner; change on request): the main button is grey and waits
  until there is a name (the prototype's), says "Getting the price…" while the page is read and, tapped then, saves as
  soon as the price is in (21 November 2026 kept); the "Paste the link you copied" chip (one of the prototype's "still
  open" items) shows when a link is on the clipboard and the field is empty; tapping the preview opens Name and Price
  fields in its place (the keyboard's Done folds them); the photo box has no ✕, "Remove photo" is in the photo sheet;
  the menu's lines are the prototype's ("Draw names and surprise each other.", "From another wishlist app, your notes
  and more."); the menu and Add a wish swap with a 6 dp fade-up; Back on Add a wish opened from the menu goes back to
  the menu when nothing is typed (with something typed it asks "Discard what you typed?" and closes the sheet);
  More details opens in place (its › turns down); on a wish's page the old givers' note (from before 2.137) is called
  "Note for givers" so it isn't mixed up with "Note"; the ⋮'s Category row is on your own and Co-op lists and turns the
  sheet into the list's categories (No category, each category, New category, Edit categories); Love it set before is
  kept when editing.

## Part 8: Share (owner, 4 December 2026; built in 2.320)
- 2.319 feels good; Share is next, the last part of the prototype. Build as SPEC "Share (sheet)" and the prototype: the
  list on top ("Share <name>", "5 wishes · €123.45"), "Send to a friend" with round photos (tap = blue ring and a tick),
  "Who can see it ›", the main button "Copy link" (green with a tick, "Link copied", closes) or "Send to Alex" / "Send
  to 2 friends", and "More ways to share" (the phone's share menu).
- **Send to a friend = a message in your chat with them** (the list card the chat's + already sends). The row only shows
  when you have friends (owner: "not everyone has friends"); nothing in its place without friends. Not in Android's own
  share menu (owner chose the row only). **Recent chats first**: up to 4, then "More" with all friends.
- **"Only me" (or a link on a list only friends see): ask first** ("Let your friends see it?" / "Let anyone with the
  link see it?"), nothing changes without your OK; offline says so with Try again.
- **Sending waits and says so:** "Sending…", closes only when it worked ("Sent to Alex in Messages"); a failure keeps the
  sheet open with Try again, and friends it already reached aren't sent twice.
- **Co-op lists: the same sheet**, the friends get the in-app invite (as "+ Add friends" today), Copy link and More ways
  share the invite link (only the phone that made the list makes a new link, Rule 5). "Who can see it: the people on
  this list" as plain text; the people on the list and who's invited stay, under the friends (26 November kept).
- **Pictures stay, sent with the link:** the Co-op invite picture and the Iconic holo card go along with "More ways to
  share", as today; nothing extra on screen. (Claude first described "the share card" wrongly and corrected it.)
- **Gen Z chaos gets the same layout.**
- **Built in 2.320 (`ShareSheet.kt`, `ShareModel.kt`; checks `ShareSheetTest`).** Claude's small choices while
  building: a hidden friend is never offered; "More" opens all friends in a sheet; the question titles are "Your
  friends can’t see this list yet" and "A link won’t open this list yet" (buttons "Let friends see it" / "Let them see
  it", offline "Try again"); allowing a link never makes a list narrower than it was; the old "Don’t open your own
  link" note stays at the bottom; a Co-op list shows "On this list" (with "Nobody else yet.") under the friends and
  never offers the person it is for; "+ Add friends" left (the friend row and More replace it); the old share card
  (`HomeShare.kt`) and the old Co-op share dialog are gone, `GiftInviteFriendsDialog` stays only for its pictures;
  below Android 13 "Link copied. Paste it anywhere." (newer phones say it themselves).

## Gen Z chaos back as 2.312 (owner, 4 December 2026; built in 2.321)
- The owner regrets changing Gen Z chaos: **chaos goes back to exactly how it looked and worked in 2.312**, everything
  2.313–2.320 changed (Home, a list's top, cards, a wish's page, a friend's page, the + sheet and Add a wish, Share,
  movement), **behaviour too** (Delete asks first, Category in the form, the All wishes and all-lists pages, the old
  share card). Quiet keeps all of the design reset. Claude warned it means two apps; the owner chose it.
- **How:** the 2.312 code comes back word for word as chaos-only copies next to the new screens (not redrawn).
  **One version, all at once.** App settings > Display returns in chaos only (its switches as in 2.312).
- **Later features on these screens: ask the owner each time** whether chaos gets it too or only Quiet.
- Stage D (`docs/ROADMAP.md`) is now for Quiet only; chaos stays the 2.312 app on these screens.
- **Built in 2.321** (`Chaos.kt`; the 2.312 files in `app/src/main/java/com/wishlist/app/old/`, word for word but
  their package line; checks `ChaosIsOldTest`): MainActivity draws `old.App` in chaos; the shared parts that changed
  ask `chaosApp` (screens sliding, cards sinking and arriving, the Undo bar's 5 s, the padlock and heart, spinners
  instead of grey shapes, the photo viewer, the sheet's dim, "Delete wish?" with One-tap delete, Large cards, the
  Display switches, the price check interval, no wish pages, no "Saved" on the Bought tile, the groups' "all lists"
  page); the theme picker's preview and the photo editor show chaos's 2.312 cards. Kept in both: the Iconic pop-up's
  scrolling (a cut-off fix). Switching styles switches apps at once; nothing saved is lost either way.
- **Leaving a wish's page (Quiet; owner, 4 December 2026, from a screen recording):** it shrank fast, then crawled
  into the card half see-through, which looked like a delay. Now 300 ms at an even pace, fading out over its last part
  so the real card simply shows ("smooth and seamless"). Opening stays as it is for now (owner: fix closing first).
- **Stage D3 starts: a wish's ⋮ sheet (owner, 5 December 2026, 2.324):** "Bare icons everywhere": in Quiet every
  menu and sheet shows its icons on their own in your colour (red for Delete), as in the prototype, instead of the
  tinted squares of 2.210; Gen Z chaos keeps them (the 2.312 app); App settings' rows aren't sheets and keep theirs for
  now. The wish's name at the top of its ⋮ sheet is in ink, slightly bold ("Dark and bold"), not grey.
- **A list's tools (owner, 5 December 2026, 2.325):** "All ⌄" and "Newest ⌄" as in the design: plain white pills, no
  outline, a little smaller words, still 48 dp to tap. The category sheet like the sort sheet: dark words, lines between
  rows, the count in grey at the right ("Home … 2", lined up) and the tick on the chosen one. A friend's list gets the
  same pills (it still had the older plain text with a sort icon). Gen Z chaos keeps its 2.312 tools.
- **Pickers (owner, 5 December 2026, 2.326):** "How many will you buy?" becomes a sheet from below ("Sheet, numbers +
  button"): the wish on top, big round numbers and a filled "Reserve 2" button, so a slip can't reserve the wrong
  amount; Gen Z chaos keeps its 2.312 pop-up. "Move or copy?" already matched; its "+ New wishlist" lost the last
  tinted square ("Bare icons everywhere"). The occasion picker and "Pick a day" are redone **with a list's settings**
  ("With list settings"), so that screen and its pickers are designed together.
- **A list's settings (owner, 5 December 2026, 2.327):** "Calm form": the name and description as fields at the top,
  then grouped rows (Occasion, Cover photo; Who can see it; the tools) and the red rows last; no cards. Who can see
  it: "Rows with a tick" (Only me / Friends / Anyone with the link, saved at once, the link's rows under it). The
  occasion: "One sheet, two steps": the occasions with a tick (one without a date saves at once), then "Pick a day"
  and "Pick a month" in the same sheet with ←; Custom asks its name first. Gen Z chaos keeps its 2.312 screen
  (`old/ListSettings.kt`). The birthday and exchange date pickers come with their own screens.
- **Gifts I reserved (owner, 5 December 2026, 2.328):** "Groups per list": the screen top with the big title, then
  per list its name as a heading and its gifts in one group, each with its photo; a tap opens the list. "Nothing,
  update quietly": what the phone remembers shows at once and the online check updates it without a spinner (grey
  rows only while there is nothing to show yet). "A calm white block" for "Still buying …?" at the top. Found while
  building: a sheet's group colour is the page's grey in light, so groups on a page are white (`pageGroupFill`).
  Gen Z chaos keeps its 2.312 page (`old/Reserved.kt`).
- **The rest of D3 in one go (owner, 5 December 2026, after 2.328: "All. The whole app needs to be done so there's no
  patchwork signs anymore"):** every screen still old or partly done (`SCREENS.md`) is redone **in one big version at
  the end** ("One big version at the end"; Claude pushed back: risky and nothing to try meanwhile; the owner kept it):
  the work is committed locally and pushed only when everything is done. Gen Z chaos keeps 2.312 (a copy in `old/`
  before each screen changes). Pages full of rows look like Gifts I reserved (screen top with the big title, small
  headings, rows in white groups on the grey page, bare icons). Price history's chart and a chat's bubbles are
  **redesigned** ("Redesign them"): ask the owner about each when there.
- **Prices (owner, 5 December 2026, big round):** the chart "Clean steps, no grid" (a thin line with a soft fade,
  "Lowest" by the lowest step, a dot on the price shown), "Slide a finger to read a price" (letting go returns to
  today), under it "Only lowest and highest. Changes are irrelevant" (one grey line). Price changes: "One group,
  biggest drops first"; the price alert only in the price sheet. Check `PricesLookTest`.
- **Your things (owner, 5 December 2026, big round):** the Bin "Restore on the row, tap for more" (a tap opens a sheet
  with Restore and Delete now); Bought & received "Tap the row for Put back" (All / Bought / Received as underlined
  tabs); choosing one option in a form: "Rows with a tick everywhere" (no round radio buttons); waiting inside a sheet:
  "Grey shapes of what's coming" (no spinner anywhere).
- **Chat (owner, 5 December 2026, big round):** bubbles "Calm bubbles, grouped" (yours in your colour, theirs white,
  dark grey at night; messages in a row sit close; the time small and grey only under the last of a group); dates
  "Plain grey words" ("Today", "Yesterday", "Friday 5 December", no pill); a wish or group invite in the chat "A white
  card" (picture, name and price, the same on both sides); Messages: the round new-chat button "Move it into the top
  bar" (a pencil next to the bell), the chats as rows like Gifts I reserved. Gen Z chaos keeps 2.312.
- **You and settings (owner, 5 December 2026, big round):** the profile picture's sheet "Rows in groups" (your name on
  top, then a white group with Gifts I reserved, Bought & received with "Saved", Notifications, Bin, and a group with
  Theme and App settings; bare icons); App settings and its pages "Bare icons, like the sheets" (no tinted squares);
  Profile's "Delete my profile and data" "A red row at the bottom" (its own group, still asks first). Gen Z chaos keeps 2.312.
- **Groups, gift exchanges, busy buttons (owner, 5 December 2026, big round):** a busy button "Words change, button
  dims" ("Join" → "Joining…", "Save" → "Saving…", pale and can't be tapped twice; no circle); Group settings "Like a
  list's settings" (the calm form: name at the top, rows in white groups, "Delete group" a red row at the bottom); a
  gift exchange's page and the exchanges list "Rows in white groups" (People in one group with Remove as red words, the
  exchanges in one group, an invitation a white block with Join / No thanks). Gen Z chaos keeps 2.312.

## D6, the journeys polish (owner, 6 December 2026; built in 2.332)
- The owner tried 2.329–2.331 on the phone: all four journeys felt fine. Claude went through every journey's pictures
  and found two small things; the owner chose one: **every sheet's title on the left** in Quiet (the form sheets and
  Wishlist settings had it centred), in line with the fields, the X top right. Gen Z chaos keeps them centred.
- Not chosen (so not built): "Wishlist name" without the *. Check: `PictureSweepTest.formSheetTitlesOnTheLeftInQuiet`.

## The + sheet looks different from a ⋮ menu; stamp and piggy go; Paste (owner, 23 December 2026; built in 2.365)
- Owner: the + sheet "has a lot of text", Giftful's has "big clear buttons and a short description"; the app's buttons
  and menus "don't really carry a distinct style. It feels stocky" (stock).
- **Decided: the "Got it!" stamp and the pink piggy bank go** (replaces look.md "little real objects" and prices.md "The
  piggy bank"). Still in the app: ask first what shows instead (wish leaves with the Undo bar only? "Saved €65" as plain
  words?), and whether the padlock stays (the owner didn't name it). Every use: search `Piggy` and `Stamp` in the code.
- **Claude's proposal, not decided:** choosing what to make = big cards with a short line; a ⋮ menu = the calm rows of
  today. Mock-up with A "Clear cards", B "Picture tiles", C "One big wish", and today's sheet, dark and light:
  https://claude.ai/artifact/JqhwS451mEAdQCEafHBS6K. In all three, Import wishes becomes a small line at the bottom
  (it was above gift exchange, owner 6 December 2026) and the names lose "New". Build only after the owner picks.
- **Owner on round 1 (23 December 2026):** likes A most "for now", and "generally designs that aren't trying too hard",
  which B and C do; "the images are massive". So: no illustrations, small icons, calm. Round 2 in the same mock-up:
  A1 "Same shape", A2 "Outlined", A3 "No boxes", A4 "Short"; not picked yet.
- **Owner picks A2 "Outlined" (23 December 2026)**, with other words: each line "needs to be very concrete" and say
  "exactly what it does". Owner's own: Gift exchange "Draw names and exchange gifts". Claude's proposals, not confirmed
  yet: Wishlist "Save wishes, alone or with others"; Group "Share wishlists and reserve gifts" (round 3 in the mock-up).
- **Built in 2.365, all chosen with pop-up questions.** Rule: *choosing what to make* = the + sheet's outlined cards; a
  *⋮ menu* = calm rows. Lines (owner: each says the benefit, never repeats the title): **Wishlist** "Save wishes from any
  shop", **Wishlist group** "Always know what to give each other", **Gift exchange** "Draw names and exchange gifts";
  Add a wish the one filled button; "Import wishes from another app" a line of words last. `PlusMenu.kt`. Gen Z chaos
  keeps its own + sheet.
- **Stamp and piggy gone in both styles**; the golden padlock stays. A wish leaves at once with "Moved to Bought &
  received" + Undo, or "Saved €65.00. Moved to Bought & received" when it was cheaper (`movedWords`, `savedNow`). Bought
  & received had no place for messages: it shows them now, also after "Bought myself" and "Received as a gift".
- **Paste button inside "Link or name"** (owner, after Giftful), on the right while the field is empty, then ✕ to empty
  it; replaces the chip "Paste the link you copied" (2.137), which only showed when a link was copied before opening. A
  link is read at once; other text becomes the name; nothing copied: "Nothing to paste yet. Copy a link first."
- **Owner asked why the pop-up questions had stopped:** always ask choices with AskUserQuestion, wording of texts too.

## A softer app: Home and the other tabs (owner, 23 December 2026; mock-up, nothing built yet)
- Owner: Giftful's hub feels "peaceful and sleek", "soft and gentle", ours "a bit colder"; the grey line on top of Home
  should go. Claude's view, measured on the screenshots: our greys lean blue (hue 220) and Giftful's warm (hue 52); the +
  is the brightest thing on every screen; people sit in grey boxes with lines; small counts everywhere.
- **Chosen by pop-up:** the line "4 wishes · €762.00 · saved €30.00" and the level badge go **behind your photo**; Home
  opens **straight on the lists** (no big photo, no greeting); the + becomes **softer, still coloured**; warmth: **see
  two side by side**: warm grey, or a light tint of the theme (a deep tint was dropped in 2.227, `look.md`).
- Mock-up: https://claude.ai/artifact/PDXsyd5j5XMreP56GeFMkG. In it, Claude's proposals, **not decided**: the chosen tab
  as a soft pill (now a blue underline), rounder covers, people straight on the page with bigger photos, friends above
  "Add a friend" and the friend code, no "1 chat" / "1 friend", "28 Nov" for a date, "Add your first wish" on an empty
  list. Ask each by pop-up before building; Quiet only, unless the owner says otherwise.
- **Owner's picks (23 December 2026, pop-ups):** **warm grey**, "as long as it doesn't look like a weird dark brown amber
  colour": nearly all colour taken out (dark page #141413, cards and bar #232322; light page #f8f7f6, soft parts #edecea);
  add a check that keeps it from turning brown. **The blue underline under the chosen tab stays** (no pill). **People on
  the page without boxes**, friends first, then "Add a friend", then the code. **All details:** rounder covers with more
  space, no "1 friend" / "1 chat", "28 Nov" dates, "Add your first wish" with a quiet + on an empty list.
- **Round 2 in the mock-up ("Your choices")**, the owner asked to see it before building. New in it, not decided: friend
  requests stay at the very top; with no friends one big "Add a friend"; behind your photo one row "4 wishes · €762.00
  total · €30.00 saved" (tap: the levels), so "Saved" leaves the Bought & received row.
- **Built in 2.366 after "Yes, build it like this" (23 December 2026).** The grey: `WARM` in `Design.kt`, the same in every
  theme (replaces the 3% theme lean of `look.md` "Neutral backdrop"); Black stays pure black; `ThemesTest`: red never
  below blue and at most 5 of 255 above it. Ocean is a touch softer, as in the mock-up; the
  other themes keep their colour (Berry turned a dull wine red). Panels in light: soft grey with white groups (were white with grey groups).
- Numbers behind your photo: `YourNumbers.kt` (total only when something has a price, saved only above 0, the level next
  to them; they wrap with large text). Iconic is still noticed on Home (`WatchIconic`). Friend rows, requests, "Add a
  friend" and the code card: `FriendsRows.kt`; the time next to a chat: `chatDate` (another year: "28 Nov 2025"). Gift
  exchange covers got the same corners and space. Gen Z chaos keeps its screens.

## An overhaul with the app's own face (owner, 1 January 2027; mock-ups, nothing built yet)
- Owner, with two pictures of a wish's page: screens "just don't hit the spot"; wants a clean, clear, beautiful design,
  "unique", "apple-esque giftful-esque", pleasant to look at, for **the whole app**: text, objects, elements, how a screen
  is presented. Price history and More "clash"; More could be just letters. Not every block of text in a frame. "Be
  incredibly critical", use UX and UI best practice, suggest, and ask questions.
- **Claude's diagnosis:** the name and price are two equal headlines; the description is as loud as the rest; three kinds
  of button on one page; Price history is darker than its page (a hole); the photo ends in a hard edge; the heart's
  circle is 40 dp next to 44 dp discs, with a shadow they lack; 19 corner sizes in the code; no idea of its own.
- **Round 1:** https://claude.ai/artifact/JvTNCN7MtqwJWgyhfN7QJS (copy: `docs/designs/round-2027-01-01.html`): "Own
  light", "Soft sheet", "Catalogue", each as a wish, a list, Home and You. **Owner: "None of these. It looks almost
  exactly the same. I want you to be creative and show me different ways to show it."** Lesson: all three kept the same
  layout (photo, name, price, text, button) and only changed the finish; round 2 must differ in structure.
- **Owner's direction for round 2:** Giftful's "less is more"; how **both GoWish and Giftful show the shop's logo**, and
  their "general experience and UI of going to the shop". The owner shares screenshots of both: wait for them first.
- **Decided:** long shop names on a wish's page **stay as they are now** (whole, not split). When a direction is picked:
  **everything in one version** (Claude advised three steps). The main button's look: not chosen, follows from round 2.
- **Standing rule (owner, 1 January 2027): "I don't want you to simply copy what others do but advice me if I like
  something how it should be implemented to make it better."** Everything the owner likes in a competitor's app may be
  used, but always as a better version of our own, and **say what is better about it**.
- **Round 2, after the owner's screenshots** (two of Giftful's wish page: photo as an object, name, price, one row with the
  shop's logo, price and arrow; one of GoWish: logo and shop above the name, "Visit Amazon", "Available at" with ads):
  https://claude.ai/artifact/D5MmLyjA9uxdzTY8ChjD5T, copy `docs/designs/round2/index.html` (without its pictures). Four structures, each as a
  wish, a list and Home, with the shop sliding up inside the app: **Drawer** (Claude's pick: the shop as a drawer in its own
  colour at the bottom edge, Home's lists as drawers), **Logo** (the logo on the photo is the button, lists as piles of
  photos), **Full photo** (one glass card on it), **Deck** (swipe from wish to wish). Not picked yet.
- To solve if Drawer is picked: a colour for every shop (about 580 in `shops.json` have none), shops without a logo (first
  letter), shops that refuse the app's browser (bol.com: opens Chrome, says so first), Reserve next to the shop.
- **Owner on round 2 (1 January 2027):** leaning towards **Drawer**, but its button is "huge"; wants the **description and More
  from Drawer with the button from Logo**, plus 4 other variants. **Decided: Price history goes under ⋮**, not on the page.
- **Round 3:** https://claude.ai/artifact/F2BmfZNXVird3g8HCryFkN (copy `docs/designs/round3/index.html`): 1 "Drawer and Logo
  together", 2 "Small drawer", 3 "Only the logo", 4 "Beside the price" (Claude's pick: nothing covers the photo, room for
  Reserve), 5 "Floating logo"; each also as a friend's wish with Reserve; Home as Drawers or Piles. Not picked yet.

### The design book: screen by screen (owner, 1 January 2027)
- **Picked: "Beside the price"** (round 3, number 4) for the page of a wish: photo free, whole name, price left, soft shop
  button (logo, name, arrow) right, 2 lines of description with "More" as a word, Price history under the three dots.
- **Refused:** both Homes of round 3 (Drawers and Piles): they brought a style of their own.
- **How we work now:** one screen at a time, Claude guides and makes concepts for each; screens may differ but must be one
  coherent, on-brand family, made the way professional teams do it. Nothing is built before the whole app is clickable.
- **The book:** https://claude.ai/artifact/VZPKkATSF6vhVfRoke7qXV (slug e74570b5-3d9d-46ed-be62-9726535ab148, copy
  `docs/designs/book/index.html`; update this same page for each next screen). Proposed by Claude, the owner hasn't
  answered yet: the family rules (Fraunces only for the large name on a screen; photos free, nothing on them; corners 36,
  24, 20, panels 32, round buttons; what on the left, who or where on the right; one filled button per screen; warm greys
  with the theme colour only for chosen, new and the +; 20 from the edge), the route and the checks before a screen's tick.
- **Route:** a wish (picked), Home (choosing), a wishlist (yours and a friend's), add a wish and menus, friends, messages,
  shopping, groups and gift exchanges, you/settings/bin/notifications, welcome/empty/offline/pop-ups, clickable app, build.
- **Home, three concepts:** A "One leads" (Claude's pick: nearest date or last opened is large, the rest rows), B "Gallery",
  C "Shelves"; each with and without the tabs. To ask: no tabs (shared lists show who), the list's dots move into the list.
- **Owner's answers (1 January 2027):** (1) a wishlist on Home must show **several wishes**, not one photo ("looks a bit
  like a wish instead of a wishlist"; why they chose the three photos of today). (2) The **full pill and the app's font feel
  "very stocky"**: wants other button styles and **soft, clear, user-friendly fonts**. (3) **Tabs needn't be shown, but the
  functions stay**, and people must easily find how to make a wishlist together. (4) **No rules fixed now**: the choices per
  screen become the rules at the end; until then Claude keeps the screens coherent. (5) **Don't skip any screen** (the book's
  route of 14 steps covers `docs/SCREENS.md`).
- **Home, round 2** (same book; the first one is `docs/designs/book/home-1.html`): today next to 1 "Your three, with air",
  2 "Three in a row", 3 "One leads" (Claude's pick), 4 "Four in a square", 5 "Photos beside the name"; 7 kinds of letters
  (pick: Figtree), 6 kinds of buttons (pick: soft corners). Co-op without tabs, proposed: a row "Make a wishlist together"
  on Home, its own choice under the +, inviting on the wishlist screen, faces on shared lists, "All wishlists" as a filter.
- **Picked for Home (owner, 1 January 2027): "One leads", letters Nunito, buttons slim pill.** **No "Make a wishlist
  together" button on Home**: it is a choice inside New wishlist, with the same words ("the copy is good": "Make a wishlist
  together" / "With friends, family or your partner").
- **"Don't follow my lead without pushing back", above all when Claude knows a better way** (owner, 1 January 2027).
- **The wishlist screen, round 1** (same book; Home's round 2 is `docs/designs/book/home-2.html`), each for an own, a Co-op,
  a friend's and an empty list: 1 "One leads", 2 "Loose photos" (Claude's pick: see several wishes at once; One leads would
  repeat Home's photo), 3 "Calm rows", 4 "One at a time", 5 "By category". Claude's proposals, not answered yet: no share,
  bin and ⋮ on each card (the owner kept them earlier); order, category and view behind one word; "Let friends add wishes
  too" under Share on an own list (new: needs server work to turn it into Co-op); Figtree instead of Nunito (a button
  compares them); a separate test app halfway instead of everything unseen until one big version.
- To settle for "One leads" on Home: the nearest date only when it is close, otherwise the list opened last; maybe pinning.
- **Owner's answers (1 January 2027, second round):** the wishlist = **Loose photos**; letters **Nunito** (final, after seeing
  Figtree); **no "Let friends add wishes too"**: a shared wishlist is made only in the create screen; **the build in one go,
  no test app**; **every step includes its menus, bottom sheets and pop-ups**. Not answered (they asked what was meant):
  whether share, bin and ⋮ under each wish go; now shown side by side.
- **Create screen and menus, round 1** (same book; the wishlist's five versions are `docs/designs/book/wishlist-1.html`).
  New wishlist: 1 "One sheet", 2 "On the page itself" (Claude's pick), 3 "Step by step", 4 "Start with an idea". Menus and
  sheets, ten of them in each style: 1 "Quiet rows", 2 "Quick buttons" (Claude's pick), 3 "Groups". Every menu stays a
  bottom sheet. Still to do in this step: a wishlist's settings, its cover, description, wishes from other lists.
- **One screen or topic per round** (owner, 1 January 2027: "stop shoehorning in multiple screens per question"). The menus'
  style is discussed on its own later; then the owner wants advice on a wish's menu: which options to keep or remove.
- **Picked:** New wishlist = **"One sheet"**. **Share, bin and ⋮ under each wish on a list go**; instead **holding a wish**
  lifts it up with a small menu next to it, like Giftful (their recording: the wish dips, grows, the rest dims, a menu
  unfolds below or above it). This replaces "a hold ticks at once" (2.304, `wish-cards.md`) and, for this menu only, "every
  menu is a bottom sheet". The menu has **"Select"**: then tick boxes on all wishes, and move, copy or delete several.
- **Hold and select, proposed** (the book; the create screen and menus are `docs/designs/book/create-and-menus-1.html`): the
  rest blurs, no box around the wish; hold, slide and let go in one movement; Select on top; while selecting: ✕, "3
  selected", Select all on top, Move / Copy / Delete at the bottom; Undo after moving or deleting (a Co-op list asks).
  Dragging to reorder leaves the hold: "Change the order" under "Newest first". Claude's advice: keep ⋮ on the opened wish
  (a hold can't be seen, TalkBack) plus a hint the first time. To keep: a wish someone reserved can't be moved, only copied.
