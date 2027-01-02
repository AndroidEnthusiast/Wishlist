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
    drawCircle(Loud.hot.copy(alpha = .85f), 70.dp.toPx(), Offset(size.width * 0.92f, 90.dp.toPx()))
    drawCircle(Loud.sun.copy(alpha = .85f), 40.dp.toPx(), Offset(size.width * 0.06f, 370.dp.toPx()))
    drawCircle(Loud.lime.copy(alpha = .85f), 56.dp.toPx(), Offset(size.width * 0.98f, 650.dp.toPx()))
})
