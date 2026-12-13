package com.wishlist.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.json.JSONObject

/**
 * "Price is wrong?" on a wish's price page (ROADMAP R4; owner, 10 November 2026), and "Send the shop's page" in Add a
 * wish when a link can't be read (owner, 6 December 2026). Since 7 December 2026 (owner: "reports without files") the
 * page is SENT online, no file and no share sheet: the shop's page as the plain price check reads it, trimmed (no
 * scripts or styles, the shop's product data kept, at most 300 KB), with first lines that say what was read and what
 * each step did, its link, the wish's price, what the app read and the app's version. No name, no phone's id, nothing
 * from the lists (owner). The hidden browser's page is never sent (it shares the in-app shop's sign-ins, so it could
 * show the person's name): only what it read goes in the first lines. At most 10 a day from this phone (owner; the
 * server also limits, supabase-reports.sql). Claude reads the reports (docs/MAP.md "Price reports and shop health"),
 * and a page that reads wrong goes into tests/shared/same-answers.json → pages, with the fix in both readers.
 */
object PriceReport {
    /** The first lines of the page: what was asked and what the reader made of it. Kept free of "--" so it stays one comment. */
    fun header(w: Wish, via: String, status: Int, m: Meta?, app: String, lang: String, steps: List<String> = emptyList(), notes: String = ""): String {
        fun clean(s: String) = s.replace("--", "- -").replace("\n", " ").take(500)
        val read = when {
            m == null -> "nothing (no title on the page)"
            m.blocked -> "blocked (a bot check or an error page)"
            m.price == null -> "no price" + (if (m.product) ", a product page" else ", not seen as a product page")
            else -> "${m.price} ${m.currency}" + (if (m.currencySure) " (the page named the currency)" else " (currency guessed)") +
                " from ${m.src.ifEmpty { "?" }}, cross-check ${m.check.ifEmpty { "none" }}"
        }
        return "<!-- Wishlist price report\n" +
            "link: ${clean(w.url)}\n" +
            "on the wish: ${w.price ?: "no price"} ${w.currency}${if (w.size.isNotBlank()) ", size " + clean(w.size) else ""}\n" +
            "read from this page: $read\n" +
            "how: $via, status $status, languages asked: $lang\n" +
            steps.joinToString("") { "step: ${clean(it)}\n" } +
            (if (notes.isNotBlank()) "app's notes: ${clean(notes)}\n" else "") +
            "app: $app\n" +
            "-->\n"
    }

    /** The most a report may be (the server refuses more, supabase-reports.sql). */
    const val MAX = 300_000
    /** Reports a day from this phone (owner). */
    const val PER_DAY = 10

    /** The page without what isn't needed to read a price: scripts (but the shop's product data), styles, pictures' code. */
    fun trim(html: String, url: String): String {
        val d = Jsoup.parse(html, url)
        d.select("script:not([type=application/ld+json]), style, noscript, template, svg, iframe, link, video, audio, canvas").remove()
        d.allElements.forEach { e -> e.attributes().asList().map { it.key }.filter { it == "style" || it.startsWith("on") || it == "srcset" }.forEach { e.removeAttr(it) } }
        return d.outerHtml().replace(Regex("\\n\\s*\\n+"), "\n")
    }

    /** The whole report as sent: the first lines and the trimmed page, cut at [MAX]. */
    fun page(header: String, html: String?, url: String): String =
        (header + (html?.let { trim(it, url) } ?: "<!-- no page could be loaded -->\n")).take(MAX)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    /** How many this phone sent [today]. */
    internal fun sentOn(c: Context, today: String): Int =
        prefs(c).let { p -> if (p.getString("report_day", "") == today) p.getInt("report_n", 0) else 0 }

    /** One more sent [today] (only a report that reached the server counts). */
    @Synchronized internal fun counted(c: Context, today: String) {
        prefs(c).edit().putString("report_day", today).putInt("report_n", sentOn(c, today) + 1).apply()
    }

    // The app's own, not a screen's: closing the screen never stops a report on its way (owner, 7 December 2026).
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /**
     * Sends in the background (owner, 7 December 2026: "continue using the app without interrupting the sending"): the
     * person can close the screen and go on; the answer comes as a short message wherever they are. [done]: the
     * screen's "Sending…" ends (harmless when the screen is gone).
     */
    fun sendInBackground(c: Context, w: Wish, done: () -> Unit = {}) {
        val app = c.applicationContext
        toast(app, tr("Sending the shop’s page. You can carry on."))
        scope.launch {
            val e = try { send(app, w) } catch (x: Exception) {
                Crash.report(x)
                tr("Couldn’t send the shop’s page. Check your connection and try again.")
            }
            // The reported wish gets a price check now (owner, 13 December 2026: a report also fixes it; PriceFix).
            val fixed = PriceFix.fix(app, w)
            done()
            if (fixed != null) toast(app, tr("Fixed: the price is now %s. Thank you!", fixed), long = true)
            else toast(app, e ?: tr("Sent. Thank you!"), long = e != null)
        }
    }

    /**
     * Reads the page as the price check does and sends the report. Null when it was sent, else what to tell the person.
     */
    suspend fun send(c: Context, w: Wish): String? {
        val today = java.time.LocalDate.now().toString()
        if (sentOn(c, today) >= PER_DAY) return tr("You’ve sent 10 pages today. Please try again tomorrow.")
        val app = try { c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty() } catch (e: Exception) { "" }
        val (html, meta, status, steps) = withContext(Dispatchers.IO) { load(c, w) }
        val notes = try { PriceFix.notes(c, w) } catch (e: Exception) { Crash.report(e); "" }
        val body = JSONObject()
            .put("p_url", w.url).put("p_wish_price", w.price ?: JSONObject.NULL).put("p_wish_cur", w.currency)
            .put("p_read_price", meta?.price ?: JSONObject.NULL).put("p_read_src", meta?.src.orEmpty())
            .put("p_read_check", meta?.check.orEmpty()).put("p_app", app)
            .put("p_page", withContext(Dispatchers.Default) { page(header(w, "plain request", status, meta, app, acceptLanguage(), steps, notes), html, w.url) })
        return try {
            Cloud.rpc("wl_price_report", body)
            counted(c, today)
            null
        } catch (e: Exception) {
            if (e.message.orEmpty().contains("rate_limited")) tr("Lots of pages were sent today. Please try again tomorrow.")
            else tr("Couldn’t send the shop’s page. Check your connection and try again.")
        }
    }

    private data class Loaded(val html: String?, val meta: Meta?, val status: Int, val steps: List<String>)

    /** The plain request's page and what was read; the hidden browser only adds what it read (never its page). */
    private suspend fun load(c: Context, w: Wish): Loaded {
        var html: String? = null
        var status = 0
        var meta: Meta? = null
        val steps = ArrayList<String>()
        try {
            val res = shopRequest(w.url)
            status = res.statusCode()
            html = res.body()
            steps += "plain request: status $status, ended at ${res.url()}, ${html.length} characters"
            meta = parsePage(Jsoup.parse(html, res.url().toString()), res.url().host.orEmpty(), status, w.size)
        } catch (e: Exception) {
            // What went wrong is the point of the report (a timeout, a refused connection, a redirect loop).
            steps += "plain request failed: ${e.javaClass.simpleName}: ${e.message.orEmpty()}"
        }
        val m = meta
        // What the hidden browser read counts as the reading when the plain request read nothing (owner, 13 December
        // 2026: every Zalando report said "blocked" though the hidden browser read the price fine).
        var best = meta
        if (m == null || m.blocked || m.price == null) {
            val shown = try { renderHtml(c, w.url) } catch (e: Exception) { steps += "hidden browser failed: ${e.javaClass.simpleName}"; null }
            if (shown == null) steps += "hidden browser: no page shown"
            else {
                val second = try { parsePage(Jsoup.parse(shown, w.url), ShopPlaces.hostOf(w.url), 200, w.size) } catch (e: Exception) { null }
                if (second != null && !second.blocked && second.price != null) best = second
                steps += "hidden browser: a page of ${shown.length} characters, read " + when {
                    second == null -> "nothing"
                    second.blocked -> "blocked"
                    second.price == null -> "no price"
                    else -> "${second.price} ${second.currency} from ${second.src}, cross-check ${second.check.ifEmpty { "none" }}"
                }
                // Only the words right after the product's name (its price area), never the rest of the hidden browser's
                // page, which can show the person's name (owner, 8 December 2026: Zalando refuses the plain request).
                val near = textNearName(Jsoup.parse(shown, w.url))
                if (near.isNotBlank()) steps += "hidden browser, right after the product's name: " + near.take(300)
            }
        }
        return Loaded(html, best, status, steps)
    }
}
