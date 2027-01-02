package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/** Putting things back (RepoBack.kt), and your own order as friends get it. */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class RestoreListTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun w(id: Long) = Wish(id, "https://shop.example/$id", "Wish $id", "", "", 10.0, null, "EUR", "")

    private fun wishesOf(id: String) = Repo.allMine(c).first { it.id == id }.wishes

    @Before fun aNewPhone() {
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit()
        ListStore.reset(); WishlistDb.reset(); c.deleteDatabase("wishlist.db")
        Repo::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(Repo, false)
        Repo.load(c)
    }

    @Test fun aDeletedWishlistComesBackWhole() {
        val id = createOwnWishlist(c, "Camping", "For June", emptyList())
        Repo.updateMine(c, id) { listOf(w(11), w(12)) }
        assertTrue(Repo.deleteMine(c, id))
        Repo.keepAbout(c, id, "For June")
        val g = Repo.goneLists().single()
        assertEquals("Camping", g.name)
        assertEquals(setOf(11L, 12L), g.wishes.map { it.id }.toSet())
        val back = Repo.restoreList(c, g)
        assertTrue(back in Repo.mineIds)
        assertEquals("Camping", Repo.mineName(back))
        assertEquals(setOf(11L, 12L), wishesOf(back).map { it.id }.toSet())
        assertTrue("nothing stays behind in the bin", Repo.myBin.isEmpty() && Repo.goneLists().isEmpty())
        assertTrue(wishesOf(back).all { it.bin == 0L })
    }

    @Test fun aWishGoesBackAndUndoPutsItWhereItWas() {
        val id = Repo.mineIds.first()
        val got = w(21).copy(recv = 5L, got = true, paid = 8.0)
        OwnBin.myBin = listOf(got)
        Repo.putBackOn(c, got, id)
        val now = wishesOf(id).single { it.id == 21L }
        assertTrue(now.recv == 0L && !now.got && now.paid == null)
        assertTrue(Repo.myBin.isEmpty())
        Repo.putBackOn(c, got, id)
        assertEquals("never twice", 1, wishesOf(id).count { it.id == 21L })
        Repo.backInBin(c, got, id)
        assertEquals(got, Repo.myBin.single())
        assertTrue(wishesOf(id).none { it.id == 21L })
    }

    @Test fun friendsGetYourOwnOrder() {
        val items = listOf(1L, 2L, 3L).joinToString(",") { wishToJson(w(it)).toString() }
        val l = Cloud.parseRemote(JSONObject("""{"name":"L","items":[{"kind":"about","about":"","ord":[3,1,2]},$items]}"""))
        assertTrue(l.ordered)
        assertEquals(listOf(3L, 1L, 2L), l.wishes.map { it.id })
        assertTrue("no order made: as before", !Cloud.parseRemote(JSONObject("""{"name":"L","items":[$items]}""")).ordered)
    }
}
