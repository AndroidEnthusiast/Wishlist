package com.wishlist.app

import android.content.Context

/*
 * Where a wish's own page (WishPage.kt) gets its wish and buttons from, per kind of list: read live, so a Co-op or a
 * friend's list that changes while the page is open shows the change (owner, 4 December 2026).
 */

/** The ⋮ sheet of a wish on the open list (your own or a Co-op list): the same on its card and on its page. */
internal fun listWishActions(ctx: Context, w: Wish, inShared: Boolean, model: ListModel): WishActions =
    if (inShared) WishActions(
        reserve = listReserving(w, model),
        onEdit = { model.editing = w }, onMove = { MoveFlow.ask(setOf(w.id)) }, shareAsIdea = true,
        chatAbout = chatOnShared(w), onDelete = { DeleteFlow.request(ctx, w) }, category = true,
        // Price history on Co-op lists too (owner, 6 December 2026; CoopHistory).
        onHistory = if (w.url.isBlank()) null else ({ model.historyId = w.id })
    ) else WishActions(
        onEdit = { model.editing = w }, onMove = { MoveFlow.ask(setOf(w.id)) }, own = true,
        onHistory = if (w.url.isBlank()) null else ({ model.historyId = w.id }),
        onDelete = { DeleteFlow.request(ctx, w) }, category = true
    )

/** Reserving a wish on the open Co-op list. */
internal fun listReserving(w: Wish, model: ListModel): Reserving {
    val c = ResCounts.of(Shared.active.orEmpty(), w.id)
    return Reserving(Shared.reserved[w.id], reserveLine(w, c), c) { on -> model.reserve(w, on) }
}

/** A wish on the open list: your own ("own") or a shared wishlist ("coop"). */
internal fun listPageSource(ctx: Context, id: Long, inShared: Boolean, model: ListModel, deco: WishDeco?, lover: String?) = WishPageSource(
    kind = if (inShared) "coop" else "own",
    wish = { Repo.wishes.firstOrNull { it.id == id && it.bin == 0L } },
    reserve = { w -> if (inShared) listReserving(w, model) else null },
    actions = { w -> listWishActions(ctx, w, inShared, model) },
    onStar = if (inShared) null else ({ w -> model.toggleLove(w) }),
    deco = deco, lover = lover, setCount = { w, n -> Shared.reserveCount(w, n) }
)

/** A wish on a friend's list: Reserve and the shop; no ⋮ on the page (the prototype). */
internal fun friendPageSource(code: String, id: Long, st: FriendListState, deco: WishDeco?, lover: String?) = WishPageSource(
    kind = "friend",
    wish = { st.remote?.wishes?.firstOrNull { it.id == id && it.bin == 0L } },
    reserve = { w ->
        if (w.got) null else {
            val c = ResCounts.of(code, w.id)
            Reserving(st.res[w.id], reserveLine(w, c), c) { on -> st.toggle(w, on) }
        }
    },
    deco = deco, lover = lover, owner = lover, setCount = { w, n -> st.reserveCount(w, n) }
)
