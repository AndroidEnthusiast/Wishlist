package com.wishlist.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/*
 * "Add the logo yourself" for a shop you added (owner, 19 December 2026: "allow to add the logo yourself by uploading
 * an image. Keep in mind the cropping and perfecting feature … that we already have in the app"): the phone's photo
 * picker, then the same photo editor as a wish's photo (HeroEditor, its square frame: turn, crop, lighter or darker,
 * "Fit whole photo"), and exactly the square in the frame becomes the tile (ShopOwnLogo.useOwn). Kept on this phone.
 * Back in the picker or the editor: nothing changes.
 */
@Composable
internal fun ShopLogoPick(onPicked: (String) -> Unit, onCancel: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cropping by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) onCancel()
        else scope.launch { ImageStore.import(ctx, uri)?.let { cropping = it } ?: onCancel() }
    }
    LaunchedEffect(Unit) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    cropping?.let { src ->
        HeroEditor(src, HeroEdit(), wish = true, onSave = { chosen, e ->
            cropping = null
            scope.launch {
                val out = renderWishPhoto(ctx, chosen, e) ?: chosen
                if (out != chosen) ImageStore.delete(ctx, chosen)
                if (src != chosen && src != out) ImageStore.delete(ctx, src)
                onPicked(out)
            }
        }, onCancel = { cropping = null; ImageStore.delete(ctx, src); onCancel() })
    }
}
