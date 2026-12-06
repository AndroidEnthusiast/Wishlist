package com.wishlist.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * "Sold out" on the cards (owner, 6 December 2026): Rows and Two per row, Quiet light and dark and Gen Z chaos, one
 * wish sold out next to one that isn't, one private (the eye bottom left, the label bottom right). Pictures in
 * app/build/outputs/roborazzi/soldout_*.png. Only with -Pwl.screens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xxhdpi")
class SoldOutScreenshotTest {
    private val ws = listOf(
        Wish(1, "https://example.com/1", "Wireless headphones", "", "", 89.99, null, "EUR", "", sold = 5L),
        Wish(2, "https://example.com/2", "A cosy wool blanket in moss green", "", "", 129.0, 149.0, "EUR", "", priv = true, sold = 5L),
        Wish(3, "https://example.com/3", "Socks", "", "", 12.5, null, "EUR", "")
    )

    private fun cards(style: String, mode: String) {
        val chaos = style == "chaos"
        captureRoboImage("build/outputs/roborazzi/soldout_rows_${style}_$mode.png") {
            LookTheme(lookFor(style, "blue", mode)) {
                Column(Modifier.fillMaxWidth().lookPage().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ws.forEach { w -> if (chaos) com.wishlist.app.old.RowCard(w) {} else RowCard(w) {} }
                }
            }
        }
        captureRoboImage("build/outputs/roborazzi/soldout_grid_${style}_$mode.png") {
            LookTheme(lookFor(style, "blue", mode)) {
                Row(Modifier.fillMaxWidth().lookPage().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ws.take(2).forEach { w ->
                        Column(Modifier.weight(1f)) { if (chaos) com.wishlist.app.old.CompactCard(w, readOnly = true) {} else CompactCard(w, readOnly = true) {} }
                    }
                }
            }
        }
    }

    @Test fun quietLight() { StillSpinners.on = true; cards("quiet", "light") }
    @Test fun quietDark() { StillSpinners.on = true; cards("quiet", "dark") }
    @Test fun chaosLight() { StillSpinners.on = true; cards("chaos", "light") }
}
