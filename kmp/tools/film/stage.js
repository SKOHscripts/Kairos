// Une image du film de Kairos à un instant donné, dessinée sur un canevas (docs/spec/film.md § Design). Rien ici ne lit
// l'heure : la même seconde donne la même image, dans n'importe quel ordre. film.mjs charge ce fichier dans une page.
// Les écrans de l'application se mesurent en dp (leurs images portent `density` px par dp), les temps en secondes.
const W = 1920, H = 1080;
// L'océan et le miel du logo (docs/DESIGN_SYSTEM.md) ; le film n'a pas de thème : il va du clair du matin au bleu du soir.
const DEEP = "#1C2F59", OCEAN = "#2F6FED", LIGHT = "#EAF0FF", HONEY = "#FFCC85", LINE = "#F0A92E", SOFT = "#4A5878", PALE = "#C9D6F5", NOTE = "#93A6D3";
const LOGO = { r: 98, y: 328, gap: 36, angle: 80 * Math.PI / 180 };
let ctx, film, views, at, bar;

const clamp = (v, low = 0, high = 1) => Math.min(Math.max(v, low), high);
const mix = (a, b, k) => a + (b - a) * k;
const inOut = (v) => (v = clamp(v)) < .5 ? 4 * v ** 3 : 1 - (-2 * v + 2) ** 3 / 2;
const out = (v) => 1 - (1 - clamp(v)) ** 4;
const spring = (v) => v <= 0 ? 0 : 1 - Math.exp(-6.5 * v) * Math.cos(5.5 * v); // dépasse un peu, puis se pose

/** [script] : script.json ; [taken] : pour chaque vue, l'image (base64), la place de ses textes et son plan. */
async function prepare(script, taken, titles, density) {
  film = { ...script, titles, density };
  bar = 240 / script.music.beats;
  at = Object.fromEntries(script.parts.map((part) => [part.id, part.at * bar]));
  ctx = document.querySelector("canvas").getContext("2d");
  ctx.imageSmoothingQuality = "high";
  await Promise.all(["500 40px Inter", "550 40px Inter", "650 40px Inter", "750 60px Inter", "500 40px Roboto"].map((font) => document.fonts.load(font)));
  views = {};
  for (const [name, view] of Object.entries(taken)) {
    const image = new Image();
    image.src = `data:image/png;base64,${view.picture}`;
    await image.decode();
    views[name] = { ...view, image: await createImageBitmap(image) };
  }
  // Le cadran et le nom, centrés ensemble.
  ctx.font = "750 200px Inter";
  ctx.letterSpacing = "-4.4px";
  LOGO.x = W / 2 - (2 * LOGO.r + LOGO.gap + ctx.measureText("Kairos").width) / 2 + LOGO.r;
  ctx.letterSpacing = "0px";
}

const said = (id, n = 0) => film.parts.find((part) => part.id === id).say[n];

/** Une phrase, ligne par ligne ; ce qui est entre *astérisques* prend la couleur d'accent, d'une ligne à l'autre. */
function say(text, x, y, size, { colour = DEEP, accent = OCEAN, alpha = 1, weight = 750, align = "left", gap = 1.14 } = {}) {
  if (alpha <= 0) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  ctx.font = `${weight} ${size}px Inter`;
  ctx.letterSpacing = `${(-.022 * size).toFixed(2)}px`;
  ctx.textBaseline = "alphabetic";
  let marked = false;
  text.split("\n").forEach((line, i) => {
    const parts = line.split("*");
    let left = x - (align === "center" ? ctx.measureText(parts.join("")).width / 2 : 0);
    parts.forEach((part, n) => {
      if (n) marked = !marked;
      ctx.fillStyle = marked ? accent : colour;
      ctx.fillText(part, left, y + i * size * gap);
      left += ctx.measureText(part).width;
    });
  });
  ctx.restore();
}

/** Une phrase qui monte à sa place à [from] et s'efface à [to]. */
function line(t, from, to, text, x, y, size, look = {}) {
  if (t < from || t > to + .3) return;
  const k = out((t - from) / .55);
  say(text, x, y + 34 * (1 - k), size, { ...look, alpha: k * (1 - clamp((t - to) / .22)) });
}

function round(x, y, w, h, r) {
  ctx.beginPath();
  ctx.roundRect(x, y, w, h, r);
}

function shadow(blur, dy, colour) {
  ctx.shadowBlur = blur;
  ctx.shadowOffsetY = dy;
  ctx.shadowColor = colour;
}

function picture(view, sx, sy, sw, sh, x, y, w, h) {
  const d = film.density;
  ctx.drawImage(views[view].image, sx * d, sy * d, sw * d, sh * d, x, y, w, h);
}

/** Un morceau d'une vue (en dp) posé en x, y à [z] px par dp ; [lift] : son ombre ; [shown] : la hauteur montrée, en dp. */
function piece(view, box, x, y, z, { r = 16, alpha = 1, lift = 0, shown = box.h } = {}) {
  if (alpha <= 0) return;
  ctx.save();
  ctx.globalAlpha *= alpha;
  if (lift > 0) {
    shadow(60 * lift, 22 * lift, `rgba(16,28,60,${.34 * lift})`);
    ctx.fillStyle = "#fff";
    round(x + 1, y + 1, box.w * z - 2, shown * z - 2, r * z);
    ctx.fill();
    shadow(0, 0, "transparent");
  }
  round(x, y, box.w * z, shown * z, r * z);
  ctx.clip();
  picture(view, box.x, box.y, box.w, box.h, x, y, box.w * z, box.h * z);
  ctx.restore();
}

/** Un trait de miel sous un texte de l'écran. */
function underline(x, y, w, k) {
  if (k <= 0) return;
  ctx.fillStyle = LINE;
  round(x, y, Math.max(8, w * inOut(k)), 7, 3.5);
  ctx.fill();
}

/** Le cadran du logo, dont le secteur tourne avec les heures. */
function dial(x, y, r, angle, alpha) {
  ctx.save();
  ctx.globalAlpha *= alpha;
  ctx.translate(x, y);
  ctx.scale(r / 19.3, r / 19.3);
  const disc = (radius, colour) => {
    ctx.beginPath();
    ctx.arc(0, 0, radius, 0, 2 * Math.PI);
    ctx.fillStyle = colour;
    ctx.fill();
  };
  disc(18.5, "#FFEEDC");
  ctx.lineWidth = 1.6;
  ctx.strokeStyle = HONEY;
  ctx.stroke();
  ctx.beginPath();
  ctx.moveTo(0, 0);
  ctx.arc(0, 0, 16, -Math.PI / 2, -Math.PI / 2 + angle);
  ctx.closePath();
  ctx.fillStyle = "#C28417";
  ctx.fill();
  disc(2.6, "#2B251C");
  ctx.restore();
}

// --- Le téléphone, à droite, qui sort par le bas de l'image ------------------------------------------------------------
const PHONE = { x: 1068, y: 92, w: 412, z: 1.8 };

/** Montre [view] défilée de [scroll] dp ; rend la place, sur l'image, d'un point de la page (null : hors de l'image). */
function phone(view, scroll, slide, bezel, ground) {
  const { x, w, z } = PHONE, y = PHONE.y + (1 - slide) * (H - PHONE.y + 80), h = H - PHONE.y + 90;
  if (y > H) return null;
  ctx.save();
  shadow(90, 30, "rgba(16,28,60,.30)");
  ctx.fillStyle = bezel;
  round(x - 13, y - 13, w * z + 26, h, 66);
  ctx.fill();
  shadow(0, 0, "transparent");
  round(x, y, w * z, h, 54);
  ctx.clip();
  ctx.fillStyle = ground;
  ctx.fillRect(x, y, w * z, h);
  picture(view, 0, scroll, w, h / z, x, y, w * z, h);
  ctx.restore();
  return (px, py) => [x + px * z, y + (py - scroll) * z];
}

/** Une carte de la vue Jour, de bord à bord, d'après son premier et son dernier texte et ses marges. */
const card = (first, last, above, below) => ({ x: 16, y: first.y - above, w: 380, h: last.y + last.h + below - (first.y - above) });
const nowCard = (view) => card(views[view].places.top, views[view].places.end, 16.7, 16.4);

/** La carte « Maintenant » qui sort du téléphone, un peu plus grande ; rend sa place et sa taille. */
function lifted(view, where, k, up) {
  const box = nowCard(view), z = mix(PHONE.z, 2.06, k), [x, y] = where(box.x, box.y);
  const place = { x: x - box.w * (z - PHONE.z) * .7, y: y - up * k, z, box };
  piece(view, box, place.x, place.y, z, { lift: clamp(k) });
  return place;
}

// --- La journée : la frise, de 9 h à 18 h, à une minute par dp ----------------------------------------------------------
const DAY = { x: 1090, z: 1.86, top: 38, left: 16, w: 380, block: 80, blockWidth: 298 };
/** Le trait de 9 h d'une vue : au milieu du libellé « 9:00 », à un quart de dp près. */
const nine = (view) => views[view].places.hours.y + 7;
const minute = (m) => DAY.top + m * DAY.z;

function ribbon(slide) {
  const x = DAY.x + (1 - slide) * (W - DAY.x + 80);
  ctx.save();
  shadow(90, 0, "rgba(16,28,60,.20)");
  ctx.fillStyle = "#fff";
  ctx.fillRect(x, -100, DAY.w * DAY.z, H + 200);
  shadow(0, 0, "transparent");
  picture("empty", DAY.left, nine("empty") - 12, DAY.w, 564, x, minute(-12), DAY.w * DAY.z, 564 * DAY.z);
  ctx.restore();
  return x;
}

/** Le bloc que [view] montre à la minute [from] pendant [long] minutes, dessiné à la minute [to], coupé à [shown] minutes. */
function block(x, view, from, long, to, { shown = long, alpha = 1, dx = 0, lift = 0, glow = 0 } = {}) {
  const { z, left, block: start, blockWidth: w } = DAY, px = x + (start - left) * z + dx, py = minute(to);
  if (glow > 0) {
    ctx.save();
    ctx.globalAlpha = glow * alpha;
    ctx.strokeStyle = OCEAN;
    ctx.lineWidth = 5;
    round(px - 4, py - 4, w * z + 8, shown * z + 8, 8 * z + 4);
    ctx.stroke();
    ctx.restore();
  }
  piece(view, { x: start, y: nine(view) + from, w, h: long }, px, py, z, { r: Math.min(8, shown / 2), alpha, lift, shown });
}

// --- Les parties -------------------------------------------------------------------------------------------------------
function wall(t) {
  ctx.fillStyle = DEEP;
  ctx.fillRect(0, 0, W, H);
  const { titles } = film, pitch = 96, columns = 3;
  ctx.font = "500 38px Roboto";
  ctx.textBaseline = "middle";
  for (let c = 0; c < columns; c++) {
    const x = 90 + c * 620, move = t * (46 + 16 * ((c * 2) % 3)) + c * 37;
    for (let r = -1; r < 13; r++) {
      const n = Math.floor(move / pitch) + r, y = r * pitch - (move % pitch) + 60, near = clamp(1 - Math.abs(y - H / 2) / 620);
      ctx.globalAlpha = mix(.62, .30, inOut((t - .1) / .9)) * (.55 + .45 * near);
      ctx.strokeStyle = ctx.fillStyle = "#fff";
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.arc(x, y, 14, 0, 2 * Math.PI);
      ctx.stroke();
      ctx.fillText(titles[(((n * columns + c) % titles.length) + titles.length) % titles.length], x + 34, y);
    }
  }
  ctx.save(); // un calme au milieu, pour la phrase
  ctx.globalAlpha = inOut((t - .05) / .6);
  ctx.translate(W / 2, H / 2);
  ctx.scale(1, .42);
  const calm = ctx.createRadialGradient(0, 0, 250, 0, 0, 980);
  calm.addColorStop(0, "rgba(28,47,89,.97)");
  calm.addColorStop(.55, "rgba(28,47,89,.86)");
  calm.addColorStop(1, "rgba(28,47,89,0)");
  ctx.fillStyle = calm;
  ctx.fillRect(-W, -H * 2, W * 2, H * 4);
  ctx.restore();
  ctx.globalAlpha = 1;
  const second = .82 * bar, k = inOut((t - second + .1) / .5);
  say(said("wall"), W / 2, mix(H / 2 + 62, H / 2 - 50, k), mix(190, 150, k), { colour: "#fff", alpha: out((t - .12) / .4), align: "center" });
  line(t, second, at.now + 1, said("wall", 1), W / 2, H / 2 + 86, 92, { colour: "#fff", accent: HONEY, align: "center" });
}

/** Le jour se lève : un cercle clair s'ouvre depuis le cadran. */
function light(t) {
  const k = inOut((t - at.now + .28) / .62);
  ctx.fillStyle = LIGHT;
  if (k >= 1) return ctx.fillRect(0, 0, W, H);
  ctx.beginPath();
  ctx.arc(150, 120, 2250 * k, 0, 2 * Math.PI);
  ctx.fill();
}

function now(t) {
  const from = at.now, to = at.fits, leave = inOut((t - to + .35) / .6);
  const where = phone("typed", nowCard("typed").y - 22.3, out((t - from + .12) / .75) * (1 - leave), "#0F1A33", "#F2F2F7");
  if (where && t > from + .85 && leave < 1) {
    const { x, y, z, box } = lifted("typed", where, spring((t - from - .85) / .9), 26);
    if (leave <= 0) {
      views.typed.places.title.lines.forEach((r, i) => underline(x + (r.x - box.x) * z, y + (r.y + r.h - box.y) * z - 2, r.w * z, (t - from - 2 - .35 * i) / (i ? .3 : .5)));
    }
  }
  line(t, from + .1, to - .15, said("now"), 130, 420, 124);
  line(t, from + 1.5, to - .15, said("now", 1), 132, 520, 50, { weight: 550, colour: SOFT, gap: 1.35 });
}

function day(t) {
  const { fits, plan, learns, call, evening: to } = at, beat = bar / 4;
  const x = ribbon(out((t - fits + .2) / .7) * (1 - inOut((t - to + .35) / .6)));
  const grow = inOut((t - learns - .75) / .9), fall = spring((t - call - .75) / .8);
  const dim = inOut((t - plan) / .5) * (1 - inOut((t - call + .3) / .5));
  // Les réunions sont déjà là ; chaque tâche prend sa place, puis glisse d'un plan à l'autre : les trois sont ceux de l'application.
  const order = [...views.typed.tasks].sort((a, b) => a.from - b.from);
  order.forEach((typed, i) => {
    const come = (t - fits - .75 - i * beat * .72) / .75;
    if (come <= 0) return;
    const [learned, called] = ["learned", "call"].map((view) => views[view].tasks.find((it) => it.title === typed.title));
    const report = learned.long !== typed.long, moved = inOut((t - call - 1.35 - i * .17) / 1.25);
    const [view, task] = moved > .5 ? ["call", called] : grow > .02 ? ["learned", learned] : ["typed", typed];
    block(x, view, task.from, task.long, mix(mix(typed.from, learned.from, grow), called.from, moved), {
      shown: Math.min(mix(typed.long, learned.long, grow), task.long), dx: -240 * (1 - spring(come * 1.1)),
      alpha: clamp(come * 2.5) * (report ? 1 : 1 - .68 * dim), lift: moved > 0 && moved < 1 ? .5 * Math.sin(Math.PI * moved) : 0, glow: report ? dim : 0,
    });
  });
  if (t > call + .7) block(x, "call", 60, 60, 60 - 150 * (1 - fall), { alpha: clamp((t - call - .7) / .2), lift: 1 - clamp((t - call - 1.6) / .5) });

  line(t, fits + .1, plan - .15, said("fits"), 130, 420, 112);
  line(t, plan + .05, call - .15, said("plan"), 130, 268, 100);
  line(t, learns, call - .15, said("learns"), 130, 512, 100);
  estimate(t, learns, call);
  line(t, call + .05, to - .15, said("call"), 130, 300, 104);
  const come = (t - call - 3.9) / .8;
  if (come > 0 && t < to + .1) {
    const { day: title, fits: verdict } = views.call.places, box = card(title, verdict, 15, 12.7);
    const z = 1.96, y = 664 + 60 * (1 - spring(come)), leave = clamp((t - to + .15) / .22), [r] = verdict.lines;
    piece("call", box, 130, y, z, { alpha: clamp(come * 3) * (1 - leave), lift: .7 });
    if (!leave) underline(130 + (r.x - box.x) * z, 664 + (r.y + r.h - box.y) * z - 2, r.w * z, (come - 1) / .6);
  }
}

/** Ce que dit la fiche de la tâche : la durée du modèle et les trois tâches les plus proches. */
function estimate(t, from, to) {
  const come = (t - from - .5) / .8;
  if (come <= 0 || t >= to + .1) return;
  const { title, use, similar, third } = views.sheet.places, z = 1.96, x = 130, y = 676 + 60 * (1 - spring(come)), leave = clamp((t - to + .15) / .22);
  ctx.save();
  ctx.globalAlpha = clamp(come * 3) * (1 - leave);
  shadow(60, 20, "rgba(16,28,60,.22)");
  ctx.fillStyle = "#fff";
  round(x, y, 372 * z, 322, 30);
  ctx.fill();
  shadow(0, 0, "transparent");
  const strip = (top, bottom, down) => picture("sheet", 36, top, 340, bottom - top, x + 22, y + down, 340 * z, (bottom - top) * z);
  strip(title.y - 9, title.y + 29, 16);
  strip(use.y - 6.7, use.y + 29.3, 84);
  strip(similar.y - 2, third.y + third.h + 1, 160);
  ctx.restore();
  const [r] = use.lines;
  if (!leave) underline(x + 22 + (r.x - 36) * z, y + 84 + (r.y + r.h - use.y + 6.7) * z - 2, r.w * z, (t - from - 1.6) / .5);
}

function evening(t) {
  const from = at.evening, { yours, logo: to } = at, beat = bar / 4;
  ctx.save();
  ctx.globalAlpha = inOut((t - from + .3) / .7);
  ctx.fillStyle = DEEP;
  ctx.fillRect(0, 0, W, H);
  ctx.restore();
  // La page descend de « Done today: 7 » à la carte « Maintenant », qui sort du téléphone.
  const leave = inOut((t - yours + .4) / .6), scroll = (nowCard("evening").y - 92.7) * inOut((t - from - 1.75) / 1);
  const where = phone("evening", scroll, out((t - from + .05) / .9) * (1 - leave), "#0A1226", "#18181B");
  if (where) {
    const [r] = views.evening.places.done.lines;
    if (!scroll && !leave) underline(...where(r.x, r.y + r.h - 2), r.w * PHONE.z, (t - from - .95) / .4);
    if (t > from + 2.8) lifted("evening", where, spring((t - from - 2.8) / .9), 18);
  }
  line(t, from + .15, yours - .15, said("evening"), 130, 470, 150, { colour: "#fff" });
  line(t, from + 1.75, yours - .15, said("evening", 1), 134, 590, 78, { accent: HONEY });
  for (let i = 0; i < 3; i++) line(t, yours + .05 + i * beat, to - .3, said("yours", i), 130, 370 + i * 134, 122, { colour: "#fff" });
  line(t, yours + .05 + 3.2 * beat, to - .3, said("yours", 3), 134, 776, 50, { colour: PALE, accent: HONEY, weight: 550 });
}

function logo(t) {
  const come = (delay) => out((t - at.logo - delay) / .6), centre = { align: "center" };
  if (t < at.logo) return;
  say(said("logo"), LOGO.x + LOGO.r + LOGO.gap, 398, 200, { colour: "#fff", alpha: come(.25) });
  const below = (n, delay, y, size, look) => say(said("logo", n), W / 2, y + 24 * (1 - come(delay)), size, { ...centre, ...look, alpha: come(delay) });
  below(1, .7, 600, 82, { colour: "#fff" });
  below(2, 1.3, 704, 44, { colour: PALE, weight: 500 });
  below(3, 1.9, 812, 50, { colour: HONEY, weight: 650 });
  say(film.parts.at(-1).note, W / 2, 1000, 28, { ...centre, colour: NOTE, alpha: come(1.9), weight: 500 });
}

/** Petit dans un coin toute la journée, le cadran se remplit avec les heures ; le soir il grandit, puis devient le logo. */
function clock(t) {
  if (t <= at.now - .1) return;
  const big = inOut((t - at.yours + .35) / .9), end = inOut((t - at.logo + .4) / .8), small = out((t - at.now + .1) / .5);
  const filled = mix(.12, 2 * Math.PI - .0001, clamp((t - at.now) / (at.evening + 1.9 - at.now)));
  const place = (corner, large, last) => mix(mix(corner, large, big), last, end);
  dial(place(166, 1395, LOGO.x), place(120, 540, LOGO.y), place(38, 330, LOGO.r) * mix(.6, 1, small), mix(filled, LOGO.angle, inOut((t - at.yours - .7) / 1.5)), small);
  if (t > at.now && big < 1) say("Kairos", 222, 134, 42, { colour: t > at.evening ? "#fff" : DEEP, alpha: small * (1 - clamp(big * 4)) });
}

/** Le signe d'un lecteur, sur l'image qui mène au film depuis une page qui ne peut pas le montrer. */
function player() {
  const x = 930, y = 540;
  ctx.save();
  shadow(50, 14, "rgba(16,28,60,.35)");
  ctx.beginPath();
  ctx.arc(x, y, 92, 0, 2 * Math.PI);
  ctx.fillStyle = OCEAN;
  ctx.fill();
  shadow(0, 0, "transparent");
  ctx.beginPath();
  ctx.moveTo(x - 26, y - 42);
  ctx.lineTo(x + 46, y);
  ctx.lineTo(x - 26, y + 42);
  ctx.closePath();
  ctx.lineJoin = "round";
  ctx.lineWidth = 10;
  ctx.fillStyle = ctx.strokeStyle = "#fff";
  ctx.fill();
  ctx.stroke();
  ctx.restore();
}

/** L'image d'en-tête du Microsoft Store (R11), qui refuse le texte et les écrans : des tâches en désordre, le cadran, un ordre. */
function hero() {
  const light = ctx.createRadialGradient(W / 2, 430, 120, W / 2, 430, 1100);
  light.addColorStop(0, "#35549B");
  light.addColorStop(1, DEEP);
  ctx.fillStyle = light;
  ctx.fillRect(0, 0, W, H);
  const pill = (x, y, w, angle, colour, alpha) => {
    ctx.save();
    ctx.translate(x, y);
    ctx.rotate(angle);
    ctx.globalAlpha = alpha;
    ctx.fillStyle = colour;
    round(-w / 2, -29, w, 58, 16);
    ctx.fill();
    ctx.globalAlpha = 1;
    ctx.strokeStyle = colour === LIGHT ? OCEAN : "#fff";
    ctx.lineWidth = 5;
    ctx.beginPath();
    ctx.arc(-w / 2 + 34, 0, 12, 0, 2 * Math.PI);
    ctx.stroke();
    ctx.restore();
  };
  const loose = [[150, 180, 250, -.32], [420, 130, 210, .24], [270, 330, 280, .15], [560, 285, 190, -.42], [110, 470, 220, .38], [400, 500, 260, -.18], [205, 640, 270, -.1], [530, 660, 220, .3]];
  loose.forEach(([x, y, w, angle], i) => pill(x, y, w, angle, "#8FA6DC", .34 + .05 * (i % 4)));
  [330, 250, 390, 210, 350, 280, 230].forEach((w, i) => pill(1330 + w / 2, 172 + i * 86, w, 0, i ? LIGHT : HONEY, 1 - .07 * i));
  dial(W / 2, 430, 270, LOGO.angle, 1);
}

function draw(t) {
  ctx.setTransform(1, 0, 0, 1, 0, 0);
  ctx.globalAlpha = 1;
  if (t < at.now + .4) wall(t);
  if (t > at.now - .28 && t < at.evening + .5) light(t);
  if (t > at.now - .15 && t < at.fits + .4) now(t);
  if (t > at.fits - .25 && t < at.evening + .4) day(t);
  if (t > at.evening - .3) evening(t);
  logo(t);
  clock(t);
}

/** L'image à [t] secondes, en JPEG, ou en PNG sans [quality] (base64) ; [over] : ce qui se dessine en plus, ou à la place. */
function frame(t, quality, over) {
  draw(t);
  over?.();
  return document.querySelector("canvas").toDataURL(quality ? "image/jpeg" : "image/png", quality).split(",")[1];
}
