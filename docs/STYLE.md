# Style guide

The whole app was redesigned with the owner in 34 rounds (1 and 2 January 2027). **What was decided:**
`docs/decisions/overhaul.md`. **How it looks, its words, and what a tap does:** `docs/designs/book/index.html` (open it
in a browser). This page is the short version every new screen follows; when a rule doesn't fit, ask the owner and add
the answer. The guide of the app before: `docs/STYLE-2.366-ARCHIVE.md` (no longer valid where it differs).

## The eight principles (owner, 3 December 2026)
1. **Wishes first:** the photos and names carry the screen; frames and labels step back.
2. **One obvious next step** per screen; the rest behind ⋮ or holding.
3. **Do it, then offer Undo.** Ask "are you sure?" only when it affects other people or can't come back.
4. **Every tap answers at once;** saving happens in the background (Rule 3).
5. **Movement shows where things come from** and where they go back to.
6. **Notices only at the moment they matter,** small, never stacked.
7. **The same thing looks and works the same everywhere.**
8. **A good default beats a setting.**

**Never just copy a competitor** (owner, 1 January 2027): build a better version, and say what is better about it.
**Push back** when the owner asks for something that has a better way.

## Words (owner: "UX writing is imperative to make things clear")
- **One word per thing, one thing per word:** Decline (never "No thanks"), wishlist (never "list" on its own for a
  wishlist), shared wishlist (never co-op or collab), connected wishlist, cover photo, Reserved gifts, Bought and received,
  "the person you're buying for", "the person buying for you" (never Secret Santa), Put back (bin), Delete, Leave.
- Say what happens, not how it feels: "Mark as bought or received", not "I got it". Before a question or a button goes
  in, read it as someone who never saw the app: does it say what, and for whom?
- Who can see a wishlist: **Only me · My friends · Anyone with the link**, no line under them.
- A heading is a few words, a message is one sentence; no exclamation marks in rows, no emoji as decoration.
- `NewLookTest.oneWordPerThing` and `WordingTest` read every text.

## The two styles (`ui/Ink.kt`, `ui/Shapes.kt`)
- **Calm** (key `quiet`): soft greys, the owner's chosen colour only on what you tap or chose; photos lie loose on the page,
  no frames, lines or boxes around text. Nunito.
- **Gen Z chaos** keeps its own character in the same layouts: ink lines, hard shadows, everything on tilted cards, Bungee,
  Bricolage Grotesque and Caveat. A new screen is drawn for chaos too, never just recoloured.
- Light, dark and black; every accent. Colours only from `ink` (`k.ink`, `k.muted`, `k.accent`, `k.soft`, …), never fixed
  ones, except drawn objects. Words on anything at least 4.5 : 1 (`NewLookTest` checks every colour).

## The app's own parts (`com.wishlist.app.ui`); never Material's (`NewLookTest.onlyOurOwnParts`)
- **Words:** `Title`, `Words`, `Small` (one grey line), `Name`. **Buttons** (slim pills, `Buttons.kt`): one `BigButton` leads; a
  second choice is a `Pill` or `PlainButton`; red (`danger = true`) for deleting, removing, leaving.
- **Rows:** `RowItem`, `ValueLine` (a setting and its value), `SwitchLine`, `Choice`, `Answers` (pick one, a tick on the chosen).
- **Over a page** (`Layers.kt`): a **menu unfolds where you tapped** (`Fold`); a **sheet** (`Sheet`) for a task with steps or typing; a
  **question** (`Ask`) shows the photo of what it is about; a **whole page over the page** (`PageOver`). Nothing is stacked on a
  sheet: a second step takes its place, with a way back.
- **Messages:** one line at the bottom with Undo (`Toasts.kt`). **Waiting:** grey shapes where the content will be.
- **Empty or failed:** one line that says what happened and one button for what to do next.

## Wishes
- Two columns of loose photos, each in its own shape (`Wall`). A **tap** opens the wish; **holding** lifts it and shows its menu,
  with **Select** in it. No ⋮ on a wish. The menu, in this order: reactions, what you do most, Move or copy, Share, and Delete apart
  under a line (`ui/ListMenus.kt`: one place, so the same action has the same words and icon everywhere).

## Icons
- **One icon, one meaning, everywhere:** the table in `docs/decisions/overhaul.md`; drawn in `ui/Icons.kt`, our own. Before using one,
  look there what it already means; a new meaning gets a new drawing.

## Touch, size and room
- Everything you tap is at least 48 × 48 dp, also when it looks smaller. An icon alone has a name for TalkBack.
- Steps of 4 dp; page edges 20 dp; 8 dp or more between two things you can tap.
- It fits at 360 dp wide, with long names and with the phone's letters at 130 %: no fixed heights on text, names may be cut with …
  only in rows. Every screen picture goes through the layout inspector (`compose.guard`).
- With the phone's animations off nothing moves; nothing depends on an animation.

## Before you push a changed screen
Look at the decisions (`overhaul.md`), make the picture in both styles, light and dark (`NewAppScreenshotTest`, `-Pwl.screens`),
compare with the book, and say plainly what you couldn't see on a real phone.
