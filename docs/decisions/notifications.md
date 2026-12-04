# Decisions: Notifications (owner, 20 November 2026)

Earlier notification decisions stay where they were (`docs/decisions/ideas.md` "Notifications section",
`docs/decisions/screens.md`); this file has the review of 20 November 2026 and what comes after. Newest at the bottom.

## No dead ends from a notification (owner, 20 November 2026; found: a price drop of a deleted wish opened an empty list)
- **Clean up with the wish:** when a wish is deleted for good (bin emptied, or after 30 days), its notifications go
  too. While it is in the bin they stay but say so.
- **Say it when tapped:** a notification whose wish is gone says "This wish is no longer on your list" (in the bin:
  "…is in the bin" with Restore) instead of opening an empty list. The same check for every notification that points to
  a wish, a list, a group or an exchange.

## The review (owner, 20 November 2026)
- **Fix dead ends and bugs** found in the notification code, each with an automatic check.
- The owner wants **every notification the app can send listed in the chat** (one line each: when it comes, its words,
  where a tap goes, which switch turns it off), to say what to change.
- **No test page and no test steps** (owner: "We don't have to check. You just need to make sure this app sends relevant
  notifications and make sure they'll arrive."): the code is gone through for what could stop a notification arriving
  (permission, channels, the background check's schedule, instant pushes, Android's battery rules) and fixed.
- Not chosen: a "Check notifications" status page.

## Price summaries open the Notifications page (owner, 30 November 2026)
- **A notification of several price changes** ("3 wishes got cheaper") opens the Notifications page with all of them,
  not the list (this replaces the 27 November 2026 choice "each opens its own list"). One price change still opens its
  wish as before.
- **Missing groups:** price changes found while the app was closed sometimes didn't show on the Notifications page
  (owner: not because of Co-op lists; the app was closed). Find the cause and fix it, with a check.
- **A Co-op list's wish, first tap (owner, 30 November 2026, a screen recording, 2.310):** a notification opened the
  list at the top when it wasn't open yet (its wish arrives from the server a moment later); now the list waits up to
  10 seconds for the wish, then says "This wish is no longer on the list". Check: `CoopFocusTest`.
- **Friends' birthdays on by default (owner, 4 December 2026, 2.322):** a switch turned off before stays off. Details: `reviews.md`.
