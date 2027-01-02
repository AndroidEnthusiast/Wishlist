package com.wishlist.app

/**
 * Every part of the app that keeps screen state in an `object` (a `mutableStateOf` that screens read), made once when
 * the app starts, before any screen is drawn or background job runs (WishlistApp.onCreate).
 *
 * Why (7 December 2026, two checks that failed now and then): Kotlin makes an object the first time something touches
 * it. When that first touch came from a background job, or happened while a screen was being drawn, Compose could
 * refuse to read the object's state ("Reading a state that was created after the snapshot was taken"), which can
 * also stop the app on a phone. Made here, on the screen's thread before anything else, that can't happen.
 * A new object with screen state must be added below: StateObjectsTest finds every one and fails otherwise.
 */
internal object StateObjects {
    fun make() {
        listOf<Any>(
            AppInfo, AppPrefs, Bin, Calls, Celebrate, CurrencyChoice, DeleteFlow, FriendAbout, FriendLists,
            FriendNews, FriendPhotos, Groups, ListCovers, ListOrder, ListStore, ListVisibility,
            PriceTrust, MoveFlow, Moved, NameGate, Notifications, OwnBin, OwnLists, Reactions,
            MyShops, RecoveryKey, Shared, SharedReservations, ShopCatalog, ShopIcons, ShopOwnLogo, ShopSizes, Shops, Show, Sync, Targets,
            FriendVisibility, Friends, History, AddToMine, BrokenPhotos, Exchanges, GroupPhotos, Asks, ReceivedFlow,
            ResCounts, ChatAboutFlow, WishFocus, ServerNotice, com.wishlist.app.ui.PhotoShape, ExchangePhotos, ListLink, PrivateFlow, Chat,
            Safety, FriendCache,
            com.wishlist.app.ui.CoverPicks, com.wishlist.app.ui.Gifts, com.wishlist.app.ui.Leaving, com.wishlist.app.ui.NamelessTalks
        )
    }
}
