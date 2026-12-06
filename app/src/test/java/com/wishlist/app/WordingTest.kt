package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The wording the owner chose in the deep dive of 6 December 2026 (docs/decisions/experience-review.md, last
 * section). Gen Z chaos (old/) is frozen as 2.312, so only the Quiet app's files are checked.
 */
class WordingTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private val texts: Map<String, List<String>> by lazy {
        dir.listFiles()!!.filter { it.name.endsWith(".kt") }.associate { f ->
            f.name to Regex("tr\\(\"([^\"]*)\"").findAll(f.readText()).map { it.groupValues[1] }.toList()
        }
    }
    private fun all() = texts.flatMap { (f, l) -> l.map { f to it } }

    @Test fun noTechnicalWords() {
        // No "Supabase", "this build" or "the app's server": one friendly line instead (notYet in NotYet.kt).
        val bad = all().filter { (_, t) -> Regex("Supabase|this build|app’s server|\\.sql").containsMatchIn(t) }
        assertTrue("Say notYet() instead: $bad", bad.isEmpty())
        assertEquals("This isn’t available yet. Try again later, or update the app.", notYet())
    }

    @Test fun whoCanSeeItTheSameEverywhere() {
        // "Only you" · "Friends" · "Anyone with the link" (owner's choice).
        val old = listOf("Only me", "My friends", "Friends + anyone with the link", "Friends + link", "Your friends in the app", "Your friends and anyone with the link")
        val bad = all().filter { (_, t) -> t in old }
        assertTrue("Use Only you / Friends / Anyone with the link: $bad", bad.isEmpty())
        val sharing = texts.getValue("ListSharing.kt")
        assertTrue(sharing.containsAll(listOf("Only you", "Friends", "Anyone with the link")))
    }

    @Test fun oneNameForCoopWishlists() {
        // A Co-op wishlist is any list built together (a household list too), never "plan gifts together".
        val bad = all().filter { (_, t) -> Regex("(?i)plan gifts").containsMatchIn(t) }
        assertTrue("Say co-op wishlist: $bad", bad.isEmpty())
        assertTrue(texts.getValue("NewWishlist.kt").contains("Collaborate on a wishlist with two or more people."))
    }

    @Test fun groupsExplainedAndFriendsLowerCase() {
        assertTrue(texts.getValue("BottomBar.kt").contains("Family or friends sharing wishlists in a private group."))
        // "Friends" with a capital only as the tab's name or at the start of a sentence.
        val bad = all().filter { (_, t) -> Regex("(?<![.?!] |^)(?<!the |Open |Go to |page under )Friends\\b(?! tab)").containsMatchIn(t) && t != "Friends" }
        assertTrue("friends in lower case mid-sentence: $bad", bad.isEmpty())
    }
}
