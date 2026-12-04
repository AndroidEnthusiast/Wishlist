package com.wishlist.app.old

import com.wishlist.app.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton

// Gen Z chaos (2.312, Chaos.kt): the recovery key card on Home (since 2.316 a one-line notice in Quiet).
/** The card on Home for people who haven't saved their key yet (owner: existing users after the update). */
@Composable
fun RecoveryCard() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    if (!RecoveryKey.showCard(ctx)) return
    val look = LocalLook.current
    if (look.design == "quiet") {
        // Quiet (2.207): a calm white card, a lock in a soft circle of your colour, one tonal button and Later as text.
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth()
                .lookCard(look, 1L, look.cardShape(1L, small = true)).padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 10.dp)
        ) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(AppIcons.Lock, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(tr("Keep your wishlists safe on a new phone"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    tr("Save your recovery key once. With it, everything comes back on a new phone."),
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp)
                )
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = { open = true }) { Text(tr("Save your key")) }
                }
            }
            // ✕: never again on Home (owner, 16 November 2026).
            IconButton(onClick = { RecoveryKey.later(ctx) }, modifier = Modifier.size(48.dp)) {
                Icon(AppIcons.Close, tr("Close"), tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        if (open) RecoveryKeyDialog { open = false }
        return
    }
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth()
            .lookSurface(LocalLook.current, MaterialTheme.shapes.medium, cs.secondaryContainer, depth = 4.dp).padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(tr("Keep your wishlists safe on a new phone"), style = MaterialTheme.typography.titleSmall, color = cs.onSecondaryContainer, modifier = Modifier.weight(1f).padding(top = 8.dp))
            // ✕: never again on Home (owner, 16 November 2026).
            IconButton(onClick = { RecoveryKey.later(ctx) }, modifier = Modifier.size(48.dp)) {
                Icon(AppIcons.Close, tr("Close"), tint = cs.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            tr("Save your recovery key once. With it, everything comes back on a new phone."),
            style = MaterialTheme.typography.bodyMedium, color = cs.onSecondaryContainer, modifier = Modifier.padding(top = 4.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { open = true }) { Text(tr("Save your key")) }
        }
    }
    if (open) RecoveryKeyDialog { open = false }
}
