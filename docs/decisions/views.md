# The list's views: switching smoothly and the Moodboard (owner, 7 December 2026)

From the owner's screen recording of 7 December 2026 (Grid ↔ Rows "seems very jittery; I want a very smooth motion")
and the owner's idea of "a Pinterest-like view". Earlier decisions on the views: `look.md` (the design reset: one
button switches Grid ↔ Rows, 3 December 2026; the fade-through of 25 November 2026, `ListMotion.kt`).

## What was wrong (Claude's look at the recording)
- The whole list faded, the title and the "All ⌄" / "My order ⌄" pills too, and dropped 10 dp.
- The new layout showed for one frame at full strength before the fade started (a flash on a 120 Hz screen).

## Switching views
- **The cards morph** (owner chose it over a calm fade of the wishes only): every visible photo and its text glide from
  their old place and size to the new one, all at the same time (about 0.35 s); the title, pills and bar stay still.
  (25 November 2026 the cards reshaping one by one looked muddled; the morph moves them all together, not one by one.)
- **One button, as now** (owner: "only one icon as a view option is shown"): each tap goes to the next view,
  **Rows → Grid → Moodboard → Rows**; the icon shows the view you go to next. No menu.

## The Moodboard (the owner's "Pinterest-like view"; not called Pinterest)
- Name: **Moodboard** (TalkBack: "Show as moodboard").
- Two columns, packed tightly; **each photo keeps its own shape** (owner chose this over a fixed tall/square pattern).
  Claude said honestly: with mostly square shop photos it looks close to Grid.
- Shapes **between 2:3 and 3:2**; a more extreme photo is **never cut**: it is shown whole inside its tile on the soft
  grey (owner: "a model's head shouldn't be cut off. Everything needs to be visible").
- **No card box:** the rounded photo on **a very soft grey** (the Grid's grey behind photos), then the **name (up to 2
  lines) and the price small under it** on the page's background (owner chose this over a price chip only, or text on
  the photo).
- **The heart on the photo** (top corner, as on Grid), **⋮ at the end of the name line** under the photo.
- **A wish without a photo:** a soft square in a calm shade of the list's colour with the gift icon and its name, then
  the name and price below like the others.
- **Everywhere in the app:** your lists, Co-op lists and friends' lists (one setting, as Grid and Rows); hold and drag
  to reorder works there too. Quiet only (Gen Z chaos is frozen). Web pages later (on hold, `docs/TODO.md`).
- Claude's plan to avoid jumping: the shape of each photo is remembered on the phone once it has loaded, so tiles don't
  jump while scrolling (only the first time a photo is seen).
