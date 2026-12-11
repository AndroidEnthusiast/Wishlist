// Dependabot security alerts only (owner, 8 December 2026). Keeps the workflow that tells GitHub which libraries the
// app uses: without it the alerts stay blind to every Android library. Also keeps the owner's choice of "alerts
// only": no dependabot.yml (that would open update pull requests and push branches that start the build).
const fs = require("fs");
const path = require("path");
const root = path.join(__dirname, "..", "..");
let bad = 0;
const ok = (c, m) => { if (!c) { console.log("FAIL: " + m); bad++; } };
const wf = path.join(root, ".github/workflows/dependencies.yml");
ok(fs.existsSync(wf), ".github/workflows/dependencies.yml is missing");
if (fs.existsSync(wf)) {
  const s = fs.readFileSync(wf, "utf8");
  ok(/gradle\/actions\/dependency-submission@/.test(s), "it must use gradle/actions/dependency-submission");
  ok(/contents:\s*write/.test(s), "it needs contents: write to send the list");
  ok(/branches:\s*\[main\]/.test(s), "it must run on main only");
  ok(s.includes("'app/build.gradle.kts'"), "it must run when app/build.gradle.kts changes");
  ok(/workflow_dispatch/.test(s), "it must be startable by hand");
  const gv = (fs.readFileSync(path.join(root, ".github/workflows/build.yml"), "utf8").match(/gradle-version: '([^']+)'/) || [])[1];
  ok(gv && s.includes("gradle-version: '" + gv + "'"), "it must use the same Gradle version as build.yml (" + gv + ")");
}
// The hand-run alert list (owner, 11 December 2026): only by hand, only reading.
const al = path.join(root, ".github/workflows/alerts.yml");
if (fs.existsSync(al)) {
  const s = fs.readFileSync(al, "utf8");
  ok(/^on:\s*\n\s*workflow_dispatch:\s*$/m.test(s) && !/\b(push|schedule|pull_request)\b:/.test(s), "alerts.yml must only run by hand");
  ok(!/:\s*write\b/.test(s), "alerts.yml must only read");
}
ok(!fs.existsSync(path.join(root, ".github/dependabot.yml")), ".github/dependabot.yml exists: the owner chose alerts only, no update pull requests");
console.log(bad ? bad + " problem(s)" : "dependency alerts workflow OK");
process.exit(bad ? 1 : 0);
