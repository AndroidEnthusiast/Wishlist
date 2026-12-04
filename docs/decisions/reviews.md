# Decisions: what competitors' reviews taught us (4 December 2026)

Index: `docs/DECISIONS.md`. Add later decisions that come from user reviews (ours or competitors') here.

## The review analysis of 4 December 2026
- The owner sent 5,486 Google Play / App Store reviews of GoWish (4,218), Giftful (835) and Listful (433) and asked for
  an analysis without cherry-picking. Claude grouped all of them by theme, then read every review that asks for
  something (396) and every one that names a concrete part of an app (about 1,560). Scripts and counts were in the
  session's scratchpad only (not kept).
- Findings: what people praise, Wishlist mostly has (easy sharing, secret reservations, any shop, paste a link, free,
  no ads). Real gaps named: lists for children under 13 (already "later" in `docs/TODO.md`), headings inside a list,
  links that aren't read (Shein, Temu, TikTok Shop, AliExpress, Etsy), a short first-run guide. The biggest lesson:
  speed, no forced account, never losing your place, and keeping the surprise.
- Owner's choice: three fixes, then Stage D ("build everything along with plan D").

## The three fixes (owner, 4 December 2026)
- **Order:** the three fixes first as quick versions, then Stage D (`roadmap.md`, last section).
- **Friends' birthdays on by default** (2.322): on for new people and for anyone who never touched the switch; a switch
  turned off before stays off. `Show.kt` (`nt_bday`). Check: `SettingsModelTest.birthdaysOnByDefault`.
- **A page that can't be read** (2.322): the preview says "Couldn't read this page. Tap to add the name and price, or
  share a screenshot." (the owner chose the hint; Claude shortened "a screenshot of the product instead" so it fits the
  preview's lines). Gen Z chaos's old form now says it too ("Add the name and price below, or share a screenshot."),
  it said nothing before. Check: `AddWishSheetTest`.
- **Never lose your place: only "turning the phone"** (2.322; the owner chose it, not "a half-typed wish saved when
  Android closes the app" nor "a check for every after-moment"). The app's screen is no longer restarted when the
  phone turns, a folding phone opens, a keyboard comes or goes, or dark mode switches (`AndroidManifest.xml`,
  `android:configChanges`): an open list keeps its search, category and ticked wishes, a half-typed wish stays, a
  shared link isn't handled twice. A change of the phone's language still restarts it. Check: `TurnPhoneTest`
  (proved to fail without the change).
- **Both styles** (owner): the fixes are behaviour, so Quiet and Gen Z chaos alike.
- **Checking shop links (Shein, Temu, AliExpress, Etsy, TikTok Shop): skipped by the owner = nothing built.** The
  options were the owner's own product links with a daily check on GitHub, Claude's example links, or only the hint.
  This machine can't open those shops (blocked). Ask again only if the owner brings it up.
