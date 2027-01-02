# The overhaul (from 1 January 2027)

Moved here word for word from `design-reset.md`; the plan is in `docs/HANDOFF.md` ("START HERE").

## An overhaul with the app's own face (owner, 1 January 2027; mock-ups, nothing built yet)
- Owner, with two pictures of a wish's page: screens "just don't hit the spot"; wants a clean, clear, beautiful design,
  "unique", "apple-esque giftful-esque", pleasant to look at, for **the whole app**: text, objects, elements, how a screen
  is presented. Price history and More "clash"; More could be just letters. Not every block of text in a frame. "Be
  incredibly critical", use UX and UI best practice, suggest, and ask questions.
- **Claude's diagnosis:** the name and price are two equal headlines; the description is as loud as the rest; three kinds
  of button on one page; Price history is darker than its page (a hole); the photo ends in a hard edge; the heart's
  circle is 40 dp next to 44 dp discs, with a shadow they lack; 19 corner sizes in the code; no idea of its own.
- **Round 1:** https://claude.ai/artifact/JvTNCN7MtqwJWgyhfN7QJS (copy: `docs/designs/round-2027-01-01.html`): "Own
  light", "Soft sheet", "Catalogue", each as a wish, a list, Home and You. **Owner: "None of these. It looks almost
  exactly the same. I want you to be creative and show me different ways to show it."** Lesson: all three kept the same
  layout (photo, name, price, text, button) and only changed the finish; round 2 must differ in structure.
- **Owner's direction for round 2:** Giftful's "less is more"; how **both GoWish and Giftful show the shop's logo**, and
  their "general experience and UI of going to the shop". The owner shares screenshots of both: wait for them first.
- **Decided:** long shop names on a wish's page **stay as they are now** (whole, not split). When a direction is picked:
  **everything in one version** (Claude advised three steps). The main button's look: not chosen, follows from round 2.
- **Standing rule (owner, 1 January 2027): "I don't want you to simply copy what others do but advice me if I like
  something how it should be implemented to make it better."** Everything the owner likes in a competitor's app may be
  used, but always as a better version of our own, and **say what is better about it**.
- **Round 2, after the owner's screenshots** (two of Giftful's wish page: photo as an object, name, price, one row with the
  shop's logo, price and arrow; one of GoWish: logo and shop above the name, "Visit Amazon", "Available at" with ads):
  https://claude.ai/artifact/D5MmLyjA9uxdzTY8ChjD5T, copy `docs/designs/round2/index.html` (without its pictures). Four structures, each as a
  wish, a list and Home, with the shop sliding up inside the app: **Drawer** (Claude's pick: the shop as a drawer in its own
  colour at the bottom edge, Home's lists as drawers), **Logo** (the logo on the photo is the button, lists as piles of
  photos), **Full photo** (one glass card on it), **Deck** (swipe from wish to wish). Not picked yet.
- To solve if Drawer is picked: a colour for every shop (about 580 in `shops.json` have none), shops without a logo (first
  letter), shops that refuse the app's browser (bol.com: opens Chrome, says so first), Reserve next to the shop.
- **Owner on round 2 (1 January 2027):** leaning towards **Drawer**, but its button is "huge"; wants the **description and More
  from Drawer with the button from Logo**, plus 4 other variants. **Decided: Price history goes under ⋮**, not on the page.
- **Round 3:** https://claude.ai/artifact/F2BmfZNXVird3g8HCryFkN (copy `docs/designs/round3/index.html`): 1 "Drawer and Logo
  together", 2 "Small drawer", 3 "Only the logo", 4 "Beside the price" (Claude's pick: nothing covers the photo, room for
  Reserve), 5 "Floating logo"; each also as a friend's wish with Reserve; Home as Drawers or Piles. Not picked yet.

### The design book: screen by screen (owner, 1 January 2027)
- **Picked: "Beside the price"** (round 3, number 4) for the page of a wish: photo free, whole name, price left, soft shop
  button (logo, name, arrow) right, 2 lines of description with "More" as a word, Price history under the three dots.
- **Refused:** both Homes of round 3 (Drawers and Piles): they brought a style of their own.
- **How we work now:** one screen at a time, Claude guides and makes concepts for each; screens may differ but must be one
  coherent, on-brand family, made the way professional teams do it. Nothing is built before the whole app is clickable.
- **The book:** https://claude.ai/artifact/VZPKkATSF6vhVfRoke7qXV (slug e74570b5-3d9d-46ed-be62-9726535ab148, copy
  `docs/designs/book/index.html`; update this same page for each next screen). Proposed by Claude, the owner hasn't
  answered yet: the family rules (Fraunces only for the large name on a screen; photos free, nothing on them; corners 36,
  24, 20, panels 32, round buttons; what on the left, who or where on the right; one filled button per screen; warm greys
  with the theme colour only for chosen, new and the +; 20 from the edge), the route and the checks before a screen's tick.
- **Route:** a wish (picked), Home (choosing), a wishlist (yours and a friend's), add a wish and menus, friends, messages,
  shopping, groups and gift exchanges, you/settings/bin/notifications, welcome/empty/offline/pop-ups, clickable app, build.
- **Home, three concepts:** A "One leads" (Claude's pick: nearest date or last opened is large, the rest rows), B "Gallery",
  C "Shelves"; each with and without the tabs. To ask: no tabs (shared lists show who), the list's dots move into the list.
- **Owner's answers (1 January 2027):** (1) a wishlist on Home must show **several wishes**, not one photo ("looks a bit
  like a wish instead of a wishlist"; why they chose the three photos of today). (2) The **full pill and the app's font feel
  "very stocky"**: wants other button styles and **soft, clear, user-friendly fonts**. (3) **Tabs needn't be shown, but the
  functions stay**, and people must easily find how to make a wishlist together. (4) **No rules fixed now**: the choices per
  screen become the rules at the end; until then Claude keeps the screens coherent. (5) **Don't skip any screen** (the book's
  route of 14 steps covers `docs/SCREENS.md`).
- **Home, round 2** (same book; the first one is `docs/designs/book/home-1.html`): today next to 1 "Your three, with air",
  2 "Three in a row", 3 "One leads" (Claude's pick), 4 "Four in a square", 5 "Photos beside the name"; 7 kinds of letters
  (pick: Figtree), 6 kinds of buttons (pick: soft corners). Co-op without tabs, proposed: a row "Make a wishlist together"
  on Home, its own choice under the +, inviting on the wishlist screen, faces on shared lists, "All wishlists" as a filter.
- **Picked for Home (owner, 1 January 2027): "One leads", letters Nunito, buttons slim pill.** **No "Make a wishlist
  together" button on Home**: it is a choice inside New wishlist, with the same words ("the copy is good": "Make a wishlist
  together" / "With friends, family or your partner").
- **"Don't follow my lead without pushing back", above all when Claude knows a better way** (owner, 1 January 2027).
- **The wishlist screen, round 1** (same book; Home's round 2 is `docs/designs/book/home-2.html`), each for an own, a Co-op,
  a friend's and an empty list: 1 "One leads", 2 "Loose photos" (Claude's pick: see several wishes at once; One leads would
  repeat Home's photo), 3 "Calm rows", 4 "One at a time", 5 "By category". Claude's proposals, not answered yet: no share,
  bin and ⋮ on each card (the owner kept them earlier); order, category and view behind one word; "Let friends add wishes
  too" under Share on an own list (new: needs server work to turn it into Co-op); Figtree instead of Nunito (a button
  compares them); a separate test app halfway instead of everything unseen until one big version.
- To settle for "One leads" on Home: the nearest date only when it is close, otherwise the list opened last; maybe pinning.
- **Owner's answers (1 January 2027, second round):** the wishlist = **Loose photos**; letters **Nunito** (final, after seeing
  Figtree); **no "Let friends add wishes too"**: a shared wishlist is made only in the create screen; **the build in one go,
  no test app**; **every step includes its menus, bottom sheets and pop-ups**. Not answered (they asked what was meant):
  whether share, bin and ⋮ under each wish go; now shown side by side.
- **Create screen and menus, round 1** (same book; the wishlist's five versions are `docs/designs/book/wishlist-1.html`).
  New wishlist: 1 "One sheet", 2 "On the page itself" (Claude's pick), 3 "Step by step", 4 "Start with an idea". Menus and
  sheets, ten of them in each style: 1 "Quiet rows", 2 "Quick buttons" (Claude's pick), 3 "Groups". Every menu stays a
  bottom sheet. Still to do in this step: a wishlist's settings, its cover, description, wishes from other lists.
- **One screen or topic per round** (owner, 1 January 2027: "stop shoehorning in multiple screens per question"). The menus'
  style is discussed on its own later; then the owner wants advice on a wish's menu: which options to keep or remove.
- **Picked:** New wishlist = **"One sheet"**. **Share, bin and ⋮ under each wish on a list go**; instead **holding a wish**
  lifts it up with a small menu next to it, like Giftful (their recording: the wish dips, grows, the rest dims, a menu
  unfolds below or above it). This replaces "a hold ticks at once" (2.304, `wish-cards.md`) and, for this menu only, "every
  menu is a bottom sheet". The menu has **"Select"**: then tick boxes on all wishes, and move, copy or delete several.
- **Hold and select, proposed** (the book; the create screen and menus are `docs/designs/book/create-and-menus-1.html`): the
  rest blurs, no box around the wish; hold, slide and let go in one movement; Select on top; while selecting: ✕, "3
  selected", Select all on top, Move / Copy / Delete at the bottom; Undo after moving or deleting (a Co-op list asks).
  Dragging to reorder leaves the hold: "Change the order" under "Newest first". Claude's advice: keep ⋮ on the opened wish
  (a hold can't be seen, TalkBack) plus a hint the first time. To keep: a wish someone reserved can't be moved, only copied.
- **Holding a wish: picked** (owner, 1 January 2027: "I like it. Look good"; copy kept as `docs/designs/book/hold-1.html`).
  The menu says **"Move or copy"**, one sheet with Move | Copy on top. **No ⋮ on the opened wish and no hint** "for now":
  the owner first watches whether their partner finds it. Price history was only under that ⋮, so it needs a place in the
  hold menu's round. **Reordering wishes is parked**: the owner finds today's way suboptimal; comes back with sorting.
- **The Shopping list goes entirely** (owner, same day; `ShoppingScreen.kt`, `ShoppingModel.kt`, `ShoppingList.kt`, the
  side menu and ⋮ rows, their checks): taken out in the one big build, not before.
- **Wishlist settings, proposed** (the book): 1 the create sheet filled in (Claude's pick), 2 a page, 3 on the wishlist
  itself. Keeps name, description, date, who can see it, delete/leave; share, invite, export and "from your other lists"
  move to where you use them; the cover photo becomes "Photo up front" (the big one on Home; own photo still possible).
- **Wishlist settings: version 1** (owner, 1 January 2027; the three versions: `docs/designs/book/settings-1.html`), with:
  title and ⋮ row **"Wishlist settings"** (Claude: "details" sounds like only reading); **"Who can open this wishlist?"** with
  three cards in the sheet itself (Only me / My friends / Anyone with the link; also the words in New wishlist), not "Who can
  see it" ("vague"); **"Change cover photo"** in the middle of the cover ("Photo up front" sounds weird). Claude's proposal
  with it: the cover is three wishes you pick in order, or one photo of your own. Waiting for the owner's yes on the details.
- **Wishlist settings are done** (owner, 1 January 2027; `docs/designs/book/settings-2.html`), with one last change that
  replaces the words above: the heading is **"Who can see this wishlist"**, the choices only "Only me", "My friends",
  "Anyone with the link", **no lines under them** ("to keep it clean"). The cover of up to three wishes stays.
- **Menu style, proposed** (the book): 1 it unfolds where you tap, like holding a wish (Claude's pick; sheets only for what
  you fill in or look at), 2 a loose card at the bottom, 3 round buttons in a sheet. 1 would replace "every menu is a
  bottom sheet" (`docs/STYLE.md`).
- **Menu style: 1, it unfolds where you tap** (owner, 1 January 2027; `docs/designs/book/menus-2.html`): every menu with a few
  words to choose from; a sheet from the bottom only for what you fill in or look at (settings, sharing, choosing a list).
  Replaces "every menu is a bottom sheet" in the big build.
- **A wish's menu, proposed** (the book; today nine rows on your own wish): Select, Edit, Share, Move or copy, **"I got it"**
  (Mark as bought + Mark as received; then "How did you get it?": It was a gift / I bought it → What did you pay?), Delete.
  Together: "Chat about it" in place of "I got it". A friend's: Add to my wishlist, Chat about it, Share. Category and Private
  ("Only I can see this") go to Edit; Price history opens by tapping the price on the wish; Reserve is already a button.
  Asked: a pencil (Edit) next to the heart on the opened wish, which has no way to edit now the ⋮ is gone.
- **A wish's menu is done** (owner, 1 January 2027; `docs/designs/book/wish-menu-1.html`), the proposal above with the owner's
  words: **"Mark as bought or received"** ("I got it" is poor copy), together **no** chat row, a friend's wish **"Ask Noor about
  this"** (the friend's name; owner suggested "Ask about this wish", Claude added the name so you see who gets it), Reserve
  out. In Edit: **"Make this wish private"**, when on the line **"Only you can see it."** The opened wish gets a **pencil**.
- **The heart goes everywhere** (owner, same day: "remove everything related to most wanted or anything that has to do with
  the heart"): on cards, the opened wish, sorting, friends' pages, tips (`MostWanted.kt`, `LoveTip.kt`, `star`), in the one
  big build. What people marked stays saved (the field `star` stays, Rule 1). Parked in `docs/TODO.md` "Parking lot".
- **The top of a wishlist, proposed** (the book): ⋮ = Wishlist settings, Select wishes, Price changes (Delete only in
  settings); the order = Newest first, Lowest price, Highest price, My own order, and "Change the order": all wishes small in
  a grid, drag or tap for "Move to the top / end", Done saves, ✕ doesn't. Asked: friends see your own order (today only on your
  phone; needs server work); the category choice shows only when a wishlist has categories; the switch between views goes.
- **The top of a wishlist is done** (owner, 1 January 2027: "looks fine"; `docs/designs/book/top-1.html`). **Friends see your own
  order** too (needs the server and the friends' page). **The view options go completely**, not only the button; parked in
  `docs/TODO.md`. **Categories stay, and the button to show one ("All") is only there on
  wishlists that use them** (owner, same day). In every menu **a thin line above Delete**; "Mark as bought or received" has its own icon, **a hand
  receiving a gift** (drawn by us), because the gift box is used elsewhere.
- **Sharing is done** (owner, same day: "the card to send"; `docs/designs/book/sharing-1.html`): cover, name, "Sam's wishlist";
  friends' faces to tick, then "Send to Noor"; Copy link and Other apps; Who can see this wishlist. Only me or My friends: one
  question in the sheet before it opens to more people. **Your own link opens your own wishlist on your phone**, in place of
  the warning (owner agrees). Together: the same card, "Invite people", and "On this wishlist" (who's on it).
- **Adding a wish is done** (owner, 2 January 2027; `docs/designs/book/add-1.html`): **one box first** ("Paste a link or type a name",
  Paste, Take photo, Choose photo), then a **small photo** beside the name and price (no boxes), the shop's photos, sizes only
  when the shop has them, "Wishlist: Birthday ›" and **"Make this wish private" directly in view** (not on a wishlist together;
  also in Edit). Can't be read / already on a wishlist: one line at the top; adding still works. The question before
  closing with something typed stays. Friends never see a private wish's photo in a cover.
- **The + on Home is done** (owner, 2 January 2027: "I like 2. The best"; `docs/designs/book/plus-1.html` and the book): the + opens **Add a
  wish at once**; below it a line and New wishlist, **New wishlist group** (the owner's words, not "New group"), New gift
  exchange. **Importing lives in New wishlist** (owner's idea; better than App settings): a line "Wishes from another app ·
  Import". The Import screen gets its own round.
- **Editing a wish is done** (owner, 2 January 2027: "the same as adding, and keep How many"; `docs/designs/book/edit-1.html`): a sheet exactly
  like adding, with Link, Category, **How many** and Make this wish private as short lines, Save. Closing with changes
  asks "Save your changes?" Save / Don't save. Category: choose, New category, Edit (rename, delete).
- **The photo editor is done** (owner, 2 January 2027: "move the photo, and yes both can"; `docs/designs/book/photo-1.html`): one editor for a
  wish, a cover and the profile photo. The photo moves behind a frame; Zoom (two fingers or a slider), Tall / Square / Wide
  (wishes only), Turn, Whole photo, Reset, Done; in the app's own colours. "Lighter or darker", "Text on the photo" and
  "New photo" go.
- **Price history is done** (owner, 2 January 2027; `docs/designs/book/price-history-1.html`): a tap on the price on a wish's page. The price big,
  one sentence ("€50 cheaper than when you added it"), then **the line** to slide over, with prices on the side and dates
  below **only where the price dropped**. No graph when it never changed. "Tell me when it gets cheaper" has two choices:
  **Any drop** and **Target price**. "Checked today"; "Wrong price?". View in shop, All price changes and Close go from it.
- **Cheaper is green everywhere** in the app, never red (owner, same day). Red stays for Delete and errors.
- **Price changes of a whole wishlist is done** (owner, 2 January 2027: "Biggest price drop as an order, remove the separate
  screen"; `docs/designs/book/price-changes-1.html`): "Biggest price drop" under the order button; the Price changes screen and its ⋮ row go.
- **Friends is done** (owner, 2 January 2027: "1 and yes"; `docs/designs/book/friends-1.html`; "Friends and a friend's wishlist" is now three rounds: Friends and adding a friend, a friend's page,
  a friend's wishlist): rows with face, name, "2 new wishes" and their two newest wishes. "Add a friend" beside the title: Send an invite (the link) first, then their code, your own code below (Copy, Make a
  new code). A request on top with Accept / Decline; sent requests with Cancel; "Opened from a link" below. No ⋮: holding a
  friend gives Chat, Report, Block, Unfriend (also on the friend's page). The birthday line goes.
- **A friend's page is done** (owner, 2 January 2027: "Their wishes at once, with the wishlists as buttons";
  `docs/designs/book/friend-page-1.html`): face, name and Chat on one line, their text, your private note only when there is one (written
  behind the ⋮, with Report, Block and Unfriend). Then all their
  wishes at once with their wishlists as buttons above (All first). "New" on new wishes, those come first. One wishlist:
  its wishes straight away, as today. No birthday and no tabs on this page.
- **A friend's wishlist is done** (owner, 2 January 2027: "The person leads, and move reactions to holding a wish";
  `docs/designs/book/friend-list-1.html`): a friend's wishlist opened from a chat or notification lands on **their page with that
  wishlist chosen**; a separate screen only for a link from someone who isn't a friend: the person leads, like a friend's page. On both screens: search, and the order button with Newest first,
  Their own order, Lowest / Highest price, a line, "Hide reserved wishes". ⋮: Share, Remove this wishlist. No longer shared:
  says so, "Ask Sara for a new link", Remove it. No wishes yet: says so.
- **Reactions move to holding a wish**: a row of emojis above its menu; given ones stay as a small emoji on the photo; no "+ React" on cards.
- **Reserving and reactions are done** (owner, 2 January 2027: "The small menu, and yes the reactions are good";
  `docs/designs/book/reserving-1.html`): one tap reserves, "Reserved. Noor won't see it" with Undo. A tap on "Reserved by you" unfolds a
  small menu (I bought it, a line, Unreserve). Unreserve happens at once with Undo, no "Are you sure?". Someone else's "Reserved ⌄": ask if they're still
  buying it (2 days, as today). More than one wanted: "3 wanted" by the price, "How many will you buy?" 1 / 2 / 3, later
  "Change how many". Reactions drawn: 5 emojis and + above the menu of a held wish. "Your reserved gifts" gets its own round.
- **Your reserved gifts is done** (owner, 2 January 2027; `docs/designs/book/reserved-1.html`): it's called **"Reserved gifts"**
  ("Gifts to give" was refused): "4 still to buy · €506.63" (the total only
  when all prices are in one currency), a round tick per gift = I bought it, holding one gives the small menu, a tap opens
  that gift (today the whole wishlist). Per person, with their face. "Now €6.70,
  was €8.91" in green, "Sold out at IKEA". A question on top: "Still buying ...?" Yes / Let someone else. Opened from a row at
  the top of Friends (only with something reserved) instead of behind the profile photo.
- **Messages is done** (owner, 2 January 2027: "The calm list, and yes put all chats there"; `docs/designs/book/messages-1.html`): face, name, last message, time, number of unread; the photo of a
  sent wish behind it; "New chat" beside the title (a sheet with your friends and "Add a friend") instead of the pencil.
  A calm list. **Group chats and Secret Santa are in this list too** (replaces the owner's choice of 3 November 2026: only on
  their own pages; they stay there as well). The encryption line moves into the chat.
- **A chat is done** (owner, 2 January 2027: "That's fine"; `docs/designs/book/chat-1.html`): a sent wish, photo or wishlist is a loose photo without a box; your messages light blue, theirs grey;
  time once per group of messages and "Read" in words instead of ticks; the camera moves into the + (A wish / A whole wishlist /
  Take a photo / Choose a photo), Send only shows when there is something to send. Holding a message: it stays visible, with
  5 emojis, Reply, Copy text and (your own) "Delete for both" ("for everyone" in a group) with Undo instead of a question.
  An invitation has a Join button. ⋮ = their page, Report, Block. Just the chat, no wish pinned on top.
- **One icon, one meaning** (owner, same day: "It shouldn't be a weird mix and match of icons for things that do the same"):
  the full table is in the book ("One icon, one meaning"); `python3 docs/designs/icons.py <page>` checks a mock-up, and the
  big build gets the same check. Changed: choosing or changing a photo = the photo icon, camera only for taking one; wishlist
  group = three people; gift exchange = crossing arrows; bag = a wishlist only, "I bought it" = a cart; settings = sliders;
  Select = tick in a circle (a bare tick = chosen); Move, Import and Change the order each their own; Unfriend, Unreserve and
  Leave no longer a cross or the back arrow. A "New ..." button has a +, a row in the + menu has the thing's own icon.
- **Notifications is done** (owner, 2 January 2027: "Questions first, and the icons are clear"; `docs/designs/book/notifications-1.html`): questions (friend request, invitation, "Still buying?") are answered in the notification
  itself; New / Earlier with the time; price drops together in one line that unfolds; tap opens it, swipe or hold deletes
  with Undo; ⋮ = Notification settings, Delete all (keeps unanswered questions, Undo instead of a question). A blue dot on
  the bell. On the phone itself also buttons (Accept / No thanks, Reply). Questions on top until answered.
- **Wishlist groups is done: person by person** (owner, 2 January 2027; `docs/designs/book/groups-2.html`): each with their
  wishes as loose photos in a row; people who haven't joined yet are shown; "Your connected wishlist: Birthday · Change";
  "New wishlist group" on one sheet (name, friends, your wishlist); joining always asks which wishlist to connect; removing
  someone is in Group settings with Undo (was: only by holding); the group photo stays and is called
  **"Cover photo"** (owner), optional, set like a wishlist's; without one, the faces and wishes show which group it is.
  **No group chat now: parking lot** (owner; it was planned on 3 November 2026 but never built). "All chats in Messages"
  means friends and gift exchanges.
- **Gift exchange: your person first** (owner, 2 January 2027): big face, "You're buying for Jip", **"Ask an anonymous question"**,
  their wishes as loose photos. Gone (owner): themes, countdown, one-way rules. The 7-day reminder stays. Before the draw: people
  with "Joined / Hasn't joined yet", "Who shouldn't buy for each other" (pairs, both ways). Cover photo like everywhere. "Show who
  bought for whom": organiser only, from the exchange date. Home and every push never name who you're buying for. Their page opened
  from the exchange has no open "Chat", only "Ask an anonymous question".
  - **One word for it: you draw a name.** The organiser taps **"Start the draw"** (the server still pairs everyone at once, so it
    never fails); then everyone taps **"Draw a name"** (the gift, confetti) = opens the name they already have.
  - **"Your Secret Santa" and the shuffle icon there go** (owner: "weird"): the row is "Reply to the person buying for you" with
    their last message and the chat icon ("Message the person buying for you" without one). In Messages: "The person buying for you", a "?" face.
- **Reminder to draw a name** (owner asked for it, 2 January 2027; built in the one big build; in the book):
  - **Only the organiser sees who hasn't drawn** ("2 of 5 people have drawn a name", "Only you can see this"). Participants get no
    names and no count; the server already leaves `seen` empty for them (`supabase-exchange.sql`), keep that.
  - **Organiser, 18 days before** (two and a half weeks; at least one person hasn't drawn): push "3 people haven't drawn a name
    yet". A tap opens the exchange with the sheet "Send reminder to Jip and Noor" on top. Ignored: it stays as a card at the top of
    Notifications (Send reminder / Not now). On the exchange page "Send reminder" is there at any time after the draw starts.
  - **The reminder goes only to people who haven't drawn**; the server decides that at the moment of sending, not the phone.
    They get a push "Draw a name for Family Christmas" and one card in Notifications ("Draw a name"); a new reminder replaces
    the card, never a second one. Drawing a name takes the card and the push away. Everyone drawn: the organiser's card goes too,
    and an old push opens "Everyone has drawn a name".
  - Also: starting the draw tells all participants "You can draw a name now"; 7 days before, whoever hasn't drawn reads "You
    haven't drawn a name yet" instead of "Do you have a gift yet?". The organiser is never in their own reminder; their own page shows "Draw a name".
  - At most one reminder a day per exchange (button: "Reminder sent today"), checked on the server. Without the app there is no
    push: that person has "Share link" in the sheet. Offline: "Couldn't send. Check your connection.", nothing is marked as sent.
  - The server sends these (scheduled, like the day-5 reminder in `supabase-together.sql`), not the phone: a sleeping phone may not miss it.
  - **Yes to all** (owner): the draw starts less than 18 days before, or there is no date: the organiser hears it 3 days after the
    start of the draw. The draw not started at 18 days: the organiser gets "You haven't started the draw yet".
- **Shops: everything on one page** (owner, 2 January 2027; `docs/designs/book/shops-1.html`): search, "My shops", "All shops" with
  kinds; replaces the two tabs of 19 December. The page is called "Shops"; "Add a shop" beside the title (web address,
  then the name and logo fill themselves); "Recently opened" appears when you tap the search box; the letter strip shows
  only while scrolling; the "Logos download on Wi-Fi" bar goes (all logos together are under 4 MB; they load by themselves); saving: the
  bookmark in the shop, or hold a shop. Searching: shops that match, then 'Search for "blanket" at' Bol.com, Amazon, Coolblue,
  Wehkamp, Zalando, de Bijenkorf, Google: one tap opens the results there, the row of shops stays on top. In a shop: the product you
  are looking at (photo, name, price) next to "Add wish"; no product recognised: "Add wish" says to open a product first, or "Fill it in myself".
  A shop that doesn't work: faded, "Not working", opens in Chrome.
- **Bought, received and the bin, done** (owner, 2 January 2027): photos by year; the bin as proposed, also putting back a whole
  wishlist; the message to the friend who reserved it stays. **No "Mark as bought or received" button on that page** (owner):
  marking happens where the wish is: holding a wish, and "Bought or received" in the bar when several are selected. Proposal was: "Bought and received" as loose photos by year, All / Bought / Received (Claude's
  pick) or 2 rows by year. "You saved €12.21 by waiting for a lower price." One button "Mark as bought or received" (replaces
  Bought myself + Received as a gift): choose wishes, "It was a gift" / "I bought it myself", then what you paid (today's
  price filled in). Tap a wish: Put back on Birthday, Change what you paid, Delete (to the bin). The bin: photos with "3 days
  left" and a "Put back" button ("Restore" goes: one word everywhere), a deleted wishlist is put back whole in one tap (new: the
  bin must remember which wishlist was deleted), ⋮ = Put everything back / Empty the bin; deleting for good always asks.
  If the wishlist is gone: put back asks which wishlist. "Put back" has its own icon (a turning arrow), not Reply's.
- **Importing wishes, done** (owner, 2 January 2027): version 1, everything selected at the start. Proposal was: 1 "Where are your wishes now?" (GoWish, Giftful, Amazon, Bol.com, Etsy, Pinterest,
  Another website, In my notes), then the steps for that app, Paste, "Find my wishes" (Claude's pick), or 2 paste straight away
  with "How do I find the link?" under it. Then "8 wishes found" as photos, all selected, "Import to" New wishlist or your own;
  "Already on Birthday" is not selected. No wishes found: says why + Try another link / Open the page and import from there /
  Paste my wishes as text. Done: the wishlist itself with a card to share it (reservations elsewhere aren't imported).
- **Your profile, done** (owner, 2 January 2027): version 1, Edit profile in one sheet. **The levels and the Iconic prize go
  entirely** (owner: "Remove the prize feature entirely"): `ValueLevel*`, `Levels*`, `Iconic*`, `YourNumbers.kt`, the ring, pop-up,
  badges and switches, also in `web/` and the server field; what you saved stays on Bought and received. Proposal was: 1 your photo on Home opens your profile straight away: photo, name, About me, "Edit
  profile" (one sheet for all three), Bought and received, Bin, App settings (Claude's pick), or 2 a small menu first. A blue card
  "Save your recovery key" until it's saved, then a row "Recovery key · Saved". The key's page shows the key at once (no Share:
  it says to give it to nobody), "Use the key from my old phone" (asks before replacing), Backup file. Moves to App settings:
  Theme, Blocked people, Delete my profile, the version. Your numbers and the **levels** (Gold … Iconic): asked whether they go.
- **App settings, done** (owner, 2 January 2027: "Most of it on one page, gen z chaos should stay and all of the changes we
  made should be applied in gen z chaos style as well … Keep the other colours"): version 1. **Gen Z chaos stays**, and
  Green and Black too (Claude's reading of "the other colours"; told the owner). Proposal was: 1 most on one page (Claude's pick): Light, dark and colour; Notifications (own page);
  Who can see new wishlists; Currency for new wishes; Blocked people (only when there are any); Share this app, Privacy,
  Licences, Delete my profile, the version; or 2 a short list with a page per row. Asked: Gen Z chaos goes (a second design:
  every screen is built twice, `old/`); Forest (green means cheaper), Black goes too; Blue, Purple, Teal, Pink stay.
  Notifications off on the phone: a card with "Open phone settings"; price checks held back by Android: the same card, "Allow".
  Delete my profile: who takes over shared things, then what is deleted, with "Save a backup file first".
- **Gen Z chaos in the new design, done** (owner, 2 January 2027: "Everything on tilted cards", version 1; owner, same day: "make absolutely sure gen z keeps its own authentic
  design style while creating the new screens"): the new layouts, drawn with today's Gen Z chaos values (`DesignShapes.kt`:
  tilts, 3 dp lines, hard shadows, dots, circles; your colour on buttons; Bungee, Bricolage Grotesque, Caveat). 1 everything
  on tilted cards, as now (Claude's pick); 2 only the photos on cards. A wish without a photo keeps its candy colour. The
  style of 2.366 is saved in `themes/gen-z-chaos-2.366/` (README: how to put it back). Every later screen is shown and built
  in both styles; same layout, its own surfaces. App settings' first version: `docs/designs/book/app-settings-1.html`.
- **The first time, done** (owner, 2 January 2027: version 1, the friend's wishlist before the name, the recovery key at 3 wishes; split from "empty, offline and errors": one topic per round). Now: 4 steps, then the
  notifications and background questions. New: 1 a page with photos ("Get started", "I used this app before" = recovery key,
  Privacy), then only your name (Claude's pick); or 2 both on one page. The wishlist is made for you ("Sam's wishlist"); Home
  shows "Add your first wish" and "Wishes from another app · Import". A friend's link opens the wishlist first, the name after.
  Reserving is explained in the share sheet the first time; the recovery key card comes on Home at 3 wishes ("Not now" leaves it
  in your profile); the phone asks about notifications at the first friend or price alert. The book has a Gen Z chaos button.
- **Empty, offline and errors, done** (owner, 2 January 2027: "A line at the top, and yes that name is okay"; `empty-offline-1.html`). Was proposed: offline: 1 a line "You're
  offline" at the top of every page (Claude's pick; a tap shows what still works), or 2 only when something fails. Own wishes
  and messages are sent later; reserving and changing a shared wishlist need internet. A link added offline is saved as "Wish
  from Lululemon"; name, photo and price are filled in later (new to build). Errors give the real reason: offline, our side,
  no longer shared, an app that's too old. Empty pages: one look (pictures or an icon, a title, one line, a button if useful).
- **Clear words** (owner, same day: "don't call the connected wishlist "wishlist you bring" it's vague and unclear copy. This is the
  enth time I have to correct you on the copy. UX writing is imperative"): the wishlist you pick for a group or gift exchange
  is **"Connected wishlist"** (verb: connect). Rules for every text: (1) name the thing, no figures of speech; (2) a button
  says what happens; (3) one word for one thing (Decline, never also "No thanks"; Take photo / Choose photo); (4) a line is
  clear without the rest of the screen. **The test (owner corrected it again, same day: "Ask secretly", "3 people know who to buy
  for"): would someone who has never seen the app know what it says and what a tap does?** Before showing a mock-up: read every text against these, and run
  `python3 docs/designs/words.py <page>` (refused words) next to `icons.py`. The reviewed list is in the book ("Clearer words").
- **Dates, birthdays and reminders go completely** (owner, same day: "disappear completely. No reminders etc."): a list's
  occasion, the birthday in your profile, friends' birthdays, countdowns and the reminders around them (`Occasion.kt`,
  `OccasionUi.kt`, `Reminders.kt`, `DayMonthPicker.kt`, `web/occasion.js` and who uses them), in the one big build. The last
  opened list leads Home. "What did you get?" came after an occasion: marking as received stays by hand. Data already saved
  isn't deleted from the server. **A gift exchange keeps its own date** (owner).
- **Every mock-up shows today's version next to it** (owner, 1 January 2027: "in mockups always show the current version as
  well"): a real picture of the app as the first phone, labelled "Now". Make them with `bash tests/android-setup.sh`, then
  `gradle testReleaseUnitTest -Pwl.screens --tests '*ScreenshotLight.listTools'` (and `ScreenshotDark`; only the
  ones you need, or it takes long; a screen without a picture: add a test for it and take it out again; pictures in `app/build/outputs/roborazzi/`).
- **Show this list after every finished round, in the chat and the book** (owner, 1 January 2027: a green tick when done
  and what's next, "so I won't lose track"). Keep it up to date here; it replaces the route of 14 steps:
  - ✅ Home
  - ✅ A wishlist
  - ✅ A wish’s page
  - ✅ New wishlist
  - ✅ Holding a wish and selecting several
  - ✅ Wishlist settings
  - ✅ The style of every menu
  - ✅ A wish’s menu: what stays, what goes
  - ✅ A wishlist’s ⋮ menu, sorting and your own order
  - ✅ Sharing a wishlist
  - ✅ Adding a wish
  - ✅ The + menu
  - ✅ Editing a wish
  - ✅ The photo editor
  - ✅ Price history
  - ✅ Price changes of a whole wishlist
  - ✅ Friends and adding a friend
  - ✅ A friend’s page
  - ✅ A friend’s wishlist
  - ✅ Reserving and reactions
  - ✅ Your reserved gifts
  - ✅ Messages
  - ✅ A chat
  - ✅ Notifications
  - ✅ Groups
  - ✅ Gift exchange
  - ✅ Shops and searching them
  - ✅ Bought, received and the bin
  - ✅ Importing wishes
  - ✅ Your profile
  - ✅ App settings
  - ✅ Gen Z chaos in the new design
  - ✅ The first time
  - ✅ Empty, offline and errors
  - ✅ The whole app together (the book: one clickable app)
  - ✅ Building it (`build.md`; version 3.0)
