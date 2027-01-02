package com.wishlist.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextReplacement
import android.content.Context
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import com.wishlist.app.ui.Gifts
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import androidx.compose.ui.semantics.getOrNull
import java.io.File

/**
 * Pictures of the overhaul's screens (package `ui`) in the real app, both styles, light and dark, with a person who
 * has wishlists, friends and a wishlist made together. Pictures in app/build/outputs/roborazzi/new_*.png; only with
 * -Pwl.screens. Product photos come from the folder in WL_PICS when it is set, plain colours otherwise.
 */
abstract class NewAppShots : NavigationBase() {
    protected val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun photo(n: Int): String {
        val made = System.getenv("WL_PICS")?.let { File(it, "$n.png") }?.takeIf { it.exists() }
        val f = File(app.filesDir, "images/p$n.png").apply { parentFile?.mkdirs() }
        if (made != null) made.copyTo(f, true) else {
            val b = android.graphics.Bitmap.createBitmap(300, 360, android.graphics.Bitmap.Config.ARGB_8888)
            b.eraseColor(android.graphics.Color.HSVToColor(floatArrayOf(n * 47f % 360, 0.25f, 0.9f)))
            f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        return android.net.Uri.fromFile(f).toString()
    }

    private val day = 86_400_000L
    private fun w(id: Long, pic: Int, name: String, price: Double?, old: Double?, url: String, cat: String = "") =
        Wish(System.currentTimeMillis() - 90 * day + id * day, url, name, "", photo(pic), price, old, "EUR", cat)

    @Before open fun seed() {
        compose.runOnUiThread {
            Repo.setListName(app, "For the house")
            listOf(
                w(1, 6, "Stoneware mugs, set of two", 34.50, null, "https://www.etsy.com/mugs", "Home"),
                w(2, 2, "Tesori D’Oriente Aromatisch Musk, Spray 100 ml", 6.70, 8.91, "https://www.amazon.nl/musk"),
                w(3, 5, "Reading chair in moss green", 229.0, 279.0, "https://www.ikea.com/chair", "Home"),
                w(4, 7, "Headphones with soft ear cups", 229.0, 249.0, "https://www.bol.com/nl/headphones", "Tech"),
                w(5, 1, "Lightweight Track Jacket Reflective Effect", 168.0, null, "https://www.lululemon.com/jacket", "Clothes"),
                w(6, 3, "Table lamp, opal glass", 49.99, null, "https://www.ikea.com/lamp", "Home")
            ).forEach { Repo.addMine(app, it) }
            val second = Repo.createMine(app, "Birthday", "")
            Repo.copyInto(app, second, Repo.myWishes.take(3))
            Repo.createMine(app, "Wishes for a very long weekend away with friends", "")
            val noor = listOf(FriendList("N1", "Birthday", 4), FriendList("N2", "For the house", 2), FriendList("N3", "Books and games", 1))
            Friends.state = FriendsState("K7M2PQ", listOf(Person("n", "Noor", 0, lists = noor, bio = "Painter, candle collector and always up for an experience rather than a thing"), Person("a", "Alex", 0, lists = listOf(FriendList("A1", "My wishlist", 2))), Person("m", "Mum", 0), Person("j", "Jip", 0)), listOf(Person("k", "Kim", 0)), listOf(Person("t", "Tess", 0)))
            val ws = Repo.myWishes
            FriendCache.loaded = mapOf(
                "N1" to RemoteList("Birthday", emptyList(), ws.take(4).map { it.copy(id = it.id + 1000, qty = if (it.price == 168.0) 3 else 0) }, owner = "Noor"),
                "N2" to RemoteList("For the house", emptyList(), ws.drop(4).map { it.copy(id = it.id + 1000) }, owner = "Noor"), "N3" to RemoteList("Books and games", emptyList(), emptyList(), owner = "Noor"),
                "A1" to RemoteList("My wishlist", emptyList(), ws.drop(1).take(2).map { it.copy(id = it.id + 2000) }, owner = "Alex"),
                "S1" to RemoteList("Sara’s birthday", emptyList(), ws.take(3), owner = "Sara")
            )
            Friends.setNote(app, "n", "Loves tea, no candles. Ring size 54.")
            Repo.addFriend(app, Friend("S1", "Sara’s birthday"))
            FriendCache.loaded.getValue("N1").wishes.take(2).forEach { FriendWatch.reserved(app, "N1", it) }
            FriendWatch.reserved(app, "A1", FriendCache.loaded.getValue("A1").wishes[0])
            for (c in listOf("N1", "A1")) GiverDrops.check(app, c, "", FriendCache.loaded.getValue(c).wishes.map { it.id }.toSet(), FriendCache.loaded.getValue(c).wishes)
            Gifts.groups = null
        }
    }

    protected fun settle(n: Int = 10) = repeat(n) { Thread.sleep(25); compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    protected var style = ""; private var mode = ""
    private fun look(st: String, m: String) { compose.runOnUiThread { Repo.setLook(app, st, m, "blue") }; settle(6) }

    /** One picture of what is on the screen, in the style and mode of this round. [page]: nothing lies over it, so the layout is measured too. */
    protected fun shot(name: String, page: Boolean = false) {
        settle(6)
        val path = "build/outputs/roborazzi/new_${name}_${style}_$mode.png"
        if (page) compose.guard(path)
        captureScreenRoboImage(path)
    }

    /** Walks through [go] once per style and mode, back on Home each time. */
    protected fun rounds(modes: List<Pair<String, String>> = if (System.getenv("WL_ALL") != null) listOf("quiet" to "light", "chaos" to "light", "quiet" to "dark", "chaos" to "dark") else listOf("quiet" to "light", "chaos" to "dark"), go: () -> Unit) {
        compose.mainClock.autoAdvance = false
        settle()
        for ((st, m) in modes) { style = st; mode = m; look(st, m); go() }
    }

    protected fun press(text: String, hold: Boolean = false, n: Int = 0) {
        val said = androidx.compose.ui.test.SemanticsMatcher("its tap is called $text") { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.label == text }
        val node = compose.onAllNodes((hasText(text, substring = true) or hasContentDescription(text, substring = true) or said) and hasClickAction())[n]
        node.assertExists()
        if (hold) node.performTouchInput { longClick(durationMillis = 700) } else node.performClick()
        settle(8)
    }
    /** Opens a row that may lie partly under the tab bar: by what it does, not by where it is. */
    protected fun open(text: String) { compose.onAllNodes(hasText(text, substring = true) and hasClickAction())[0].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); settle(8) }
    protected fun taps(label: String) = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("its tap is called $label") { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.label == label }).fetchSemanticsNodes().isNotEmpty()
    protected fun sees(text: String) = compose.onAllNodes(hasText(text, substring = true) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
    protected fun scrollDown() { compose.onRoot().performTouchInput { swipe(center.copy(y = height * 0.8f), center.copy(y = height * 0.25f), 200) }; settle(8) }
    protected fun back(n: Int = 1) = repeat(n) { phoneBack(); settle(8) }
}

/** Home and an open wishlist. */
class NewListScreenshotTest : NewAppShots() {
    @Test fun list() = rounds {
        shot("home", page = true)
        press("For the house"); shot("list")
        press("Newest first"); shot("order"); back()
        press("More options"); shot("more"); back()
        press("Reading chair", hold = true); shot("hold"); back()
        press("More options"); press("Select wishes"); press("Reading chair"); press("Table lamp"); shot("select"); back()
        back()
    }
}

/** A wish's page, its price history, and adding and changing one. */
class NewWishScreenshotTest : NewAppShots() {
    @Test fun wish() = rounds {
        press("Add"); shot("plus"); back()
        press("For the house"); press("Reading chair"); shot("wish")
        press("Price history"); shot("price"); back()
        press("Edit"); shot("edit"); press("Category"); shot("category"); back(3)
    }
}

/** Sheets of a wishlist. */
class NewSheetsScreenshotTest : NewAppShots() {
    @Test fun sheets() = rounds {
        press("Add"); press("New wishlist"); shot("newlist"); back()
        press("For the house"); press("Share"); shot("share"); back()
        press("More options"); press("Wishlist settings"); shot("settings"); press("Change cover photo"); shot("cover"); back(2)
        press("Reading chair", hold = true); press("Move or copy"); shot("move"); back()
        press("Reading chair", hold = true); press("Share", n = 0); shot("sharewish"); back()
        press("Newest first"); press("Change the order"); shot("arrange"); back(2)
    }
}

/** Friends, a friend's page, adding a friend, reserved gifts. */
class NewFriendsScreenshotTest : NewAppShots() {
    @Test fun friends() = rounds {
        press("Friends"); shot("friends", page = true)
        press("Noor", hold = true); shot("friendhold"); back()
        press("Add a friend"); shot("addfriend"); press("Your code"); shot("mycode"); back()
        press("Noor"); shot("friend"); press("More options"); shot("friendmore"); press("Report"); shot("report"); back()
        press("Table lamp", hold = true); shot("friendwish"); back()
        press("Table lamp"); shot("friendopen"); back()
        back()
        press("Reserved gifts"); shot("gifts"); press("Table lamp", hold = true); shot("gifthold"); back(2)
        repeat(3) { scrollDown() }; press("Sara"); shot("link"); back(2)
    }
}

/** Messages, a chat, Notifications. */
class NewMessagesScreenshotTest : NewAppShots() {
    @Test fun messages() = rounds {
        val now = System.currentTimeMillis()
        fun say(id: Long, mine: Boolean, c: ChatContent, ago: Long, read: Boolean = true) = ChatMessage(id, mine, c, now - ago * 60_000, read)
        fun t(s: String, about: ChatWish? = null, reply: Boolean = false) = ChatContent(true, "text", s, about = about, replyTo = if (reply) 1L else 0L, replyText = if (reply) "Reading chair in moss green" else "", replyBy = if (reply) "n" else "")
        val w = Repo.myWishes.first()
        app.getSharedPreferences("wishlist", 0).edit().putString("pf_id", "me").putString("pf_token", "t").commit()
        Chat.opened["n"] = listOf(
            say(1, false, t("Hi! What would you like for your birthday?"), 1500), say(2, true, t("Let me send you something"), 1498),
            say(3, true, ChatContent(true, "wish", "", w.label, w.price, w.currency, w.image, w.url, code = "N1", wishId = w.id), 1497), say(4, false, t("Love it, reserved!", reply = true), 8), say(5, false, t("Are you coming on Saturday?"), 7),
            say(6, false, ChatContent(true, "group", "G9", "Family"), 6), say(7, true, t("Yes, see you then!"), 2)
        )
        Chat.conversations = listOf(Conversation("n", "Noor", 0, "", true, 2, Chat.opened["n"]!![4]), Conversation("a", "Alex", 0, "", true, 0, Chat.opened["n"]!![2]), Conversation("m", "Mum", 0, "", true, 0, say(9, true, t("Okay!"), 9000)))
        Notifications.clear(app)
        Notifications.add(app, "friend_ok", "p:a", "Alex"); Notifications.add(app, "stock", "m:x", Repo.myWishes[2].label, Repo.myWishes[2].image, Repo.myWishes[2].id, 6.7, read = true, extra = "EUR")
        Repo.myWishes.take(2).forEach { Notifications.priceChanged(app, "m:x", it, (it.price ?: 1.0) * 1.1, it.price ?: 1.0) }
        press("Messages"); shot("messages", page = true); press("New chat"); shot("newchat"); back()
        press("Noor"); shot("chat", page = true); press("More options"); shot("chatmore"); back(); press("Send a wish or photo"); shot("chatplus"); press("A wish"); shot("sendwish"); back()
        press("Love it", hold = true); shot("chathold"); back()
        press("Yes, see you then", hold = true); shot("chatmine"); back(2)
        press("Notifications"); shot("notes"); press("got cheaper"); shot("notesopen"); back()
    }
}

/** Wishlist groups: person by person, their page, the sheets. */
class NewGroupScreenshotTest : NewAppShots() {
    @Test fun group() = rounds {
        app.getSharedPreferences("wishlist", 0).edit().putString("pf_id", "me").putString("pf_token", "t").commit()
        val n1 = FriendCache.loaded.getValue("N1").wishes; val a1 = FriendCache.loaded.getValue("A1").wishes
        Groups.groups = listOf(Group("g1", "LINK", "Family", 0, "me", false, listOf(
            GroupMember("me", "Sam", 0, false, "", false, GroupList("x", "Birthday", 3, "")), GroupMember("n", "Noor", 0, false, "", true, GroupList("N1", "Birthday", 4, n1[0].image)),
            GroupMember("a", "Alex", 0, false, "", true, GroupList("A1", "My wishlist", 2, a1[0].image)), GroupMember("r", "Ravi", 0, true, "", false, null)
        ), setOf("j")))
        settle(); open("Family"); shot("group", page = true)
        press("More options"); shot("groupmore"); press("Group settings"); shot("groupset"); back()
        press("More options"); press("Leave group"); shot("groupleave"); back()
        press("Invite"); shot("groupinvite"); back()
        scrollDown(); press("Choose"); shot("groupchange"); back()
        back(); press("Add"); press("New wishlist group"); shot("newgroup"); press("Connected wishlist"); shot("connect"); back(2)
    }
}

/** A gift exchange: before the draw, drawing a name, your person, everything shown; and the organiser's sheets. */
class NewExchangeScreenshotTest : NewAppShots() {
    private fun x(drawn: Boolean, seen: Boolean, over: Boolean = false): Exchange {
        val n1 = FriendCache.loaded.getValue("N1").wishes
        fun m(id: String, name: String, s: Boolean, to: String) = GxMember(id, name, 0, id == "r", "", true, s, false, to.takeIf { over })
        return Exchange("x1", "LINK", "Family Christmas", "me", "Sam", 25.0, "EUR", java.time.LocalDate.of(java.time.LocalDate.now().year, 12, 24), "plain", "Wrap it up nicely!", 0, drawn, over,
            listOf(m("me", "Sam", seen, "n"), m("n", "Noor", true, "a"), m("a", "Alex", false, "m"), m("m", "Mum", seen, "r"), m("r", "Ravi", false, "me")), if (drawn) emptyList() else listOf("j" to "Jip"), listOf("a" to "n", "n" to "a"), null,
            GxMe(GroupList("x", "Birthday", 3, ""), seen, false, drawn, if (seen) GxGiftee("n", "Noor", 0, false, GroupList("N1", "Birthday", 4, n1[0].image)) else null, 0, 1), false)
    }
    @Test fun exchange() = rounds {
        app.getSharedPreferences("wishlist", 0).edit().putString("pf_id", "me").putString("pf_token", "t").commit()
        Exchanges.list = listOf(x(false, false))
        settle(); open("Family Christmas"); shot("gxbefore", page = true)
        press("Who shouldn’t buy"); shot("gxavoid"); back()
        press("Start the draw"); shot("gxdraw"); back()
        press("More options"); press("Gift exchange settings"); shot("gxset"); press("Choose the date"); shot("gxdate"); back()
        press("More options"); press("Leave gift exchange"); shot("gxleave"); back()
        Exchanges.list = listOf(x(true, false)); settle(); shot("gxready", page = true)
        com.wishlist.app.ui.NamelessTalks.last = mapOf("x1:santa" to GxMsg(1, false, "What size are your socks?", "", false))
        Exchanges.list = listOf(x(true, true)); settle(); shot("gxyours", page = true)
        press("Send reminder"); shot("gxremind"); back()
        press("Noor’s wishes"); shot("gxgiftee"); back()
        scrollDown(); press("people have drawn"); shot("gxpeople"); back()
        Exchanges.list = listOf(x(true, true, true)); settle(); shot("gxover", page = true)
        back(); press("Add"); press("New gift exchange"); shot("newgx"); back()
    }
}

/** Shops: your shops and all shops, searching, adding one, and a shop inside the app. */
class NewShopsScreenshotTest : NewAppShots() {
    @Test fun shops() = rounds {
        listOf("HEMA" to "hema.nl", "bol.com" to "bol.com", "IKEA" to "ikea.com", "Blokker" to "blokkerweg.nl").forEach { (n, h) -> MyShops.add(app, Shop(n, "https://$h/")) }
        ShopCatalog.clearRecent(app); ShopCatalog.opened(app, Shop("IKEA", "https://ikea.com/")); ShopCatalog.opened(app, Shop("HEMA", "https://hema.nl/"))
        press("Shops"); settle(); shot("shops", page = true)
        press("Open HEMA", hold = true); shot("shophold"); back()
        press("Beauty"); shot("shopkind"); press("All")
        press("Search shops or products"); shot("shopsearch")
        compose.onNode(hasSetTextAction()).performTextReplacement("ikea"); settle(); shot("shopfound")
        press("Add a shop with"); shot("shopadd"); compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("www.yest.com/nl"); settle(); shot("shopadd2"); back(); if (sees("Stop without")) { shot("shopask"); press("Stop without") }; repeat(3) { if (!taps("Open HEMA")) back() }
        press("Open HEMA"); shot("shopin"); back(2)
    }
}

/** Bought and received, and the bin with a deleted wishlist in it. */
class NewBinScreenshotTest : NewAppShots() {

    @Test fun bin() = rounds {
        val ids = Repo.myWishes.map { it.id }
        Repo.receive(app, Repo.openMine, setOf(ids[0])); Repo.receive(app, Repo.openMine, setOf(ids[1]), 40.0)
        Repo.trash(app, ids[2])
        val gone = createOwnWishlist(app, "Living together", "", Repo.myWishes.take(2).map { it.copy(id = it.id + 50_000) }); Repo.deleteMine(app, gone)
        press("Your profile"); press("Bought"); shot("bought", page = true)
        press("Options"); shot("boughtone"); back(2)
        press("Bin"); shot("bin", page = true); press("Options"); shot("binone"); back()
        press("More options"); shot("binmore"); press("Empty the bin"); shot("binempty"); back(3)
        ids.take(3).forEach { id -> Repo.myBin.firstOrNull { it.id == id }?.let { Repo.putBackOn(app, it, Repo.openMine) } }
        Repo.goneLists().forEach { g -> Repo.dropFromBin(app, g.wishes.map { it.id }.toSet()) }
    }
}

/** Your profile, the recovery key and App settings. */
class NewProfileScreenshotTest : NewAppShots() {
    @Test fun profile() = rounds {
        FriendAbout.myBio = "Coffee lover, always cold, into Lego"
        press("Your profile"); shot("profile", page = true)
        press("Edit profile"); shot("profedit"); press("a photo"); shot("profphoto"); back(2)
        press("Show my key"); shot("key", page = true); press("Use the key"); shot("keyold"); back(); press("Backup file"); shot("keyfile"); back(2)
        press("App settings"); shot("settings", page = true)
        press("Who can see new"); shot("setwho"); back(); press("Currency"); shot("setcur"); back()
        press("Notifications"); shot("setnotes", page = true); back()
        scrollDown(); shot("settings2"); press("Delete my profile"); shot("setdel"); back(3)
    }
}

/** Importing: where from, the steps, what was found, done. */
class NewImportScreenshotTest : NewAppShots() {
    @Test fun importing() = rounds {
        press("Add"); press("New wishlist"); press("Wishes from another app"); shot("import")
        press("GoWish"); shot("importhow"); press("Find my wishes"); shot("importempty"); back()
        press("In my notes"); compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("Wool blanket\nLego castle €39\nikea.com/table-lamp\nTable lamp"); settle()
        press("Find my wishes"); shot("importcheck"); press("Import to"); shot("importto"); back()
        press("Import 4"); shot("importdone"); back(2)
    }
}

/** The very first start: a phone without a name or wishes. */
class NewStartScreenshotTest : NewAppShots() {
    override fun prepare() {
        super.prepare()
        // The app keeps its lists and name in objects between checks: the second style starts as new too.
        Repo.mineIds.forEach { id -> Repo.mine(app, id).wishes.forEach { Repo.dropFromBin(app, setOf(it.id)) } }
        Shared.lastName = ""; Shared.lists = emptyList(); Friends.state = null
        app.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().putBoolean("asked_background", true).commit()
        ListStore.reset(); WishlistDb.reset(); Repo.load(app)
    }
    override val firstStart get() = true
    override fun seed() {}
    private fun start(vararg looks: Pair<String, String>) = rounds(looks.toList()) {
        shot("hello"); press("Get started"); shot("yourname"); press("Continue"); shot("yournameempty")
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("Sam"); settle(); press("Continue"); shot("startdone", page = true)
    }
    @Test fun calm() = start("quiet" to "light")
    @Test fun chaos() = start("chaos" to "dark")
}
