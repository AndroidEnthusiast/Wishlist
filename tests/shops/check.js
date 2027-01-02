// The daily shop check (owner, 16 December 2026; docs/decisions/shopping.md), run by .github/workflows/shops.yml.
// For every shop in web/shops/shops.json it opens the shop's page in Chromium dressed as the app's shop browser
// (an Android WebView: its identity, a phone screen, Dutch language and time), and
//  - notes whether the shop works or refuses the page (tile.js `blocked`), into web/shops/status.json;
//  - with --logos: finds the shop's sharpest own icon, makes the full-colour tile (tile.js `plan`) and saves it as
//    web/shops/logos/<id>.webp, plus one big picture of every tile (shops-sheet.png) to check by eye before shipping.
// Not here: it needs the internet (GitHub has it; Claude's sessions don't). Usage: node tests/shops/check.js [--logos]
//   [--only id,id] [--jobs 6]
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const T = require('./tile.js');

const ROOT = path.join(__dirname, '..', '..');
// WL_SHOPS_DIR: another folder with a shops.json (the check of this file, tests/shops/run-local.js).
const DIR = process.env.WL_SHOPS_DIR || path.join(ROOT, 'web', 'shops');
const LIST = path.join(DIR, 'shops.json');
const STATUS = path.join(DIR, 'status.json');
const LOGOS = path.join(DIR, 'logos');
const OUT = process.env.WL_SHOPS_DIR || ROOT;
const args = process.argv.slice(2);
const opt = (k) => { const i = args.indexOf(k); return i < 0 ? null : args[i + 1]; };
const WANT_LOGOS = args.includes('--logos');
const ONLY = opt('--only') ? new Set(opt('--only').split(',')) : null;
const JOBS = +(opt('--jobs') || 6);

// What the app's shop browser sends (a plain Android WebView: "wv" and "Version/4.0"; ShopBrowser.kt keeps it plain).
const UA = 'Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP2A.240905.003; wv) AppleWebKit/537.36 (KHTML, like Gecko) ' +
  'Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36';

async function checkShop(browser, shop) {
  const ctx = await browser.newContext({
    userAgent: UA, viewport: { width: 412, height: 915 }, deviceScaleFactor: 1, isMobile: true, hasTouch: true,
    locale: 'nl-NL', timezoneId: 'Europe/Amsterdam', extraHTTPHeaders: { 'X-Requested-With': 'com.wishlist.app' }
  });
  const page = await ctx.newPage();
  const out = { id: shop.id, ok: false, why: '' };
  try {
    const res = await page.goto(shop.url, { waitUntil: 'domcontentloaded', timeout: 30000 });
    // Robot checks often answer first and swap the page a moment later: wait for it to settle.
    await page.waitForLoadState('load', { timeout: 15000 }).catch(() => {});
    await page.waitForTimeout(3000);
    const seen = await page.evaluate(() => {
      // The logo at the top of the homepage (owner, 17 December 2026): an <img> or a drawing (<svg>) near the top
      // whose own markup or wrapper says "logo" or "brand", or the picture in the header's link home.
      function homeLogo() {
        const els = Array.from(document.querySelectorAll('img, svg')).filter(el => {
          const r = el.getBoundingClientRect();
          if (r.width < 40 || r.height < 12 || r.top > 260 || r.bottom < 0) return false;
          if (el.tagName.toLowerCase() === 'svg' && el.parentElement && el.parentElement.closest('svg')) return false;
          const wrap = el.closest('a, div, span, header, figure');
          const said = (el.outerHTML.slice(0, 300) + ' ' + (wrap ? wrap.className + ' ' + wrap.id + ' ' + (wrap.getAttribute('aria-label') || '') : '')).toLowerCase();
          const home = el.closest('header a[href]');
          return /logo|brand/.test(said) || (home && /^\/$|^https?:\/\/[^/]+\/?$/.test(home.getAttribute('href')));
        });
        for (const el of els) {
          if (el.tagName.toLowerCase() === 'img') { const src = el.currentSrc || el.src; if (/^https?:/.test(src)) return src; continue; }
          if (el.querySelector('use')) continue; // a sprite: the drawing is elsewhere
          const c = el.cloneNode(true), r = el.getBoundingClientRect();
          c.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
          if (!c.getAttribute('viewBox')) c.setAttribute('viewBox', '0 0 ' + r.width + ' ' + r.height);
          c.setAttribute('width', String(Math.round(r.width * 8))); c.setAttribute('height', String(Math.round(r.height * 8)));
          const ink = getComputedStyle(el).color || '#000';
          const text = c.outerHTML.replace(/currentColor/g, ink);
          return 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(text)));
        }
        return '';
      }
      return {
      title: document.title, text: (document.body && document.body.innerText) || '',
      html: document.documentElement.outerHTML.slice(0, 200000),
      links: Array.from(document.querySelectorAll('link[rel]')).map(l => ({ rel: l.rel, href: l.href, sizes: l.getAttribute('sizes') || '', type: l.type || '' })),
      manifest: (document.querySelector('link[rel="manifest"]') || {}).href || '',
      home: homeLogo()
    };
    });
    out.why = T.blocked({ status: res ? res.status() : 0, title: seen.title, text: seen.text, html: seen.html });
    out.ok = !T.breaks(out.why);
    out.landed = page.url();
    if (WANT_LOGOS && !out.why) out.logo = await makeLogo(ctx, shop, seen);
  } catch (e) {
    out.why = /timeout/i.test(String(e)) ? 'too slow (30 s)' : 'did not open: ' + String(e.message || e).split('\n')[0].slice(0, 120);
    out.ok = !T.breaks(out.why);
  }
  // A shop GitHub couldn't open but that isn't broken (owner, 17 December 2026: "Keep them"): its icons are asked
  // for directly (a picked `logo`, the usual icon addresses), often served even when the page refuses.
  if (WANT_LOGOS && out.ok && out.why) {
    try { out.logo = await makeLogo(ctx, shop, { links: [], manifest: '' }); } catch (e) { out.logo = { sharp: false, why: 'no icon found' }; }
  }
  await ctx.close();
  return out;
}

// Finds the sharpest icon, makes the tile in the page (canvas) and saves it. Returns what was used.
async function makeLogo(ctx, shop, seen) {
  // Looked at by eye: what is found for this shop isn't its logo, so the app shows its name. A hand-picked `logo` ends it.
  if (shop.noLogo && !shop.logo) { fs.rmSync(path.join(LOGOS, shop.id + '.webp'), { force: true }); return { sharp: false, why: 'name tile: ' + shop.noLogo }; }
  let manifest = [];
  if (seen.manifest) {
    try { const r = await ctx.request.get(seen.manifest, { timeout: 15000 }); const m = await r.json(); manifest = (m.icons || []).map(i => Object.assign({}, i, { src: new URL(i.src, seen.manifest).href })); } catch (e) { /* no manifest */ }
  }
  const origin = new URL(shop.url).origin;
  // The order (owner, 17 December 2026, "I want all the logos"): a hand pick, Wikipedia, the shop's own icons,
  // Simple Icons, the logo on the homepage, Google's logo service; the first sharp one wins, else the name tile.
  const wiki = shop.logo ? null : await wikiLogo(ctx, shop);
  const si = simpleIcon(shop);
  const tries = (shop.logo ? [{ href: shop.logo, size: 1024, kind: 'chosen' }] : []).concat(
    si && shop.si ? [{ href: si, size: 1024, kind: 'chosen' }] : [],
    wiki ? [{ href: wiki, size: 1024, kind: 'wiki' }] : [],
    T.rankIcons(seen.links, manifest), [{ href: origin + '/apple-touch-icon.png', size: 180, kind: 'apple' }],
    seen.links.length ? [] : [{ href: origin + '/favicon.svg', size: 1024, kind: 'svg' }, { href: origin + '/apple-touch-icon-precomposed.png', size: 180, kind: 'apple' }],
    si && !shop.si ? [{ href: si, size: 1024, kind: 'simpleicons' }] : [],
    seen.home ? [{ href: seen.home, size: 1024, kind: 'homepage' }] : [],
    [{ href: googleIcon(shop.url), size: 256, kind: 'google' }]);
  const page = await ctx.newPage();
  await page.setContent('<canvas id="c"></canvas>');
  await page.addScriptTag({ path: path.join(__dirname, 'tile.js') });
  let best = null;
  for (const t of tries.slice(0, 14)) {
    let body, type;
    try {
      const m = /^data:([^;,]+)(;base64)?,(.*)$/.exec(t.href);
      if (m) { body = Buffer.from(m[2] ? m[3] : decodeURIComponent(m[3]), m[2] ? 'base64' : 'utf8'); type = m[1]; }
      else {
        const r = isWiki(t.href) ? await wikiGet(ctx, t.href) : await ctx.request.get(t.href, { timeout: 15000 });
        if (!r.ok()) { if (t.kind === 'wiki') said('picture ' + r.status()); continue; }
        body = await r.body(); type = (r.headers()['content-type'] || '').split(';')[0];
      }
    } catch (e) { if (t.kind === 'wiki') said('picture failed'); continue; }
    if (!/image|svg|octet/.test(type) || body.length < 100) continue;
    if (/svg/.test(type) || /\.svg(\?|$)/i.test(t.href)) type = 'image/svg+xml';
    const made = await page.evaluate(async ({ b64, type, TILE }) => {
      const img = new Image();
      img.src = 'data:' + type + ';base64,' + b64;
      try { await img.decode(); } catch (e) { return null; }
      // A drawing has no size of its own: draw it big.
      const w = type === 'image/svg+xml' ? 1024 : img.naturalWidth, h = type === 'image/svg+xml' ? Math.round(1024 * (img.naturalHeight || 1) / (img.naturalWidth || 1)) : img.naturalHeight;
      if (!w || !h) return null;
      const c = document.getElementById('c'); c.width = w; c.height = h;
      const g = c.getContext('2d'); g.clearRect(0, 0, w, h); g.drawImage(img, 0, 0, w, h);
      const plan = window.ShopTile.plan(g.getImageData(0, 0, w, h).data, w, h);
      if (!plan) return null;
      // A one-colour logo on its own colour is drawn in white (tile.js `recolour`).
      if (plan.recolour) {
        const r = document.createElement('canvas'); r.width = w; r.height = h;
        const rg = r.getContext('2d'); rg.drawImage(c, 0, 0);
        rg.globalCompositeOperation = 'source-in'; rg.fillStyle = plan.recolour; rg.fillRect(0, 0, w, h);
        g.clearRect(0, 0, w, h); g.drawImage(r, 0, 0);
      }
      const o = document.createElement('canvas'); o.width = TILE; o.height = TILE;
      const og = o.getContext('2d'); og.imageSmoothingQuality = 'high';
      og.fillStyle = plan.fill; og.fillRect(0, 0, TILE, TILE);
      const s = plan.src;
      if (plan.scale === 'cover') {
        const side = Math.min(s.w, s.h);
        og.drawImage(c, s.x + (s.w - side) / 2, s.y + (s.h - side) / 2, side, side, 0, 0, TILE, TILE);
      } else {
        const room = TILE * (1 - 2 * plan.pad), k = Math.min(room / s.w, room / s.h);
        og.drawImage(c, s.x, s.y, s.w, s.h, (TILE - s.w * k) / 2, (TILE - s.h * k) / 2, s.w * k, s.h * k);
      }
      return { plan, w, h, plain: window.ShopTile.plain(og.getImageData(0, 0, TILE, TILE).data), webp: o.toDataURL('image/webp', 0.92) };
    }, { b64: body.toString('base64'), type, TILE: T.TILE });
    // One plain colour isn't a logo (owner, 2 January 2027: 23 tiles were).
    if (!made || made.plain) continue;
    made.kind = t.kind;
    const score = (made.plan.sharp ? 10000 : 0) + Math.min(made.plan.src.w, made.plan.src.h);
    if (!best || score > best.score) best = Object.assign({ score, href: t.href }, made);
    if (t.kind === 'wiki' && !made.plan.sharp) said('logo not sharp');
    if (made.plan.sharp) break;
  }
  await page.close();
  // Nothing usable: an old tile (a blank one from before 19 December 2026) must not stay.
  if (!best) { fs.rmSync(path.join(LOGOS, shop.id + '.webp'), { force: true }); return { sharp: false, why: 'no icon found' }; }
  fs.mkdirSync(LOGOS, { recursive: true });
  fs.writeFileSync(path.join(LOGOS, shop.id + '.webp'), Buffer.from(best.webp.split(',')[1], 'base64'));
  return { sharp: best.plan.sharp, fill: best.plan.fill, from: best.href, kind: best.kind, size: best.w + 'x' + best.h, why: best.plan.why };
}

// The brand's official logo on Wikipedia (owner, 17 December 2026: "Wikipedia's logo files"): Wikidata's "logo
// image" (P154) of the item whose official website (P856) is this shop's site, so a shop called "Only" or "Menu"
// never gets another brand's logo. `wiki: "Q…"` in shops.json picks the item by hand. Commons gives a 1024 px
// picture of the drawing. Wikipedia answers GitHub even when the shop refuses it.
// What Wikipedia answered, counted for the report (so a refusal shows up instead of silently giving no logos).
const wikiSaid = {};
const said = (k) => { wikiSaid[k] = (wikiSaid[k] || 0) + 1; };
const WIKI_UA = { 'User-Agent': 'ShopLogoCheck/1.0 (GitHub Actions; logo lookup once a day at most)' };
// Wikipedia refused 507 lookups with "too many requests" when six shops asked at once (17 December 2026): its
// requests now go one at a time, a little over a second apart, and wait (longer each time) when it says "too many".
const isWiki = (u) => /(^|\.)(wikidata|wikimedia|wikipedia)\.org\//.test(u.replace(/^https?:\/\//, '')) || (!!process.env.WL_WIKI && u.startsWith(process.env.WL_WIKI));
const WIKI_GAP = process.env.WL_WIKI ? 20 : 1100;
let wikiChain = Promise.resolve(), wikiLast = 0;
const sleep = (ms) => new Promise(f => setTimeout(f, ms));
function wikiGet(ctx, url) {
  const p = wikiChain.then(async () => {
    let r;
    for (let i = 0; i < 5; i++) {
      const wait = wikiLast + WIKI_GAP - Date.now();
      if (wait > 0) await sleep(wait);
      wikiLast = Date.now();
      r = await ctx.request.get(url, { headers: WIKI_UA, timeout: 20000 });
      if (r.status() !== 429 && r.status() !== 503) return r;
      said('waited after ' + r.status());
      await sleep(Math.max((+r.headers()['retry-after'] || 0) * 1000, (process.env.WL_WIKI ? 50 : 5000) * 2 ** i));
    }
    return r;
  });
  wikiChain = p.catch(() => {});
  return p;
}
// The name of a shop's website without www., shop., the country or .co.uk ("zalando" for www.zalando.co.uk).
function siteCore(u) {
  try {
    let parts = new URL(/^https?:/.test(u) ? u : 'https://' + u).hostname.toLowerCase().split('.');
    if (parts.length >= 3 && /^(co|com|org|net)$/.test(parts[parts.length - 2]) && parts[parts.length - 1].length === 2) parts = parts.slice(0, -1);
    parts = parts.filter(p => !/^(www\d?|nl|shop|store|m)$/.test(p));
    return parts.length >= 2 ? parts[parts.length - 2] : parts[0] || '';
  } catch (e) { return ''; }
}

// Simple Icons (owner, 17 December 2026): the open (CC0) set of brand drawings with each brand's colour, credited in
// the app's Licences. Matched by the shop's name, and only when the drawing's source is the shop's own website (its
// "Pandora" is the music service, not the jewellery shop); `si: "slug"` in shops.json picks one by hand, `si: false`
// never uses one. Drawn in the brand's colour, so a one-colour logo becomes a block in that colour (tile.js).
const SI_DIR = path.join(__dirname, '..', 'node_modules', 'simple-icons');
let siIndex = null;
const fold = (x) => String(x).toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/&/g, 'and').replace(/[^a-z0-9]/g, '');
function simpleIcon(shop) {
  if (shop.si === false) return null;
  if (!siIndex) {
    siIndex = { byName: {}, bySlug: {} };
    try {
      const d = JSON.parse(fs.readFileSync(path.join(SI_DIR, 'data', 'simple-icons.json'), 'utf8'));
      for (const i of (Array.isArray(d) ? d : d.icons)) {
        siIndex.bySlug[i.slug] = i;
        for (const n of [i.title].concat((i.aliases || {}).aka || [])) siIndex.byName[fold(n)] = siIndex.byName[fold(n)] || i;
      }
    } catch (e) { /* not installed: no Simple Icons */ }
  }
  const i = shop.si ? siIndex.bySlug[shop.si] : siIndex.byName[fold(shop.name)];
  if (!i || !i.slug || (!shop.si && siteCore(i.source || '') !== siteCore(shop.url))) return null;
  let svg;
  try { svg = fs.readFileSync(path.join(SI_DIR, 'icons', i.slug + '.svg'), 'utf8'); } catch (e) { return null; }
  svg = svg.replace('<svg ', '<svg width="1024" height="1024" fill="#' + i.hex + '" ');
  return 'data:image/svg+xml;base64,' + Buffer.from(svg).toString('base64');
}

// Google's logo service (owner, 17 December 2026): answers even when a shop refuses GitHub; up to 256 px, and only
// a sharp one is kept. WL_GOOGLE: a pretend one (run-local.js).
function googleIcon(site) {
  const base = process.env.WL_GOOGLE || 'https://t1.gstatic.com';
  return base + '/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&size=256&url=' + encodeURIComponent(site);
}
async function wikiLogo(ctx, shop) {
  // WL_WIKI: a pretend Wikidata and Commons (tests/shops/run-local.js).
  const api = (process.env.WL_WIKI || 'https://www.wikidata.org') + '/w/api.php?format=json&';
  try {
    let ids = shop.wiki ? [shop.wiki] : [];
    if (!ids.length) {
      const r = await wikiGet(ctx, api + 'action=wbsearchentities&type=item&limit=7&language=en&uselang=en&search=' + encodeURIComponent(shop.name));
      if (!r.ok()) { said('search ' + r.status()); return null; }
      ids = ((await r.json()).search || []).map(x => x.id);
      if (!ids.length) { said('not found'); return null; }
    }
    if (!ids.length) return null;
    const r = await wikiGet(ctx, api + 'action=wbgetentities&props=claims|sitelinks|labels|descriptions&languages=en|nl&ids=' + ids.join('|'));
    if (!r.ok()) { said('item ' + r.status()); return null; }
    const ents = (await r.json()).entities || {};
    const want = siteCore(shop.url);
    for (const id of ids) {
      const ent = ents[id] || {}, cl = ent.claims || {};
      const val = (p) => (cl[p] || []).map(c => c.mainsnak && c.mainsnak.datavalue && c.mainsnak.datavalue.value).filter(Boolean);
      const sites = val('P856');
      // The item is this shop when its website is the shop's; an item without a website counts only when its name is
      // exactly the shop's and it says it is a shop, brand or company (owner, 19 December 2026: "go above and beyond").
      const label = ((ent.labels || {}).en || (ent.labels || {}).nl || {}).value || '';
      const about = (((ent.descriptions || {}).en || {}).value || '') + ' ' + (((ent.descriptions || {}).nl || {}).value || '');
      const named = !sites.length && fold(label) === fold(shop.name) && /retail|shop|store|brand|company|chain|e-commerce|webshop|manufacturer|fashion label|winkel|bedrijf|merk|keten/i.test(about);
      if (!shop.wiki && !sites.some(site => siteCore(site) === want) && !named) continue;
      const logo = val('P154')[0];
      if (logo) {
        said('logo found');
        return (process.env.WL_WIKI || 'https://commons.wikimedia.org') + '/wiki/Special:FilePath/' + encodeURIComponent(logo) + '?width=1024';
      }
      // Most shops' logos aren't free to share on Commons, but their Wikipedia article shows it (Coolblue, HEMA…):
      // the article's own picture, when its file is a logo or a drawing.
      for (const wiki of ['enwiki', 'nlwiki']) {
        const title = ((ent.sitelinks || {})[wiki] || {}).title;
        if (!title) continue;
        const host = process.env.WL_WIKI || 'https://' + wiki.slice(0, 2) + '.wikipedia.org';
        const a = await wikiGet(ctx, host + '/api/rest_v1/page/summary/' + encodeURIComponent(title.replace(/ /g, '_')));
        if (!a.ok()) { said('article ' + a.status()); continue; }
        const img = ((await a.json()).originalimage || {}).source || '';
        if (/logo|wordmark|\.svg($|\?|\/)/i.test(decodeURIComponent(img))) { said('logo from the article'); return img; }
      }
    }
    said('no matching item');
  } catch (e) { said('error: ' + String(e.message || e).split('\n')[0].slice(0, 60)); }
  return null;
}

// One picture of every tile with its name and verdict, to check by eye (an artifact of the run).
async function sheet(browser, list, results) {
  const page = await browser.newPage({ viewport: { width: 1200, height: 800 } });
  const cells = list.map(s => {
    const r = results[s.id] || {};
    const f = path.join(LOGOS, s.id + '.webp');
    const src = fs.existsSync(f) ? 'data:image/webp;base64,' + fs.readFileSync(f).toString('base64') : '';
    const bad = !r.ok ? 'HIDDEN: ' + r.why : !src ? 'NO LOGO' : r.logo && !r.logo.sharp ? 'BLURRY' : '';
    const unsure = (r.ok && r.why ? 'unsure: ' + r.why : '') + (r.logo && r.logo.kind ? ' [' + r.logo.kind + ']' : '');
    return `<div class="c${bad ? ' bad' : ''}">${src ? `<img src="${src}">` : '<div class="none">no logo</div>'}<b>${esc(s.name)}</b><i>${esc(bad)}</i><u>${esc(unsure)}</u></div>`;
  }).join('');
  await page.setContent(`<style>body{background:#111;color:#eee;font:11px sans-serif;margin:8px;display:grid;grid-template-columns:repeat(12,1fr);gap:8px}
    .c{display:flex;flex-direction:column;align-items:center;gap:3px}.c img,.none{width:88px;height:88px;border-radius:20px}
    .none{background:#333;display:flex;align-items:center;justify-content:center}.bad i{color:#ff6b6b}u{color:#f5c04a;text-decoration:none}b{font-weight:600;text-align:center}</style>${cells}`);
  await page.screenshot({ path: path.join(OUT, 'shops-sheet.png'), fullPage: true });
  await page.close();
}
function esc(s) { return String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c])); }

(async () => {
  const list = JSON.parse(fs.readFileSync(LIST, 'utf8')).shops.filter(s => !ONLY || ONLY.has(s.id));
  const old = fs.existsSync(STATUS) ? JSON.parse(fs.readFileSync(STATUS, 'utf8')) : { shops: {} };
  const browser = await chromium.launch();
  const results = {};
  let next = 0;
  await Promise.all(Array.from({ length: JOBS }, async () => {
    while (next < list.length) {
      const shop = list[next++];
      let r = await checkShop(browser, shop);
      // One more try a minute later before calling a shop broken (a hiccup is not a block).
      if (r.why) { if (!process.env.WL_SHOPS_NO_WAIT) await new Promise(f => setTimeout(f, 60000)); r = await checkShop(browser, shop); }
      results[shop.id] = r;
      console.log((r.ok ? 'ok   ' : 'FAIL ') + shop.name + (r.why ? '  (' + r.why + ')' : '') + (r.logo ? '  logo: ' + (r.logo.sharp ? 'sharp' : 'NOT SHARP') : ''));
    }
  }));
  if (WANT_LOGOS) await sheet(browser, list, results);
  await browser.close();

  // status.json: what the app reads (only ok shops are shown, owner: "hide it until it works"). Logo facts are kept
  // from the last logo run when this run only checked the pages.
  const shops = Object.assign({}, old.shops);
  for (const s of list) {
    const r = results[s.id], was = old.shops[s.id] || {};
    // A blurry real logo is shown when no sharp one exists anywhere (owner, 19 December 2026: "if it really really
    // fails and there is only a blurry version, use the blurry version"); soft: true lists it for a hand pick.
    const file = fs.existsSync(path.join(LOGOS, s.id + '.webp'));
    const logo = r.logo ? file : was.logo;
    const soft = r.logo ? (file && !r.logo.sharp) || undefined : was.soft;
    // v: the logo file's fingerprint, so phones fetch only logos that changed (ShopCatalog.kt).
    const v = logo ? require('crypto').createHash('sha1').update(fs.readFileSync(path.join(LOGOS, s.id + '.webp'))).digest('hex').slice(0, 10) : undefined;
    shops[s.id] = { ok: r.ok, why: r.why || undefined, unsure: r.ok && r.why ? true : undefined, logo, soft, fill: r.logo ? r.logo.fill : was.fill, v };
  }
  const changed = list.filter(s => (old.shops[s.id] || {}).ok !== shops[s.id].ok);
  fs.writeFileSync(STATUS, JSON.stringify({ about: 'Written by tests/shops/check.js; the app shows only shops with ok: true and a logo.', shops }, null, 0).replace(/},"/g, '},\n"') + '\n');
  const broken = list.filter(s => !shops[s.id].ok);
  const notSharp = list.filter(s => shops[s.id].ok && !shops[s.id].logo);
  const blurry = list.filter(s => shops[s.id].ok && shops[s.id].logo && shops[s.id].soft);
  const unsure = list.filter(s => shops[s.id].unsure);
  const md = [`${list.length - broken.length} of ${list.length} shops work in the app's shop browser` +
    (unsure.length ? ` (${unsure.length} of them couldn't be opened from GitHub's computers, see below).` : '.'), ''];
  if (broken.length) md.push('**Hidden until they work again:**', ...broken.map(s => `- ${s.name} (${s.url}): ${shops[s.id].why}`), '');
  if (unsure.length) md.push("**Still shown: GitHub couldn't open them, most likely because shops refuse data centres (a phone gets in):**",
    ...unsure.map(s => `- ${s.name}: ${shops[s.id].why}`), '');
  if (notSharp.length) md.push('**No logo at all yet (the app draws the name tile until Claude finds one):**', ...notSharp.map(s => `- ${s.name}`), '');
  if (blurry.length) md.push('**Only a blurry logo found (shown for now; Claude keeps hunting):**', ...blurry.map(s => `- ${s.name}`), '');
  if (WANT_LOGOS) {
    const kinds = {};
    for (const s of list) { const k = results[s.id] && results[s.id].logo && results[s.id].logo.sharp ? results[s.id].logo.kind : null; if (k) kinds[k] = (kinds[k] || 0) + 1; }
    md.push('**Where the sharp logos came from:** ' + JSON.stringify(kinds), '**What Wikipedia answered:** ' + JSON.stringify(wikiSaid), '');
  }
  if (changed.length) md.push('**Changed since the last check:**', ...changed.map(s => `- ${s.name}: ${shops[s.id].ok ? 'works again' : 'stopped working'}`));
  fs.writeFileSync(path.join(OUT, 'shops-report.md'), md.join('\n') + '\n');
  console.log('\n' + md.join('\n'));
  fs.writeFileSync(path.join(OUT, 'shops-changed.txt'), changed.length ? 'yes' : 'no');
})().catch(e => { console.error(e); process.exit(1); });
