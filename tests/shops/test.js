// Checks for the shopping tab's shop list and the full-colour tiles (owner, 16 December 2026;
// docs/decisions/shopping.md). Run: node shops/test.js (part of run-all.sh).
const fs = require('fs');
const path = require('path');
const T = require('./tile.js');

let fails = 0, n = 0;
function check(name, ok, info) { n++; if (!ok) { fails++; console.log('FAIL ' + name + (info !== undefined ? '  -> ' + JSON.stringify(info) : '')); } }

// ---- the list ----
const list = JSON.parse(fs.readFileSync(path.join(__dirname, '..', '..', 'web', 'shops', 'shops.json'), 'utf8'));
const kinds = new Set(list.kinds.map(k => k.id));
check('ten kinds, each with a UK English name', list.kinds.length === 10 && list.kinds.every(k => k.name && !/[A-Z]{2}/.test(k.id)));
check('at least 500 shops to choose from (owner: about 500 that ship to NL)', list.shops.length >= 500, list.shops.length);
const ids = new Set(), hosts = new Set();
for (const s of list.shops) {
  const host = new URL(s.url).hostname.replace(/^www2?\./, '');
  check('shop ' + s.name + ': https link', /^https:\/\//.test(s.url), s.url);
  check('shop ' + s.name + ': id is plain', /^[a-z0-9-]+$/.test(s.id), s.id);
  check('shop ' + s.name + ': id once', !ids.has(s.id), s.id);
  check('shop ' + s.name + ': website once', !hosts.has(host), host);
  check('shop ' + s.name + ': kinds known', s.kinds.length >= 1 && s.kinds.every(k => kinds.has(k)), s.kinds);
  check('shop ' + s.name + ': a name', typeof s.name === 'string' && s.name.trim() === s.name && s.name.length > 0);
  if (s.logo !== undefined) check('shop ' + s.name + ': a hand-picked logo is an https link', /^https:\/\//.test(s.logo), s.logo);
  ids.add(s.id); hosts.add(host);
}
// The app carries a copy of the list (ShopCatalog.kt, assets/shops): it must be this one.
check('the app\'s built-in shop list is the same as web/shops/shops.json',
  fs.readFileSync(path.join(__dirname, '..', '..', 'app', 'src', 'main', 'assets', 'shops', 'shops.json'), 'utf8') ===
  fs.readFileSync(path.join(__dirname, '..', '..', 'web', 'shops', 'shops.json'), 'utf8'));
for (const k of kinds) check('kind ' + k + ' has shops', list.shops.filter(s => s.kinds.includes(k)).length >= 10);

// ---- the logos we ship (owner, 2 January 2027: 23 were one plain colour, others another company's) ----
const shipped = JSON.parse(fs.readFileSync(path.join(__dirname, '..', '..', 'web', 'shops', 'status.json'), 'utf8')).shops;
const LOGO_DIR = path.join(__dirname, '..', '..', 'web', 'shops', 'logos');
for (const s of list.shops) {
  const file = path.join(LOGO_DIR, s.id + '.webp'), has = fs.existsSync(file);
  check('shop ' + s.name + ': a logo is promised only when its file is there', !(shipped[s.id] && shipped[s.id].logo) || has);
  if (s.noLogo && !s.logo) check('shop ' + s.name + ': shows its name, its logo was wrong', !has && !(shipped[s.id] && shipped[s.id].logo));
}

// ---- tiles from made-up icons ----
function img(w, h, paint) {
  const d = new Uint8ClampedArray(w * h * 4);
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const c = paint(x, y); const i = (y * w + x) * 4; d[i] = c[0]; d[i + 1] = c[1]; d[i + 2] = c[2]; d[i + 3] = c.length > 3 ? c[3] : 255;
  }
  return d;
}
const WHITE = [255, 255, 255], BLUE = [0, 144, 227], RED = [221, 0, 26], CLEAR = [0, 0, 0, 0], BLACK = [17, 17, 17];
check('a tile in one plain colour is no logo', T.plain(img(20, 20, () => RED)) && T.plain(img(20, 20, x => [200 + x, 0, 0])) && !T.plain(img(20, 20, x => x < 3 ? WHITE : RED)));
const inRect = (x, y, x0, y0, x1, y1) => x >= x0 && x < x1 && y >= y0 && y < y1;
const inRound = (x, y, x0, y0, x1, y1, r) => {
  if (!inRect(x, y, x0, y0, x1, y1)) return false;
  const cx = Math.min(Math.max(x, x0 + r), x1 - 1 - r), cy = Math.min(Math.max(y, y0 + r), y1 - 1 - r);
  return (x - cx) ** 2 + (y - cy) ** 2 <= r * r;
};

// 1. Your Coolblue / HEMA tile: a blue block with a white logo, inside a white rim.
let p = T.plan(img(256, 256, (x, y) => inRect(x, y, 24, 24, 232, 232) ? (inRect(x, y, 90, 110, 170, 150) ? WHITE : BLUE) : WHITE), 256, 256);
check('a white rim around a coloured block is cut away: the tile is the block\'s colour', p && p.fill === '#0090e3' && /rim removed/.test(p.why), p);
check('… and the block fills the tile as the shop laid it out', p && p.scale === 'cover' && p.src.w >= 160, p);
check('… and it is sharp', p && p.sharp, p);

// 2. Two frames: grey, then white, then the red block.
p = T.plan(img(256, 256, (x, y) => inRect(x, y, 30, 30, 226, 226) ? (inRect(x, y, 100, 110, 156, 146) ? WHITE : RED) : inRect(x, y, 10, 10, 246, 246) ? WHITE : [237, 237, 240]), 256, 256);
check('two frames deep: still the red block', p && p.fill === '#dd001a', p);

// 3. A see-through black swoosh: a white block behind it, with room.
p = T.plan(img(256, 256, (x, y) => inRect(x, y, 40, 110, 216, 150) ? BLACK : CLEAR), 256, 256);
check('a dark see-through logo goes on white', p && p.fill === '#ffffff' && p.scale === 'fit', p);

// 4. A see-through white logo: on near-black.
p = T.plan(img(256, 256, (x, y) => inRect(x, y, 60, 60, 196, 196) ? WHITE : CLEAR), 256, 256);
check('a light see-through logo goes on near-black', p && p.fill === '#111111', p);

// 4b. A see-through logo in one strong colour (bol.'s blue word): a full blue block, the logo in white (owner,
// 17 December 2026: Wikipedia's logos "set on the brand's own colour").
p = T.plan(img(400, 160, (x, y) => inRect(x, y, 40, 40, 360, 120) && (x % 40) < 30 ? BLUE : CLEAR), 400, 160);
check('a one-colour blue logo becomes a blue block with the logo in white', p && p.fill === '#0090e3' && p.recolour === '#ffffff' && p.sharp, p);
// … but a black or many-coloured logo stays on white, as before.
p = T.plan(img(400, 160, (x, y) => inRect(x, y, 40, 40, 360, 120) ? (x < 200 ? BLUE : RED) : CLEAR), 400, 160);
check('a logo in two colours stays on white, its colours kept', p && p.fill === '#ffffff' && !p.recolour, p);
p = T.plan(img(400, 160, (x, y) => inRect(x, y, 40, 40, 360, 120) ? BLACK : CLEAR), 400, 160);
check('a black logo is not recoloured', p && p.fill === '#ffffff' && !p.recolour, p);

// 5. A rounded app icon (see-through corners): the block's own colour, no corners showing.
p = T.plan(img(256, 256, (x, y) => inRound(x, y, 0, 0, 256, 256, 56) ? (inRect(x, y, 100, 100, 156, 156) ? WHITE : RED) : CLEAR), 256, 256);
check('a rounded app icon becomes a full red block', p && p.fill === '#dd001a' && /rounded block/.test(p.why), p);

// 6. A full-bleed icon: one colour to the edge with a logo in the middle.
p = T.plan(img(192, 192, (x, y) => inRect(x, y, 60, 70, 132, 122) ? WHITE : BLUE), 192, 192);
check('a block to the edge keeps its colour', p && p.fill === '#0090e3' && p.sharp, p);

// 7. Too small to look sharp.
p = T.plan(img(32, 32, (x, y) => inRect(x, y, 12, 13, 20, 19) ? WHITE : inRect(x, y, 4, 4, 28, 28) ? RED : WHITE), 32, 32);
check('a 32 px favicon is never called sharp', p && p.sharp === false, p);

// 8. A photo-like icon (no single edge colour).
p = T.plan(img(256, 256, (x, y) => [x, y, (x * y) % 255]), 256, 256);
check('a picture that fills its square is used whole', p && p.scale === 'cover', p);

// ---- the shared cases: ShopTilesTest.kt checks the app's tile maker against the same file ----
const cases = JSON.parse(fs.readFileSync(path.join(__dirname, 'tile-cases.json'), 'utf8')).cases;
function paintCase(c) {
  return img(c.w, c.h, (x, y) => {
    let col = c.bg;
    for (const l of c.layers) {
      const [x0, y0, x1, y1] = l.rect;
      const inside = l.round ? inRound(x, y, x0, y0, x1, y1, l.round) : inRect(x, y, x0, y0, x1, y1);
      if (inside && (!l.stripe || (x % l.stripe[0]) < l.stripe[1])) col = l.colour;
    }
    return col;
  });
}
for (const c of cases) {
  const q = T.plan(paintCase(c), c.w, c.h);
  const got = q && { fill: q.fill, scale: q.scale, sharp: q.sharp, recolour: q.recolour || null };
  check('shared case: ' + c.name, JSON.stringify(got) === JSON.stringify(c.expect), got);
}

// ---- picking the icon ----
const r = T.rankIcons([
  { rel: 'icon', href: '/favicon.ico', sizes: '' },
  { rel: 'icon', href: '/f-32.png', sizes: '32x32' },
  { rel: 'apple-touch-icon', href: '/apple.png', sizes: '' },
  { rel: 'icon', href: '/logo.svg', type: 'image/svg+xml' }
], [{ src: '/icon-512.png', sizes: '512x512' }, { src: '/icon-192.png', sizes: '192x192' }]);
check('icons best first: a drawing, then 512, 192, the apple icon, small ones last',
  JSON.stringify(r.map(i => i.href)) === JSON.stringify(['/logo.svg', '/icon-512.png', '/icon-192.png', '/apple.png', '/f-32.png', '/favicon.ico']), r.map(i => i.href));

// ---- pages that refuse the shop browser ----
const page = (title, text, extra) => Object.assign({ status: 200, title, text, html: '' }, extra || {});
const shopText = 'Nieuwe collectie jurken, jassen en schoenen. Gratis verzending vanaf 20 euro. Bekijk de sale.';
check('a normal shop page is fine', T.blocked(page('Zalando | Schoenen en mode', shopText)) === '');
check('"Toegang tijdelijk geblokkeerd" (bol.com, 6 November 2026) is a block', T.blocked(page('bol.com', 'Toegang tijdelijk geblokkeerd. ' + shopText)) === 'access denied');
check('Cloudflare\'s "Just a moment..." is a block', /Cloudflare/.test(T.blocked(page('Just a moment...', 'Checking your browser'))));
check('a DataDome robot check is a block', /DataDome/.test(T.blocked(page('zalando.nl', '', { html: '<iframe src="https://geo.captcha-delivery.com/captcha/">' }))));
check('an error page is a block', T.blocked(page('Not found', shopText, { status: 404 })) === 'error 404');
check('an empty page is a block', T.blocked(page('Shop', '  ')) === 'empty page');
check('no answer is a block', T.blocked(null) === 'no answer');
check('a shop that only mentions "captcha" in its scripts is fine', T.blocked(page('HEMA', shopText.repeat(6), { html: '<script>var datadome=1</script>' })) === '');
// Only clear breaks hide a shop (owner, 17 December 2026: "Keep them": GitHub's data-centre computers are refused by
// Zara, H&M, bol.com and ~100 more that work on a phone).
['error 403', 'error 429', 'error 401', 'error 503', 'access denied', 'robot check (Cloudflare)', 'robot check (DataDome)',
  'empty page', 'too slow (30 s)', 'did not open: page.goto: net::ERR_HTTP2_PROTOCOL_ERROR at https://x.nl/', 'not in this country', '']
  .forEach(w => check('"' + w + '" keeps the shop shown', T.breaks(w) === false));
['error 404', 'error 410', 'did not open: page.goto: net::ERR_NAME_NOT_RESOLVED at https://x.nl/',
  'did not open: page.goto: net::ERR_CERT_COMMON_NAME_INVALID at https://x.nl/', 'did not open: page.goto: net::ERR_SSL_PROTOCOL_ERROR at https://x.nl/',
  'did not open: page.goto: net::ERR_CONNECTION_REFUSED at https://x.nl/']
  .forEach(w => check('"' + w + '" hides the shop', T.breaks(w) === true));

console.log(fails ? `${fails} FAILED of ${n}` : `ALL PASSED (${n} checks)`);
process.exit(fails ? 1 : 0);
