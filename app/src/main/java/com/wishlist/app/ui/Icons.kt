package com.wishlist.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** One drawing of the app's own icons (our own line drawings, CLAUDE.md Rule 7), 24 by 24, in a thin and a bold line. */
class Glyph(private val name: String, private val d: String, private val thin: Float = 1.8f, private val bold: Float = 2.3f) {
    private fun make(w: Float, fill: Boolean) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        addPathNodes(d), fill = if (fill) SolidColor(Color.Black) else null, stroke = SolidColor(Color.Black), strokeLineWidth = w,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ).build()
    val line: ImageVector by lazy { make(thin, false) }
    val heavy: ImageVector by lazy { make(bold, false) }
    /** Filled in: the chosen tab and a kept shop. */
    val filled: ImageVector by lazy { make(thin, true) }
}

/** One icon, one meaning (owner, 1 January 2027; the list is in docs/designs/icons.py). */
object Icons {
    val offline = Glyph("offline", "M7.5 18H17a4 4 0 0 0 .6-7.95A6 6 0 0 0 6.3 9.3 4.4 4.4 0 0 0 7.5 18zM4 4l16 16")
    val warn = Glyph("warn", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7.5v5.5M12 16.3v.2")
    val update = Glyph("update", "M12 4v11M7.5 10.5L12 15l4.5-4.5M5 20h14")
    val sun = Glyph("sun", "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4")
    val coin = Glyph("coin", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17zM15 9a3.6 3.6 0 1 0 0 6M8 11h4.5M8 13.2h4")
    val info = Glyph("info", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17zM12 11v5M12 8h.01")
    val person = Glyph("person", "M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4.5 20c.6-3.6 3.6-5.5 7.5-5.5s6.9 1.9 7.5 5.5")
    val key = Glyph("key", "M8 11.5a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM10.9 12.7L19.5 4M15.5 8l3 3")
    val undo = Glyph("undo", "M8.5 4.5L4 9l4.5 4.5M4 9h10.5a5.25 5.25 0 0 1 0 10.5H8")
    val bookmark = Glyph("bookmark", "M7 4h10a1 1 0 0 1 1 1v15l-6-4.5L6 20V5a1 1 0 0 1 1-1z")
    val forward = Glyph("forward", "M4.5 12h14.5M13.5 6.5L19 12l-5.5 5.5")
    val settings = Glyph("settings", "M4 7h9M17 7h3M4 12h3M11 12h9M4 17h9M17 17h3M13 7a2 2 0 1 0 4 0 2 2 0 0 0-4 0M7 12a2 2 0 1 0 4 0 2 2 0 0 0-4 0M13 17a2 2 0 1 0 4 0 2 2 0 0 0-4 0")
    val cart = Glyph("cart", "M3 4.5h2.5l2 10.5h9.5l2-7.5H6.2M9 19.5h.01M16 19.5h.01")
    val select = Glyph("select", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17M8.3 12.2l2.6 2.6 4.9-5.2")
    val importing = Glyph("importing", "M12 4v10.5M7.5 10.5L12 15l4.5-4.5M4.5 16v2.5a1.5 1.5 0 0 0 1.5 1.5h12a1.5 1.5 0 0 0 1.5-1.5V16")
    val order = Glyph("order", "M8 19.5V5M4.5 8.5L8 5l3.5 3.5M16 4.5V19M12.5 15.5L16 19l3.5-3.5")
    val leave = Glyph("leave", "M13 4.5H6.5A1.5 1.5 0 0 0 5 6v12a1.5 1.5 0 0 0 1.5 1.5H13M10 12h10M16.5 8.5L20 12l-3.5 3.5")
    val unfriend = Glyph("unfriend", "M10 11.5a3.7 3.7 0 1 0 0-7.4 3.7 3.7 0 0 0 0 7.4M3.5 19.5c.5-3.5 3-5.3 6.5-5.3s6 1.8 6.5 5.3M16 10.5h5")
    val minus = Glyph("minus", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17M8.3 12h7.4")
    val send = Glyph("send", "M4 11.5L20 4l-6.5 16-3-6.5z")
    val reply = Glyph("reply", "M9 7L4.5 11.5 9 16M4.5 11.5H14a5.5 5.5 0 0 1 5.5 5.5v1.5")
    val flag = Glyph("flag", "M5.5 21V4h12l-2.5 4.5L17.5 13h-12")
    val block = Glyph("block", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17M6 6l12 12")
    val turn = Glyph("turn", "M19.5 12a7.5 7.5 0 1 1-2.3-5.4M19.5 3.5v4.2h-4.2")
    val whole = Glyph("whole", "M4 5.5h16v13H4zM8 9h8v6H8z")
    val close = Glyph("close", "M6 6l12 12M18 6L6 18")
    val swap = Glyph("swap", "M3.5 7h3.2c4.8 0 5.8 10 10.6 10h3.2M3.5 17h3.2c1.8 0 3-1.4 4-3.2M13.3 10.2c1-1.8 2.2-3.2 4-3.2h3.2M18 4.5L20.5 7 18 9.5M18 14.5l2.5 2.5-2.5 2.5")
    val camera = Glyph("camera", "M4 8h3.5l1.5-2.5h6L16.5 8H20a1 1 0 0 1 1 1v9.5a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1zM12 10a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7")
    val received = Glyph("received", "M7.5 6h11v6h-11zM13 6V12M13 6L9.8 2.5M13 6l3.2-3.5M2 16.3h3l2.8-1.3h4.4a1.6 1.6 0 0 1 0 3.2H9.5M13.8 17.6l5.2-2.4a1.5 1.5 0 0 1 1.5 2.6l-5.8 3.5a3 3 0 0 1-1.5.4H8.2L5 20.5H2", thin = 1.6f)
    val link = Glyph("link", "M10 14a4 4 0 0 0 5.7 0l3.1-3.1a4 4 0 0 0-5.7-5.7L12 6.3M14 10a4 4 0 0 0-5.7 0l-3.1 3.1a4 4 0 0 0 5.7 5.7L12 17.7")
    val down = Glyph("down", "M6 9l6 6 6-6")
    val up = Glyph("up", "M6 15l6-6 6 6")
    val back = Glyph("back", "M15 5l-7 7 7 7")
    val next = Glyph("next", "M9 5l7 7-7 7")
    val calendar = Glyph("calendar", "M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1zM4 10.5h16M8 3.5v4M16 3.5v4")
    val photo = Glyph("photo", "M5 4.5h14a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-13a1 1 0 0 1 1-1zM4 16l4.5-4.5 4 4 2.5-2.5 5 5M15.5 8.5h.01")
    val more = Glyph("more", "M5.5 12h.01M12 12h.01M18.5 12h.01", thin = 3.6f, bold = 4f)
    val bell = Glyph("bell", "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 21h4")
    val open = Glyph("open", "M7 17L17 7M9 7h8v8")
    val share = Glyph("share", "M12 15V4M8 8l4-4 4 4M5 13v6h14v-6")
    val home = Glyph("home", "M4 11l8-7 8 7v9h-5v-6H9v6H4z")
    val chat = Glyph("chat", "M4 5h16v11H10l-4 4v-4H4z")
    val plus = Glyph("plus", "M12 5v14M5 12h14")
    val shop = Glyph("shop", "M4 9l2-5h12l2 5M5 9v11h14V9M4 9h16M10 20v-6h4v6")
    val people = Glyph("people", "M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM3 20c0-4 2.5-6 6-6s6 2 6 6M16 4.5a3.5 3.5 0 0 1 0 6M18 14.5c2 .8 3 2.7 3 5.5")
    val edit = Glyph("edit", "M5 19l1-4L16 5l3 3L9 18z")
    val bag = Glyph("bag", "M5 8h14l1 12H4zM9 8a3 3 0 0 1 6 0")
    val move = Glyph("move", "M4 8h13M14 5l3 3-3 3M20 16H7M10 13l-3 3 3 3")
    val eye = Glyph("eye", "M3 12s3-6 9-6 9 6 9 6-3 6-9 6-9-6-9-6zM12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z")
    val bin = Glyph("bin", "M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13")
    val group = Glyph("group", "M12 11a2.8 2.8 0 1 0 0-5.6 2.8 2.8 0 0 0 0 5.6M7 18.5c.3-3 2.2-4.7 5-4.7s4.7 1.7 5 4.7M5.2 11.8a2 2 0 1 0 0-4 2 2 0 0 0 0 4M18.8 11.8a2 2 0 1 0 0-4 2 2 0 0 0 0 4M2.3 17.3c.1-1.9 1.1-3.1 2.7-3.2M21.7 17.3c-.1-1.9-1.1-3.1-2.7-3.2")
    val gift = Glyph("gift", "M4 10h16v4H4zM6 14v7h12v-7M12 10v11M12 10C8 10 7 8 8 6.5s4 0 4 3.5c0-3.5 3-5 4-3.5s0 3.5-4 3.5")
    val copy = Glyph("copy", "M9 9h11v11H9zM5 15H4V4h11v1")
    val category = Glyph("category", "M4 4h8l8 8-8 8-8-8zM8 8h.01")
    val search = Glyph("search", "M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14zM16 16l4 4")
    val check = Glyph("check", "M5 12l5 5 9-10")
    val lock = Glyph("lock", "M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3")
    val history = Glyph("history", "M4 7h6v5h5v5h5")
    val description = Glyph("description", "M5 7h14M5 12h14M5 17h9")
}
