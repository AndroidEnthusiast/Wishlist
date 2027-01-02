package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * A wishlist a new wish can be saved to. [code] is null for your own lists, otherwise the code of a group wishlist.
 * [priv]: as a private wish (only on this phone). [key]: what Repo.lastSaveTo remembers ("mine", "private",
 * "mine:<id>", "private:<id>" or a group wishlist's code, see MyLists.saveKey).
 */
data class SaveTarget(val code: String?, val name: String, val key: String)

/**
 * Every wishlist you can save to: each of your own, then the group wishlists. (Until 2.76 each of your lists was
 * also offered as "· Private wish"; that was confusing, as there is no private list: the form's "Private wish"
 * switch does it.)
 */
fun saveTargets(mine: List<Pair<String, String>>, shared: List<SharedList>): List<SaveTarget> =
    mine.map { (id, raw) ->
        val name = raw.ifBlank { "My wishlist" }.let { if (it == "My wishlist") tr(it) else it }
        SaveTarget(null, name, MyLists.saveKey(id, false))
    } + shared.map { SaveTarget(it.code, it.name, it.code) }
