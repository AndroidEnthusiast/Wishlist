/*
 * The shop's own product data (JSON-LD, schema.org) for web/parse.js, split out of it in 2.333 (web files only shrink).
 * Same rules as FetchProduct.kt. Used as WLProduct(toNum, endsWith).ldProduct(document, url).
 */
(function (root) {
  function make(toNum, endsWith) {
  // ---- The shop's own product data (JSON-LD, schema.org), 2.145. Same rules as Fetch.kt (ldProduct, shownPrice). ----
  function ldIsProduct(o) {
    var t = o["@type"];
    var types = Array.isArray(t) ? t.map(String) : [String(t || "")];
    return types.some(function (x) { return endsWith(x, "Product") || endsWith(x, "ProductGroup"); });
  }
  function ldNodes(v) {
    if (Array.isArray(v)) return v.reduce(function (a, x) { return a.concat(ldNodes(x)); }, []);
    if (v && typeof v === "object") return [v].concat(v["@graph"] ? ldNodes(v["@graph"]).filter(function (x) { return x !== v; }) : []);
    return [];
  }
  // Only a price that is certainly this product's (owner, 23 November 2026, after bol.com's "-20%" that was another
  // product): offers with different prices, or an AggregateOffer whose lowest and highest price differ, give none.
  // Same rules as ldPrice in FetchProduct.kt.
  function ldPrice(offers) {
    if (Array.isArray(offers)) {
      var all = offers.map(ldPrice).filter(function (x) { return x; });
      if (!all.length) return null;
      return all.every(function (x) { return Math.abs(x.price - all[0].price) <= 0.005; }) ? all[0] : null;
    }
    if (!offers || typeof offers !== "object") return null;
    var cur = String(offers.priceCurrency || "");
    function num(k) {
      var v = offers[k];
      var n = v === undefined || v === null || v === "" ? null : toNum(String(v));
      return n !== null && n > 0 ? n : null;
    }
    var p = num("price");
    if (p !== null) return { price: p, currency: cur };
    var low = num("lowPrice");
    if (low !== null) {
      var high = num("highPrice");
      var count = parseInt(String(offers.offerCount === undefined ? "" : offers.offerCount), 10);
      // Only one seller, or every seller asks the same: that is the price. Otherwise it is only "from".
      var one = (high === null && (isNaN(count) || count <= 1)) || (high !== null && Math.abs(high - low) <= 0.005);
      return one ? { price: low, currency: cur } : null;
    }
    var ps = ldPrice(offers.priceSpecification);
    if (ps) return { price: ps.price, currency: ps.currency || cur };
    return ldPrice(offers.offers);
  }
  // Tracking bits a shop or a share adds to a link; they never say which size or colour.
  var TRACKING = /^(cid|utm_.*|gclid|fbclid|msclkid|ref|ref_|tag|srsltid|_ga|mc_.*|bltgh|promo.*|src|source|campaign)$/i;
  function linkParts(u) {
    var noHash = String(u || "").split("#")[0];
    var path = noHash.split("?")[0].replace(/^[a-zA-Z]+:\/\/[^/]*/, "").replace(/\/+$/, "");
    var qs = noHash.indexOf("?") >= 0 ? noHash.slice(noHash.indexOf("?") + 1) : "";
    var q = qs.split("&").filter(function (x) { return x.trim() && !TRACKING.test(x.split("=")[0]); });
    return { path: path, q: q };
  }
  // Which variant of a ProductGroup a page is (owner, 23 November 2026): same address, every detail of the variant's
  // link also in the page's, tracking bits ignored; two equally good: none. Same rules as variantOf in FetchProduct.kt.
  function variantOf(variants, url) {
    var me = linkParts(url), fits = [];
    variants.forEach(function (v) {
      var u = String(v.url || "");
      if (!u) return;
      var vp = linkParts(u);
      var same = vp.path === me.path || (vp.path && endsWith(me.path, vp.path)) || (me.path && endsWith(vp.path, me.path));
      var all = vp.q.every(function (x) { return me.q.indexOf(x) >= 0; });
      if (same && all) fits.push({ v: v, n: vp.q.length });
    });
    if (!fits.length) return null;
    var best = Math.max.apply(null, fits.map(function (f) { return f.n; }));
    var top = fits.filter(function (f) { return f.n === best; });
    return top.length === 1 ? top[0].v : null;
  }
  // The sizes a link names (owner, 7 December 2026: Zalando's "?selectedsizes=S,M,36,38"): the variants whose size is
  // one of the link's details; their price when they all share one. Same rules as sizesPrice in FetchProduct.kt.
  function sizesPrice(variants, url) {
    var named = [];
    linkParts(url).q.forEach(function (x) {
      var i = x.indexOf("="), v = i >= 0 ? x.slice(i + 1) : "";
      try { v = decodeURIComponent(v.replace(/\+/g, " ")); } catch (e) { }
      v.split(",").forEach(function (y) { y = y.trim().toLowerCase(); if (y) named.push(y); });
    });
    if (!named.length) return null;
    var hits = variants.filter(function (x) { return typeof x.size === "string" && named.indexOf(x.size.trim().toLowerCase()) >= 0; });
    if (!hits.length) return null;
    var prices = hits.map(function (x) { return ldPrice(x.offers); });
    if (prices.some(function (x) { return !x; })) return null;
    return prices.every(function (x) { return Math.abs(x.price - prices[0].price) <= 0.005; }) ? prices[0] : null;
  }
  // True when an amount read elsewhere on the page may be this product's price (owner, 7 December 2026: Zalando's
  // jacket at €63.99 got €39.99 from another product's "Normale prijs"): when the shop's data lists prices it couldn't
  // choose between, only one of those. Same rules as mayBe in FetchProduct.kt.
  function mayBe(ld, amount) {
    return !ld || ld.price !== null || !ld.prices.length || ld.prices.some(function (x) { return Math.abs(x - amount) <= 0.005; });
  }
  function ldImage(v) {
    if (typeof v === "string") return v;
    if (Array.isArray(v)) return v.length ? ldImage(v[0]) : "";
    if (v && typeof v === "object") return String(v.url || v.contentUrl || "");
    return "";
  }
  // Sold out (owner, 30 November 2026): only from the shop's own product data (schema.org availability). true = the
  // whole product is sold out, false = it can be bought, null = unsure. Same rules as ldStock in FetchProduct.kt.
  var STOCK_OUT = ["outofstock", "soldout", "discontinued"];
  var STOCK_IN = ["instock", "limitedavailability", "onlineonly", "instoreonly", "preorder", "presale", "backorder"];
  function stockOfAll(all) {
    if (all.some(function (x) { return x === false; })) return false;
    if (all.length && all.every(function (x) { return x === true; })) return true;
    return null;
  }
  function ldStock(offers) {
    if (Array.isArray(offers)) return stockOfAll(offers.map(ldStock));
    if (!offers || typeof offers !== "object") return null;
    var a = String(offers.availability === undefined || offers.availability === null ? "" : offers.availability).trim();
    a = a.slice(a.lastIndexOf("/") + 1).toLowerCase();
    if (STOCK_OUT.indexOf(a) >= 0) return true;
    if (STOCK_IN.indexOf(a) >= 0) return false;
    return ldStock(offers.offers);
  }
  function ldProduct(d, url) {
    var scripts = d.querySelectorAll('script[type="application/ld+json"]');
    for (var i = 0; i < scripts.length; i++) {
      var v;
      try { v = JSON.parse(String(scripts[i].textContent || "").trim()); } catch (e) { continue; }
      var p = ldNodes(v).filter(function (o) { return o && typeof o === "object" && ldIsProduct(o); })[0];
      if (!p) continue;
      var price = ldPrice(p.offers), listed = [];
      var variants = Array.isArray(p.hasVariant) ? p.hasVariant.filter(function (x) { return x && typeof x === "object"; }) : null;
      if (variants) {
        // This page's own variant; else only a price every variant shares (never the family's "from" price).
        var here = variantOf(variants, url);
        var prices = variants.map(function (x) { return ldPrice(x.offers); }).filter(function (x) { return x; });
        if (here) price = ldPrice(here.offers);
        else if (prices.length && prices.length === variants.length && prices.every(function (x) { return Math.abs(x.price - prices[0].price) <= 0.005; })) price = prices[0];
        else price = sizesPrice(variants, url);
        if (!price) prices.forEach(function (x) { if (listed.indexOf(x.price) < 0) listed.push(x.price); });
      }
      var image = ldImage(p.image) || (variants && variants[0] ? ldImage(variants[0].image) : "");
      // The whole product: its own offers and every variant's (never one size or colour on its own).
      var own = ldStock(p.offers);
      var soldOut = !variants || !variants.length ? own
        : stockOfAll(variants.map(function (x) { return ldStock(x.offers); }).concat(own === null ? [] : [own]));
      // The shop's own words about the product (6 December 2026: "About this product" in the app).
      var desc = typeof p.description === "string" ? p.description : "";
      return { name: String(p.name || "").trim(), image: image, price: price ? price.price : null, currency: price ? price.currency : "", soldOut: soldOut, desc: desc, prices: listed };
    }
    return null;
  }
    return { ldProduct: ldProduct, mayBe: mayBe };
  }
  root.WLProduct = make;
  if (typeof module !== "undefined" && module.exports) module.exports = make;
})(typeof window !== "undefined" ? window : this);
