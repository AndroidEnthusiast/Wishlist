package com.wishlist.app

import com.wishlist.app.PriceWatch.Reading
import com.wishlist.app.PriceWatch.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * When a price check believes a reading (PriceWatch.judge, 2.178; owner, 10 November 2026: read twice, read prices
 * are corrected quietly; owner, 9 December 2026: the shop's price always wins, also over a typed one). Plain logic.
 */
class PriceWatchTest {
    private val url = "https://shop.example/teapot"
    private fun w(price: Double?, cur: String = "EUR", u: String = url) = wish(7, price = price, cur = cur, url = u)
    private fun eur(p: Double) = Reading(p, "EUR", true)

    /** Runs readings one after the other like a check does, keeping the notes; returns the verdicts and the last notes. */
    private fun run(start: Wish, st0: PriceWatchRow?, vararg readings: Reading): Pair<List<Verdict>, PriceWatchRow> {
        var wish = start
        var st = st0
        val out = ArrayList<Verdict>()
        for ((i, r) in readings.withIndex()) {
            val j = PriceWatch.judge(wish, st, r, 1000L + i)
            out.add(j.verdict)
            st = j.row
            when (j.verdict) {
                Verdict.QUIET -> wish = wish.copy(price = j.price, oldPrice = null, currency = j.currency)
                Verdict.CHANGED -> wish = wish.copy(price = j.price, oldPrice = wish.price)
                else -> {}
            }
        }
        return out to st!!
    }

    /** Notes of a wish that has been checked before: the shop showed [read], the wish shows the same. */
    private fun settled(read: Double) = PriceWatchRow(7, url, read, "EUR", read, false, null, 500L, 0L)

    /** Sold out (6 December 2026): the stock answer is judged by StockWatch only, never changes how a price is judged. */
    @Test fun theStockAnswerNeverChangesThePriceRules() {
        for (out in listOf(true, false, null)) {
            val a = PriceWatch.judge(w(34.95), settled(34.95), eur(29.95), 1000L)
            val b = PriceWatch.judge(w(34.95), settled(34.95), Reading(29.95, "EUR", true, soldOut = out), 1000L)
            assertEquals(a, b)
        }
    }

    @Test fun theSamePriceIsBelievedAtOnce() {
        val (v, st) = run(w(34.95), null, eur(34.95))
        assertEquals(listOf(Verdict.NOTHING), v)
        assertEquals(34.95, st.read!!, 0.0)
        assertEquals(1000L, st.okAt)
    }

    @Test fun aNewPriceNeedsTwoReadingsThatAgree() {
        val (v, st) = run(w(34.95), settled(34.95), eur(29.95), eur(29.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.CHANGED), v)
        assertEquals(29.95, st.read!!, 0.0)
        assertNull(st.cand)
    }

    @Test fun oneOddReadingChangesNothing() {
        // The page shows another product's price once, then the real one again: no change, no notification.
        val (v, st) = run(w(34.95), settled(34.95), eur(159.95), eur(34.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.NOTHING), v)
        assertEquals(34.95, st.read!!, 0.0)
        assertNull(st.cand)
    }

    @Test fun twoDifferentOddReadingsChangeNothing() {
        val (v, st) = run(w(34.95), settled(34.95), eur(10.0), eur(20.0))
        assertEquals(listOf(Verdict.AGAIN, Verdict.AGAIN), v)
        assertEquals(34.95, st.read!!, 0.0)
    }

    @Test fun theNextCheckMayAgreeWithAWaitingReading() {
        // The second reading failed in one check; the next check reads the same new price: believed then.
        val waiting = settled(34.95).copy(cand = 29.95)
        val j = PriceWatch.judge(w(34.95), waiting, eur(29.95), 2000L)
        assertEquals(Verdict.CHANGED, j.verdict)
        assertEquals(29.95, j.price!!, 0.0)
    }

    @Test fun theFirstLookCorrectsAReadPriceQuietly() {
        // Added from the in-app shop at 89.95; the background reading keeps saying 79.95: quiet, never "CHANGED".
        val (v, st) = run(w(89.95), null, eur(79.95), eur(79.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(79.95, st.read!!, 0.0)
        assertEquals(79.95, st.own!!, 0.0)
        // And the check after that is calm.
        assertEquals(Verdict.NOTHING, PriceWatch.judge(w(79.95), st, eur(79.95), 3000L).verdict)
    }

    @Test fun theFirstLookNeedsTwoReadingsToo() {
        // One odd first reading must not be remembered as "the shop's price" (the next real one would look like a change).
        val (v, st) = run(w(89.95), null, eur(159.95), eur(89.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.NOTHING), v)
        assertEquals(89.95, st.read!!, 0.0)
    }

    @Test fun theShopsPriceWinsOverATypedOneAtTheFirstLook() {
        // Owner, 9 December 2026: "The shop's price always wins". The form noted a typed 89; the shop reads 159.95 twice.
        val typed = PriceWatchRow(7, url, null, "", 89.0, true, null, 0L, 0L)
        val (v, st) = run(w(89.0), typed, eur(159.95), eur(159.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(159.95, st.own!!, 0.0)
        assertFalse(st.typed)
        // One odd reading still changes nothing.
        val (v2, _) = run(w(89.0), typed, eur(159.95), eur(149.0))
        assertEquals(listOf(Verdict.AGAIN, Verdict.AGAIN), v2)
    }

    @Test fun aPriceChangedByHandIsCorrectedByTheShop() {
        // Checked before at 34.95; the price was changed to 30 outside the check: two readings of 34.95 put it back.
        val (v, st) = run(w(30.0), settled(34.95), eur(34.95), eur(34.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(34.95, st.own!!, 0.0)
    }

    @Test fun oldNotesThatKeptATypedPriceAreCorrected() {
        // The owner's Fred Perry polo (9 December 2026): the notes say the shop shows 159.95 and the wish 99.95 was
        // typed, so every check said "all is well". Now the next reading of the same price corrects it, quietly.
        val st = PriceWatchRow(7, url, 159.95, "EUR", 99.95, true, null, 500L, 0L, src = "data")
        val j = PriceWatch.judge(w(99.95), st, at(159.95, "data"), 1000L)
        assertEquals(Verdict.QUIET, j.verdict)
        assertEquals(159.95, j.price!!, 0.0)
        assertFalse(j.row.typed)
        assertEquals(159.95, j.row.own!!, 0.0)
        // After that all is calm.
        assertEquals(Verdict.NOTHING, PriceWatch.judge(w(159.95), j.row, at(159.95, "data"), 2000L).verdict)
    }

    @Test fun aTypedPriceFollowsTheShopOnceTheShopChanges() {
        val st = PriceWatchRow(7, url, 159.95, "EUR", 89.0, true, null, 500L, 0L)
        val (v, after) = run(w(89.0), st, eur(149.95), eur(149.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.CHANGED), v)
        assertFalse(after.typed)
        assertEquals(149.95, after.own!!, 0.0)
    }

    @Test fun aWishWithoutAPriceGetsOneQuietly() {
        val (v, st) = run(w(null), null, eur(12.5), eur(12.5))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(12.5, st.own!!, 0.0)
    }

    @Test fun anotherLinkStartsAgain() {
        val other = "https://shop.example/kettle"
        val (v, st) = run(w(34.95, u = other), settled(34.95), eur(49.0), eur(49.0))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(other, st.url)
    }

    @Test fun anotherCurrencyIsNotAPriceChange() {
        val j = PriceWatch.judge(w(34.95), settled(34.95), Reading(37.5, "USD", true), 2000L)
        assertEquals(Verdict.UNREADABLE, j.verdict)
        // A page that names no currency is compared as before.
        assertEquals(Verdict.NOTHING, PriceWatch.judge(w(34.95), settled(34.95), Reading(34.95, "USD", false), 2000L).verdict)
    }

    @Test fun theFirstLookAlsoCorrectsTheCurrency() {
        // Saved long ago as dollars by a guess; the page says euros.
        val (v, st) = run(w(34.95, cur = "USD"), null, eur(34.95), eur(34.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals("EUR", st.cur)
        assertEquals("EUR", PriceWatch.judge(w(34.95, cur = "USD"), st.copy(read = null, cand = 34.95), eur(34.95), 1L).currency)
    }

    @Test fun aPriceTheWishAlreadyShowsIsNotTold() {
        // Typed 149.95 by hand while the shop read 159.95; then the shop's page reads 149.95 too.
        val st = PriceWatchRow(7, url, 159.95, "EUR", 149.95, true, null, 500L, 0L)
        val (v, _) = run(w(149.95), st, eur(149.95), eur(149.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.NOTHING), v)
    }

    @Test fun failuresAreRememberedFromTheFirstOne() {
        val a = PriceWatch.failed(w(34.95), settled(34.95), 9000L)
        assertEquals(9000L, a.failSince)
        assertEquals(9000L, PriceWatch.failed(w(34.95), a, 9999L).failSince)
        // A good reading clears it.
        assertEquals(0L, PriceWatch.judge(w(34.95), a, eur(34.95), 10000L).row.failSince)
        // Never checked: the notes start with the failure.
        assertEquals(5L, PriceWatch.failed(w(34.95), null, 5L).failSince)
    }

    @Test fun theLineOnThePricePage() {
        val hour = 3600_000L
        val now = 100 * 24 * hour
        assertNull(PriceWatch.line(null, now))
        assertEquals("Price checked less than an hour ago.", PriceWatch.line(settled(1.0).copy(okAt = now - 60_000), now))
        assertEquals("Price checked 1 hour ago.", PriceWatch.line(settled(1.0).copy(okAt = now - hour - 1), now))
        assertEquals("Price checked 5 hours ago.", PriceWatch.line(settled(1.0).copy(okAt = now - 5 * hour), now))
        assertEquals("Price checked 3 days ago.", PriceWatch.line(settled(1.0).copy(okAt = now - 3 * 24 * hour), now))
        // One failed check says nothing yet; a day of them does.
        assertEquals("Price checked 5 hours ago.", PriceWatch.line(settled(1.0).copy(okAt = now - 5 * hour, failSince = now - hour), now))
        val since = java.util.GregorianCalendar(2026, java.util.Calendar.NOVEMBER, 3, 12, 0).timeInMillis
        assertEquals(
            "This shop’s price couldn’t be read since 3 November.",
            PriceWatch.line(settled(1.0).copy(failSince = since), since + 2 * 24 * hour)
        )
    }

    @Test fun shopsAreAskedInThePhonesLanguage() {
        assertEquals("nl-NL,nl;q=0.9,en;q=0.8", acceptLanguage(Locale("nl", "NL")))
        assertEquals("en-GB,en;q=0.9", acceptLanguage(Locale.UK))
        assertEquals("de,en;q=0.8", acceptLanguage(Locale("de")))
        assertEquals("en-US,en;q=0.9", acceptLanguage(Locale.ROOT))
    }

    // ---- Rule 5, "same place on the page" (owner, 23 November 2026: bol.com read another size's €6.01 twice and told
    // "−20%" while the pot itself went from €7.50 to €8.09) ----
    private fun at(p: Double, src: String) = Reading(p, "EUR", true, src)
    private fun settledAt(read: Double, src: String) = settled(read).copy(src = src)

    @Test fun aDifferentPriceFromAnotherPlaceIsNeverAChange() {
        // Believed €7.50 from the product data; the page now only yields €6.01 from somewhere else, twice.
        val (v, st) = run(w(7.5), settledAt(7.5, "data"), at(6.01, "shown"), at(6.01, "shown"))
        assertEquals(listOf(Verdict.UNREADABLE, Verdict.UNREADABLE), v)
        assertEquals(7.5, st.read!!, 0.0)
        assertEquals("data", st.src)
    }

    @Test fun aRealChangeFromTheSamePlaceIsStillTold() {
        val (v, _) = run(w(7.5), settledAt(7.5, "data"), at(8.09, "data"), at(8.09, "data"))
        assertEquals(listOf(Verdict.AGAIN, Verdict.CHANGED), v)
    }

    @Test fun anotherPlaceThatAgreesIsLearnt() {
        val (v, st) = run(w(7.5), settledAt(7.5, "data"), at(7.5, "tags"))
        assertEquals(listOf(Verdict.NOTHING), v)
        assertEquals("tags", st.src)
    }

    @Test fun theFirstLookRemembersThePlace() {
        val (_, st) = run(w(null), null, at(8.09, "data"), at(8.09, "data"))
        assertEquals("data", st.src)
    }

    @Test fun notesFromBeforeTheRuleAreCorrectedQuietly() {
        // The owner's wish: notes without a place hold the wrong €6.01; the fixed reading says €8.09: no alert.
        val (v, st) = run(w(6.01), settled(6.01), at(8.09, "data"), at(8.09, "data"))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(8.09, st.read!!, 0.0)
        assertEquals("data", st.src)
        // After that, the place is known and a real change is told again.
        val (v2, _) = run(w(8.09), st, at(7.0, "data"), at(7.0, "data"))
        assertEquals(listOf(Verdict.AGAIN, Verdict.CHANGED), v2)
    }

    @Test fun theShopsOwnDataCorrectsAWrongReadingFromThePagesWords() {
        // Owner, 7 December 2026: the Zalando jacket's first reading was another product's €39.99 from the page's words;
        // the shop's data says €63.99. A pull down must fix it, quietly (no alert, no crossed-out price).
        val (v, st) = run(w(39.99), settledAt(39.99, "text"), at(63.99, "data"), at(63.99, "data"))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(63.99, st.read!!, 0.0)
        assertEquals("data", st.src)
        // One odd reading is still not enough, and the page's words never replace the shop's data.
        val (v2, _) = run(w(39.99), settledAt(39.99, "text"), at(63.99, "data"), at(59.0, "data"))
        assertEquals(listOf(Verdict.AGAIN, Verdict.AGAIN), v2)
        val (v3, _) = run(w(63.99), settledAt(63.99, "data"), at(39.99, "text"), at(39.99, "text"))
        assertEquals(listOf(Verdict.UNREADABLE, Verdict.UNREADABLE), v3)
    }

    @Test fun thePriceByTheNameCorrectsAReadingFromThePagesWords() {
        // Owner's reports, 8 December 2026: Zalando's pages in the hidden browser have no product data, and the page's
        // words gave a perfume its recommended price. The price by the product's name fixes it, quietly.
        val (v, st) = run(w(59.95), settledAt(59.95, "text"), at(39.95, "name"), at(39.95, "name"))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(39.95, st.read!!, 0.0)
        assertEquals("name", st.src)
        // The page's words never replace the price by the name, and the name never replaces the shop's own data.
        val (v2, _) = run(w(39.95), settledAt(39.95, "name"), at(59.95, "text"), at(59.95, "text"))
        assertEquals(listOf(Verdict.UNREADABLE, Verdict.UNREADABLE), v2)
        val (v3, _) = run(w(63.99), settledAt(63.99, "data"), at(59.99, "name"), at(59.99, "name"))
        assertEquals(listOf(Verdict.UNREADABLE, Verdict.UNREADABLE), v3)
    }

    @Test fun aPlaceThatStoppedWorkingForADayIsReplaced() {
        // Owner's reports, 9 December 2026: the perfume's price was learnt from the shop's data; Zalando's page now only
        // says "Vanaf € 59,95" by the name. Within the day the name never replaces the data (above); after a day of
        // nothing believable from the data, the price by the name takes over, quietly, after two readings.
        val day = PriceWatch.FAIL_SHOWS_AFTER
        val stuck = settledAt(39.95, "data").copy(failSince = 1000L)
        val first = PriceWatch.judge(w(39.95), stuck, at(59.95, "name"), 1000L + day)
        assertEquals(Verdict.AGAIN, first.verdict)
        assertEquals(1000L, first.row.failSince)
        val second = PriceWatch.judge(w(39.95), first.row, at(59.95, "name"), 2000L + day)
        assertEquals(Verdict.QUIET, second.verdict)
        assertEquals(59.95, second.price!!, 0.0)
        assertEquals("name", second.row.src)
        assertEquals(0L, second.row.failSince)
        // Less than a day: still "couldn't be read". The page's words never take over, however long.
        assertEquals(Verdict.UNREADABLE, PriceWatch.judge(w(39.95), stuck, at(59.95, "name"), 1000L + day - 1).verdict)
        assertEquals(Verdict.UNREADABLE, PriceWatch.judge(w(39.95), stuck, at(59.95, "text"), 1000L + 3 * day).verdict)
    }

    // Rule 6 (owner, 13 December 2026: two Zalando polos kept €54.99 and €70 while the shop's data and the page both
    // said €139.95 and €83.95): a confirmed reading always wins, after two readings, quietly when it corrects.
    private fun ok(p: Double, cur: String = "EUR", src: String = "data") = Reading(p, cur, true, src, confirmed = true)
    private fun learnt(read: Double, src: String, cur: String = "EUR") = PriceWatchRow(7, url, read, cur, read, false, null, 500L, 0L, src = src)

    @Test fun aConfirmedPriceWinsOverAWrongPriceFromAnotherPlaceOfTheSameRank() {
        // Learnt €54.99 from the page's tags; the shop's data now confirms €139.95.
        val (v, st) = run(w(54.99), learnt(54.99, "tags"), ok(139.95), ok(139.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(139.95, st.read!!, 0.0)
        assertEquals("data", st.src)
        // Without the confirmation the learnt place still keeps it out (rule 5 as before).
        val (v2, _) = run(w(54.99), learnt(54.99, "tags"), Reading(139.95, "EUR", true, "data"), Reading(139.95, "EUR", true, "data"))
        assertEquals(listOf(Verdict.UNREADABLE, Verdict.UNREADABLE), v2)
    }

    @Test fun aConfirmedPriceWinsOverAPriceLearntFromTheName() {
        val (v, st) = run(w(70.0), learnt(70.0, "name"), ok(83.95), ok(83.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals(83.95, st.read!!, 0.0)
    }

    @Test fun aConfirmedPriceInAnotherCurrencyReplacesTheLearntOneQuietly() {
        val start = w(54.99, cur = "USD")
        val (v, st) = run(start, learnt(54.99, "data", "USD"), ok(139.95), ok(139.95))
        assertEquals(listOf(Verdict.AGAIN, Verdict.QUIET), v)
        assertEquals("EUR", st.cur)
        val j = PriceWatch.judge(start, learnt(54.99, "data", "USD").copy(cand = 139.95), ok(139.95), 2000L)
        assertEquals("EUR", j.currency)
        // Not confirmed: another currency is still "couldn't be read".
        assertEquals(Verdict.UNREADABLE, PriceWatch.judge(start, learnt(54.99, "data", "USD"), eur(139.95), 2000L).verdict)
    }

    @Test fun aConfirmedPriceStillNeedsTwoReadings() {
        // Rule 8: one reading never changes a wish, confirmed or not.
        val j = PriceWatch.judge(w(54.99), learnt(54.99, "tags"), ok(139.95), 1000L)
        assertEquals(Verdict.AGAIN, j.verdict)
        assertNull(j.price)
    }

    @Test fun aDoubtedReadingIsNeverConfirmed() {
        val m = Meta("Polo", "", "", 139.95, "EUR", src = "data", check = "ok")
        assertTrue(PriceWatch.confirmed(m))
        assertFalse(PriceWatch.confirmed(m, doubt = true))
        assertFalse(PriceWatch.confirmed(m.copy(check = "")))
        assertFalse(PriceWatch.confirmed(m.copy(src = "name")))
        assertFalse(PriceWatch.confirmed(m.copy(blocked = true)))
    }
}
