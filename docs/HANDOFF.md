# Wishlist: handoff

The current plan and the last 3 sessions. Everything older (the history since October, every earlier plan) is in
`docs/HANDOFF-ARCHIVE.md`: search it when needed. Limits (stop hook, `tests/notes/limits.sh`): only "Next session"
and "Last sessions"; at most 3 sessions, each at most 5 lines; move the oldest to the archive when adding one.

## Next session
- **START HERE: version 3.0 is the overhaul** (`docs/decisions/build.md`: how it is built, what Claude chose, what wasn't seen). The owner
  improves things "as I encounter things that need improving": ask what they met, fix it in every place it occurs, in both
  styles, and add a check. What was decided for every screen: `docs/decisions/overhaul.md`; the clickable design: `docs/designs/book/`.
- **Their corrections so far** (don't make them say it again): words that are vague, one icon for two things, following their
  lead without pushing back, Gen Z chaos without its own character. `docs/STYLE.md` has the rules.
- **Did they run `supabase-exchange.sql` (version 2)?** The daily server check opens an issue when it is behind.
- **Logos:** 64 shops show their name; each needs a logo picked by hand (TODO "Shop logos to fix").
- **Build tools (owner, 11 December 2026):** the next job is updating the build tools in their own session (TODO
  "Update the build tools"); then start Actions > "List the library security alerts" and read its log.
- **Library alerts (8 December 2026):** ask whether the owner switched on Dependabot alerts (TODO). Then look at the
  Security tab's alerts (`gh api repos/AndroidEnthusiast/Wishlist/dependabot/alerts`) and fix any with tests.
- **Web pages on hold (owner, 30 November 2026, `roadmap.md` last section):** app only; touch `web/` only to stop a
  break or data loss; add each skipped web part to `docs/TODO.md` "Web pages to catch up". Pages is back on (checked 30 Nov).
- **Everything open** (the complete to-do list, owner): `docs/TODO.md`. Owner wants a new feature built first.

## Last sessions

### 2 January 2027: the overhaul built (3.0)
The other 32 design rounds with the owner, one clickable design of the whole app, then "Build it": every screen, sheet and menu
new in both styles (`ui/`), Shopping list, most wanted, views, dates, levels and the Iconic prize out, the server sends friends
your own order and a reminder to draw a name. Old screens deleted (backup of chaos in `themes/gen-z-chaos-2.366/`), checks
rewritten, notes renewed. Not seen on a real phone.

### 1 January 2027: the overhaul, rounds 1 and 2 (no app change)
Owner finds screens like a wish's page "just don't hit the spot" and wants the app's own sleek design. Claude looked at
about 20 screens, named seven causes and drew three directions. Owner: none, too alike, be creative. Then GoWish and
Giftful screenshots: round 2 with four structures. Decided: whole shop names stay, the overhaul comes in one version.

### 23 December 2026 (later): the softer app (2.366)
Owner: Giftful's hub feels soft and calm, ours "a bit colder". Mock-ups first, then "Yes, build it like this": warm
grey (a check keeps it from turning brown), Home straight on the lists, numbers and level behind your photo, softer
bottom bar and +, Messages and Friends without boxes, requests first. Panels in light: soft grey with white groups.
