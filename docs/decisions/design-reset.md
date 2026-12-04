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
