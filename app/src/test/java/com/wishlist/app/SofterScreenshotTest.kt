package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * "A softer app" (owner, 23 December 2026; docs/decisions/design-reset.md): Home, Friends with requests, with friends
 * and with nobody, offline, and your numbers behind your photo, in light, dark and with large text, checked by the
 * layout inspector. Pictures in app/build/outputs/roborazzi/soft_*.png; only with -Pwl.screens.
 */
class SofterScreenshotTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun settle() = repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private fun each(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        StillSpinners.on = true
        for (m in listOf("light", "dark", "big")) {
            compose.runOnUiThread { compose.activity.setContent {} }
            settle()
            compose.runOnUiThread { compose.activity.setContent {
                val d = androidx.compose.ui.platform.LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, if (m == "big") 1.3f else d.fontScale)
                ) { LookTheme(lookFor("quiet", "blue", if (m == "big") "light" else m)) { content() } }
            } }
            settle()
            val path = "build/outputs/roborazzi/soft_${name}_$m.png"
            compose.guard(path); captureScreenRoboImage(path)
        }
    }

    private fun friends(name: String, answer: String?) {
        Cloud.pretendServer = { fn, _ -> if (answer == null) throw java.io.IOException("offline") else if (fn == "wl_fr_state") answer else "[]" }
        compose.runOnUiThread { Friends.load(app); Friends.state = answer?.let { Friends.parse(it) } }
        each(name) { FriendsHome(SnackbarHostState(), {}, {}) }
        Cloud.pretendServer = null
        compose.runOnUiThread { Friends.state = null }
    }

    private val two = """{"id":"a","name":"Noor","lists":[{"code":"L1","name":"Birthday","count":3}]},{"id":"b","name":"Magdalena Alexandra van der Berg-Huisman","lists":[]}"""

    @Test fun friendsAndRequests() = friends("friends_requests", """{"code":"ABCD1234","friends":[$two],"incoming":[{"id":"c","name":"Ben"}],"outgoing":[{"id":"d","name":"Cleo"}]}""")
    @Test fun friendsOnly() = friends("friends", """{"code":"ABCD1234","friends":[$two],"incoming":[],"outgoing":[]}""")
    @Test fun nobodyYet() = friends("friends_nobody", """{"code":"ABCD1234","friends":[],"incoming":[],"outgoing":[]}""")
    @Test fun offline() = friends("friends_offline", null)

    @Test fun home() {
        // Another check's wish may still be there: a cover with a wish next to an empty list.
        compose.runOnUiThread { Repo.addMine(app, Wish(63, "https://example.com/3", "Lamp", "", "", 40.0, null, "EUR", "")); val open = Repo.openMine; Repo.createMine(app, "Kitchen", ""); Repo.openMine(app, open) }
        compose.mainClock.autoAdvance = false
        val was = Triple(Repo.design, Repo.theme, Repo.palette)
        for (m in listOf("light", "dark")) {
            compose.runOnUiThread { Repo.setLook(app, "quiet", m, "blue") }
            settle()
            val path = "build/outputs/roborazzi/soft_home_$m.png"
            compose.guard(path); captureScreenRoboImage(path)
        }
        compose.runOnUiThread { Repo.setLook(app, was.first, was.second, was.third) }
    }

    @Test fun behindYourPhoto() {
        compose.runOnUiThread {
            Repo.addMine(app, Wish(61, "https://example.com/1", "Coat", "", "", 762.0, null, "EUR", ""))
            Repo.addMine(app, Wish(62, "https://example.com/2", "Perfume", "", "", 39.95, 104.95, "EUR", ""))
            Repo.receive(app, Repo.openMine, setOf(62L), 39.95)
        }
        each("you") { AccountSheet({}, {}, {}, {}, {}, {}) }
    }
}
