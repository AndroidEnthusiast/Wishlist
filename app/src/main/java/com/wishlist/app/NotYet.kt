package com.wishlist.app

/**
 * What a person sees when a part of the app isn't there yet (owner, 6 December 2026: no "Supabase", no "this build"):
 * the server lacks a newer script, or online sharing is off in this copy. The technical reason [e] only goes to the
 * crash reports.
 */
fun notYet(e: Throwable? = null): String {
    if (e != null) Crash.report(e)
    return tr("This isn’t available yet. Try again later, or update the app.")
}
