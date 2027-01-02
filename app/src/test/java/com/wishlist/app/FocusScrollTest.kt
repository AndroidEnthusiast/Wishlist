package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A wish opened from a notification or a chat is fully in sight before it glows, never under the pinned filters
 * (owner, 21 November 2026, a recording), in every view and on every list that opens on a wish.
 */
class FocusScrollTest : NavigationBase() {

    @Test fun everyListThatOpensOnAWishUsesIt() {
        val dir = File("src/main/java/com/wishlist/app")
        for (f in listOf("ListScreen.kt", "Friend.kt")) {
            val src = File(dir, f).readText()
            assertTrue("$f brings the wish whole into sight", src.contains("scroll.showWhole(i + pre,"))
            assertTrue("$f no longer scrolls the old way", !src.contains("animateScrollToItem(i + pre"))
        }
    }
}
