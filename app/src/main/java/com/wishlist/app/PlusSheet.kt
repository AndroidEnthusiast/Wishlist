package com.wishlist.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key

/**
 * The + sheet (design reset part 7, owner 4 December 2026; docs/decisions/design-reset.md "Part 7"): the menu, and Add
 * a wish inside the same sheet (← back to the menu, ✕). Opened straight on Add a wish (the + inside a list, a link
 * shared into the app, Find a gift) it has only ✕. The menu closes like any menu (a swipe down, a tap outside); Add a
 * wish like a form (✕, the pull tab, Back, asking first when something is typed).
 */
@Composable
internal fun PlusSheet(a: AppState) {
    val adding = a.adding
    FormSheetHost(
        onClose = {
            a.plusMenu = false
            a.prefillMeta = null; a.fromShop = false
            a.adding = false; a.addTarget = null; a.addFromMenu = false
        },
        menu = !adding
    ) {
        // The two pages swap in place: the new one fades up 6 dp (the prototype's), the sheet grows or shrinks to fit.
        AnimatedContent(
            adding,
            transitionSpec = {
                (fadeIn(tween(Motion.TAB_MS)) + slideInVertically(tween(Motion.TAB_MS, easing = Motion.ease)) { Motion.lift }) togetherWith
                    fadeOut(tween(60)) using SizeTransform(clip = false)
            },
            label = "plus"
        ) { add ->
            if (add) key(a.prefill) {
                // Every new wish can choose its wishlist (owner, 7 November 2026): inside a list that list is picked;
                // a link shared into the app starts on the list used last.
                val here = if (a.prefill.isEmpty() && !a.fromShop) (Shared.active ?: MyLists.saveKey(Repo.openMine, false)) else null
                WishFormPage(
                    null, a.prefill, chooseList = true, startTarget = a.addTarget ?: here, initialMeta = a.prefillMeta,
                    fromShop = a.fromShop, initialImage = "", step = null, onSkip = null, onCancelAsk = null, onSaved = null,
                    onBack = if (a.addFromMenu) ({ a.adding = false; a.addFromMenu = false; a.plusMenu = true }) else null
                )
            } else PlusMenuPage(
                onWish = { a.plusMenu = false; a.addWish(Repo.lastSaveTo, fromMenu = true) },
                onNew = { kind -> a.plusMenu = false; if (kind == "exchange") a.newExchange = true else a.plusNew = kind },
                onImport = { a.plusMenu = false; a.importing = "" }
            )
        }
    }
}
