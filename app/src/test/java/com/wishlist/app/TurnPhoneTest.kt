package com.wishlist.app

import android.content.ComponentName
import android.content.pm.ActivityInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment

/**
 * Never lose your place (owner, 4 December 2026, after the competitor reviews: turning the phone threw people back to
 * the start). Turning the phone, a folding phone opening, a keyboard and switching dark mode no longer restart the app's
 * screen (AndroidManifest.xml, android:configChanges): an open list keeps its search, category and ticked wishes, a
 * half-typed wish stays, and a link shared into the app isn't handled a second time.
 */
class TurnPhoneTest : NavigationBase() {
    @Test fun theManifestKeepsTheScreen() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val info = app.packageManager.getActivityInfo(ComponentName(app, MainActivity::class.java), 0)
        listOf(
            ActivityInfo.CONFIG_ORIENTATION to "orientation", ActivityInfo.CONFIG_SCREEN_SIZE to "screenSize",
            ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE to "smallestScreenSize", ActivityInfo.CONFIG_SCREEN_LAYOUT to "screenLayout",
            ActivityInfo.CONFIG_KEYBOARD_HIDDEN to "keyboardHidden", ActivityInfo.CONFIG_UI_MODE to "uiMode"
        ).forEach { (bit, name) -> assertTrue("configChanges needs $name", info.configChanges and bit != 0) }
    }

    @Test fun turningThePhoneKeepsTheOpenTab() {
        tap("My shops"); tabOn("My shops")
        val before = compose.activity
        RuntimeEnvironment.setQualifiers("+land")
        compose.waitForIdle()
        assertSame("the screen wasn't restarted", before, compose.activity)
        tabOn("My shops")
    }
}
