package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

internal fun appVersion(c: android.content.Context): String =
    try { c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty() } catch (e: Exception) { "" }
