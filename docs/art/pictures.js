// The pictures themselves: name -> HTML of one element
const S2 = window.SCREENS;
const DIM = { phone: [411, 890], tablet: [1280, 800] };
// A device `width` px wide around a screen
const device = (kind, name, width, style = '') => {
  const [w, h] = DIM[kind], z = width / w, rim = Math.round(width * (kind === 'phone' ? 0.03 : 0.018)), r = kind === 'phone' ? 46 * z : 24 * z;
  return `<div class="dev" style="padding:${rim}px;border-radius:${r + rim}px;${style}"><div style="width:${width}px;height:${Math.round(h * z)}px;border-radius:${r}px;overflow:hidden"><div style="zoom:${z}">${S2[name]()}</div></div></div>`;
};
const words = (size, sub, width) => `<img src="${window.APP.icon}" style="width:${size * 1.45}px;display:block;margin-bottom:${size * 0.42}px"><h1 style="font-size:${size}px">SmartTube<br>Phone</h1><p style="font-size:${size * 0.4}px;margin-top:${size * 0.3}px;max-width:${width}px">${sub}</p>`;
const SUB = 'Free and open source, for&nbsp;Android phones and&nbsp;tablets.';
const panel = (w, h, body, extra = '') => `<div class="panel" style="width:${w}px;height:${h}px;${extra}">${body}</div>`;
const captioned = (kind, name, width, title, sub, size = 25) => `<div class="fig" style="width:${width * (kind === 'phone' ? 1.06 : 1.036)}px">${device(kind, name, width)}<h2 style="font-size:${size}px">${title}</h2><p style="font-size:${size * 0.76}px">${sub}</p></div>`;

const PHONES = [
  ['phoneHome', 'Every section', 'And a mini player while you browse'], ['phonePlayer', 'Made for touch', 'Chapters, comments and quality'],
  ['phoneSearch', 'Search', 'With voice, history and filters'], ['phoneCast', 'Play on your TV', 'With the phone as the remote'],
];
const banner = (w, h, square) => panel(w, h, `<div class="back"><img class="art" src="photos/mist.jpg"></div>
  ${device('tablet', 'tabletHome', h * 1.02, `left:${w * 0.385}px;top:${h * 0.1}px`)}${device('phone', 'phonePlaying', h * 0.335, `right:${w * 0.036}px;bottom:${h * 0.075}px`)}
  <div class="words" style="left:${w * 0.05}px">${words(w * 0.0455, SUB, w * 0.3)}</div>`, square ? 'border-radius:0' : '');

window.PICTURES = {
  hero: () => banner(1680, 860),
  'hero-mobile': () => panel(900, 1210, `<div class="back tall"><img class="art" src="photos/mist.jpg"></div>
    <div class="words" style="left:60px;top:64px;transform:none">${words(88, SUB, 700)}</div>${device('tablet', 'tabletHome', 860, 'left:-90px;top:590px')}${device('phone', 'phonePlaying', 278, 'right:44px;bottom:44px')}`),
  phones: () => panel(1680, 960, `<div class="row" style="padding:0 62px">${PHONES.map(([n, a, b]) => captioned('phone', n, 345, a, b)).join('')}</div>`),
  'phones-mobile': () => panel(900, 2110, `<div class="two">${PHONES.map(([n, a, b]) => captioned('phone', n, 376, a, b, 31)).join('')}</div>`),
  tablet: () => panel(1680, 1090, `<div class="row" style="justify-content:center">${captioned('tablet', 'tabletPlayer', 1370, 'Side by side on a tablet', 'The video on the left, chapters and suggestions on the right')}</div>`),
  'tablet-mobile': () => panel(900, 710, `<div class="row" style="justify-content:center">${captioned('tablet', 'tabletPlayer', 810, 'Side by side on a tablet', 'The video on the left, suggestions on the right', 31)}</div>`),
  social: () => banner(1280, 640, true),
  download: () => `<div class="dl" style="zoom:2"><svg viewBox="0 0 24 24" width="30" height="30"><path d="M12 3v11.500M6.800 10 12 15.200 17.200 10M4.500 20.500h15" fill="none" stroke="#0e1116" stroke-width="2.600" stroke-linecap="round" stroke-linejoin="round"/></svg>Download for Android</div>`,
};
