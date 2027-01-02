package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.ui.text.input.KeyboardType
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/* The date and budget of a gift exchange, its giving box, and the words for them. */

/** "24 December", with the year when it isn't this year. */
internal fun dayWords(d: LocalDate, today: LocalDate = LocalDate.now()): String = "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, Locale.UK)}" + if (d.year == today.year) "" else " ${d.year}"

/** "€25", "€12.50". */
internal fun budgetWords(b: Double, cur: String): String = money(b, cur.ifBlank { "EUR" }).replace(Regex("[.,]00(?=\\D*$)"), "")

/** Under the name: "24 December · Budget €25". */
internal fun exchangeLine(x: Exchange): String = (x.day?.let { dayWords(it) } ?: tr("No date yet")) + (x.budget?.let { " · " + tr("Budget %s", budgetWords(it, x.currency)) }.orEmpty())

/** Date and budget next to each other; the calendar unfolds under them. */
@Composable
internal fun DayAndBudget(day: LocalDate?, onDay: (LocalDate?) -> Unit, budget: String, onBudget: (String) -> Unit, currency: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val k = ink
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Small(tr("Date"), Modifier.padding(bottom = 6.dp))
                Row(
                    Modifier.fillMaxWidth().clip(round(16.dp)).insideLine(if (open || k.chaos) 2.dp else 1.5.dp, if (open) k.accent else if (k.chaos) k.ink else k.line, round(16.dp))
                        .tap(label = tr("Choose the date")) { focus.clearFocus(); open = !open }.heightIn(min = 54.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) { Words(day?.let { dayWords(it) } ?: tr("No date yet"), Modifier.weight(1f), size = 16f, color = if (day == null) k.muted else k.ink, max = 1); Pic(Icons.calendar, size = 18.dp, tint = k.muted) }
            }
            Column(Modifier.weight(1f)) {
                Small(tr("Budget in %s", currencySymbol(currency)), Modifier.padding(bottom = 6.dp))
                Box1(budget, { v -> onBudget(v.filter { it.isDigit() || it == '.' || it == ',' }.take(8)) }, tr("No limit"), label = tr("Budget"), type = KeyboardType.Decimal)
            }
        }
        if (open) Calendar(day) { onDay(it); open = false }
    }
}

/** One month at a time; days before today can't be chosen. */
@Composable
private fun Calendar(day: LocalDate?, onPick: (LocalDate?) -> Unit) {
    val k = ink
    val today = LocalDate.now()
    var month by remember { mutableStateOf((day ?: today).withDayOfMonth(1)) }
    Column(Modifier.padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.back, tr("Previous month"), enabled = month > today) { month = month.minusMonths(1) }
            Name(month.month.getDisplayName(TextStyle.FULL, Locale.UK) + " " + month.year, Modifier.weight(1f), align = TextAlign.Center)
            IconTap(Icons.next, tr("Next month")) { month = month.plusMonths(1) }
        }
        Row { listOf("M", "T", "W", "T", "F", "S", "S").forEach { Small(tr(it), Modifier.weight(1f), size = 13f, align = TextAlign.Center) } }
        val first = month.dayOfWeek.value - 1
        (0 until (first + month.lengthOfMonth() + 6) / 7).forEach { week ->
            Row {
                (0..6).forEach { n ->
                    val d = week * 7 + n - first + 1
                    if (d < 1 || d > month.lengthOfMonth()) Spacer(Modifier.weight(1f)) else {
                        val date = month.withDayOfMonth(d)
                        val on = date == day
                        val past = date < today
                        Box(Modifier.weight(1f).height(44.dp).tap(label = dayWords(date), enabled = !past) { onPick(date) }.semanticsSelected(on), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(38.dp).clip(CircleShape).background(if (on) k.button else androidx.compose.ui.graphics.Color.Transparent), contentAlignment = Alignment.Center) {
                                Words("$d", size = 15f, weight = if (on || date == today) W7 else W4, color = if (on) k.onButton else if (past) k.muted.copy(alpha = 0.45f) else k.ink)
                            }
                        }
                    }
                }
            }
        }
        if (day != null) PlainButton(tr("Remove the date")) { onPick(null) }
    }
}
