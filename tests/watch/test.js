// The daily shop watch's verdicts (tests/watch/watch.js; owner, 7 December 2026): what a page read is "ok", "blocked"
// or "wrong", without loading any shop (the watch itself runs on GitHub every day).
const { judge } = require("./watch.js");
const fs = require("fs");
const path = require("path");
let fails = 0, n = 0;
function check(name, cond) { n++; if (!cond) { fails++; console.log("FAIL " + name); } }
const ld = p => '<script type="application/ld+json">{"@type":"Product","name":"Lamp","offers":{"@type":"Offer","price":"' + p + '","priceCurrency":"EUR"}}</script>';
const page = (p, near) => "<html><head><title>Lamp</title>" + ld(p) + "</head><body><div><h1>Lamp</h1><span>" + near + "</span></div></body></html>";
const url = "https://shop.example/lamp";
check("a price that agrees is ok", judge({ url, want: "price" }, 200, page("20.00", "€ 20,00"), url).verdict === "ok");
check("a cross-check that differs is wrong", judge({ url, want: "price" }, 200, page("20.00", "€ 25,00"), url).verdict === "wrong");
check("no price is wrong", judge({ url, want: "price" }, 200, "<html><head><title>Lamp</title></head><body><h1>Lamp</h1></body></html>", url).verdict === "wrong");
check("a refusal is blocked, not wrong", judge({ url, want: "price" }, 403, "<html><head><title>Access denied</title></head></html>", url).verdict === "blocked");
// The Zalando blazer (sizes with their own price): the sizes are what's wanted.
const cases = JSON.parse(fs.readFileSync(path.join(__dirname, "..", "shared", "same-answers.json"), "utf8")).pages;
const blazer = cases.find(p => p.name.startsWith("Zalando blazer, no size anywhere"));
check("sizes with their own price are ok when sizes are wanted", judge({ url: blazer.url, want: "sizes" }, 200, blazer.html, blazer.url).verdict === "ok");
check("…and wrong when one price is wanted", judge({ url: blazer.url, want: "price" }, 200, blazer.html, blazer.url).verdict === "wrong");
// The list is links only (the project is public): no names, notes or anything else.
const links = JSON.parse(fs.readFileSync(path.join(__dirname, "links.json"), "utf8")).links;
check("links.json holds only http(s) links and what's wanted",
  links.every(l => Object.keys(l).every(k => k === "url" || k === "want") && /^https?:\/\//.test(l.url) && (l.want === "price" || l.want === "sizes")));
if (fails) { console.log(fails + " of " + n + " shop watch checks failed"); process.exit(1); }
console.log("all " + n + " shop watch checks passed");
