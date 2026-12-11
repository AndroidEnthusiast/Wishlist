// The library security list (owner, 11 December 2026: "Read them. I allow you"). Neither a Claude Code session nor
// GitHub's built-in token may read the Dependabot alerts, so .github/workflows/alerts.yml runs this on GitHub: it takes
// the app's library list from GitHub's dependency graph (sbom.json, the same list Dependabot checks) and asks the
// public database osv.dev, which Dependabot's alerts also come from, which versions have known security problems.
// Prints one line per problem: severity, library@version, fixed in, id, summary. Reads only.
//   node tests/deps/osv.js sbom.json
const fs = require("fs");
const sbom = JSON.parse(fs.readFileSync(process.argv[2], "utf8")).sbom;
const pkgs = [];
for (const p of sbom.packages) {
  const purl = ((p.externalRefs || []).find(r => r.referenceType === "purl") || {}).referenceLocator || "";
  const m = /^pkg:(maven|npm)\/(.+)@([^@?]+)$/.exec(purl);
  if (!m) continue;
  const ver = decodeURIComponent(m[3]);
  if (!/^[0-9]/.test(ver)) continue; // ranges such as ^1.50.0 are not one version
  const name = m[1] === "maven" ? decodeURIComponent(m[2]).replace("/", ":") : decodeURIComponent(m[2]);
  pkgs.push({ eco: m[1] === "maven" ? "Maven" : "npm", name, ver });
}
(async () => {
  const hits = [];
  for (let i = 0; i < pkgs.length; i += 500) {
    const part = pkgs.slice(i, i + 500);
    const r = await fetch("https://api.osv.dev/v1/querybatch", { method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ queries: part.map(p => ({ package: { ecosystem: p.eco, name: p.name }, version: p.ver })) }) });
    const res = (await r.json()).results;
    res.forEach((x, k) => (x.vulns || []).forEach(v => hits.push({ p: part[k], id: v.id })));
  }
  const seen = new Set();
  const lines = [];
  for (const h of hits) {
    if (seen.has(h.id + h.p.name)) continue;
    seen.add(h.id + h.p.name);
    const v = await (await fetch("https://api.osv.dev/v1/vulns/" + h.id)).json();
    const sev = ((v.database_specific || {}).severity || "?").toLowerCase();
    let fixed = "";
    for (const a of v.affected || []) if (a.package && a.package.name === h.p.name)
      for (const r of a.ranges || []) for (const e of r.events || []) if (e.fixed) fixed += (fixed ? "," : "") + e.fixed;
    lines.push([sev, h.p.name + "@" + h.p.ver, "fixed " + (fixed || "none"), (v.aliases || []).concat(v.id).join(" "), (v.summary || "").slice(0, 120)].join("\t"));
  }
  lines.sort();
  console.log(pkgs.length + " libraries checked, " + lines.length + " known problems");
  for (const l of lines) console.log(l);
})().catch(e => { console.log("osv check failed: " + e.message); process.exit(1); });
