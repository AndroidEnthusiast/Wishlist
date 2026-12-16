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
  // A variant's size as the shop writes it ("" when it has none).
  function sizeOf(v) { return typeof v.size === "string" ? v.size.trim() : ""; }
  // The variants whose size is one of the link's details (any detail, split at commas, any case).
  function linkSizeHits(variants, url) {
    var named = [];
    linkParts(url).q.forEach(function (x) {
      var i = x.indexOf("="), v = i >= 0 ? x.slice(i + 1) : "";
      try { v = decodeURIComponent(v.replace(/\+/g, " ")); } catch (e) { }
      v.split(",").forEach(function (y) { y = y.trim().toLowerCase(); if (y) named.push(y); });
    });
    if (!named.length) return [];
    return variants.filter(function (x) { return named.indexOf(sizeOf(x).toLowerCase()) >= 0; });
  }
  function sizesPrice(variants, url) {
    var hits = linkSizeHits(variants, url);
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
  // Every photo in the product data (owner, 16 December 2026: the photo row in Add a wish). Same as ldImages in FetchPhotos.kt.
  function ldImages(v) {
    if (typeof v === "string") return [v];
    if (Array.isArray(v)) return v.reduce(function (all, x) { return all.concat(ldImages(x)); }, []);
    if (v && typeof v === "object") { var u = String(v.url || v.contentUrl || ""); return u ? [u] : []; }
    return [];
  }
  /*
   * The product's own photos, the main one first, at most 5 (owner, 16 December 2026: "up to 5", picked in Add a wish).
   * From the product data, the page's share tags and its product microdata, never another product's tile (foreign);
   * no logos, icons, drawings or animations; the same photo in another size only once. Same as productPhotos in
   * FetchPhotos.kt (Rule 2).
   */
  var PHOTO_NOT = /logo|icon|sprite|favicon|placeholder|blank|pixel|badge|spinner|loading/i;
  function productPhotos(main, d, base, ldImgs, foreign, absUrl, secureImage) {
    var out = [], seen = {};
    function add(u, always) {
      u = String(u || "").trim();
      if (!u) return;
      u = secureImage(absUrl(u, base));
      if (!/^https:\/\//i.test(u)) return;
      var path = u.split(/[?#]/)[0], last = path.slice(path.lastIndexOf("/") + 1);
      if (!always && (/\.(svg|gif)$/i.test(path) || PHOTO_NOT.test(last))) return;
      var key = /\.(jpe?g|png|webp|avif)$/i.test(path) ? path.toLowerCase() : u;
      if (seen[key]) return;
      seen[key] = 1; out.push(u);
    }
    if (main) add(main, true);
    (ldImgs || []).forEach(function (u) { add(u, false); });
    var tags = d.querySelectorAll('meta[property="og:image:secure_url"], meta[property="og:image"], meta[name="twitter:image"], [itemprop="image"]');
    for (var i = 0; i < tags.length; i++) {
      if (foreign(tags[i], base)) continue;
      var t = tags[i];
      add(t.getAttribute("content") || t.getAttribute("src") || t.getAttribute("href"), false);
    }
    return out.slice(0, 5);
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
  function ldProduct(d, url, size) {
    var scripts = d.querySelectorAll('script[type="application/ld+json"]');
    for (var i = 0; i < scripts.length; i++) {
      var v;
      try { v = JSON.parse(String(scripts[i].textContent || "").trim()); } catch (e) { continue; }
      var p = ldNodes(v).filter(function (o) { return o && typeof o === "object" && ldIsProduct(o); })[0];
      if (!p) continue;
      var price = ldPrice(p.offers), listed = [], sizes = [], linkSize = "";
      var variants = Array.isArray(p.hasVariant) ? p.hasVariant.filter(function (x) { return x && typeof x === "object"; }) : null;
      if (variants) {
        // The wish's own size first (owner, 7 December 2026); then this page's own variant; else only a price every
        // variant shares, or the one the sizes in the link share (never the family's "from" price).
        var want = String(size || "").trim().toLowerCase();
        var mine = want ? variants.filter(function (x) { return sizeOf(x).toLowerCase() === want; })[0] : null;
        var here = variantOf(variants, url);
        var prices = variants.map(function (x) { return ldPrice(x.offers); }).filter(function (x) { return x; });
        if (mine) price = ldPrice(mine.offers);
        else if (here) price = ldPrice(here.offers);
        else if (prices.length && prices.length === variants.length && prices.every(function (x) { return Math.abs(x.price - prices[0].price) <= 0.005; })) price = prices[0];
        else price = sizesPrice(variants, url);
        if (!price) prices.forEach(function (x) { if (listed.indexOf(x.price) < 0) listed.push(x.price); });
        // Every size with its own price, when they don't all cost the same (what "Which size?" offers).
        var seen = {};
        variants.forEach(function (x) {
          var sz = sizeOf(x), pr = ldPrice(x.offers);
          if (sz && pr && !Object.prototype.hasOwnProperty.call(seen, sz)) { seen[sz] = true; sizes.push([sz, pr.price]); }
        });
        if (!sizes.some(function (x) { return Math.abs(x[1] - sizes[0][1]) > 0.005; })) sizes = [];
        // The one shop size the link names (it fills in the wish's size, owner).
        if (here && sizeOf(here)) linkSize = sizeOf(here);
        else {
          var named = [];
          linkSizeHits(variants, url).forEach(function (x) { if (named.indexOf(sizeOf(x)) < 0) named.push(sizeOf(x)); });
          if (named.length === 1) linkSize = named[0];
        }
      }
      var image = ldImage(p.image) || (variants && variants[0] ? ldImage(variants[0].image) : "");
      // The whole product: its own offers and every variant's (never one size or colour on its own).
      var own = ldStock(p.offers);
      var soldOut = !variants || !variants.length ? own
        : stockOfAll(variants.map(function (x) { return ldStock(x.offers); }).concat(own === null ? [] : [own]));
      // The shop's own words about the product (6 December 2026: "About this product" in the app).
      var desc = typeof p.description === "string" ? p.description : "";
      var images = ldImages(p.image);
      if (!images.length && variants && variants[0]) images = ldImages(variants[0].image);
      return { name: String(p.name || "").trim(), image: image, images: images, price: price ? price.price : null, currency: price ? price.currency : "", soldOut: soldOut, desc: desc, prices: listed, sizes: sizes, linkSize: linkSize };
    }
    return null;
  }
    // The cross-check (owner, 7 December 2026, "never wrong silently"): the prices printed right after the product's
    // name (its h1), where a person reads the price. Since 8 December 2026 (owner's reports: a Zalando perfume read its
    // "Recommended retail price") a price with an old-price label before it ("Original price", "Was", "Adviesprijs",
    // "Gemiddelde prijs", "Vanaf", …) or crossed out is not the price now. "ok" when the reading is one of the current
    // ones (or, when the reading is one of the prices the shop's data lists for its sizes or colours, one of those is),
    // "differs" when not, "" when the page prints no current price there. Same rules as nameCheck in FetchProduct.kt
    // (Rule 2). [foreign] and [SHOWN_PRICE] come from parse.js.
    var NEAR = 160, SKIP_TEXT = { script: 1, style: 1, noscript: 1, template: 1 }, STRUCK = { del: 1, s: 1, strike: 1 },
      SPACES = /[\s   ]+/g;
    // Words before a price that say it isn't the price now (owner, 8 December 2026). Same list as OLD_LABEL in FetchProduct.kt.
    var OLD_LABEL = /\b(was|voorheen|eerder|origin\w*|oorspronkelijk\w*|originele|adviesprijs|advies|rrp|msrp|uvp|recommended|retail|average|gemiddelde|lowest|laagste|normale|normal|regular|reguliere?|vanaf|from|statt|instead|vorher|previously|avant|conseill\w*)\b/i;
    function oldLabel(label) { return OLD_LABEL.test(label); }
    // "From" words (owner, 9 December 2026: Zalando's "Vanaf € 59,95" when the price depends on the size): right after
    // the product's name such a price is the price now (the cheapest size). Same list as FROM_LABEL in FetchProduct.kt.
    var FROM_LABEL = /\b(vanaf|from|ab)\b/gi, FROM_WORD = /\b(vanaf|from|ab)\b/i;
    // The price now. With a size on the wish (sized) a "from" price is not (owner, 11 December 2026: the LEANNE blazer
    // in size S showed Zalando's "Vanaf € 84,43" of another size). Same as Near.now in FetchProduct.kt.
    function isNow(x, sized) { return !x.old && !(sized && x.from); }
    // Stands where another product starts (a link to another page, a recommended block): the words after the name end there.
    var OTHER = "\u0001";
    // The words just before [start] in [text] (at most 40 characters, and never past the price before them).
    function labelBefore(text, start, SHOWN_PRICE) {
      var w = text.substring(Math.max(0, start - 40), start), re = new RegExp(SHOWN_PRICE.source, "g"), m, end = -1;
      while ((m = re.exec(w))) end = m.index + m[0].length;
      return end < 0 ? w : w.substring(end);
    }
    // An element's words, one space between pieces, scripts left out; crossed-out text starts with "was". [other]:
    // elements that belong to another product, written as OTHER (owner, 9 December 2026: a recommended jacket's price).
    function words(e, other) {
      var out = [];
      (function walk(n, struck) {
        for (var c = n.firstChild; c; c = c.nextSibling) {
          if (c.nodeType === 3) { var t = String(c.nodeValue || "").replace(SPACES, " ").trim(); if (t) out.push(struck ? "was " + t : t); }
          else if (c.nodeType === 1) {
            var tg = String(c.tagName).toLowerCase();
            if (SKIP_TEXT[tg]) continue;
            if (other && other(c)) out.push(OTHER); else walk(c, struck || !!STRUCK[tg]);
          }
        }
      })(e, false);
      return out.join(" ");
    }
    // The words right after the product's name (in the nearest block, up to 4 levels up, that has a price), or "". They
    // end where another product starts (a link to another page, a recommended block: foreign).
    function textNearName(d, base, foreign, SHOWN_PRICE) {
      var hs = d.querySelectorAll("h1"), h = null;
      for (var i = 0; i < hs.length && !h; i++) if (!foreign(hs[i], base) && words(hs[i])) h = hs[i];
      if (!h) return "";
      var other = function (x) { return foreign(x, base); }, name = words(h, other), a = h;
      for (var k = 0; k < 4; k++) {
        a = a.parentElement;
        if (!a) return "";
        var tag = String(a.tagName).toLowerCase();
        if (tag === "body" || tag === "html") return "";
        var t = words(a, other), at = t.indexOf(name);
        if (at >= 0) {
          var rest = t.substring(at + name.length).split(OTHER)[0].slice(0, NEAR);
          if (new RegExp(SHOWN_PRICE.source).test(rest)) return rest;
        }
      }
      return "";
    }
    // The prices in the first NEAR characters after the product's name: {price, old, said}.
    function pricesNearName(d, base, foreign, SHOWN_PRICE) {
      var rest = textNearName(d, base, foreign, SHOWN_PRICE), re = new RegExp(SHOWN_PRICE.source, "g"), mm, from = 0, out = [];
      while ((mm = re.exec(rest))) {
        var label = rest.substring(from, mm.index);
        from = mm.index + mm[0].length;
        var n = toNum(mm[2] || mm[3]);
        // A "from" price right after the name is the price now (the cheapest size), other old-price labels are not.
        if (n !== null && n > 0) out.push({ price: n, old: oldLabel(label.replace(FROM_LABEL, " ")), said: mm[0], from: FROM_WORD.test(label) });
      }
      return out;
    }
    function nameCheck(d, base, price, ld, foreign, SHOWN_PRICE, sized) {
      if (price === null) return "";
      var now = pricesNearName(d, base, foreign, SHOWN_PRICE).filter(function (x) { return isNow(x, sized); }).map(function (x) { return x.price; });
      if (!now.length) return "";
      var known = (ld ? ld.prices : []).concat(ld ? ld.sizes.map(function (x) { return x[1]; }) : []);
      function eq(a, b) { return Math.abs(a - b) <= 0.005; }
      function listed(x) { return known.some(function (k) { return eq(k, x); }); }
      // The reading itself, or (sizes or colours with their own price) a price of the shop's list next to a reading of that list.
      return now.some(function (n) { return eq(n, price); }) || (listed(price) && now.some(listed)) ? "ok" : "differs";
    }
    return { ldProduct: ldProduct, mayBe: mayBe, productPhotos: productPhotos, isNow: isNow, nameCheck: nameCheck, pricesNearName: pricesNearName, textNearName: textNearName,
      oldLabel: oldLabel, labelBefore: labelBefore };
  }
  root.WLProduct = make;
  if (typeof module !== "undefined" && module.exports) module.exports = make;
})(typeof window !== "undefined" ? window : this);
