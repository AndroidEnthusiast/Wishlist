package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * Adding a friend by their code (split out of FriendsUi.kt in the rebuild, owner 19 November 2026; MAP "How a screen is built"): the dialog and the code
 * typed into six boxes.
 */

/** The code in what was typed or pasted: "ABC-123" anywhere in a text first, otherwise its first 6 letters and digits. */
fun codeFrom(text: String): String {
    Regex("([A-Za-z0-9]{3})-([A-Za-z0-9]{3})").find(text)?.let { return (it.groupValues[1] + it.groupValues[2]).uppercase() }
    return text.filter { it.isLetterOrDigit() && it.code < 128 }.uppercase().take(6)
}
