package com.wishlist.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * The question before the shop's page is saved to a file to send ("Price is wrong?" on a price history, "Send the
 * shop's page" in Add a wish when a link can't be read; PriceReport.kt). One text for both (owner, 6 December 2026).
 */
@Composable
internal fun ReportPageDialog(title: String, onSave: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        Text(tr("This saves the shop’s page, as your phone reads it, to a file you can send to the app’s maker. Nothing is sent by itself. If you’re signed in to this shop inside Wishlist, the page can show your name."))
    },
    confirmButton = { TextButton(onClick = onSave) { Text(tr("Save and share")) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } }
)
