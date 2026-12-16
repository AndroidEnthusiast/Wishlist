// The web pages' half of tests/shared/same-answers.json: web/parse.js and web/occasion.js must give the answers
// listed there. The app checks the same file (app/src/test/java/com/wishlist/app/SameAnswersTest.kt), so the app
// and the web pages can't drift apart.
const { JSDOM } = require("jsdom");
const fs = require("fs");
const path = require("path");
const web = f => fs.readFileSync(path.join(__dirname, "..", "..", "web", f), "utf8");
const cases = JSON.parse(fs.readFileSync(path.join(__dirname, "same-answers.json"), "utf8"));
const dom = new JSDOM("<!doctype html><html><body></body></html>", { runScripts: "outside-only" });
const w = dom.window;
w.eval(web("i18n.js"));
w.eval(web("parse-product.js"));
w.eval(web("parse.js"));
w.eval(web("occasion.js"));
let fails = 0, n = 0;
function check(name, cond) { n++; if (!cond) { fails++; console.log("FAIL " + name); } }
for (const [text, want] of cases.toNum) {
  const got = w.WLParse.toNum(text);
  check("toNum " + JSON.stringify(text) + " = " + want + " (got " + got + ")", got === want);
}
for (const [text, host, want] of cases.currency) {
  const got = w.WLParse.currencyOf(text, host);
  check("currency " + text + " on " + host + " = " + want + " (got " + got + ")", got === want);
}
for (const [text, want] of cases.cleanUrl) {
  const got = w.WLParse.cleanUrl(text);
  check("cleanUrl " + text + " = " + want + " (got " + got + ")", got === want);
}
for (const [o, today, want] of cases.occasion) {
  const [y, m, d] = today.split("-").map(Number);
  const got = w.occasionLine(o, new w.Date(y, m - 1, d));
  check("occasion " + JSON.stringify(o) + " on " + today + " = " + JSON.stringify(want) + " (got " + JSON.stringify(got) + ")", got === want);
}
// Whole product pages (2.178): the same page, the same price, currency and "the page named the currency itself".
for (const pg of cases.pages) {
  const d = new w.DOMParser().parseFromString(pg.html, "text/html");
  const got = w.WLParse.parsePage(d, pg.host, pg.status, pg.url, pg.size || "");
  check("page: " + pg.name + " price = " + pg.price + " (got " + (got && got.price) + ")", !!got && got.price === pg.price);
  // The photo row (16 December 2026): the same photos, in the same order.
  if (got && pg.images !== undefined) check("page: " + pg.name + " images = " + JSON.stringify(pg.images) + " (got " + JSON.stringify(got.images) + ")", JSON.stringify(got.images) === JSON.stringify(pg.images));
  if (got && pg.image !== undefined) check("page: " + pg.name + " image = " + pg.image + " (got " + got.image + ")", got.image === pg.image);
  if (got && pg.currency !== undefined) check("page: " + pg.name + " currency = " + pg.currency + " (got " + got.currency + ")", got.currency === pg.currency);
  if (got && pg.sure !== undefined) check("page: " + pg.name + " sure = " + pg.sure + " (got " + got.currencySure + ")", got.currencySure === pg.sure);
  // Where on the page the price was read (owner, 23 November 2026: "same place on the page").
  if (got && pg.src !== undefined) check("page: " + pg.name + " src = " + pg.src + " (got " + got.src + ")", got.src === pg.src);
  // Sold out (6 December 2026): "out" = the whole product, "in" = can be bought, "unsure" = not marked.
  if (got && pg.stock !== undefined) {
    const s = got.soldOut === true ? "out" : got.soldOut === false ? "in" : "unsure";
    check("page: " + pg.name + " stock = " + pg.stock + " (got " + s + ")", s === pg.stock);
  }
  // The shop's description (6 December 2026): the same plain text, cut at the same place.
  if (got && pg.about !== undefined) check("page: " + pg.name + " about (got " + JSON.stringify(got.about) + ")", got.about === pg.about);
  // Sizes with their own price (owner, 7 December 2026): the shop's sizes and the one size the link names.
  if (got && pg.sizes !== undefined) check("page: " + pg.name + " sizes (got " + JSON.stringify(got.sizes) + ")", JSON.stringify(got.sizes) === JSON.stringify(pg.sizes));
  // The cross-check (owner, 7 December 2026): the price printed right after the product's name.
  if (got && pg.check !== undefined) check("page: " + pg.name + " check = " + pg.check + " (got " + got.check + ")", got.check === pg.check);
  if (got && pg.linkSize !== undefined) check("page: " + pg.name + " linkSize = " + pg.linkSize + " (got " + got.size + ")", got.size === pg.linkSize);
  if (got && pg.product !== undefined) check("page: " + pg.name + " product = " + pg.product + " (got " + got.product + ")", got.product === pg.product);
}
console.log((fails ? fails + " of " : "all ") + n + " shared checks " + (fails ? "FAILED" : "passed"));
process.exit(fails ? 1 : 0);
