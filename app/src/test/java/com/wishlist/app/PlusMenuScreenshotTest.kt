package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.junit.Test

/**
 * The Paste button in Add a wish, the + sheet (owner, 23 December 2026, mock-up A2 "Outlined"; PlusMenu.kt) and "Saved €65.00. Moved to Bought &
 * received" with Undo, in light, dark and with large text, checked by the layout inspector. Pictures in
 * app/build/outputs/roborazzi/plus2_*.png; only with -Pwl.screens.
 */
class PlusMenuScreenshotTest : NavigationBase() {
    private fun each(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        for (m in listOf("light", "dark", "big")) {
            compose.runOnUiThread { compose.activity.setContent {} }
            repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            compose.runOnUiThread { compose.activity.setContent {
                val d = androidx.compose.ui.platform.LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, if (m == "big") 1.3f else d.fontScale)
                ) { LookTheme(lookFor("quiet", "blue", if (m == "big") "light" else m)) { content() } }
            } }
            repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            val path = "build/outputs/roborazzi/plus2_${name}_$m.png"
            compose.guard(path); captureScreenRoboImage(path)
        }
    }

    @Test fun plusSheet() = each("menu") { FormSheetHost(onClose = {}, menu = true) { PlusMenuPage({}, {}, {}) } }

    @Test fun pasteButton() = each("paste") {
        FormSheetHost(onClose = {}) { WishFormPage(null, "", true, null, null, false, "", null, null, null, null, onBack = {}) }
    }

    @Test fun savedMessage() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val snack = SnackbarHostState()
        val job = MainScope().launch { while (true) snack.showToast(movedWords(1, "€65.00"), "Undo") }
        compose.runOnUiThread { Repo.addMine(app, Wish(44, "https://example.com/p", "Perfume", "", "", 39.95, 104.95, "EUR", "")); Repo.receive(app, Repo.openMine, setOf(44L), 39.95) }
        each("saved") {
            androidx.compose.runtime.CompositionLocalProvider(LocalAppSnack provides snack) { ReceivedScreen {} }
        }
        job.cancel()
    }
}
