// Draws the pictures in the README: node render.js [name...]. Needs `npm install` here first.
const { chromium } = require('playwright');
const { execFileSync } = require('child_process');
const fs = require('fs'), path = require('path');
const root = process.env.REPO || path.resolve(__dirname, '../..');
const res = path.join(root, 'smarttubephone/src/main/res');
const read = (f) => fs.readFileSync(f, 'utf8');

// Colours from Ui.java, icons from the vector drawables, labels from the string resources
const C = {};
for (const [, k, a, rgb] of read(path.join(root, 'smarttubephone/src/main/java/com/jk/smarttubephone/ui/Ui.java')).matchAll(/static final int (\w+) = 0x(\w\w)(\w{6});/g)) C[k] = `#${rgb}${a === 'FF' ? '' : a}`;
const I = {};
for (const f of fs.readdirSync(path.join(res, 'drawable')).filter((f) => f.startsWith('stp_ic_'))) {
  const paths = [...read(path.join(res, 'drawable', f)).matchAll(/<path([^>]*)>/g)].map(([, a]) => {
    const at = (k) => (a.match(new RegExp(`android:${k}="([^"]*)"`)) || [])[1];
    return `<path d="${at('pathData')}" fill="${at('fillColor') && !/^#00/.test(at('fillColor')) ? 'COLOR' : 'none'}"${at('fillType') === 'evenOdd' ? ' fill-rule="evenodd"' : ''}${at('strokeColor') ? ` stroke="COLOR" stroke-width="${at('strokeWidth')}" stroke-linecap="${at('strokeLineCap') || 'butt'}" stroke-linejoin="${at('strokeLineJoin') || 'miter'}"` : ''}/>`;
  });
  I[f.slice(7, -4)] = { svg: paths.join('') };
}
for (const n of ['share', 'playlist_add', 'queue']) I[n] = { png: `data:image/png;base64,${fs.readFileSync(path.join(root, `common/src/main/res/drawable-nodpi/action_${n}.png`)).toString('base64')}` };
const xml = read(path.join(res, 'values/stp_strings.xml')) + read(path.join(root, 'common/src/main/res/values/strings.xml'));
const S = (k) => { const m = xml.match(new RegExp(`name="${k}"[^>]*>([^<]*)<`)); if (!m) throw new Error(`no string ${k}`); return m[1].replace(/\\'/g, '’'); };
const T = { app: S('stp_app_name'), sections: ['home', 'shorts', 'subscriptions', 'history', 'playlists', 'channels', 'music', 'gaming', 'news'].map((s) => S(`header_${s}`)), comments: S('stp_comments'), share: S('share_link'), save: S('action_playlist_add'), queue: S('action_playback_queue'), more: S('stp_more_actions'), subscribe: S('action_subscribe'), chapters: S('chapters'), suggestions: S('suggestions'), castTitle: S('stp_cast_title'), castOnWifi: S('stp_cast_tv_sub_wifi'), castNew: S('stp_cast_wifi_sub'), castLink: S('stp_cast_link'), castLinkSub: S('stp_cast_link_sub'), castHint: S('stp_cast_hint') };

// The photos, fetched once
const photos = path.join(__dirname, 'photos');
fs.mkdirSync(photos, { recursive: true });
for (const [name, id] of Object.entries(require('./photos.js'))) {
  const file = path.join(photos, `${name}.jpg`);
  if (!fs.existsSync(file)) execFileSync('curl', ['-fsSL', '-o', file, `https://picsum.photos/id/${id}/1680/945.jpg`]);
}

(async () => {
  const only = process.argv.slice(2), out = process.env.OUT || path.join(__dirname, '../images');
  fs.mkdirSync(out, { recursive: true });
  const browser = await chromium.launch({ args: ['--allow-file-access-from-files'] });
  const page = await browser.newPage({ viewport: { width: 1700, height: 1400 } });
  page.on('pageerror', (e) => { console.error(e.message); process.exitCode = 1; });
  await page.addInitScript((app) => { window.APP = app; }, { C, I, T, icon: `data:image/png;base64,${fs.readFileSync(path.join(root, 'docs/icon.png')).toString('base64')}` });
  await page.goto(`file://${path.join(__dirname, 'page.html')}`);
  for (const name of await page.evaluate(() => Object.keys(window.PICTURES))) {
    if (only.length && !only.includes(name)) continue;
    await page.evaluate((k) => { document.body.innerHTML = window.PICTURES[k](); return Promise.all([document.fonts.ready, ...[...document.images].map((i) => i.decode())]).then(() => 0); }, name);
    await page.waitForTimeout(150);
    const png = await page.locator('body > *').first().screenshot({ omitBackground: true });
    // WebP is a tenth of the size; the link preview has to be a JPEG
    const type = name === 'social' ? 'jpeg' : 'webp';
    const data = await page.evaluate(async ([src, mime]) => {
      const img = new Image(); img.src = src; await img.decode();
      const canvas = Object.assign(document.createElement('canvas'), { width: img.width, height: img.height });
      canvas.getContext('2d').drawImage(img, 0, 0);
      return canvas.toDataURL(mime, 0.9);
    }, [`data:image/png;base64,${png.toString('base64')}`, `image/${type}`]);
    fs.writeFileSync(path.join(out, `${name}.${type === 'jpeg' ? 'jpg' : type}`), Buffer.from(data.split(',')[1], 'base64'));
    console.log(name);
  }
  await browser.close();
})();
