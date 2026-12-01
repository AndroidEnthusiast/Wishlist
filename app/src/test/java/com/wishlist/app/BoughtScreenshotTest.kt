package com.wishlist.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * "Mark as bought" (owner, 1 December 2026) for a person to look at before release: the piggy bank frame by frame on
 * the smallest phone width (its dialog's text slot is about 264 dp there), and the wish sheet's three cards on your own
 * list and a Co-op list, in both styles, light and dark. Pictures in app/build/outputs/roborazzi/bought_*.png; only
 * with -Pwl.screens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class BoughtScreenshotTest {
    private val perfume = Wish(31, "https://shop.example/p", "Armani Beauty MY WAY - Eau de parfum", "", "", 39.95, 104.95, "EUR", "")

    @Test fun piggyFrameByFrame() {
        for (st in listOf("quiet", "chaos")) for (m in listOf("light", "dark"))
        captureRoboImage("build/outputs/roborazzi/bought_piggy_${st}_$m.png") {
            LookTheme(lookFor(st, "blue", m)) {
                Column(Modifier.fillMaxWidth().lookPage().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (t in listOf(0, 300, 650, 950, 1200, PIGGY_MS)) {
                        Text("$t ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
                        Column(Modifier.width(264.dp)) { PiggyScene(perfume, 104.95, 39.95, 65.0, frozenAt = t) }
                    }
                }
            }
        }
    }

    @Test fun theSheetHasOneShape() {
        val own = sheetGroups(wishSheetRows(perfume, WishActions(onEdit = {}, onMove = {}, own = true, onHistory = {})))
        val coop = sheetGroups(wishSheetRows(perfume, WishActions(reserve = Reserving(null) {}, onEdit = {}, onMove = {}, shareAsIdea = true, chatAbout = {})))
        val names = mapOf(
            "bought" to "Mark as bought", "received" to "Mark as received", "reserve" to "Reserve", "edit" to "Edit", "share" to "Share",
            "move" to "Move or copy…", "private" to "Private", "history" to "Price history", "addmine" to "Add to my wishlist", "chat" to "Chat about this wish"
        )
        for (st in listOf("quiet", "chaos")) for (m in listOf("light", "dark"))
        captureRoboImage("build/outputs/roborazzi/bought_sheet_${st}_$m.png") {
            LookTheme(lookFor(st, "blue", m)) {
                Column(Modifier.fillMaxWidth().lookPage().padding(vertical = 16.dp)) {
                    for (groups in listOf(own, coop)) {
                        for (g in groups) SheetGroup(g.map { r -> { SheetRow({ Icon(AppIcons.Edit, null) }, names.getValue(r), {}, checked = if (r == "private") false else null) } })
                        Text(" ", Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}
