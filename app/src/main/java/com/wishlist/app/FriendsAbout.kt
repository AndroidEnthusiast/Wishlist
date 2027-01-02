package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Your birthday and "About me", and friends' birthday reminders (a part of [Friends] since the data rebuild, owner 19 November 2026). */
internal object FriendAbout {
    /** Your birthday as "MM-DD", or "". */
    var myBirthday by mutableStateOf("")
        internal set

    /** Your "About me" line (was "I like…"; at most [BIO_MAX] letters, shown under your name). */
    var myBio by mutableStateOf("")
        internal set
}

// ---- what you can do with it (callers keep writing Friends.…, as before the rebuild) ----

/** Saves your birthday and "I like…" on the phone, then online (an error is thrown when offline: saved next time). */
suspend fun Friends.setAbout(c: Context, birthday: String, bio: String) {
    FriendAbout.myBirthday = birthday
    FriendAbout.myBio = bio.trim().take(BIO_MAX)
    // "Not sent yet" until the server has it: an offline save goes online with the next refresh ([ensure]).
    prefs(c).edit().putString("pf_bday", myBirthday).putString("pf_bio", myBio).putBoolean("pf_about_dirty", true).apply()
    ensure(c)
    pushAbout(c)
}

internal suspend fun Friends.pushAbout(c: Context) {
    Cloud.rpc("wl_pf_about", base(c).put("p_birthday", myBirthday).put("p_bio", myBio))
    prefs(c).edit().putBoolean("pf_about_dirty", false).apply()
}
