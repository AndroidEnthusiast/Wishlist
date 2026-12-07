// For Claude only (owner, 7 December 2026; docs/MAP.md "Price reports and shop health"): reads the price reports and
// the shop health list from Supabase with the project's SECRET key. The key is never in this project (it is public):
// in a Claude Code session it is saved as a network secret for the Supabase host and the session's network adds it to
// each request (header apikey), so this script sends a stand-in. Elsewhere set WL_SECRET_KEY.
//   node tests/watch/reports.js health          the last 14 days per shop, the worst first
//   node tests/watch/reports.js list            the newest 30 reports (no pages)
//   node tests/watch/reports.js page <id> <dir> one report's page, saved to <dir>/report-<id>.html
// Never commit a report's page or anything from it but a shop's link (tests/shared/same-answers.json gets a page
// made by hand from what was learnt, with nothing personal in it).
const fs = require("fs");
const path = require("path");
const BASE = "https://aspnmvmsvwbezdltykgx.supabase.co/rest/v1/";
const key = process.env.WL_SECRET_KEY || "sb_secret_stand-in";
async function get(q) {
  const r = await fetch(BASE + q, { headers: { apikey: key, Accept: "application/json" } });
  if (r.status !== 200) throw new Error("Supabase said " + r.status + ": " + (await r.text()).slice(0, 200));
  return r.json();
}
(async () => {
  const [what, a, b] = process.argv.slice(2);
  if (what === "health") {
    const since = new Date(Date.now() - 14 * 864e5).toISOString().slice(0, 10);
    const rows = await get("wl_shop_health?select=*&day=gte." + since);
    const per = {};
    for (const r of rows) { const p = per[r.host] || (per[r.host] = { ok: 0, none: 0, fail: 0, blocked: 0, doubt: 0 }); for (const k in p) p[k] += r[k]; }
    const list = Object.entries(per).map(([h, p]) => ({ h, ...p, bad: (p.fail + p.doubt) / Math.max(1, p.ok + p.none + p.fail + p.blocked + p.doubt) }))
      .sort((x, y) => y.bad - x.bad);
    for (const x of list) console.log(`${(x.bad * 100).toFixed(0).padStart(3)}% bad  ${x.h.padEnd(30)} ok ${x.ok}, no price ${x.none}, failed ${x.fail}, blocked ${x.blocked}, doubted ${x.doubt}`);
  } else if (what === "list") {
    for (const r of await get("wl_price_reports?select=id,at,url,wish_price,wish_cur,read_price,read_src,read_check,app&order=id.desc&limit=30"))
      console.log(`#${r.id} ${r.at.slice(0, 10)} app ${r.app}: wish ${r.wish_price} ${r.wish_cur}, read ${r.read_price} from ${r.read_src || "-"} (check ${r.read_check || "none"})\n    ${r.url}`);
  } else if (what === "page" && a && b) {
    const r = (await get("wl_price_reports?select=page&id=eq." + Number(a)))[0];
    if (!r) throw new Error("no report #" + a);
    const f = path.join(b, "report-" + Number(a) + ".html");
    fs.writeFileSync(f, r.page);
    console.log("saved " + f);
  } else {
    console.log("node tests/watch/reports.js health | list | page <id> <dir>");
  }
})().catch(e => { console.log(e.message); process.exit(1); });
