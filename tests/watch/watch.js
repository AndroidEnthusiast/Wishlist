// The daily shop watch (owner, 7 December 2026, "never wrong silently"; docs/MAP.md "Price reports and shop health"):
// reads every page in links.json the way the app's plain price check does (the same reader, web/parse.js, Rule 2)
// and says per page: "ok" (a price, or sizes with their own price, and the cross-check doesn't differ), "blocked"
// (the shop refuses GitHub's computers: not a failure, the phones still read it) or "wrong" (what's wanted wasn't
// read, or the cross-check differs). Any "wrong" fails the run: .github/workflows/shop-watch.yml then opens the issue
// "Shop pages that read wrong" so Claude fixes the reader. Run: node tests/watch/watch.js (needs tests/node_modules).
const { JSDOM } = require("jsdom");
const fs = require("fs");
const path = require("path");
const root = path.join(__dirname, "..", "..");
const web = f => fs.readFileSync(path.join(root, "web", f), "utf8");
const dom = new JSDOM("<!doctype html><html><body></body></html>", { runScripts: "outside-only" });
const w = dom.window;
w.eval(web("i18n.js"));
w.eval(web("parse-product.js"));
w.eval(web("parse.js"));
// The app's own request (Fetch.kt UA and Accept-Language), so the shop answers GitHub as it answers a phone.
const UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";
const links = JSON.parse(fs.readFileSync(path.join(__dirname, "links.json"), "utf8")).links;

/** What one page read: "ok", "blocked" or "wrong", with the details. */
function judge(link, status, html, finalUrl) {
  const d = new w.DOMParser().parseFromString(html, "text/html");
  const host = w.WLParse.hostOfUrl(finalUrl);
  const got = w.WLParse.parsePage(d, host, status, finalUrl, "");
  if (!got) return { verdict: "wrong", why: "no product page (status " + status + ")" };
  if (got.blocked) return { verdict: "blocked", why: "status " + status };
  const said = "price " + got.price + " " + got.currency + " from " + (got.src || "-") + ", cross-check " + (got.check || "none") +
    ", " + got.sizes.length + " sizes";
  if (got.check === "differs") return { verdict: "wrong", why: "the cross-check differs: " + said };
  const ok = link.want === "sizes" ? got.sizes.length > 1 : got.price !== null;
  return { verdict: ok ? "ok" : "wrong", why: said };
}

async function main() {
  const out = [];
  for (const link of links) {
    let r;
    try {
      const res = await fetch(link.url, { headers: { "User-Agent": UA, "Accept-Language": "nl-NL,nl;q=0.9,en;q=0.8" }, redirect: "follow" });
      const html = await res.text();
      r = judge(link, res.status, html, res.url || link.url);
    } catch (e) {
      r = { verdict: "blocked", why: "couldn't load: " + e.message };
    }
    out.push({ url: link.url, ...r });
    console.log(r.verdict.padEnd(8) + link.url + "\n         " + r.why);
  }
  const wrong = out.filter(x => x.verdict === "wrong");
  if (wrong.length) {
    fs.writeFileSync(path.join(root, "shops-wrong.md"), "These shop pages read wrong in the daily shop watch (tests/watch/watch.js). Claude: fix both readers (Fetch*.kt and web/parse.js), add the page to tests/shared/same-answers.json.\n\n" +
      wrong.map(x => "- " + x.url + ": " + x.why).join("\n") + "\n");
    process.exit(1);
  }
}

if (require.main === module) main();
module.exports = { judge };
