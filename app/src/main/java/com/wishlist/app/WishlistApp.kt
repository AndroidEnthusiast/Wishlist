package com.wishlist.app

import android.app.Application

/** Runs once when Android starts the app, before any screen or background job: only what must come first. */
class WishlistApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Crash.start(this)
        Calls.attach(this)
        // Objects whose state Home reads are made here, before any screen is drawn: made for the first time while a
        // screen was being drawn, Compose could refuse to read their state ("created after the snapshot was taken";
        // a check failed on it now and then, 7 December 2026).
        RecoveryKey.cardShown
        // And every other object with screen state, for the same reason (StateObjects.kt).
        StateObjects.make()
        // Which prices couldn't be confirmed (PriceTrust.kt), read before any card is drawn.
        PriceTrust.load(this)
        // Live updates follow the whole app being in front, not one window (AppForeground.kt).
        registerActivityLifecycleCallbacks(AppForeground { Live.foreground(it) }.callbacks())
    }
}
