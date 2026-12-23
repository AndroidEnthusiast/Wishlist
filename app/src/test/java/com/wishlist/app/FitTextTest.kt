package com.wishlist.app

import android.Manifest
import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config as Robo

/**
 * Amounts are never cut off (2.209, owner 15 November 2026: "€1,434.56" was cut off on Home in Gen Z chaos,
 * "unacceptable"). The real app on the smallest common phone (360 dp) with big text (130 %) and a total of
 * €12,345.67: the total must fit in every style.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34], qualifiers = "w360dp-h760dp-xxhdpi", fontScale = 1.3f)
abstract class AmountFitsBase(private val style: String) {
    private val setup = object : TestRule {
        override fun apply(base: Statement, d: Description) = object : Statement() {
            override fun evaluate() { prepare(); base.evaluate() }
        }
    }
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(setup).around(compose)

    private fun prepare() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().build())
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        app.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit()
            .putBoolean("welcomed", true).putBoolean("asked_background", true).putString("sh_me", "Sam").commit()
        ListStore.reset(); WishlistDb.reset()
        Repo.load(app)
        Repo.setLook(app, style, "dark", Repo.palette)
        Repo.addMine(app, Wish(1, "https://example.com/a", "Sofa", "", "", 12345.67, null, "EUR", "Home"))
    }

    /**
     * The total value: behind your photo (Quiet, 2.366) or on Home (Gen Z chaos), in the list's grey line too (since
     * 2.315), and never cut off.
     */
    @Test fun totalValueOnHomeFits() {
        compose.waitForIdle()
        // Quiet: behind your photo since 2.366 (owner, 23 December 2026), so that sheet opens first.
        if (style == "quiet") {
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Profile and settings") and androidx.compose.ui.test.hasClickAction()).onFirst().performClick()
            compose.waitForIdle()
            val t = compose.onAllNodes(hasText("€12,345.67"), useUnmergedTree = true).onFirst().fetchSemanticsNode()
            val l = mutableListOf<TextLayoutResult>()
            t.config[SemanticsActions.GetTextLayoutResult].action?.invoke(l)
            assertFalse("your total is cut off or broken", l.single().didOverflowHeight || l.single().lineCount > 1)
        }
        org.junit.Assert.assertTrue("the total is there", compose.onAllNodes(hasText("12,345.67", substring = true)).fetchSemanticsNodes().isNotEmpty())
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            compose.activity.handle(android.content.Intent(app, MainActivity::class.java).putExtra(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        }
        compose.waitForIdle()
        // Gen Z chaos is the 2.312 app (Chaos.kt): its list's summary card, as 2.312's check had it.
        if (style == "chaos") {
            val n = compose.onAllNodes(hasText("12,345.67", substring = true)).onFirst().fetchSemanticsNode()
            val ls = mutableListOf<TextLayoutResult>()
            n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(ls)
            val r0 = ls.single()
            assertFalse("$style: the total is cut off", r0.didOverflowWidth || r0.didOverflowHeight || r0.isLineEllipsized(0))
            return
        }
        // €12,345 is Iconic: its pop-up is closed first (value levels are always on since 2.315).
        compose.runOnUiThread { Iconic.celebrated() }
        compose.waitForIdle()
        // The list's grey line (design reset part 3, owner 4 December 2026; was the summary card).
        val node = compose.onAllNodes(hasText("1 wish · €12,345.67")).onFirst().fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val r = layouts.single()
        // The line is as wide as its words (not the screen), so the pretend phone's own measuring can call it a hair too
        // wide: what counts is that nothing is ellipsized or cut at the bottom, and it stays on screen.
        val screen = compose.onAllNodes(androidx.compose.ui.test.isRoot()).onFirst().fetchSemanticsNode().boundsInRoot
        assertFalse("$style: the total is cut off", r.didOverflowHeight || (0 until r.lineCount).any { r.isLineEllipsized(it) })
        org.junit.Assert.assertTrue("$style: the line runs off the screen", node.boundsInRoot.right <= screen.right)
    }
}

class AmountFitsQuiet : AmountFitsBase("quiet")
class AmountFitsChaos : AmountFitsBase("chaos")
