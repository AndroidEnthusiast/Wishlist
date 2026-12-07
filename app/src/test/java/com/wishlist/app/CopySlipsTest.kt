package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Two text slips found on 22 November 2026 ("Invite Friends", "No Friends yet. Add Friends on the Friends tab…"),
 * fixed with friends in lowercase in 2.338 and kept so here: "friends" is only capitalised as the Friends tab.
 */
class CopySlipsTest {
    private val all = File("src/main/java/com/wishlist/app").walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }
        .joinToString("\n") { it.readText() }

    @Test fun friendsInLowercase() {
        assertFalse(all.contains("tr(\"Invite Friends"))
        assertFalse(all.contains("No Friends yet"))
        assertFalse(all.contains("Add Friends on"))
        assertTrue(all.contains("tr(\"No friends yet. Add friends on the Friends tab, or share the invite link.\")"))
    }
}
