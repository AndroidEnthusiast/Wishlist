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

## The morph, its edge cases (owner, 7 December 2026)
- **The phone's "Remove animations" setting on:** the view switches at once (as the padlock and piggy bank do).
- **Wishes in sight in only one of the two views** (Rows shows fewer than Grid or the Moodboard): they gently fade
  in or out where they stand; only wishes in sight in both glide.
- **A tap during the morph** (about a third of a second) opens the wish in the new view at once; taps are never held.
- **How it was built (2.344, `ListMorph.kt`):** the old and the new view are both there for 0.35 s; each card's frame
  glides (photo and all, laid out at each size on the way, kept inside its own frame); the new card fades in on top in
  the first 40 % while the old one stays solid under it (a fade-through made the whole list blink in the frame check;
  a photo gliding on its own stuck out over the title); the title and pills are not animated at all. Gen Z chaos keeps
  its fade-through.
- **Changed in 2.345 (owner's recording, 7 December 2026: the button did nothing on a Co-op and a friend's list, and
  "the transit between each view is not smoothly and seamless"):** only the photos fly (laid out at each size on the
  way); the cards' frames and words fade out and in where they belong. Whole cards laid out on every frame jumbled in
  the real screen's frames and is heavy work for a phone. The button bug: `ListScroll.view` was screen state written
  while the screen was put together, which held up the screen's next update; now a plain value (`ViewButtonTest`).
- **Light on the phone (owner, 7 December 2026: "make sure the desired smoothness is achieved without it being heavy on
  a phone"; 2.346):** the app's own code is compiled ahead when the update is installed (`app/src/main/baseline-prof.txt`,
  the whole app; Compose's own file came with the libraries already), instead of running slowly for its first days.
  The morph keeps its scopes (no redraw of every card) and reuses one clip path per photo. Only photos are laid out on
  the way. Not done: R8 shrinking (risk to Room, Crashlytics and other parts; ask first). Check: `MorphTest.theMorphStaysLight`.

## The Moodboard removed (owner, 7 December 2026, 2.347)
- **Owner: "You can remove the entire moodboard functionality. It doesn't work the way I expected. I want to keep the
  smooth view change effect that we built."** Everything above about the Moodboard (2.343–2.346) is history now.
- Gone: the third view, `BoardCard.kt`, `PhotoShapes` (the photo shapes it kept on the phone are cleared when the app
  starts), the two packed columns in `ListLayout.kt`, its icon and its checks. The button switches Rows ↔ Grid again.
- A phone that had the Moodboard chosen opens its lists in Grid (the standing rule: an old view becomes the grid).
- Kept: the morph (`ListMorph.kt`) and the speed-ups of 2.346. Check: `ViewButtonTest.theMoodboardIsGone`.
- Don't bring a Moodboard back without asking the owner what they expected it to do.

## Rounded corners while the photos fly (owner's recording, 7 December 2026, 2.348)
- **Owner: "It looks better but for some reason the cards flicker as though they have rectangle corners instead of
  rounded off."** The recording's frames showed square-cornered photos in flight: a photo gets its rounding from its
  card, and while it flies it is drawn outside the card.
- Now each flying photo carries the card's corners itself (the 20 dp squircle in Quiet): Rows rounds the photo's left
  side, Grid its top, and the corners change smoothly between the two in step with the glide (`ListMorph.kt` `Inside`,
  `photoCorners`). No new moving parts; the path is reused on every frame. Check: `MorphTest.flyingPhotosKeepRoundedCorners`.
