package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * Add a wish and Edit wish (design reset part 7, owner 4 December 2026; docs/decisions/design-reset.md "Part 7"): the
 * prototype's sheet; since 16 December 2026 (owner, after Giftful's form; docs/decisions/shopping.md "Add a wish, the
 * new form") with labels above the boxes: "Link or name" (not when the link came with the form), the photo row, Name,
 * Price | Save to, size chips, Private, (Edit: category and how many) and the button. Used inside the + sheet (PlusSheet.kt), for
 * Edit and for Screenshot to wish ([WishDialog]); what it holds and does is WishFormState (WishFormModel.kt), its parts
 * are in AddWishParts.kt.
 */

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
