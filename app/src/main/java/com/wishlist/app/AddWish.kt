package com.wishlist.app

/* What Paste does in "Link or name" (ui/WishForm.kt). */

/** What was copied in another app, as text; null when nothing was. Read only when Paste is tapped. */
internal fun copiedText(ctx: android.content.Context): String? = try {
    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val c = cm.primaryClip
    if (c != null && c.itemCount > 0) c.getItemAt(0).coerceToText(ctx)?.toString()?.takeIf { it.isNotBlank() } else null
} catch (e: SecurityException) { null }

/** The longest name that Paste fills in from copied text. */
private const val PASTED_NAME = 200

/** What Paste puts in "Link or name": the product link in the copied text, else the text on one line as the name. */
internal fun pasteInto(copied: String?): String? {
    val t = copied?.trim().orEmpty()
    if (t.isEmpty()) return null
    Regex("https?://\\S+").find(t)?.value?.let { cleanUrl(it) }?.let { return it }
    return t.replace(Regex("\\s+"), " ").take(PASTED_NAME)
}

/** The link in what was typed or pasted into "Link or name", also without https://; null when it is a name. */
internal fun linkIn(t: String): String? =
    if (looksLikeLink(t)) t else if (Regex("^(www\\.)?[\\w-]+(\\.[\\w-]+)+/\\S*$").matches(t)) "https://$t" else null
