package com.wishlist.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * The question before the shop's page is sent online (since 7 December 2026; before that, saved to a file to send) ("Price is wrong?" on a price history, "Send the
 * shop's page" in Add a wish when a link can't be read; PriceReport.kt). One text for both (owner, 6 December 2026).
 */
@Composable
internal fun ReportPageDialog(title: String, onSave: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        Text(tr("This sends the shop’s page, as your phone reads it, to the app’s maker so the price check can learn this shop. Only the page, its link and the prices are sent: nothing about you or your lists."))
    },
    confirmButton = { TextButton(onClick = onSave) { Text(tr("Send")) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } }
)
