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
