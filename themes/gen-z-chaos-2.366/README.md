# Gen Z chaos in version 2.366: the saved copy from before the overhaul

Saved on 2 January 2027 at the owner's request ("Make sure to backup the current gen z implementation though so its
easily to roll back that theme"), before the app's new design is also drawn in Gen Z chaos (`docs/decisions/overhaul.md`).
Commit `5cc787b23132ae72809c8db7cc038fdcc063e0ce`. Nothing here is part of the app. `tests/themes/check.sh` makes sure it never changes or
disappears. The older copy (2.198) stays in `themes/gen-z-chaos/`.

**Owner, to get it back:** start a session and say *"Put back Gen Z chaos from themes/gen-z-chaos-2.366"*.

## What is in it
- `app-2.366.zip`: the whole app's code as it was (`app/src/main`, `app/src/test`, `app/schemas`, `app/build.gradle.kts`),
  so nothing chaos relies on can be missing. Unzip it in a new empty folder outside the repository.
- `pictures/`: how its screens looked, light and dark.

## Where Gen Z chaos lives in it
- `old/` (package `com.wishlist.app.old`, 54 files): chaos's own screens; `MainActivity.kt` opens `old.App` when
  `Repo.design == "chaos"` (`Chaos.kt`: `chaosApp`).
- Its look in the shared files: search for `"chaos"` (colours and fonts `Design.kt`, `DesignType.kt`; lines, shadows, tilts
  `DesignShapes.kt`; icons `AppIcons.kt`, `ChaosIcons`; `Styled*.kt`, `Themed*.kt`, `BottomBar.kt`, `HomeHero.kt`, `Themer.kt`).

## How to put it back (for Claude)
1. **Only the look** (colours, fonts, lines, tilts on the new screens): compare the shared files above with today's and copy
   back the chaos parts.
2. **The old screens too:** put `old/` back with the `chaosApp` switch in `MainActivity.kt`. What the overhaul removed
   (birthdays, Shopping list, levels, most wanted) is missing then: take those rows out of `old/`, or bring the
   parts back from the zip. Don't bring back what the owner removed without asking.
3. **The whole app as it was:** `git checkout 5cc787b23132ae72809c8db7cc038fdcc063e0ce -- app` (everything newer in the app is lost: ask first; the phone's
   database must still only grow, Rule 9).
4. Then `gradle testReleaseUnitTest`, screenshots (`-Pwl.screens`) compared with `pictures/`, a version bump.
