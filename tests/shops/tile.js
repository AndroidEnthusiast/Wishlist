// Turns a shop's own icon into a full-colour block (owner, 16 December 2026: "full colour blocks of the logos and not
// these ugly ones … where there's a white rim around it"; docs/decisions/shopping.md). Pure logic on RGBA pixels, so
// it runs in the shop check's browser (.github/workflows/shops.yml) and in node for the checks (tests/shops/test.js).
// Step 2 (the app's "Add shop") must make the same tile the same way: keep both in step, like Rule 2.
(function (root) {
  'use strict';

  var MIN_SHARP = 160;   // the source block's smallest side in pixels that still looks sharp on a 72 dp tile
  var TILE = 256;        // the tile we publish

  function px(d, w, x, y) { var i = (y * w + x) * 4; return [d[i], d[i + 1], d[i + 2], d[i + 3]]; }
  function near(a, b, tol) {
    if (a[3] < 40 && b[3] < 40) return true;              // both see-through
    if ((a[3] < 40) !== (b[3] < 40)) return false;
    return Math.abs(a[0] - b[0]) <= tol && Math.abs(a[1] - b[1]) <= tol && Math.abs(a[2] - b[2]) <= tol;
  }
  function hex(c) { return '#' + [c[0], c[1], c[2]].map(function (v) { return (v | 0).toString(16).padStart(2, '0'); }).join(''); }

  // The colour along the edge of a box: the most common one (in steps of 16), with how much of the edge it covers.
  function edgeColour(d, w, box) {
    var counts = {}, best = null, n = 0;
    function add(x, y) {
      var c = px(d, w, x, y);
      var k = c[3] < 40 ? 'clear' : [c[0] >> 4, c[1] >> 4, c[2] >> 4].join(',');
      var e = counts[k] || (counts[k] = { n: 0, sum: [0, 0, 0, 0] });
      e.n++; for (var j = 0; j < 4; j++) e.sum[j] += c[j];
      n++;
    }
    for (var x = box.x; x < box.x + box.w; x++) { add(x, box.y); add(x, box.y + box.h - 1); }
    for (var y = box.y + 1; y < box.y + box.h - 1; y++) { add(box.x, y); add(box.x + box.w - 1, y); }
    for (var k in counts) if (k !== 'clear' && (!best || counts[k].n > best.n)) best = counts[k];
    var clearShare = counts.clear ? counts.clear.n / n : 0;
    if (!best || clearShare >= 0.5) return { colour: [0, 0, 0, 0], share: clearShare, clear: true, clearShare: clearShare };
    var c = best.sum.map(function (s) { return Math.round(s / best.n); });
    return { colour: c, share: best.n / n, clear: false, clearShare: clearShare };
  }

  // True when the whole tile is (nearly) one colour: there is no logo on it.
  function plain(d) {
    var lo = [255, 255, 255], hi = [0, 0, 0];
    for (var i = 0; i < d.length; i += 4) for (var j = 0; j < 3; j++) { if (d[i + j] < lo[j]) lo[j] = d[i + j]; if (d[i + j] > hi[j]) hi[j] = d[i + j]; }
    return Math.max(hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]) < 40;
  }

  // The smallest box around everything that isn't the edge colour.
  function contentBox(d, w, box, bg) {
    var x0 = Infinity, y0 = Infinity, x1 = -1, y1 = -1;
    for (var y = box.y; y < box.y + box.h; y++) for (var x = box.x; x < box.x + box.w; x++) {
      if (!near(px(d, w, x, y), bg, 40)) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; }
    }
    if (x1 < 0) return null;
    return { x: x0, y: y0, w: x1 - x0 + 1, h: y1 - y0 + 1 };
  }

  // How light a colour is (0 dark … 1 light).
  function light(c) { return (0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]) / 255; }

  // The average colour of the logo itself (only the pixels that differ from the background).
  function inkColour(d, w, box, bg) {
    var s = [0, 0, 0], n = 0;
    for (var y = box.y; y < box.y + box.h; y++) for (var x = box.x; x < box.x + box.w; x++) {
      var c = px(d, w, x, y);
      if (c[3] >= 40 && !near(c, bg, 40)) { s[0] += c[0]; s[1] += c[1]; s[2] += c[2]; n++; }
    }
    return n ? [s[0] / n, s[1] / n, s[2] / n, 255] : [0, 0, 0, 255];
  }

  // Whether nearly all of the logo's pixels are its average colour (one-colour logo).
  function oneColour(d, w, box, bg, ink) {
    var same = 0, n = 0;
    for (var y = box.y; y < box.y + box.h; y++) for (var x = box.x; x < box.x + box.w; x++) {
      var c = px(d, w, x, y);
      if (c[3] >= 200 && !near(c, bg, 40)) { n++; if (near(c, ink, 48)) same++; }
    }
    return n > 0 && same / n >= 0.85;
  }
  // A colour strong enough to be a block with white on it: saturated, not too light.
  function strong(c) {
    var sat = (Math.max(c[0], c[1], c[2]) - Math.min(c[0], c[1], c[2])) / 255;
    return sat >= 0.3 && light(c) <= 0.6 && light(c) >= 0.08;
  }

  /*
   * Decides how the tile is made from an icon of w × h pixels:
   *  { fill: '#rrggbb', src: {x,y,w,h}, scale: 'cover' | 'fit', pad, sharp, why }
   * - An icon that is a solid block (its edge is one colour) becomes the whole tile in that colour. A white or grey
   *   rim around a coloured block (a frame around the logo) is cut away first, up to two frames deep.
   * - A see-through logo (a swoosh, an apple) is placed on a block of its best colour: white behind a dark logo,
   *   near-black behind a light one, with room around it.
   * - sharp: false when the part we use is smaller than MIN_SHARP: such a logo is never shipped as it is (Claude
   *   finds a better one by hand, `logo` in shops.json, or the app draws the name tile).
   */
  function plan(d, w, h) {
    var box = { x: 0, y: 0, w: w, h: h };
    var why = [];
    for (var depth = 0; depth < 3; depth++) {
      var edge = edgeColour(d, w, box);
      // Rounded corners: see-through corners around a block count as a see-through edge.
      if (!edge.clear && edge.clearShare >= 0.15) edge = { colour: [0, 0, 0, 0], share: edge.clearShare, clear: true };
      if (edge.share < 0.6 && !edge.clear) {
        // No single edge colour: a photo-like icon that fills its square already.
        return block(box, edge.colour, why.concat('full picture'));
      }
      if (edge.clear) {
        var cb = contentBox(d, w, box, edge.colour);
        if (!cb) return null;
        // A coloured block inside a see-through square (rounded app icons): use the block itself.
        var inner = edgeColour(d, w, inset(cb, 0.12));
        var solid = !inner.clear && inner.share >= 0.6 && cb.w >= box.w * 0.7 && cb.h >= box.h * 0.7;
        if (solid && depth < 2) { box = inset(cb, 0.08); why.push('rounded block'); continue; }
        var ink = inkColour(d, w, cb, edge.colour);
        // A logo in one strong colour (bol.'s blue, HEMA's red) becomes a full-colour block in that colour with the
        // logo in white (owner, 17 December 2026: "set on the brand's own colour"); black, grey or many colours: on
        // white or near-black as before.
        if (oneColour(d, w, cb, edge.colour, ink) && strong(ink)) {
          var t = done(cb, ink, 'fit', padFor(cb), why.concat('one-colour logo, in white on its colour'));
          t.recolour = '#ffffff';
          return t;
        }
        var fill = light(ink) < 0.55 ? [255, 255, 255, 255] : [17, 17, 17, 255];
        return done(cb, fill, 'fit', padFor(cb), why.concat('see-through logo'));
      }
      var c = contentBox(d, w, box, edge.colour);
      // Nothing on it (owner, 19 December 2026: Uniqlo was a plain red tile, Napapijri a black one): never a tile.
      if (!c) return null;
      // A frame: the content is a block of another solid colour that fills most of the icon.
      var big = c.w >= box.w * 0.6 && c.h >= box.h * 0.6;
      var innerEdge = big ? edgeColour(d, w, inset(c, 0.1)) : null;
      if (big && innerEdge && !innerEdge.clear && innerEdge.share >= 0.6 && !near(innerEdge.colour, edge.colour, 40) && depth < 2) {
        box = inset(c, 0.08); why.push('rim removed'); continue;
      }
      // A small logo in a big block (Primark's word on black): drawn bigger, but only when it stays sharp.
      if (Math.max(c.w / box.w, c.h / box.h) < 0.45) {
        var z = done(c, edge.colour, 'fit', padFor(c), why.concat('small logo drawn bigger'));
        if (z.sharp) return z;
      }
      // The edge colour is the logo's own background: the whole block is the tile, as the shop laid it out.
      return block(box, edge.colour, why.concat('logo on its colour'));
    }
    return block(box, edgeColour(d, w, box).colour, why);
  }

  // Room around a logo drawn with room: a wide word (Massimo Dutti, Fenty Beauty) gets less, so it reads bigger.
  function padFor(b) { return b.w >= b.h * 2.5 ? 0.08 : 0.18; }

  // A whole block as the tile: cut to a square only when it is about square (owner, 19 December 2026: Mango's wide
  // logo lost its "M"); a wide or tall one is shown whole on its own colour.
  function block(box, fill, why) {
    if (Math.max(box.w, box.h) <= Math.min(box.w, box.h) * 1.2) return done(box, fill, 'cover', 0, why);
    return done(box, fill, 'fit', 0.06, why.concat('wide, shown whole'));
  }

  function inset(b, f) {
    var dx = Math.round(b.w * f), dy = Math.round(b.h * f);
    return { x: b.x + dx, y: b.y + dy, w: Math.max(1, b.w - 2 * dx), h: Math.max(1, b.h - 2 * dy) };
  }

  function done(src, fill, scale, pad, why) {
    // A block fills the tile: its short side counts. A see-through logo is drawn with room around it: its long side.
    var side = scale === 'fit' ? Math.max(src.w, src.h) : Math.min(src.w, src.h);
    var need = scale === 'fit' ? MIN_SHARP * (1 - 2 * pad) : MIN_SHARP;
    return { fill: hex(fill), src: src, scale: scale, pad: pad, sharp: side >= need, why: why.join(', ') };
  }

  /*
   * The icons a shop's page offers, best first. links: [{rel, href, sizes, type}] from <link> tags, manifest: the
   * icons of its web app manifest ([{src, sizes, type, purpose}]). A drawing (SVG) counts as any size.
   */
  function rankIcons(links, manifest) {
    var all = [];
    function size(s, type, href) {
      if (/svg/.test(type || '') || /\.svg(\?|$)/i.test(href || '')) return 1024;
      var best = 0;
      String(s || '').split(/\s+/).forEach(function (p) { var m = /^(\d+)x(\d+)$/i.exec(p); if (m) best = Math.max(best, Math.min(+m[1], +m[2])); });
      return best;
    }
    (links || []).forEach(function (l) {
      var rel = String(l.rel || '').toLowerCase();
      if (!/icon/.test(rel) || !l.href) return;
      var apple = /apple-touch-icon/.test(rel);
      var said = size(l.sizes, l.type, l.href);
      all.push({ href: l.href, size: said || (apple ? 180 : 32), said: !!said, kind: apple ? 'apple' : 'icon' });
    });
    (manifest || []).forEach(function (m) {
      if (!m.src) return;
      // A "maskable" icon has extra room around the logo on purpose: fine, the tile maker cuts it away.
      all.push({ href: m.src, size: size(m.sizes, m.type, m.src) || 192, said: true, kind: 'manifest' });
    });
    var seen = {};
    return all.filter(function (i) { if (seen[i.href]) return false; seen[i.href] = 1; return true; })
      .sort(function (a, b) {
        return b.size - a.size || (a.kind === 'apple' ? -1 : b.kind === 'apple' ? 1 : 0) || (a.said === b.said ? 0 : a.said ? -1 : 1);
      });
  }

  // Signs that a shop refused the page or shows a robot check instead of the shop (the app's shop browser would
  // show the same). page: {status, title, text, html}. Returns the reason, or '' when the page looks like a shop.
  var BLOCKS = [
    [/access denied|toegang (tijdelijk )?geweigerd|toegang (tijdelijk )?geblokkeerd/i, 'access denied'],
    [/are you a (human|robot)|ben je een (mens|robot)|verify you are (a )?human|bevestig dat je een mens bent/i, 'robot check'],
    [/just a moment\.\.\.|attention required|checking your browser|cf-chl-|challenge-platform/i, 'robot check (Cloudflare)'],
    [/captcha-delivery\.com|geo\.captcha-delivery|datadome/i, 'robot check (DataDome)'],
    [/px-captcha|perimeterx|human-challenge/i, 'robot check (PerimeterX)'],
    [/pardon our interruption|request unsuccessful|incapsula incident/i, 'robot check (Imperva)'],
    [/not available in your (country|region)|niet beschikbaar in (jouw|uw) (land|regio)/i, 'not in this country']
  ];
  function blocked(page) {
    if (!page) return 'no answer';
    if (page.status && page.status >= 400) return 'error ' + page.status;
    var head = String(page.title || '') + ' ' + String(page.text || '').slice(0, 3000);
    for (var i = 0; i < BLOCKS.length; i++) if (BLOCKS[i][0].test(head)) return BLOCKS[i][1];
    var html = String(page.html || '').slice(0, 200000);
    for (var j = 2; j < 5; j++) if (BLOCKS[j][0].test(html) && String(page.text || '').trim().length < 400) return BLOCKS[j][1];
    if (String(page.text || '').trim().length < 60) return 'empty page';
    return '';
  }

  // Which answers mean the shop itself is broken for everyone (owner, 17 December 2026: "Keep them"). GitHub's
  // computers sit in a data centre and many shops refuse data centres (403, 429, robot checks, slow or empty pages)
  // while a phone gets in: those shops stay shown and are only listed as "couldn't check from GitHub". Hidden only:
  // the page is gone (404, 410), the address doesn't exist, its certificate is wrong or nobody answers.
  var BREAKS = /^error (404|410)$|ERR_NAME_NOT_RESOLVED|ERR_CERT_|ERR_SSL_|ERR_CONNECTION_REFUSED|ERR_ADDRESS_UNREACHABLE/;
  function breaks(why) { return !!why && BREAKS.test(String(why)); }

  var api = { plan: plan, plain: plain, rankIcons: rankIcons, blocked: blocked, breaks: breaks, MIN_SHARP: MIN_SHARP, TILE: TILE };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.ShopTile = api;
})(this);
