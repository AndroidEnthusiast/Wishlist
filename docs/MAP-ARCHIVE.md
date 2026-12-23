# Map archive: older wording, kept word for word

Moved here from `docs/MAP.md` on 20 November 2026 (its size limit). Only searched when needed.

## The reading order before the tidy-up (kept word for word)
Until 12 November 2026 `CLAUDE.md` began with this line. Its rules still hold and are in `CLAUDE.md` in short ("Every
session"); only the reading changed: read the parts of these docs that matter to the task, not all of them (owner).

Read this first, then **`docs/ROADMAP.md` (the plan to turn the app into a real, scalable app: follow it stage by stage before building new features, and end every session with a concrete summary of what improved; owner, 8 November 2026; its "Second review" of 10 November 2026 adds Stage R, which comes before Stage 4, and a checklist to go through with every new feature)**, then `docs/STYLE.md` (the style guide: every screen, dialog and feature follows it; owner, 7 November 2026), then `docs/DECISIONS.md` (what the owner has decided and why: follow it, and add to it whenever the owner decides something new). The long history, a short summary of every session, the open to-do list and **what the owner wants to do next** ("Next session") are in `docs/HANDOFF.md`: read it at the start of a session, and before a session ends add a short summary of it and update "Next session". Every version's technical notes are in `README.md`.

## Undoing the notes tidy-up
The notes were tidied on 12 November 2026 (owner): `CLAUDE.md` slimmed, details moved here, the handoff archived
(`docs/HANDOFF-ARCHIVE.md`), the decisions split by topic (`docs/decisions/`), the finished roadmap stages archived
(`docs/ROADMAP-ARCHIVE.md`). The last commit before the tidy-up is `ef02546`. If the owner says "put back the notes
from before the tidy-up": `git checkout ef02546 -- CLAUDE.md docs/`, remove the files the tidy-up added
(`docs/MAP.md`, `docs/HANDOFF-ARCHIVE.md`, `docs/ROADMAP-ARCHIVE.md`, `docs/decisions/`), commit and push to `main`.
The stop hook's limits would then block, so also remove the Stop hook from `.claude/settings.json` (or ask the owner).

## Earlier short wording in CLAUDE.md (kept word for word, 12 November 2026)
- Before 14 November 2026 ("(big builds above all)" was added, owner):
- **Interview the owner before building** (owner's standing instruction, 1 November 2026): for every design or implementation choice that isn't already decided in `docs/DECISIONS.md`, ask first with pop-up questions (the AskUserQuestion tool, a recommended option first), and push back when an idea has a weak spot. Don't just agree, and don't fill gaps with your own choices: things built on guesses had to be redone. A skipped question means "none of these": build nothing from it (owner, 5 November 2026). Re-read the owner's earlier messages and check every point was built; say plainly if something was left out.
Replaced by shorter lines when `docs/TODO.md` was added; the full versions are above in this file.
- Before every push that touches `web/` or the helper: `bash tests/run-all.sh` (setup in MAP "Testing, in full");
- Can: the real Supabase, read-only (public key, GET calls to `/rest/v1/rpc/...`, functions with a wrong key).
- Can't (say so, never claim it works): writing to the real Supabase, the database, real shops, iPhone/Safari, how
  screens feel on a phone, App Links, real notifications. Details: MAP.
- **Lists, wishes, Home, anything on screen:** MAP "Your lists and wishes" + `docs/decisions/screens.md` +
- `docs/decisions/screens.md`: Screens, look, wishes and prices (Look and feel; Private wishes; Top wish; Wishes on screen and the wish form; Prices; App review; Premium identity; Owner's list of 3 November 2026; Settings review; Home tiles, Collab wishlists, moving wishes, notifications and web search).

## Testing, in full: older lines (moved from MAP.md, 6 December 2026)
- The jobs that install Playwright's browser (`web-checks` in `build.yml`, `import-check.yml`) run on `ubuntu-24.04` (28 November 2026: its setup failed on GitHub's new Ubuntu 26.04); move them up once Playwright supports it.
- The app's checks run four test classes at a time (2.267, owner); `-Pwl.forks=1` runs them one by one (to find a check that disturbs another). A notes-only push starts no GitHub build (`paths-ignore` in `build.yml`).

## From "How it is built and published" (moved 7 December 2026, MAP's size limit)
- Scripts and styles in `web/*.html` are linked with `?v=dev` (for example `edit.js?v=dev`); the `pages` job replaces it with the commit, so browsers never mix an old saved file with a new page. A new script or stylesheet must be linked the same way. The pages `edit.html`, `group.html`, `exchange.html` and `index.html` carry a Content-Security-Policy (since 4 November 2026): only script files from this site run (no inline `<script>` code or `onclick=`; `theme.js` sets light/dark first, `friends.js` is the friends'/invite page's code), and they may only connect to our Supabase. A new page needs the same `<meta>` lines; `tests/csp/test.js` checks it.
- The project files live directly in the repository (they used to be inside `wishlist-android.zip`). The workflow still unzips that zip if one exists, so never recreate it or ask the owner to upload one: it would overwrite newer work.
- The app is a release build signed with a private key that is NOT in the project: the workflow decodes the GitHub secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD` and `KEY_ALIAS` while building (`signingConfigs.release` in `app/build.gradle.kts`). Never put a key or its password in the project, and never change the key: an update only installs over the app when it is signed with the same key. (Until version 2.30 the app was signed with a public debug key; that key is no longer used.)

## From "The notes themselves" (moved 7 December 2026, MAP's size limit)
- "Put back the notes from before the tidy-up": MAP "Undoing the notes tidy-up" (commit `ef02546`).
  (Moved here from CLAUDE.md on 18 November 2026 for its size limit.)

## Line shortened on 23 December 2026 (size limit)
- `AddWish.kt` (Add/Edit wish, 2.319; was `WishForm.kt`) + `AddWishParts.kt` + `PlusSheet.kt` (+ menu ⇄ Add) + state `WishFormModel.kt`; ⋮ Category: `WishCategory.kt`; checks `AddWishSheetTest`, `WishFormModelTest`, `WishFormScreenshotTest`
- Home, the start screen (rebuilt in 2.233 from `Hub.kt`): `Home.kt` (layout only), `HomeModel.kt` (its state holder: list blocks, a list's ⋮ via `homeActions`, the open dialog, rename/delete/leave), `HomeHero.kt` (the wordmark), `HomeTop.kt` (the grey line with the level, the underline tabs; 2.316), `HomeNotices.kt` (one notice at a time: recovery key, Secret Santa), `HomeBlocks.kt` (list blocks, grid, titles), `HomeMenus.kt` (a list's ⋮ sheet, Visibility, the dialogs), `HomeCards.kt` (gift exchange cards), `NewWishlist.kt`; checks `HomeModelTest`, `HomeTopTest` + `MyLists.kt` (several wishlists of your own: the open one lives in Repo's fields, the others are stored)
