package com.wishlist.app.ui

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/** The page behind a screen: plain in the calm style; chaos's dots and three circles. */
fun Modifier.backdrop(k: Ink): Modifier = background(k.page).then(if (!k.chaos) Modifier else Modifier.drawBehind {
    val dots = k.ink.copy(alpha = if (k.dark) 0.12f else 0.15f)
    val step = 18.dp.toPx(); val r = 1.2.dp.toPx()
    var y = step / 2
    while (y < size.height) { var x = step / 2; while (x < size.width) { drawCircle(dots, r, Offset(x, y)); x += step }; y += step }
    // Words start 20 dp from the edge: the yellow and the green one only peek in beside them, and in the dark the pink one is deep
    // enough for white words (NewLookTest.wordsReadOnTheCircles).
    drawCircle(Loud.hot.copy(alpha = if (k.dark) PINK_DARK else .85f), 70.dp.toPx(), Offset(size.width * 0.92f, 90.dp.toPx()))
    drawCircle(Loud.sun.copy(alpha = .85f), 64.dp.toPx(), Offset((PEEK - 64).dp.toPx(), 370.dp.toPx()))
    drawCircle(Loud.lime.copy(alpha = .85f), 80.dp.toPx(), Offset(size.width + (80 - PEEK).dp.toPx(), 650.dp.toPx()))
})

/** How far the circles at the sides come in, and how strong the pink one is in the dark. */
internal const val PEEK = 17
internal const val PINK_DARK = .6f
