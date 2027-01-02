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
        (dir.listFiles()!! + File(dir, "ui").listFiles()!!).filter { it.name.endsWith(".kt") }.associate { f ->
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
        // "Only me" · "My friends" · "Anyone with the link" (owner, 1 January 2027).
        val old = listOf("Only you", "Friends + anyone with the link", "Friends + link", "Your friends in the app", "Your friends and anyone with the link", "My Friends")
        val bad = all().filter { (_, t) -> t in old }
        assertTrue("Use Only me / My friends / Anyone with the link: $bad", bad.isEmpty())
        for (t in listOf("Only me", "My friends", "Anyone with the link")) assertTrue(t, all().any { it.second == t })
    }


    @Test fun oneNameForSharedWishlists() {
        // A shared wishlist is any list made together (a household list too), never "plan gifts together" or "co-op".
        val bad = all().filter { (_, t) -> Regex("(?i)plan gifts|co-op|collab").containsMatchIn(t) }
        assertTrue("Say shared wishlist: $bad", bad.isEmpty())
    }


    @Test fun friendsInLowerCase() {
        // "Friends" with a capital only as the tab's name or at the start of a sentence.
        val bad = all().filter { (_, t) -> Regex("(?<![.?!] |^)(?<!the |Open |Go to |page under )Friends\\b(?! tab)").containsMatchIn(t) && t != "Friends" }
        assertTrue("friends in lower case mid-sentence: $bad", bad.isEmpty())
    }

}
