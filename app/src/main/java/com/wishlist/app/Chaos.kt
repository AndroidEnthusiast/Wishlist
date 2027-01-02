package com.wishlist.app

/*
 * Gen Z chaos is the 2.312 app (owner, 4 December 2026, after 2.320: "I regret touching Gen Z chaos"; decision in
 * docs/decisions/design-reset.md, last section). Quiet has the design reset; with Gen Z chaos the app looks and works
 * exactly as 2.312 did on every screen 2.313–2.320 changed. Those screens' 2.312 code is in the `old` package
 * (com.wishlist.app.old), word for word; shared parts that changed say `if (chaosApp)` where chaos keeps the old way.
 * A later feature on these screens: ask the owner each time whether chaos gets it too.
 */

/** Gen Z chaos is on: the 2.312 screens and behaviour. Outside drawing; inside, `LocalLook.current.design`. */
val chaosApp: Boolean get() = !NewApp.on && Repo.design == "chaos"

/** A card that sinks a little while pressed (design reset part 6); Gen Z chaos's cards don't, as in 2.312. */
fun androidx.compose.ui.Modifier.cardPress(): androidx.compose.ui.Modifier = if (chaosApp) this else pressScale()
