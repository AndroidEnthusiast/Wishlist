package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every object with screen state is made when the app starts (StateObjects.kt; 7 December 2026, after two checks
 * failed now and then with "Reading a state that was created after the snapshot was taken"). A new object with a
 * `mutableStateOf` that isn't in StateObjects.make() fails here.
 */
class StateObjectsTest {
    private val dir = File("src/main/java/com/wishlist/app")

    /** The objects (top level or inside another) whose own body holds a mutableStateOf or one of its kind. */
    private fun withState(): Set<String> {
        val found = HashSet<String>()
        val start = Regex("""^\s*(?:internal |private )?object (\w+)[^\n{]*\{""", RegexOption.MULTILINE)
        val state = Regex("""mutable(?:Int|Long|Float|Double)?State(?:Of|MapOf|ListOf)(?:<[^()]*>)?\(""")
        dir.walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }.forEach { f ->
            val s = f.readText()
            for (m in start.findAll(s)) {
                var i = m.range.last + 1
                var depth = 1
                while (depth > 0 && i < s.length) {
                    when (s[i]) { '{' -> depth++; '}' -> depth-- }
                    i++
                }
                if (state.containsMatchIn(s.substring(m.range.last + 1, i))) found.add(m.groupValues[1])
            }
        }
        return found
    }

    @Test fun everyObjectWithScreenStateIsMadeAtStart() {
        val found = withState()
        assertTrue("the search finds them (${found.size})", found.size >= 30 && "Shared" in found && "Notifications" in found)
        val made = File(dir, "StateObjects.kt").readText().substringAfter("listOf<Any>(").substringBefore(")")
            .split(",").map { it.trim().substringAfterLast('.') }.filter { it.isNotEmpty() }.toSet()
        assertEquals("add these to StateObjects.make()", emptySet<String>(), found - made)
    }

    @Test fun theyAreMadeBeforeAnythingElseRuns() {
        val app = File(dir, "WishlistApp.kt").readText()
        assertTrue(app.contains("StateObjects.make()"))
        // Before Live updates and anything a screen or job could start.
        assertTrue(app.indexOf("StateObjects.make()") < app.indexOf("registerActivityLifecycleCallbacks"))
    }
}
