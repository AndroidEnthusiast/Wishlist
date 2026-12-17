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
  '/svg/': `<title>Swoosh</title><link rel="icon" href="/logo.svg" type="image/svg+xml"><p>${shopText}</p>`
};
let ua = '';
const server = http.createServer((q, r) => {
  ua = ua || q.headers['user-agent'];
  if (pages[q.url]) { r.writeHead(200, { 'content-type': 'text/html' }); return r.end(pages[q.url]); }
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
    { id: 'svg', name: 'Swoosh', url: base + '/svg/', kinds: ['sport'] }
  ] }));
  // The retry waits a minute in real runs; not here.
  // Not execFileSync: the pretend shops must keep answering while the check runs.
  execFile('node', [path.join(__dirname, 'check.js'), '--logos', '--jobs', '4'],
    { env: Object.assign({}, process.env, { WL_SHOPS_DIR: dir, WL_SHOPS_NO_WAIT: '1' }), encoding: 'utf8', timeout: 240000 },
    (err, out, errOut) => { server.close(); verify(dir, (out || '') + (errOut || '')); });
});

function verify(dir, out) {
  const st = JSON.parse(fs.readFileSync(path.join(dir, 'status.json'), 'utf8')).shops;
  check('the page is asked for as the app\'s shop browser (an Android WebView)', /; wv\)/.test(ua) && /Version\/4\.0/.test(ua), ua);
  check('a working shop with a framed icon: ok, sharp logo in its own blue', st.rim && st.rim.ok && st.rim.logo === true && st.rim.fill === '#0090e3', st.rim);
  check('… its tile file exists', fs.existsSync(path.join(dir, 'logos', 'rim.webp')));
  check('a shop with only a 32 px icon works, but has no sharp logo (so it stays hidden)', st.small && st.small.ok && st.small.logo === false, st.small);
  // Owner, 17 December 2026 ("Keep them"): a refusal may only be GitHub's data centre, so the shop stays shown.
  check('"Toegang tijdelijk geblokkeerd" stays shown, marked unsure with its reason', st.blocked && st.blocked.ok && st.blocked.unsure === true && st.blocked.why === 'access denied', st.blocked);
  check('… and still gets its logo, asked for directly', st.blocked && st.blocked.logo === true && fs.existsSync(path.join(dir, 'logos', 'blocked.webp')), st.blocked);
  check('a page that is gone (404) is hidden', st.gone && !st.gone.ok && st.gone.why === 'error 404', st.gone);
  check('a see-through drawing (SVG) gives a sharp logo on white', st.svg && st.svg.ok && st.svg.logo === true && st.svg.fill === '#ffffff', st.svg);
  check('the big picture of all tiles is made', fs.existsSync(path.join(dir, 'shops-sheet.png')));
  const md = fs.readFileSync(path.join(dir, 'shops-report.md'), 'utf8');
  check('the report names the hidden shop, the unsure one and the one without a sharp logo',
    /Hidden until[^]*Gone shop/.test(md) && /Still shown[^]*Blocked shop/.test(md) && /Small shop/.test(md), md);
  if (fails) console.log(out);
  console.log(fails ? `${fails} FAILED of ${n}` : `ALL PASSED (${n} checks)`);
  process.exit(fails ? 1 : 0);
}
