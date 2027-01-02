package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** The symbol of a currency code for the price field: € for EUR, $ for USD, £ for GBP. The code itself if it has none. */
fun currencySymbol(code: String): String = try {
    java.util.Currency.getInstance(code).getSymbol(java.util.Locale.US)
} catch (e: Exception) {
    code
}
