package com.wishlist.app.old

// Gen Z chaos's copy, word for word as before the design reset's version (owner, 5 December 2026: chaos stays the
// 2.312 app; Chaos.kt, docs/decisions/design-reset.md). Only the screens are copied; their data stays shared.
import com.wishlist.app.*

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** The red line at the bottom of Profile and everything it opens. */
@Composable
fun DeleteMeSection() {
    val cs = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    TextButton(danger = true, onClick = { open = true }, modifier = Modifier.padding(top = 24.dp)) {
        Text(tr("Delete my profile and data"))
    }
    if (open) DeleteMeFlow { open = false }
}
