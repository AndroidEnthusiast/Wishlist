package com.wishlist.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.wishlist.app.ListCovers
import com.wishlist.app.Wish

/**
 * A wishlist's cover (owner, 1 January 2027): your own photo, or up to three wishes you chose in order; without a choice
 * the newest wishes. Your own photo is kept by [ListCovers] and goes online with the wishlist; the chosen wishes stay on
 * this phone ("cover_pick_<key>"). Keys as everywhere: "m:<id>" and "s:<code>".
 */
object CoverPicks {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
    private var version by mutableIntStateOf(0)
    fun get(c: Context, key: String): List<Long> {
        @Suppress("UNUSED_EXPRESSION") version
        return prefs(c).getString("cover_pick_$key", "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }
    }
    fun set(c: Context, key: String, ids: List<Long>) {
        prefs(c).edit().apply { if (ids.isEmpty()) remove("cover_pick_$key") else putString("cover_pick_$key", ids.take(3).joinToString(",")) }.apply()
        version++
    }
}

/** What a cover shows: your [own] photo, else up to three [pics]. */
class CoverLook(val own: String, val pics: List<String>)

fun coverOf(c: Context, key: String, wishes: List<Wish>): CoverLook {
    val own = ListCovers.get(c, key)?.let { it.cut.ifEmpty { it.image } }.orEmpty()
    return CoverLook(own, coverPics(wishes, CoverPicks.get(c, key)))
}

/** The chosen wishes first (in their order), then the newest ones, until there are three photos. */
fun coverPics(wishes: List<Wish>, picks: List<Long>): List<String> {
    val here = wishes.filter { it.bin == 0L && it.image.isNotBlank() }
    return (picks.mapNotNull { id -> here.firstOrNull { it.id == id } } + here.sortedByDescending { it.id }).map { it.image }.distinct().take(3)
}
