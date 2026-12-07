// For Claude only (owner, 7 December 2026; docs/MAP.md "Price reports and shop health"): reads the price reports and
// the shop health list through wl_reports_read (supabase-reports.sql), a read-only function with its own password
// (owner: "Don't use the service key"). The password is never in this project (it is public): in a Claude Code
// session it is a network secret of the environment for the Supabase host, header x-reports-key, which the session's
// network adds to each request, so this script sends a stand-in. Elsewhere set WL_REPORTS_KEY. In a Claude Code
// session Node's fetch only uses that network with NODE_USE_ENV_PROXY=1 NODE_EXTRA_CA_CERTS=/root/.ccr/ca-bundle.crt.
//   node tests/watch/reports.js health          the last 14 days per shop, the worst first
//   node tests/watch/reports.js list            the newest 30 reports (no pages)
//   node tests/watch/reports.js page <id> <dir> one report's page, saved to <dir>/report-<id>.html
// Never commit a report's page or anything from it but a shop's link (tests/shared/same-answers.json gets a page
// made by hand from what was learnt, with nothing personal in it).
const fs = require("fs");
const path = require("path");
const URL_ = "https://aspnmvmsvwbezdltykgx.supabase.co/rest/v1/rpc/wl_reports_read";
const PUBLIC_KEY = "sb_publishable_2RpbWlDJBB3yV2TO-h68xA_i-gXfd_t"; // public, also in the app and web pages
const pass = process.env.WL_REPORTS_KEY || "stand-in";
async function read(what, id) {
  const r = await fetch(URL_, {
    method: "POST",
    headers: { apikey: PUBLIC_KEY, "x-reports-key": pass, "Content-Type": "application/json" },
    body: JSON.stringify({ p_what: what, p_id: id === undefined ? null : id })
  });
  const text = await r.text();
  if (r.status !== 200) throw new Error("Supabase said " + r.status + ": " + text.slice(0, 200));
  const v = JSON.parse(text);
  if (v && v.error) throw new Error(v.error === "wrong_password" ? "Wrong or missing reports password (header x-reports-key)." : v.error);
  return v;
}
(async () => {
  const [what, a, b] = process.argv.slice(2);
  if (what === "health") {
    const rows = await read("health");
    const per = {};
    for (const r of rows) { const p = per[r.host] || (per[r.host] = { ok: 0, none: 0, fail: 0, blocked: 0, doubt: 0 }); for (const k in p) p[k] += r[k]; }
    const list = Object.entries(per).map(([h, p]) => ({ h, ...p, bad: (p.fail + p.doubt) / Math.max(1, p.ok + p.none + p.fail + p.blocked + p.doubt) }))
      .sort((x, y) => y.bad - x.bad);
    for (const x of list) console.log(`${(x.bad * 100).toFixed(0).padStart(3)}% bad  ${x.h.padEnd(30)} ok ${x.ok}, no price ${x.none}, failed ${x.fail}, blocked ${x.blocked}, doubted ${x.doubt}`);
  } else if (what === "list") {
    for (const r of await read("list"))
      console.log(`#${r.id} ${r.at.slice(0, 10)} app ${r.app}: wish ${r.wish_price} ${r.wish_cur}, read ${r.read_price} from ${r.read_src || "-"} (check ${r.read_check || "none"})\n    ${r.url}`);
  } else if (what === "page" && a && b) {
    const r = await read("page", Number(a));
    if (!r) throw new Error("no report #" + a);
    const f = path.join(b, "report-" + Number(a) + ".html");
    fs.writeFileSync(f, r.page);
    console.log("saved " + f);
  } else {
    console.log("node tests/watch/reports.js health | list | page <id> <dir>");
  }
})().catch(e => { console.log(e.message); process.exit(1); });
