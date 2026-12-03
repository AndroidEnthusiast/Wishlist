# The design reset: build exactly what the prototype does (owner, 3 December 2026)

Owner: "I like how the demo worked, so I don't want to deviate from it." The approved prototype is
https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh; its source is `prototype.dc.html` in this folder (a web page:
the markup is the layout, the `<style>` block the movements, the script the behaviour). **When this spec and the
prototype disagree, the prototype wins; when a choice isn't in either, ask the owner.** **What the prototype leaves
out stays as it is today** (it was kept small: Mark as received, Private and Price history in ⋮, reactions, chat about
a wish, co-op lists, groups, gift exchanges, Messages, My shops…); only what the decisions remove goes.
Decisions: `docs/decisions/look.md` (last four sections); the eight principles: top of `docs/STYLE.md`. Quiet only; Gen Z chaos keeps today's screens.

## Movement (owner chose this "iOS effect": it feels good). Numbers from the prototype's `<style>`.
- **Opening a list, a friend, "Bought & received" (a deeper screen):** it slides in from the right edge
  (translateX 100% → 0) over **340 ms, cubic-bezier(.2,.8,.2,1)** with a soft shadow on its left edge
  (-10 dp, 30 dp blur, 10% black); **the screen behind moves left by 24% and dims to 94% brightness** at the same
  time. Back reverses both exactly.
- **Opening a wish's page:** it **grows out of the tapped card**: a clip that starts at the card's exact bounds with
  20 dp corners and opens to the full screen with 0 corners, **420 ms, cubic-bezier(.2,.8,.2,1)**; the page fades from
  50% to 100% and its text block rises 24 dp into place. Closing shrinks it back into the same card's bounds.
- **Sheets** (+ menu, ⋮, Share, Add a wish, your photo's panel): rise from below, **440 ms, cubic-bezier(.32,.72,0,1)**;
  the dim behind fades in over 320 ms (42% of #14161C). Switching between two steps of one sheet (+ menu ⇄ Add a
  wish) swaps the content in place with a 240 ms fade-up (6 dp), the sheet stays open.
- **Bottom bar tabs:** the new tab's content fades up 6 dp in 240 ms; no slide.
- **Undo bar ("toast"):** dark (#1B1B1F), rounded 16 dp, 16 dp from the sides, just above the bottom bar (or near
  the bottom over a wish's page); rises 20 dp and fades in, 360 ms cubic-bezier(.32,.72,0,1); stays 2.6 s, or 4.5 s
  when it has an action (Undo, View); the action in light blue (#8AB4FF).
- **Press:** every card and main button shrinks to 96.5% while pressed (140 ms) and springs back.
- **A wish leaving** (deleted): fades out and shrinks to 82% in 300 ms, then the others close the gap.
  **A wish arriving** (added, or Undo): drops in from 28 dp above at 90% size, 560 ms with a little overshoot
  (cubic-bezier(.2,.9,.3,1.15)), and a blue ring (#0A6CFF at 45%) pulses round it once over 1.6 s. The list scrolls to
  the top so you see it.
- **Heart tapped:** pops (60% → 118% → 100%, 380 ms). **Reserve tapped:** the gold padlock drops in (from 4 dp above,
  70% size, 520 ms with overshoot).
- **Waiting:** grey shimmer shapes (a light band sweeping across every 1.1 s), never a spinner or a blank.
- **Photo full screen:** fades in on black (260 ms); pinch to zoom (up to 4×), double-tap toggles 2.5×, drag to look
  around when zoomed, below 1.05× it springs back to 1×; ✕ top left closes.
- **Remove animations** (phone setting): nothing moves (the prototype's `prefers-reduced-motion` rule).
- **Added after the prototype (owner, round 2): every one of these follows the finger** — drag a screen back to the
  right to go back (the screen behind slides and brightens along with it), pull a sheet down, pull a wish's page down
  to shrink it into its card; let go past halfway (or with a flick) and it finishes, otherwise it springs back.

## Screens, as in the prototype
- **Home:** "Wishlist" wordmark, bell, your photo as a small circle top right (opens your panel). One grey line
  "8 wishes · €388.39". Tabs "Personal" / "Co-op" with a blue underline that glides (260 ms) to the tab; swipe
  anywhere below the tab names. Lists as two-per-row covers (one big photo left, two small right, 20 dp corners), name,
  "5 wishes". Under the lists **one notice at a time**: the safety card first (one line, ✕), after ✕ the Secret Santa
  card (in its season). Value levels and Iconic: as now (owner).
- **Your photo's panel (sheet):** you (photo, name, "Your profile, as friends see it" ›), three tiles Gifts I reserved
  / Bought & received / Bin, then App settings ›.
- **A list:** top bar ← … Search, Share, ⋮ (no circles behind icons); the list's name appears in the bar after
  scrolling past the big title. Search turns the bar into a search field with the keyboard up; wishes filter as you
  type; "Nothing on this list matches "…"." Big title, one grey line "5 wishes · €276.39", then "All ▾" "Newest ▾"
  chips and the Grid/Rows switch. ⋮ = List settings, Select wishes, Price changes.
- **Cards (own list), Grid:** photo edge to edge (165 dp tall), "−20%" small white chip top left on the photo, heart in
  a white circle top right (yellow #FFC93C circle with a dark filled heart when loved), name (2 lines), price (red when
  dropped, old price crossed out), ⋮. No shop line, no share, no bin.
  **Rows:** 108 dp photo left, name, price + old price + "−20%", heart and ⋮ on the right.
- **Cards (a friend's list):** photo, name, price, **Reserve as today** (big, full width, 46 dp); reserved by you =
  dark button with the gold padlock and "Reserved by you" (tap again to unreserve, with Undo). A wish someone else
  reserved: today's darkened "Reserved" (not in the prototype; keep the existing rule).
- **A wish's page:** big photo (tap = full screen), heart and ⋮ on the photo (own wish), shop name, name (24 sp bold),
  price (24 sp, red when dropped) and the old price, a red tag ("Historic low", "−25% since added"), the details that
  are filled in (empty ones are hidden), Price history ›; at the bottom "Open in shop" (own wish: filled) or Reserve +
  "Open in shop" (outlined) on a friend's wish.
- **⋮ of a wish (sheet):** the wish on top, then today's rows (Mark as bought / received, Edit, Share, Move or copy…,
  Private, Price history; the prototype shows only some), and **Delete** alone in a red row at the bottom. Delete = gone at once, "Moved to the bin · Undo".
- **+ (sheet):** Add a wish (on top, with its line), then New wishlist, New wishlist group, New gift exchange, Import a
  list. **Add a wish** (same sheet, ← back to the menu, ✕): photo box (112 dp, dashed "Add a photo" → the photo with
  "Change"), name / price / shop next to it, "Link or name" field, a blue chip **"Paste the link you copied"** with the
  link under it, then "Looking for the name, photo and price…" (shimmer on the photo box), More details › (size, how
  many, note, private), "Save to: My wishlist ▾", and the button ("Getting the price…" while reading, then
  "Add to My wishlist"). Typing a name instead works without a link ("No price yet").
- **Share (sheet):** the list on top, "Send to a friend" with round photos (tap = blue ring + a tick that pops), "Who
  can see it" ›, the main button "Copy link" (turns green with a tick, "Link copied", closes) or "Send to Alex" /
  "Send to 2 friends", and "More ways to share" (the phone's share menu).
- **A friend's page:** big photo, name, "Birthday · 24 December · in 3 weeks", About me, then their list with Reserve.
- **Bought & received:** a deeper screen: title, "2 gifts · you saved €4.00", rows with photo, name and what happened
  (the saved amount in pink).

## Still open (in the prototype, owner said "feels right" but never chose them one by one)
"Love it" as a filled heart instead of today's chip with ✕; "Reserved by you" dark with a gold padlock instead of
today's outlined button; the shop line gone from cards; the "Paste the link you copied" chip. Build them as in the
prototype; mention them to the owner when the version is ready.
