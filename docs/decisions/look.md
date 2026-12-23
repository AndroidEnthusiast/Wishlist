# Decisions: look and feel, the app's identity and screen movement

Moved here word for word from `docs/decisions/screens.md` on 12 November 2026 (it passed its size limit). Index:
`docs/DECISIONS.md`. Add new decisions about how the app looks or moves here.

Older sections ("Look and feel", "Premium identity") were moved word for word to `look-ARCHIVE.md` on 3 December 2026.

## Screen transitions (owner, 12 November 2026, built in 2.195)
- **Screens move like Signal's** (owner sent a screen recording of Signal: "I kinda want exactly that"; until 2.194
  every change was instant, kept that way in Stages 1–3 only so nothing visible changed). Chosen with pop-up questions:
  a deeper screen (a list, a chat, a friend's page, Profile, App settings…) slides in a short way from the right while
  it fades in, the old one moves a little left and fades, Back reverses it; the bottom bar's tabs fade through (old
  fades out, new fades in growing slightly; the bar stays still); about 0.25 s, like Signal. Places inside a tab that
  are not routes move the same way (the open chat, a friend's page and lists, an exchange, Home's pages, the Themer).
  The bottom bar slides away and back with them (at once for the keyboard). Android's "Remove animations" makes it
  all instant. **Predictive back** (the peek while swiping back): not now (owner). Samsung's own back arrow is the
  phone's, not the app's.
- **Gen Z chaos is saved for good** (owner, 13 November 2026: "my partner absolutely loves the gen z chaos theme;
  make sure I can always recover it"). The theme as it was in 2.198 is kept in `themes/gen-z-chaos/` (whole files +
  how to put it back); `tests/themes/check.sh` fails if that copy changes or disappears. Ask the owner before changing
  or removing Gen Z chaos in the app.

- Moved word for word to `docs/decisions/look-ARCHIVE.md` (24 November 2026, size limit): "Six more themes" and
  "Swiss, British Punk, colour sets and wild cards" (13 November 2026; replaced by Quiet and Gen Z chaos on the 14th),
  and on 25 November 2026 "Deep themes, one at a time" (13 November 2026, replaced the same way); on 26 November
  2026 "The new themes" (13 November 2026, replaced the same way).

## Back to Quiet and Gen Z chaos; design styles to a professional standard (owner, 14 November 2026)
- Owner, after 2.205: "your implementation of the design styles has disappointed me". The Calm/Normal/Wild steps were
  "incredibly minimal" in difference. **Keep Gen Z chaos and Quiet; remove all the other styles** (Y2K, Retro vintage,
  Pop futurism, Grunge, Flat, Bauhaus, Doodle, Cottage-core, Japandi, Risograph, Synthwave, Anthropomorphic, Swiss,
  British Punk). People who had one get Quiet (their light or dark and accent stay). The code is in the git history
  (commit 057fe42, version 2.205) but is not the model for new work.
- **From now on: one design style at a time**, called **design styles** (not themes). Each is implemented "as though a
  professional would have done it": everything styled, a true integration that feels native to the app and not
  shoehorned in; best practices that matter for this app taken into account; "not a quick one-off implementation";
  "the highest standards"; **personalisation features well thought out**. Owner: "help me to help you". The process
  and the bar are in `docs/DESIGN-STYLES.md` (written for this); follow it for every new design style.

## Polishing Quiet, then Gen Z chaos (owner, 14 November 2026)
- "Let's polish both": **Quiet first**, Gen Z chaos after it (with the partner's input), each through every step of
  `docs/DESIGN-STYLES.md`. Claude challenged doing both at once (the breadth mistake); the owner agreed.
- Quiet's three words: **calm, precise, premium**. Every screen gets the same care ("my whole app should get the most
  care, not specific pages"). Weak spots: "You judge and tell me". Claude's verdict and the style brief:
  `docs/styles/quiet.md`.
- Brief approved (owner, 14 November 2026): "Yes, go on to the plan". **Wish cards keep all three buttons (⋮, share,
  bin), but quieter** (Claude suggested only ⋮; the owner kept them). **The Secret Santa card stays festive, "but make
  it fit the style"**. **Quiet's personalisation: colour and light/dark only** (no density or extra dark options).
- **Quiet's design plan approved** (owner, 14 November 2026: "Yes, build it"; `docs/styles/quiet.md`, mock-ups
  https://claude.ai/artifact/QUmdTreBKMernTMXcRffGh). Also chosen: **photos sit on a light photo surface in dark mode
  too** (white shop photos blend in, dark products stay visible); **labels above the fields** (forms a little
  taller); **Private and I have it as switches** in a wish's sheet.
- **Quiet polished, built in 2.207** (14 November 2026) to the approved plan. It replaces, for Quiet only, three
  older choices (chaos keeps them): photos as small cards with a shadow on a coloured area (2.63) → the photo whole on
  one light photo surface; the "+ New …" block smaller than a list (7 November 2026) → a tile of the same size; tiny
  "+ Add friends" in the numbers → a tonal button beside your name. Kept on purpose: Home's numbers stay Friends,
  Wishes, Total value (the mock-up showed Lists; Friends is the existing decision). New for readability: in light,
  your colour used as text is darkened just enough for 4.5 : 1, and the text on filled buttons is white or ink,
  whichever reads better (so green, orange and pink buttons get dark text).

## Fixes from the owner's review of 15 November 2026 (built in 2.209)
- **Gen Z chaos profile card**: name next to the photo, Friends · Wishes · Total value on their own row under it (like
  Quiet), so amounts fit.
- **Gen Z chaos Secret Santa card**: chaos's own parts on festive red (ink line, hard shadow, slight tilt, Bungee
  heading, a drawn gift on a tilted yellow sticker instead of 🎅, a white button with line and shadow).
- **Gen Z chaos message box** ("Theme applied" and every other message): one box in the style, 48 dp for one line;
  Android's own box with its blurry shadow no longer shows inside it.
- Not chosen this time (ask again later): moving chaos's coloured blobs away from text (they sit under
  "Descriptions" and "Allow" in App settings, "Your wishlists" on Home and "Nike" in My shops).
- Bottom panels set their text colour (2.208): Quiet's lifted grey isn't a scheme colour, so text fell back to black.


## The app's own character (owner, 15 November 2026, interviewed in 5 rounds)
- "It should feel like its own app, not a copy cat": all answers, the diagnosis and the safe point (2.209, commit
  `f5a6fc1`) are in `docs/styles/identity.md`. In short: Apple-calm base, Berry #B0245A as the app's own colour,
  squircles, Plus Jakarta Sans, own rounded-line icons, grouped menus with icon tiles, own switch / dialogs / top bars,
  a soft press instead of the ripple, warm neutral surfaces, a warm voice, vibration only at a few moments,
  celebrations on reserving and on price drops. Every style gets the shared feel; wordmark and app icon later.

## Gen Z chaos settings on cards (owner, 16 November 2026, built in 2.214)
- The big coloured circles sat behind text (App settings hard to read). The owner chose solid cards behind settings
  (not moving or fading the circles): App settings, a list's settings and Profile put each group, its title
  included, on a straight (not tilted) card (`ReadingCard` in `Settings.kt`). Lists, Home and chat keep the open look.

## Forms, menus, settings and themes (owner, 17 November 2026; interviewed, plan in `docs/designs/plan-2026-11-17.md`)
- New wishlist chips: "My own" / "With others" (owner). Full-width form sheet with X, no Cancel, swipe down closes at
  once without asking (owner), same height for both kinds; for the + menu, Wishlist settings and a list's ⋮ menu.
- Chips: keep the tick; the text centred between the chip's top and bottom (owner's meaning of "centred").
- Settings: a full screen instead of the profile pop-up. Themes: 5 hand-tuned themes that tint the whole app, plus
  Gen Z chaos as a 6th bonus; the colour wheel goes; a theme screen like Giftful's but our own, without a logo picker.
- Shared ("With others") lists: "Hide reservations" for the collaborators, on by default (owner); co-owners as such
  were not wanted separately ("Not now"), this setting covers the couple's case.
- Step 6 (hide reservations on shared lists) left for now (owner, 17 November 2026); also in `docs/TODO.md`.

## Themes deeper, theme blocks minimal (owner, 18 November 2026, after comparing with Giftful; 2.227; the deep tint was replaced the same evening, see the next section)
- 2.225's gentle tint felt flat and muddy ("the colours don't blend"): parts that weren't tinted (a sheet's grouped rows
  were a fixed grey-violet, the settings tiles grey, the grey text plain grey) clashed with the tinted page. Owner chose:
  **deep, like Giftful**: one hue per theme for everything, only its lightness steps up (page → cards → panels →
  groups in panels), grey text and lines tinted too; **light mode a soft pastel** of the same hue with near-white cards.
  Every text still at least 4.5 : 1 (`ThemesTest`).
- **Theme blocks:** as minimal as Giftful's but our own shape (owner): the theme's page colour, its name in its own
  colour, one gentle hill of its colour along the bottom (not Giftful's wave), a ring and tick when chosen. No mini
  wish card. The owner chose to skip a preview ("just build it").

## Neutral backdrop, colour on the elements (owner, 18 November 2026, after trying 2.227; replaces the deep tint above)
- **Since 2.366 (owner, 23 December 2026) the grey leans a hair warm in every theme** instead of towards the theme, never
  brown: `design-reset.md`, last section.
- 2.227's deep tint went wrong: a deep shade of orange is brown, Forest's dark page went green ("not pretty"), light
  mode was "super bright", dark showed faint colours on the backdrop. Owner: "I don't want the backdrop to be coloured
  but only the elements"; it must be "slick and polished and pleasant for the eyes".
- **Backdrop and cards: a matched grey** (owner): neutral grey leaning only about 3% towards the theme's hue, so it
  reads as grey but harmonises. **Light:** a soft grey page with white cards (not glaring). **Dark:** dark grey like
  most apps. **Black** (AMOLED): a 4th Appearance choice, System / Light / Dark / Black; pure black page, deep-grey
  cards. System follows the phone with light and dark grey.
- **The colour shows "clear but calm"** (owner): full colour on the main button, the + button, switches, ticks, chosen
  chips, links and the wordmark; icon tiles a soft tint of it. Cards, sheets and text neutral.
- **Amber is replaced by Teal** (owner: no brownish colours). An old Amber choice becomes Teal.
- **Gen Z chaos block in its real colours** (owner): cream page with dots (light) or black (dark), a hot-pink hill with a
  thick black edge, a lime and a yellow ball, the name in Bungee.
- **No jump on the Theme screen** (owner's recording): switching between Quiet and Gen Z chaos must not move the blocks;
  the Theme screen keeps the same header height in every style.


## A layout inspector on every build (owner, 20 November 2026: "make absolutely sure mistakes like these aren't anywhere else … I'm tired of finding out afterwards")
- The owner kept finding cut-off text, labels on top of each other and prices broken over two lines after updates.
  From now on an automatic inspector opens the app's screens on a narrow phone, a normal phone and with large text, in
  both styles, light and dark, every list view, with long names and prices, and fails the build when text is cut off,
  a word or number is broken over two lines, two texts overlap, or something sticks out of the screen. Everything it
  finds is fixed before an update goes out. It can't judge taste (balance, spacing): the pictures are still looked at.
- **On GitHub, side by side, and it blocks** (owner): the inspector runs on a second GitHub computer at the same time
  as the app's checks; the new app is only published when both passed (a build takes about 8 minutes instead of 6).

## One font for numbers (owner, 21 November 2026: "the font needs to be the same throughout the whole app")
- The list summary showed "€470.00" in the title font (Fraunces) while Home showed it in the text font. The owner was
  shown the three choices drawn with the real fonts and chose: **titles keep the heading font; every number and price,
  everywhere, is in the text font** (Plus Jakarta Sans in Quiet; Gen Z chaos keeps Bungee for both), with figures of
  equal width. In code: `TextStyle.number(look)` (`DesignType.kt`); `FontRulesTest` fails when a number uses a title
  style without it.
- **People's big names in the title font too** (owner, 21 November 2026: "one of the major titles where a different
  app unique font would fit"): your name on Home and Profile, and a friend's name at the top of their page, like a
  wishlist's name. Small names in rows, chats and cards stay in the text font. `FontRulesTest` checks it.

## One rule for buttons and taps, and Move or copy action-first (owner, 21 November 2026)
- The owner's recording: in Quiet, "Move or copy?" showed Copy and Cancel with an empty gap: Move was there but
  invisible (two buttons in one full-width slot). His friend's Gen Z chaos showed plain words in a row. Owner: one
  style guide, uniform buttons and clicks.
- **Every dialog, every style: buttons stacked and full width; main filled, a second choice outlined
  (`secondButton`), the way out plain words at the bottom; a lone button is the way out, so plain words** (owner chose
  this over words in a row). Gen Z chaos dialogs changed to this too. Choosing between actions = choice rows (icon
  tile, word, one line); pickers show the wish on top. Written in `docs/STYLE.md` ("Dialogs"), drawn on the owner's
  style guide page (https://claude.ai/artifact/CfZBnhRcVPydi8YVtjfV2H), checked by `DialogRulesTest`.
- **Move or copy: the action first, then the wishlist** (owner chose "choose first" of three drawn options, "but make
  sure the wish it's about is visible"): "Move or copy?" with two choice rows (Move: "Takes it off …"; Copy: "Keeps
  it on both lists"), then "Move to…" / "Copy to…"; the wish (or several as photos + "3 wishes") on top of both.
  Move is greyed with the reason when someone reserved the co-op wish. Fixed with it: Your friend code ("Make a new
  code" was in the Cancel spot) and Price alert ("Remove" in the Cancel spot, now "Remove alert" as the second choice).

## The whole-app style guide (owner, 21 November 2026: "make one for the whole app; fix what confuses you first")
- Claude looked at every screen (both styles) and asked about each inconsistency; the owner chose (rules in
  `docs/STYLE.md`, drawn on the style guide page, checked by `StyleRulesTest` and `DialogRulesTest`):
  - **Every ⋮ menu is a bottom sheet** (chat, group, gift exchange, friend, photo menus too; replaces "up to 4 actions
    = a small pop-up", `screens.md` 16 November). Icon tiles, red rows for leave/remove/block, no ✕.
  - **✕: forms top right, in every style (Edit wish moved from the left; its Gen Z chaos Cancel went); menus and
    pickers have none** (a list's ⋮ and the profile sheet lost theirs; the profile sheet closes like a menu).
  - **Buttons do, words go**, and buttons on screens are as wide as their words ("not unnecessarily huge"); plain
    coloured words only for going somewhere, a way out, a top bar; red only for removing or leaving.
  - **Empty and error states: icon, line, one button** (never a line alone; `EmptyState`).
  - **Pick-one lists are sheets with a tick** (Check prices was a dialog with Close).
  - **Big titles everywhere, in both styles** (Gen Z chaos got the shrinking title too, so the Theme screen has it
    without the jump of 18 November).
  - **A chat message's long press is a sheet like the others** (Reply and Delete as icon rows, no Close).

## Lines between rows (owner, 22 November 2026; built in 2.278)
- Owner's screenshot: "Move or copy" in dark mode looked like one block, no divider. Cause: the line was there but
  almost the block's own colour (52,53,57 on 50,51,55); the same in a wish's ⋮ sheet, and the other menus (a chat's,
  a group's, a gift exchange's, a friend's ⋮) had no line at all. Owner chose **a thin line after the icon** (over a
  full-width line or separate cards), the same everywhere, light and dark. Rule in `docs/STYLE.md`; checks: `LookTest`
  (the line visible in every style, theme and mode).

## Pickers as bottom sheets (owner, 22 November 2026; built in 2.279)
- Owner, with a screenshot of "Move or copy?": the two rows looked awkward, lots of space around Cancel, the screen
  "out of place compared to other screens". Claude agreed (block indented further than the wish, a menu's block in a
  centred pop-up, an empty band around a lone Cancel; it opens from a wish's ⋮ sheet). Owner chose: **a bottom sheet
  like the ⋮ menu**; after Move or Copy **the same sheet shows "Move to…"** (← back); **all pickers at once, "not one
  at a time, make sure they are all built and that it looks flawless"**.
- Made sheets: Move or copy + Move/Copy to…, Move/Delete from which list?, Add to my wishlist, Which wishlist?
  (Received gifts), What did you get?, Send a wish (chat), Invite Friends (co-op list), Invite friends (group, gift
  exchange), Add friends (new group). Stayed pop-ups (Claude's reading of the rule, tell the owner): "are you sure?"
  questions, the Leave forms with "who takes over" (choice circles in a form, `STYLE.md`), the group's join form
  (typing), How many will you buy?, the emoji picker. An unused category menu (`CategoryActionsDialog`) was removed.
- Found on the way: every light-mode sheet showed its default text in grey (Quiet light has the same colour for
  surface and surfaceVariant); fixed in `sheetContent`, checked in `LookTest`.

## The review of 22 November 2026 (built in 2.280)
- Owner: "Do you see any inefficiencies or illogical things in the app?" Claude's list of 10 (in the session); owner
  chose: the search starts at the shop you last picked (`shop-search.md`); **Gifts I reserved and Received gifts get
  the app's frame and big title** (they had their own small header and Android's back button); **the stray Android
  buttons use the app's own** (How many − / +, Close on the price page; the old Private toggle was unused code);
  **GitHub builds keep the pretend phone's Android between runs and fetch it from Google's copy of Maven** (a "too
  many requests" failed a good build); **about 15 unused pieces of code removed**; **rows share their parts**
  (`Rows.kt`: `IconTile`, `ValueRow`, `RadioRow`, replacing ProfileRow, NavRow, two ValueRows, PickRow, ChoiceRow and
  four hand-made icon tiles; screens compared picture by picture).
- Not chosen now (to-do): "Open in Chrome" for every shop, the offline message when tapping a shop tile, whether the
  last pop-up pickers (How many?, Leave with "who takes over") should become sheets too.

## The app's own "thing": little real objects (owner, 24 November 2026; built in 2.289)
- Owner: "I want my app to live a bit more and have its own thing / style" (knowing animations shouldn't be
  abundant). Offered: little real objects / motion only / light and colour. **Chosen: little real objects**: a small
  family (at most about five) drawn the same way (materials gold, silver, paper, Berry ink; light from the top left;
  the same springy settle), only at their moment (under a second, one vibration at most) and at rest on empty pages
  that fit them. Fits identity.md (Apple's calm leading, Duolingo's small celebrations). `Padlock.kt`, `Objects.kt`.
- **Built first (owner's pick):** the **price tag** (only on a wish's price page after a drop, swinging in with the
  countdown; fixed deep green ink on the paper so it reads in dark mode); the **"Got it!" stamp** (Berry, words chosen
  over "Received") on "I have it" (list cards in every view and All wishes) and on the ticked rows of "What did you
  get?" when tapping Done (each row at once, one vibration), then the wish moves (750 ms; at once with Remove
  animations); TalkBack says "Got it!". **Empty pages, only where an object fits:** Gifts I reserved (open padlock),
  Price watch (tag), Received gifts (stamp), at a fixed size that doesn't grow with text size.
- **The stamp (and the piggy bank) went too in 2.365** (owner, 23 December 2026; `design-reset.md`). **The price tag was taken out again** (owner, 25 November 2026: "in hindsight I don't want it"): the price page has its
  badge again and Price watch's empty page its icon. The padlock and the stamp stay.
- Not built (offered): envelope with a wax seal (sharing / invites), ribbon on the occasion day, objects on the other
  empty pages. "I have it" for several selected wishes doesn't exist (selecting offers Move and Delete only).

## Animations that show what you did (owner, 25 November 2026; built in 2.292)
- Owner's test: an animation is valuable when it "shows clearly the user is doing something", like the padlock
  (un)reserving; not "just possible". **"Similar effects should be the same"** (owner): one shared animation per family.
- **Chosen (numbers from the suggestion list):** 1 delete into the bin (as in the storyboard: the bin's lid opens, the
  card tips in, the lid shuts with a bump, "Moved to the bin · Undo"; Undo and Restore play it backwards; several at
  once go into the selection bar's Delete), 2 move or copy, 3 a new wish drops in, 5 Private: the eye's lid closes,
  6 most wanted heart fills (and the card slides to its place when sorted by most wanted), 8 reserved live by someone
  else (a grey padlock drops in, the card darkens), 10 the old price struck through by a drawn line, 12 friends'
  pictures meet, 14 a screenshot becomes the wish card, 16 add to my wishlist (**the same peel-off as copy**, owner),
  17 view change reshapes the cards, 18 sort: cards slide to their new order, 20 import: wishes arrive one by one.
- **Not chosen:** 4 put back rises, 7 link copied tick, 9 "Let someone else" unlocks, 11 exchange card flip, 13 message
  rises, 15 visible-to icon morph, 19 selecting sink + tick, 21 leaving fades out.
- **Families (one animation each):** leaves for somewhere (1, 2 move); a copy peels off (2 copy, 16); arrives (3, 14,
  20); changes state (5, 6, 10); others did something (8, 12); rearranging (17, 18). Rules: under half a second, never
  blocking, one vibration at most, end state with Remove animations, the web pages too where the action exists there.
- Pop-ups hold 4 options: the owner wants to see every option, so long lists go as several questions of 4 at once.
- **Details (owner, 25 November 2026):** Move, copy and Add to my wishlist fly to **the Home icon in the bottom bar**
  (it bounces; the message names the list). **All at once, one single update**, and "make sure all of them are proper
  quality animations; don't let me come back like with the padlock": every animation checked frame by frame (several
  moments, both styles, light and dark) before release. **10:** the line is drawn only the first time you see that
  drop. **12:** when you tap Accept. **Web:** split the big files first, then 8 and 10 on the web pages too.
- **Built (2.292):** one motion layer for flying cards (`CardMotion.kt`: a picture of the card drawn above the screen,
  `FlightLayer` in AppScreen, state in the app frame, not a global object), the list's motion (`ListMotion.kt`), the eye
  (`Private.kt`), the heart (`MostWanted.kt`), the old price's line (`WishPriceLine.kt`, `SeenChanges`), the live grey
  padlock (`WishCardParts.kt`), friends meeting (`FriendsRows.kt`), web 8 and 10 in `reserve.js` + `wishlist.css` (no big
  web file needed splitting after all). Every animation checked frame by frame (`MotionFrames*ScreenshotTest`).
- **Found in the frame check and fixed before release:** the card slid over the bin instead of into it (now cut off at
  the rim, bin drawn on top); two bins at once (the card's own bin is left out of its picture); Undo drew the bin at
  the card's place; the peel was too faint (lift + shadow); the heart filled too fast (420 ms); your picture slid over
  the friend's name (the name fades aside first; a ring in the card's colour sets your picture apart).
- **17 changed (told to the owner):** cards reshaping one by one looked muddled (old and new shapes overlapping), so
  a view change fades the new layout in with every card already in place; only a change of order glides.
- **The owner's screen recording (26 November 2026, 2.293):** "the trashcan animation isn't clear, and the wish box
  jumps up after putting it back; check the other animations for flaws". Found from the recording's frames: the list
  emptied at once ("Nothing here yet" appeared under the flying card), the bin was the card's small grey icon drawn
  over that text, and Undo landed where the card had been while the list was still making room. Built: the delete
  waits until the card is in the bin; a 30 dp bin on its own disc (lighter tone in dark mode) with clear beats (disc,
  lid opens, card shrinks evenly and drops in, lid shuts with a bump, disc goes); Undo follows the card's live place.
  Same flaws fixed elsewhere: a move keeps its place until it reaches Home, moved and copied cards shrink evenly to
  the Home icon's size, several deleted wishes keep the selection bar until they are in. Check: `ReviewNov26Test`.
- **Changed (owner, 27 November 2026, 2.297):** the delete animation (1, and Undo playing it backwards) is removed
  entirely; deleting asks "Delete wish?" first. `wish-cards.md`, last section.

## A list's name stays whole in the small top bar (owner, 26 November 2026; built in 2.295)
- Owner (screenshots of "Clothing Magdal…" after scrolling): keep the big title that moves up and gets smaller, but
  "the name should always be visible unless there's an absurdly long wishlist name".
- Built: every screen title (`ScreenTitle`) shrinks step by step to fit its bar, down to 16 sp (a wish title's size),
  and only then is cut off with …. Big and small bar alike. Check: `TitleFitsTest`.
- **Gen Z chaos: nothing under the status bar (owner, 28 November 2026, 2.307):** a slice of the pink circle showed next
  to the clock, above the top bar ("buggy"). The dots and circles are no longer drawn in the status bar strip on any
  full screen; the strip is the plain page colour. Check: `StatusBarStripTest`.

- **Gen Z chaos, coloured text (owner, 30 November 2026):** with the Orange, Green or Pink accent in light mode,
  coloured text (unread chats, "Replying to") becomes a darker shade of the accent so it reads at 4.5 : 1 (not ink).

## Sleeker, made for wishes (owner, 3 December 2026; mock-up, nothing built yet)
- Owner: the app "doesn't feel like a sleek professional app"; Giftful "feels made for wishlists", theirs less so.
  Claude's view (screenshots of 2.312): photos sit in a tinted mat instead of edge to edge; share + bin + ⋮ + heart on
  every card; cards in cards and circled icons; Home opens with banners and a stats block before the lists; the
  standard blue gives no character. Don't copy Giftful's look; the fix is mostly taking things away.
- Owner's choices: **all three, one version each, in this order: wish cards, Home, colour and character**; **a
  picture mock-up first** for each, built only after the owner says yes; **Quiet first**, Gen Z chaos follows later.
  What Giftful does that the owner notices: big clean photos, fewer buttons, how it moves.
- **Cards on own lists:** photo edge to edge; photo, name, price, the heart and ⋮ stay; share and the bin go into the
  ⋮ sheet. The sheet already has Share; only **Delete** is added, as a red row in its own group at the bottom (owner
  worried the sheet gets long: it gets one row). People who might miss moved actions: a one-time tip on the first open
  list ("Tap ⋮ on a wish to share, move or delete it." + Got it); no hidden swipes as the only way.
- **Friends' lists: Reserve stays as it is now** (big, full width; owner).
- Mock-up (Design canvas): https://claude.ai/artifact/19juo9eD5K43RwEQoUfkAh. Open in it, not decided by the owner
  yet: the shop and category line above the title dropped; "Love it" shown as a filled yellow heart instead of the
  chip with ✕; "−20%" as a small white chip on the photo; the top bar and numbers block unchanged (Home step).

## The design reset (owner, 3 December 2026; replaces "cards, Home, colour" as separate steps)
- Owner: "Is it fully up to design standards?" wants a wow: intuitive, frictionless, smooth like Apple's apps, and
  felt that reacting to separate things didn't get there; "it's not always adding more features". Claude: no, not yet;
  the cause is the patchwork (too many things, separate animations, "are you sure?" stops, frames around content).
- Owner's choices: **a design reset** (the eight principles in `docs/STYLE.md`, then one clickable prototype of the
  main journeys with real movement to try in the phone's browser, then building in a few versions); **a cut list**,
  each item decided by the owner; **Gen Z chaos paused** (stays in the app as it is, new work only in Quiet);
  journeys, all four: **adding a wish, browsing my wishes, sharing with someone, a friend reserving**. The calmer
  cards (section above) become part of the reset.
- Cut list, decided:
  - Home: the big photo, name and numbers block go; one grey line "5 wishes · €385" under the title; your photo only
    as the small circle top right. **Others still see the full profile** on your page (photo, name, About me,
    birthday, lists): owner's condition.
  - Value levels and the Iconic prize: **kept as now** (owner).
  - "Keep your wishlists safe": a small one-line card only when there is something to lose (about 5 wishes, or a
    shared list), still dismissable; always in Profile.
  - Home's tabs (Personal, Co-op, Groups, Exchanges): **kept** (owner: swiping is friendly; the tab names are visible,
    so nothing is hidden).
  - Deleting a wish: at once, "Moved to bin · Undo"; no "Delete wish?" and no One-tap delete setting; still asks when
    it affects others (a shared list, a reserved wish). Replaces the 27 November 2026 rule (2.297).
  - A list's top: one grey line "5 wishes · €385.40" under the name (tap opens the price summary), no block.
  - A list's top bar: Share + ⋮ (list settings in ⋮); search appears when pulling the list down; no circles.
  - Views: Grid and Rows; Large cards go.
  - App settings › Display: removed; good defaults instead. Owner: "isn't flexibility important? Otherwise the design
    must be so good that everything is neatly by design and optimal" — that is the bar; choice stays only where people
    really differ (principle 8). If testers miss a switch, it can come back.
  - Bottom bar: My shops **kept**. Prices: the check interval choice goes (every 6 hours); currency stays.

## The prototype, first round of the owner's notes (3 December 2026)
- **+ opens the menu first, as now** (Add a wish on top, then New wishlist, group, gift exchange, Import). Add a wish
  keeps its photo block (Take / Choose a photo) and More details; a pasted link still fills in name, photo and price.
- **Search in a list: a search icon in the top bar** that turns the bar into a search field (Android's way). Replaces
  "search when pulling down" in the cut list above (an iPhone habit).
- **Screen movement: like the prototype** (owner's choice over Android's container transform): a list slides in from
  the right while the screen behind moves back a little and dims; a wish's page grows out of its card and shrinks back
  into it; sheets rise from the bottom. **This replaces "Screens move like Signal's" (12 November 2026, 2.195).**
- **One tap does one thing:** tapping a wish always opens the wish's own page (owner's idea); tapping the big photo
  there opens it full screen with pinch and double-tap zoom. Replaces "a tap shows the photo or opens the shop".
- Owner's worry: an Android app must not look like an iPhone app; "Apple" meant only the fluid, effortless feel.
  Keep Android's own parts (bottom sheets, Undo bars, the back gesture, search in the top bar).
- Bought & received, Gifts I reserved and the Bin stay in the panel under your photo (top right of Home).
- Prototype fix: swiping Home between Personal and Co-op works anywhere below the tab names.

## The prototype, second round: build it (owner, 3 December 2026)
- Owner: "Feels right". The aim is neither Android nor iOS: sleek, intuitive, little to think about, a good feeling
  with every interaction (the iOS-style slide was picked because it feels good).
- Claude's critical points, accepted: **movements follow the finger everywhere** (drag a screen back to the right to
  go back, pull a sheet or a wish's page down to close it, change your mind halfway); **the first minute for a new
  person** is its own step after this build, prototype first; empty fields never show on a wish's page; waiting shows
  grey shapes, never a blank; the friend's first look is the web page (on hold, noted); dark mode, large text and a
  wish reserved by someone else get the same care while building (existing rules, e.g. the darkened "Reserved").
- **Gen Z chaos keeps today's screens** until it gets the new layout in its own style.
- **One big version** with everything (owner's choice over one version per step; told that a problem is then harder
  to trace): cards, the wish's page with zoom, delete with Undo, the list's top, Home, settings cuts, movement and
  gestures. Pushed once, at the end.

## The design reset, part 1: calmer cards and delete with Undo (owner, 3 December 2026; built in 2.313)
- **One part per version** (owner, replacing "one big version"): "do it one by one, so a session can finish
  something". Order picked by the owner: **cards + delete first**; then (each its own version, ask the order) the
  list's top + settings cuts, a wish's own page with zoom, Home, movement and gestures.
- **Going back follows the finger with the phone's own back swipe** (owner's choice): the phone's edge swipe drives
  the slide (from either edge), not a drag from the middle (it would clash with Home's swipe and dragging wishes).
- **The removals apply in Gen Z chaos too** (owner): no Large cards, no "Delete wish?" on own lists, no One-tap delete
  (and later the Display page and the price interval). Only Gen Z chaos's look and layout stay as today.
- Built, Quiet: cards as in the approved prototype: photo, name, price, heart, ⋮; no shop · category line, no share or
  bin on cards (own, Co-op and friends' lists). Grid: a round white heart disc on the photo that turns gold, the price
  drop as a white chip with red words top left. Rows: a plain heart at the top right of the name, gold when loved.
  Reserve, statuses, reactions, the private eye and Historic low stay. Taps still open the photo / the shop until the
  wish's own page is built. Gen Z chaos keeps its card buttons (its bin now deletes at once too).
- Built: Delete is a red row in its own group at the bottom of the ⋮ sheet (own lists, Co-op lists, All your wishes).
  Deleting goes to the bin at once with "Moved to the bin · Undo"; **only a shared (Co-op) wishlist asks** ("It
  goes for everyone on this list.", no tickbox). A reserved wish on your own list can't ask: you never see those
  reservations (surprise, Rule 4). One-tap delete removed from App settings (its saved value is ignored).
- Built: Large cards removed; one button switches Grid ↔ Rows (its icon shows the view you switch to). A saved Large
  cards becomes Grid. The Theme screen's preview and the photo editor's previews show Grid and Rows.
- Built: the one-time tip "Tap ⋮ on a wish to share, move or delete it." + Got it, above the first open list with a
  wish, Quiet only; also done once any ⋮ sheet was opened. It comes before the heart's tip, never both at once.
- Checks: `CalmCardsTest`, `DeleteQuestionTest`, `WishSheetTest` (Delete last). Not checkable here: how it looks and
  feels on the phone (the gold heart's contrast on white, the chip on dark photos).
- **Matched to `docs/designs/reset/SPEC.md`** (written by another session the same day): the Undo bar says "Moved to the
  bin" (the prototype's words). Left for the movement part (not in 2.313): a deleted wish fading out and shrinking, a
  wish dropping in on Undo with the blue ring, the dark Undo bar, cards shrinking while pressed, the heart's pop; the
  dark "Reserved by you" with the gold padlock on friends' lists (still open, to mention to the owner).

## The design reset, part 2: a wish's own page (owner, 4 December 2026; interview before building 2.314)
- Owner tried 2.313: "Good, go on". Next part chosen: **a wish's page** (as in the prototype and `designs/reset/SPEC.md`).
- **Details shown when filled in:** Description, Size, How many, Note, Added by (Co-op lists only). Not category or date.
- **Reactions:** yes, under the price, the same row as the card (with "+ React" where you react).
- **Gen Z chaos opens the page too** (one behaviour), drawn in its own colours and fonts.
- **Movement now:** the page grows out of the tapped card and shrinks back into it (⌄ or Back); pulling it down with
  the finger comes with the movement + gestures part.
- **No link:** your own wish has no bottom button (Edit is in ⋮); a friend's or Co-op wish shows only Reserve.
- **Co-op changes while open:** the page updates live; if the wish is deleted or moved away it shrinks back and says
  "This wish was removed".
- **Other ways in:** a notification about a wish and a wish card in a chat open the list and then that wish's page.
  "All your wishes" stays as it is.
- **Waiting / offline:** a grey shimmer while the photo loads, the gift placeholder if it fails; "Open in shop"
  offline says "You're offline" instead of opening a blank page.
- **Built in 2.314.** Claude's own small choices while building (tell the owner; change on request): a Co-op wish's
  page has ⋮ (Edit is there) but no heart; a friend's page shows their gold heart when loved but no ⋮ (the prototype);
  no price line when a wish has no price; Gen Z chaos draws the page in its own colours with its framed details box.
- **Part 3 and later** (a list's top, the settings cuts, …): `docs/decisions/design-reset.md`.
