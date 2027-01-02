package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * The people share sheet of wishlist groups and gift exchanges (owner, 26 November 2026, a screen recording: "messy
 * and busy"): the people on it and invited with their status, "+ Add friends" last, one "Share invite link", a short
 * trust note. docs/decisions/people.md, last section. Co-op lists have the design reset's Share sheet since 2.320
 * (ShareSheet.kt), which keeps their people under the friends.
 */

/** Someone on the list or invited: their profile id, name and whether they joined yet. */
data class CoopPerson(val id: String, val name: String, val joined: Boolean)
