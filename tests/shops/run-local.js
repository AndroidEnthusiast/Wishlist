// Runs the real shop check (check.js --logos) against pretend shops on this computer, so the page check and the
// logo making are tested without the internet. Run: node shops/run-local.js (part of run-all.sh).
const fs = require('fs');
const os = require('os');
const path = require('path');
const http = require('http');
const { execFile } = require('child_process');

const FIX = path.join(__dirname, 'fixture');
const shopText = 'Nieuwe collectie jurken, jassen en schoenen. Gratis verzending vanaf 20 euro. Bekijk de sale. '.repeat(3);
const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 64 64"><path d="M4 40 L60 20 L50 34 Z" fill="#111"/></svg>';
const pages = {
  '/rim/': `<title>Rim shop</title><link rel="apple-touch-icon" href="/rim.png"><p>${shopText}</p>`,
  '/small/': `<title>Small shop</title><link rel="icon" href="/small.png" sizes="32x32"><p>${shopText}</p>`,
  '/blocked/': '<title>bol.com</title><p>Toegang tijdelijk geblokkeerd</p>',
  '/svg/': `<title>Swoosh</title><link rel="icon" href="/logo.svg" type="image/svg+xml"><p>${shopText}</p>`,
  // No icons, only the logo at the top of the homepage: a picture, or a drawing in the text colour (currentColor).
  '/homeimg/': `<title>Home picture</title><header><a href="/"><img class="site-logo" src="/brand.svg" width="200" height="60"></a></header><p>${shopText}</p>`,
  '/homesvg/': `<title>Home drawing</title><header><a href="/" class="header__logo" style="color:#dd001a"><svg viewBox="0 0 300 100" width="150" height="50"><rect x="10" y="20" width="60" height="60" fill="currentColor"/><rect x="90" y="20" width="60" height="60" fill="currentColor"/><rect x="170" y="20" width="120" height="60" fill="currentColor"/></svg></a></header><p>${shopText}</p>`,
  // Nothing on the page: only Google's logo service knows it.
  '/gonly/': `<title>Google only</title><p>${shopText}</p>`
};
// A pretend Wikidata: "Wiki shop" has two items; only the second has this shop's website, so only its logo (a blue
// word) may be used. The first is another brand with the same name.
const blueWord = '<svg xmlns="http://www.w3.org/2000/svg" width="300" height="100" viewBox="0 0 300 100"><rect x="10" y="20" width="60" height="60" fill="#0090e3"/><rect x="90" y="20" width="60" height="60" fill="#0090e3"/><rect x="170" y="20" width="120" height="60" fill="#0090e3"/></svg>';
const redWord = blueWord.replace(/#0090e3/g, '#dd001a');
let ua = '';
const server = http.createServer((q, r) => {
  ua = ua || q.headers['user-agent'];
  if (pages[q.url]) { r.writeHead(200, { 'content-type': 'text/html' }); return r.end(pages[q.url]); }
  if (q.url.startsWith('/w/api.php')) {
    const u = new URL(q.url, 'http://x');
    r.writeHead(200, { 'content-type': 'application/json' });
    const said = u.searchParams.get('search');
    if (u.searchParams.get('action') === 'wbsearchentities') return r.end(JSON.stringify({ search: said === 'Wiki shop' ? [{ id: 'Q1' }, { id: 'Q2' }] : said === 'Article shop' ? [{ id: 'Q3' }] : [] }));
    const site = 'http://' + q.headers.host + '/';
    const claim = (v) => [{ mainsnak: { datavalue: { value: v } } }];
    return r.end(JSON.stringify({ entities: {
      Q1: { claims: { P154: claim('Other brand.svg'), P856: claim('https://other.example/') } },
      Q2: { claims: { P154: claim('Wiki shop logo.svg'), P856: claim(site) } },
      // No free logo on Commons, but the Wikipedia article shows one (19 December 2026: Coolblue, HEMA…).
      Q3: { claims: { P856: claim(site) }, sitelinks: { enwiki: { title: 'Article shop' } } } } }));
  }
  if (q.url.startsWith('/api/rest_v1/page/summary/')) {
    r.writeHead(200, { 'content-type': 'application/json' });
    return r.end(JSON.stringify({ originalimage: { source: 'http://' + q.headers.host + '/wiki/Special:FilePath/Article_shop_logo.svg' } }));
  }
  if (q.url.startsWith('/wiki/Special:FilePath/')) {
    r.writeHead(200, { 'content-type': 'image/svg+xml' });
    return r.end(decodeURIComponent(q.url).includes('Other brand') ? redWord : blueWord);
  }
  if (q.url.startsWith('/faviconV2')) {
    // A pretend Google logo service: only the shop at /gonly/ has a logo there.
    if (!decodeURIComponent(q.url).includes('/gonly')) { r.writeHead(404); return r.end(); }
    r.writeHead(200, { 'content-type': 'image/svg+xml' }); return r.end(blueWord.replace(/#0090e3/g, '#2e7d32'));
  }
  if (q.url === '/brand.svg') { r.writeHead(200, { 'content-type': 'image/svg+xml' }); return r.end(blueWord.replace(/#0090e3/g, '#6a1b9a')); }
  if (q.url === '/logo.svg') { r.writeHead(200, { 'content-type': 'image/svg+xml' }); return r.end(svg); }
  const f = path.join(FIX, path.basename(q.url));
  if (/\.png$/.test(q.url) && fs.existsSync(f)) { r.writeHead(200, { 'content-type': 'image/png' }); return r.end(fs.readFileSync(f)); }
  r.writeHead(404); r.end('not found');
});

let fails = 0, n = 0;
function check(name, ok, info) { n++; if (!ok) { fails++; console.log('FAIL ' + name + (info !== undefined ? '  -> ' + JSON.stringify(info) : '')); } }

server.listen(0, '127.0.0.1', () => {
  const base = 'http://127.0.0.1:' + server.address().port;
  const dir = process.env.WL_KEEP || fs.mkdtempSync(path.join(os.tmpdir(), 'shops-'));
  fs.writeFileSync(path.join(dir, 'shops.json'), JSON.stringify({ shops: [
    { id: 'rim', name: 'Rim shop', url: base + '/rim/', kinds: ['home'] },
    { id: 'small', name: 'Small shop', url: base + '/small/', kinds: ['home'] },
    // A hand-picked logo: the page refuses, the icon is asked for directly.
    { id: 'blocked', name: 'Blocked shop', url: base + '/blocked/', kinds: ['home'], logo: base + '/rim.png' },
    { id: 'gone', name: 'Gone shop', url: base + '/gone/', kinds: ['home'] },
    { id: 'svg', name: 'Swoosh', url: base + '/svg/', kinds: ['sport'] },
    { id: 'wikishop', name: 'Wiki shop', url: base + '/small/', kinds: ['home'] },
    { id: 'artshop', name: 'Article shop', url: base + '/small/', kinds: ['home'] },
    { id: 'homeimg', name: 'Home picture', url: base + '/homeimg/', kinds: ['home'] },
    { id: 'homesvg', name: 'Home drawing', url: base + '/homesvg/', kinds: ['home'] },
    { id: 'gonly', name: 'Google only', url: base + '/gonly/', kinds: ['home'] },
    // Simple Icons picked by hand (`si`), and a name Simple Icons has for another brand (its Pandora is music).
    { id: 'sipick', name: 'Picked drawing', url: base + '/small/', kinds: ['fashion'], si: 'zalando' },
    { id: 'pandora', name: 'Pandora', url: base + '/small/', kinds: ['jewellery'] }
  ] }));
  // The retry waits a minute in real runs; not here.
  // Not execFileSync: the pretend shops must keep answering while the check runs.
  execFile('node', [path.join(__dirname, 'check.js'), '--logos', '--jobs', '4'],
    { env: Object.assign({}, process.env, { WL_SHOPS_DIR: dir, WL_SHOPS_NO_WAIT: '1', WL_WIKI: base, WL_GOOGLE: base }), encoding: 'utf8', timeout: 240000 },
    (err, out, errOut) => { server.close(); verify(dir, (out || '') + (errOut || '')); });
});

// Every logo we ship, opened in the browser: none is one plain colour (owner, 2 January 2027: 23 were).
async function shippedLogos() {
  const at = path.join(__dirname, '..', '..', 'web', 'shops', 'logos');
  const files = fs.readdirSync(at).map(f => [f, 'data:image/webp;base64,' + fs.readFileSync(path.join(at, f)).toString('base64')]);
  const browser = await require('playwright').chromium.launch();
  const page = await browser.newPage();
  await page.setContent('<canvas id="c" width="256" height="256"></canvas>');
  await page.addScriptTag({ path: path.join(__dirname, 'tile.js') });
  const bad = await page.evaluate(async all => {
    const g = document.getElementById('c').getContext('2d', { willReadFrequently: true }), out = [];
    for (const [name, src] of all) {
      const im = new Image(); im.src = src; await im.decode(); g.drawImage(im, 0, 0, 256, 256);
      if (window.ShopTile.plain(g.getImageData(0, 0, 256, 256).data)) out.push(name);
    }
    return out;
  }, files);
  await browser.close();
  check('no shipped logo is one plain colour', files.length > 400 && bad.length === 0, bad);
}

async function verify(dir, out) {
  const st = JSON.parse(fs.readFileSync(path.join(dir, 'status.json'), 'utf8')).shops;
  check('the page is asked for as the app\'s shop browser (an Android WebView)', /; wv\)/.test(ua) && /Version\/4\.0/.test(ua), ua);
  check('a working shop with a framed icon: ok, sharp logo in its own blue', st.rim && st.rim.ok && st.rim.logo === true && st.rim.fill === '#0090e3', st.rim);
  check('… with a fingerprint, so phones fetch only changed logos', st.rim && /^[0-9a-f]{10}$/.test(st.rim.v), st);
  check('… its tile file exists', fs.existsSync(path.join(dir, 'logos', 'rim.webp')));
  // Owner, 19 December 2026: "if it really really fails and there is only a blurry version, use the blurry version".
  check('a shop with only a 32 px icon works and shows that blurry logo, marked soft for a hand pick', st.small && st.small.ok && st.small.logo === true && st.small.soft === true, st.small);
  check('a shop\'s Wikipedia article gives the logo when Commons has none', st.artshop && st.artshop.logo === true && !st.artshop.soft, st.artshop);
  // Owner, 17 December 2026 ("Keep them"): a refusal may only be GitHub's data centre, so the shop stays shown.
  check('"Toegang tijdelijk geblokkeerd" stays shown, marked unsure with its reason', st.blocked && st.blocked.ok && st.blocked.unsure === true && st.blocked.why === 'access denied', st.blocked);
  check('… and still gets its logo, asked for directly', st.blocked && st.blocked.logo === true && fs.existsSync(path.join(dir, 'logos', 'blocked.webp')), st.blocked);
  check('a page that is gone (404) is hidden', st.gone && !st.gone.ok && st.gone.why === 'error 404', st.gone);
  check('a see-through drawing (SVG) gives a sharp logo on white', st.svg && st.svg.ok && st.svg.logo === true && st.svg.fill === '#ffffff', st.svg);
  // Owner, 17 December 2026: Wikipedia's logo files first, matched by the shop's website, on the brand's colour.
  check('Wikipedia\'s logo is used when the item\'s website is the shop\'s (not the other brand with the same name)',
    st.wikishop && st.wikishop.logo === true && /^#0[0-9a-f]{5}$/.test(st.wikishop.fill) && st.wikishop.fill !== '#dd001a', st.wikishop);
  check('… a one-colour blue word becomes a blue block', st.wikishop && parseInt(st.wikishop.fill.slice(5, 7), 16) > 180, st.wikishop);
  // Owner, 17 December 2026 ("I want all the logos"): Simple Icons, the homepage logo and Google's logo service too.
  check('the homepage logo picture is used when the shop has no icons', st.homeimg && st.homeimg.logo === true && st.homeimg.fill !== '#ffffff', st.homeimg);
  check('… and a homepage logo drawing in the text colour', st.homesvg && st.homesvg.logo === true && st.homesvg.fill !== '#ffffff', st.homesvg);
  check('Google\'s logo service gives the logo when nothing else has one', st.gonly && st.gonly.logo === true, st.gonly);
  check('a Simple Icons drawing picked by hand gives a sharp logo in the brand\'s colour', st.sipick && st.sipick.logo === true && st.sipick.fill !== '#ffffff', st.sipick);
  check('Simple Icons\' "Pandora" (music) is not used for a shop on another website (only its own blurry icon)', st.pandora && st.pandora.soft === true, st.pandora);
  check('the big picture of all tiles is made', fs.existsSync(path.join(dir, 'shops-sheet.png')));
  const md = fs.readFileSync(path.join(dir, 'shops-report.md'), 'utf8');
  check('the report says where the sharp logos came from and what Wikipedia answered',
    /Where the sharp logos came from:.*"wiki":2/.test(md) && /"homepage":2/.test(md) && /"google":1/.test(md) && /What Wikipedia answered:.*"logo found":1.*"logo from the article":1/.test(md), md);
  check('the report names the hidden shop, the unsure one and the one without a sharp logo',
    /Hidden until[^]*Gone shop/.test(md) && /Still shown[^]*Blocked shop/.test(md) && /Only a blurry logo[^]*Small shop/.test(md), md);
  await shippedLogos();
  if (fails) console.log(out);
  console.log(fails ? `${fails} FAILED of ${n}` : `ALL PASSED (${n} checks)`);
  process.exit(fails ? 1 : 0);
}
