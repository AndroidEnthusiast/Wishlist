package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * Starting a gift exchange and joining one: their fields (name, budget, date, theme, message) and the wishlist you join with. (split out of ExchangeUi.kt in the rebuild, owner 19 November 2026; MAP "How a screen is built"). What changes an exchange goes through ExchangeModel.kt.
 */

internal fun gxBudget(s: String): Double? = s.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it <= 99999 }

internal fun gxBudgetText(b: Double?): String =
    b?.let { if (it % 1.0 == 0.0) it.toLong().toString() else "%.2f".format(java.util.Locale.ROOT, it) } ?: ""
