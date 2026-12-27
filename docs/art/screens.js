// The app's screens in HTML, 1 CSS px = 1 dp. Sizes follow the Java code named above each part; colours,
// icons and labels come from the app itself (window.APP, filled in by render.js).
const { C, I, T } = window.APP;
const icon = (name, size, color = C.TEXT) => (I[name].svg
  ? `<svg class="i" viewBox="0 0 24 24" style="width:${size}px;height:${size}px">${I[name].svg.replace(/COLOR/g, color)}</svg>`
  : `<span class="i" style="width:${size}px;height:${size}px;background:${color};-webkit-mask:url(${I[name].png}) center/contain no-repeat"></span>`);
const btn = (name, size, { bg = '', color = C.TEXT, pad = size >= 44 ? 10 : 8 } = {}) =>
  `<div class="btn" style="width:${size}px;height:${size}px;${bg ? `background:${bg};` : ''}">${icon(name, size - pad * 2, color)}</div>`;
const text = (s, sp, color, medium, lines = 1, style = '') =>
  `<div class="t${lines === 1 ? ' one' : ''}" style="font-size:${sp}px;color:${color};font-weight:${medium ? 500 : 400};-webkit-line-clamp:${lines};${style}">${s}</div>`;
const photo = (k) => `<img class="art" src="photos/${k}.jpg">`;
const avatar = (ch, size) => {
  return `<div class="av" style="width:${size}px;height:${size}px">${photo(CHANNELS[ch][0])}</div>`;
};

// Made up: no real channels or videos
const CHANNELS = {
  'Ridge & Lantern': ['peak', '284K subscribers'], 'Quiet Acre': ['bamboo', '212K subscribers'], 'Harbour Hours': ['wave', '640K subscribers'],
  'Slow Miles': ['glen', '91.2K subscribers'], 'Sand & Stone': ['slot', '1.1M subscribers'],
};
// photo, title, channel, views, age, length
const V = Object.fromEntries([
  ['lake', 'A morning high above the lake', 'Ridge & Lantern', '1.2M views', '3 months ago', '18:36'],
  ['valley', 'Three days on foot through the valley', 'Slow Miles', '412K views', '5 days ago', '31:47'],
  ['waterfall', 'The waterfall at the end of the trail', 'Quiet Acre', '2.3M views', '1 month ago', '12:05'],
  ['aurora', 'Waiting for the northern lights', 'Ridge & Lantern', '846K views', '2 weeks ago', '24:10'],
  ['peak', 'First light on the mountain', 'Ridge & Lantern', '3.8M views', '6 months ago', '15:22'],
  ['mist', 'Above the clouds at dawn', 'Ridge & Lantern', '702K views', '5 months ago', '8:27'],
  ['road', 'The long road north', 'Slow Miles', '1.6M views', '3 weeks ago', '36:20'],
  ['glen', 'Driving the glen in the rain', 'Slow Miles', '533K views', '1 year ago', '44:51'],
  ['beach', 'The best sunset of the year', 'Harbour Hours', '1.9M views', '1 year ago', '9:41'],
  ['cave', 'Swimming out of a sea cave', 'Harbour Hours', '198K views', '4 days ago', '27:58'],
  ['wave', 'Inside the wave in slow motion', 'Harbour Hours', '5.1M views', '2 years ago', '6:32'],
  ['pier', 'Dusk at the old pier', 'Harbour Hours', '87K views', '9 days ago', '11:18'],
  ['coast', 'Walking the cliff path', 'Harbour Hours', '271K views', '11 days ago', '19:02'],
  ['canyon', 'Red rock country at sunrise', 'Sand & Stone', '964K views', '8 months ago', '21:33'],
  ['slot', 'Light inside a slot canyon', 'Sand & Stone', '1.4M views', '7 months ago', '13:07'],
  ['dunes', 'One night alone in the dunes', 'Sand & Stone', '455K views', '2 months ago', '22:49'],
  ['desert', 'Moonrise over the desert', 'Sand & Stone', '320K views', '3 weeks ago', '16:15'],
  ['bamboo', 'An hour in a bamboo forest', 'Quiet Acre', '4.2M views', '2 years ago', '1:02:14'],
  ['volcano', 'Sunrise at the edge of a volcano', 'Quiet Acre', '618K views', '4 months ago', '17:44'],
].map((v) => [v[0], v]));

// ui/widget/VideoCards.java createVideo()
const card = (k, { row = true, progress = 0 } = {}) => {
  const [scene, title, ch, views, age, len] = V[k];
  return `<div class="card" style="${row ? 'width:264px' : ''}"><div class="thumb" style="border-radius:${row ? 14 : 16}px">${photo(scene)}<div class="badge">${text(len, 12, '#fff', true)}</div>${progress ? `<div class="line" style="width:${progress}%"></div>` : ''}</div>
<div class="cap"><div class="grow">${text(title, row ? 14 : 15, C.TEXT, true, 2)}${text(`${ch} • ${views} • ${age}`, 13, C.SUB, false, 2, 'margin-top:3px')}</div><div class="btn" style="width:32px;height:32px;margin-top:-4px">${icon('more', 24, C.SUB)}</div></div></div>`;
};
// ui/widget/RowsView.java createRow()
const shelf = (title, cards) => `<div class="shelf">${text(title, 18, C.TEXT, true, 1, 'margin:0 20px 10px')}<div class="hlist">${cards.join('')}</div></div>`;
const chapter = (scene, title, at) => `<div class="card" style="width:264px"><div class="thumb" style="border-radius:14px">${photo(scene)}<div class="badge">${text(at, 12, '#fff', true)}</div></div><div class="cap"><div class="grow">${text(title, 14, C.TEXT, true, 2)}</div><div class="btn" style="width:32px;height:32px;margin-top:-4px">${icon('more', 24, C.SUB)}</div></div></div>`;

const statusBar = (h) => `<div class="status" style="height:${h}px"><span>10:24</span><span class="sys"><svg viewBox="0 0 24 24" width="16" height="16"><path fill="#fff" d="M12 20 1.500 7.200C4.400 4.700 8 3.300 12 3.300s7.600 1.400 10.500 3.900z"/></svg><svg viewBox="0 0 24 24" width="15" height="15"><path fill="#fff" d="M21 3v18H3z"/></svg><svg viewBox="0 0 24 24" width="16" height="16"><path fill="#fff" d="M8 5h2V3h4v2h2c.6 0 1 .4 1 1v14.500c0 .6-.4 1-1 1H8c-.6 0-1-.4-1-1V6c0-.6.4-1 1-1z"/></svg></span></div>`;
const screen = (w, h, bar, body, player) => `<div class="screen${player ? ' player' : ''}" style="width:${w}px;height:${h}px">${statusBar(bar)}<div class="body">${body}</div><div class="nav" style="width:${w > 600 ? 200 : 116}px"></div></div>`;

// ui/base/MiniPlayerBar.java
const mini = (k) => `<div class="mini"><div class="minicard"><div class="minivid">${photo(k)}</div><div class="grow" style="padding:0 4px 0 12px">${text(V[k][1], 14, C.TEXT, true, 2)}${text(V[k][2], 12, C.SUB, false, 1, 'margin-top:2px')}</div>${btn('pause', 44)}${btn('close', 44)}<div class="line" style="left:20px;right:20px;bottom:1px;height:2px;width:38%"></div></div></div>`;
// ui/browse/BrowseFragment.java
const browse = (rows) => `<div class="top">${text(T.app, 26, C.TEXT, true, 1, 'flex:1')}${btn('search', 44, { bg: C.CARD })}<div style="width:10px"></div>${btn('account', 44, { bg: C.CARD })}</div>
<div class="pills">${T.sections.map((s, i) => `<div class="pill ${i ? '' : 'on'}">${text(s, 14, i ? C.TEXT : C.BG, true)}</div>`).join('')}</div>${rows.join('')}`;

// ui/playback/PlayerOverlay.java
const overlay = (at, len, part) => `<div class="shade a"></div><div class="shade b"></div><div class="shade c"></div>
<div class="otop">${btn('down', 44, { color: '#fff' })}<div class="grow"></div>${['cast', 'cc', 'settings', 'more'].map((n) => btn(n, 44, { color: '#fff' })).join('')}</div>
<div class="ocenter">${btn('prev', 52, { color: '#fff' })}<div style="margin:0 36px">${btn('pause', 68, { color: '#fff', bg: '#00000059', pad: 16 })}</div>${btn('next', 52, { color: '#fff' })}</div>
<div class="obottom"><div class="otime">${text(`${at} / ${len}`, 13, '#fff', true, 1, 'flex:1')}${btn('fullscreen', 44, { color: '#fff' })}</div>
<div class="seek"><div style="width:100%;background:#ffffff40"></div><div style="width:${part + 14}%;background:#ffffff80"></div><div style="width:${part}%;background:${C.ACCENT}"></div><i style="left:${part}%;background:${C.ACCENT}"></i></div></div>`;
// ui/playback/InfoHeader.java
const PUBLISHED = { lake: 'Sep 14, 2026', valley: 'Dec 22, 2026' };
const info = (k, subs, likes, dislikes) => {
  const [, title, ch, views] = V[k];
  const chips = [['like', likes], ['dislike', dislikes], ['comment', T.comments], ['share', T.share], ['playlist_add', T.save], ['queue', T.queue], ['more', T.more]];
  return `<div class="info">${text(title, 18, C.TEXT, true, 3, 'margin:0 16px')}${text(`${ch} • ${views} • Published on ${PUBLISHED[k]}`, 13, C.SUB, false, 2, 'margin:4px 16px 0')}
<div class="chan">${avatar(ch, 40)}<div class="grow" style="margin-left:12px">${text(ch, 15, C.TEXT, true)}${text(subs, 12, C.SUB, false)}</div><div class="pill on">${text(T.subscribe, 14, C.BG, true)}</div></div>
<div class="chips">${chips.map(([n, s]) => `<div class="chip">${icon(n, 18)}${text(s, 14, C.TEXT, true, 1, 'margin-left:8px')}</div>`).join('')}</div></div>`;
};
// cast/CastSheet.java showScreens()
const castSheet = () => {
  const r = (ic, col, a, b, x) => `<div class="crow">${icon(ic, 24, col)}<div class="grow" style="margin:0 12px 0 16px">${text(a, 16, C.TEXT, true)}${text(b, 13, C.SUB, false, 2, 'margin-top:2px')}</div>${x ? btn('close', 40, { color: C.SUB }) : ''}</div>`;
  return `<div class="scrim"></div><div class="sheet"><div class="handle"></div><div class="shead">${text(T.castTitle, 19, C.TEXT, true, 1, 'flex:1;margin:0 8px')}${btn('close', 44)}</div>
<div style="padding:4px 16px"><div class="scard">${r('tv', C.ACCENT, 'Living room', T.castOnWifi, 1)}${r('tv', C.ACCENT, 'Bedroom', T.castNew)}${r('add', C.TEXT, T.castLink, T.castLinkSub)}</div>${text(T.castHint, 13, C.SUB, false, 6, 'margin:12px 6px 0')}</div></div>`;
};

const PW = 411, PH = 890, PB = 38;
const CH = { lake: [chapter('lake', 'The climb up', '0:00'), chapter('lake2', 'Down to the water', '6:48')], valley: [chapter('valley', 'Along the river', '0:00'), chapter('valley2', 'Up to the rim', '9:30')] };
const phonePlayer = (k, over, suggestions, extra = '') => screen(PW, PH, PB, `<div class="video" style="height:231px">${photo(k)}${over}</div>${info(k, CHANNELS[V[k][2]][1], '38K', '214')}${shelf(T.chapters, CH[k])}${shelf(T.suggestions, suggestions.map((s) => card(s)))}${extra}`, true);

window.SCREENS = {
  phoneHome: () => screen(PW, PH, PB, browse([shelf('Recommended', [card('waterfall'), card('road')]), shelf('Night skies', [card('aurora', { progress: 62 }), card('desert')]), shelf('On the coast', [card('beach'), card('cave')])]) + mini('lake')),
  phonePlayer: () => phonePlayer('valley', overlay('9:12', V.valley[5], 29), ['glen', 'canyon']),
  phonePlaying: () => phonePlayer('lake', '', ['cave', 'peak']),
  phoneSearch: () => screen(PW, PH, PB, `<div class="stop">${btn('back', 44)}<div class="field">${text('mountains', 16, C.TEXT, false, 1, 'flex:1;margin-left:18px')}${btn('close', 40)}</div><div style="width:8px"></div>${btn('mic', 44, { bg: C.CARD })}<div style="width:8px"></div>${btn('settings', 44, { bg: C.CARD })}</div><div class="grid">${card('peak', { row: false })}${card('mist', { row: false, progress: 62 })}${card('road', { row: false })}</div>`),
  phoneCast: () => phonePlayer('valley', '', ['glen'], castSheet()),
  tabletHome: () => screen(1280, 800, 28, browse([shelf('Recommended', ['waterfall', 'road', 'aurora', 'peak', 'canyon'].map((k) => card(k))), shelf('On the coast', ['beach', 'cave', 'wave', 'pier', 'coast'].map((k, i) => card(k, { progress: i === 1 ? 45 : 0 }))), shelf('Watch again', ['bamboo', 'mist', 'slot', 'volcano', 'dunes'].map((k) => card(k)))])),
  tabletPlayer: () => screen(1280, 800, 28, `<div class="wide"><div class="left" style="width:845px"><div class="video" style="height:475px">${photo('lake')}${overlay('4:41', V.lake[5], 25)}</div>${info('lake', CHANNELS['Ridge & Lantern'][1], '96K', '512')}</div>
<div class="side">${shelf(T.chapters, CH.lake)}${shelf(T.suggestions, [card('cave'), card('waterfall')])}${shelf('From Ridge & Lantern', [card('aurora'), card('peak')])}</div></div>`, true),
};
