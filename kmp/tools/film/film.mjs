// Fabrique le film de Kairos (docs/spec/film.md) : les écrans de l'application, les phrases et les temps de script.json.
//
//   node kmp/tools/film/film.mjs                      # écrit site/film.mp4, site/film.jpg et site/film-play.jpg
//   node kmp/tools/film/film.mjs --store <dossier>    # et, dans ce dossier, les trois fichiers du Microsoft Store
//
// Trois étapes : FilmUiTest dessine les écrans de l'application sur une journée inventée et relève la place des textes ;
// stage.js en tire chaque image du film, sur tous les cœurs ; ffmpeg joint les images et la musique.
// Sort avec le code 1 quand le film ne peut pas être fait (l'ancien reste alors en place), 2 sans navigateur ou sur un
// mauvais appel.
// Il faut un JDK 21, Playwright avec un Chromium (NODE_PATH vers son dossier, s'il est installé ailleurs), ffmpeg et le
// sous-module wip.
import { spawn } from "node:child_process";
import { createHash } from "node:crypto";
import { copyFileSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, statSync, writeFileSync } from "node:fs";
import { createRequire } from "node:module";
import { cpus, tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";

const HERE = fileURLToPath(new URL(".", import.meta.url)), ROOT = join(HERE, "../../..");
const MUSIC = join(HERE, "morning-coffee.mp3"), SITE = join(ROOT, "site");
const FONTS = { Inter: "wip/tools/suite/fonts/Inter-Variable.woff2", Roboto: "kmp/ui/src/commonMain/composeResources/font/roboto_medium.ttf" };
const VIEWS = ["empty", "typed", "learned", "call", "sheet", "evening"];
const FPS = 30, WIDTH = 1920, HEIGHT = 1080, DENSITY = 3; // DENSITY : celle de FilmUiTest quand il écrit les images
const HEAVIEST = 9e6, HEAVIEST_PICTURE = 2e5; // octets (R1, R8)
const WEB = ["-crf", "20", "-preset", "medium", "-b:a", "160k"];
// Ce que le Store demande (R11) : deux images B, des groupes fermés d'une demi-seconde, et un son plus lourd.
const STORE = ["-crf", "12", "-preset", "medium", "-bf", "2", "-g", `${FPS / 2}`, "-keyint_min", `${FPS / 2}`, "-flags", "+cgop", "-sc_threshold", "0", "-b:a", "384k"];
const FADE = 2.6, JOIN = .02; // secondes : la fin de la musique, et le fondu là où elle est coupée

const [option, store] = process.argv.slice(2);
if (process.argv.length > 2 && (option !== "--store" || !store || process.argv.length > 4)) {
  console.error("film : node kmp/tools/film/film.mjs [--store <dossier>]");
  process.exit(2);
}
const script = JSON.parse(readFileSync(join(HERE, "script.json"), "utf8")), bar = 240 / script.music.beats, seconds = script.end * bar;
const started = Date.now(), folder = mkdtempSync(join(tmpdir(), "kairos-film-"));
let browser;

try {
  await ready();
  browser = await launch();
  await run(join(ROOT, "kmp/gradlew"), ["-q", ":desktopApp:jvmTest", "--tests", "*FilmUiTest*", "--rerun"], { cwd: join(ROOT, "kmp"), env: { ...process.env, FILM_OUT: folder } });
  await draw();
  await Promise.all([encode("film.mp4", WEB), store && encode("trailer.mp4", STORE)]);
  publish();
} catch (error) {
  console.error(`film : ${error.message}`);
  process.exitCode = error.status ?? 1;
} finally {
  await browser?.close();
  rmSync(folder, { recursive: true, force: true });
}

/** Ce qu'il faut avant de commencer : la musique que décrit MUSIC.md (R7), les polices et ffmpeg. */
async function ready() {
  const written = /`([0-9a-f]{64})`/.exec(readFileSync(join(HERE, "MUSIC.md"), "utf8"))[1];
  if (!existsSync(MUSIC)) throw new Error(`${MUSIC} est absent`);
  if (createHash("sha256").update(readFileSync(MUSIC)).digest("hex") !== written) throw new Error(`${MUSIC} n'est pas le fichier de MUSIC.md`);
  for (const font of Object.values(FONTS)) if (!existsSync(join(ROOT, font))) throw new Error(`${font} est absent (git submodule update --init)`);
  await run("ffmpeg", ["-version"], { stdio: "ignore" });
}

async function launch() {
  const require = createRequire(import.meta.url);
  let last;
  for (const name of ["playwright", "playwright-core"]) {
    try {
      return await require(name).chromium.launch();
    } catch (error) {
      last ??= error;
    }
  }
  throw Object.assign(new Error(`aucun navigateur : ${last.message.split("\n")[0]}`), { status: 2 });
}

function run(command, args, options = {}) {
  return new Promise((done, fail) => {
    const program = spawn(command, args, { stdio: ["ignore", "inherit", "inherit"], ...options });
    program.on("error", () => fail(new Error(`${command} n'est pas installé`)));
    program.on("exit", (code) => code ? fail(new Error(`${command} a fini avec le code ${code}`)) : done());
  });
}

/** Dessine chaque image du film et les deux images fixes ; chaque cœur prend sa part. */
async function draw() {
  const base64 = (path) => readFileSync(path).toString("base64"), json = (name) => JSON.parse(readFileSync(join(folder, name), "utf8"));
  const views = Object.fromEntries(VIEWS.map((name) => [name, { ...json(`${name}.json`), picture: base64(join(folder, `${name}.png`)) }]));
  const faces = Object.entries(FONTS).map(([name, path]) => `@font-face { font-family: ${name}; src: url(data:font/ttf;base64,${base64(join(ROOT, path))}); font-weight: 100 900; }`);
  const html = `<!DOCTYPE html><style>${faces.join("\n")}</style><canvas width="${WIDTH}" height="${HEIGHT}"></canvas>`;
  const stage = readFileSync(join(HERE, "stage.js"), "utf8"), titles = scattered(json("tasks.json").open);
  const count = Math.round(seconds * FPS), workers = cpus().length;
  const save = (name, data) => writeFileSync(join(folder, name), Buffer.from(data, "base64"));
  await Promise.all(Array.from({ length: workers }, async (_, worker) => {
    const page = await (await browser.newContext()).newPage();
    await page.setContent(html);
    await page.addScriptTag({ content: stage });
    await page.evaluate((all) => prepare(...all), [script, views, titles, DENSITY]);
    for (let n = worker; n < count; n += workers) save(`${String(n).padStart(5, "0")}.jpg`, await page.evaluate((t) => frame(t, .94), n / FPS));
    if (worker > 0) return;
    save("film.jpg", await page.evaluate((t) => frame(t, .8), script.poster));
    save("film-play.jpg", await page.evaluate((t) => frame(t, .8, player), script.poster));
    save("trailer.png", await page.evaluate((t) => frame(t), script.poster));
    save("hero.png", await page.evaluate((t) => frame(t, null, hero), script.poster));
  }));
}

/** Les titres du début : les sept tâches du jour (les premières), une toutes les six parmi les autres. */
function scattered(open) {
  const day = open.slice(0, 7);
  return open.slice(7).flatMap((title, i) => i % 6 === 2 && day.length ? [title, day.shift()] : [title]);
}

/** La musique : de la mesure `from` à la première de `cut`, puis à partir de la seconde, jointes en un fondu très court. */
function encode(name, look) {
  const { first, from, cut: [until, again] } = script.music, time = (n) => first + n * bar;
  const sound = [
    "[1:a]asplit[a][b]", `[a]atrim=${time(from)}:${time(until) + JOIN / 2},asetpts=PTS-STARTPTS[before]`,
    `[b]atrim=${time(again) - JOIN / 2}:${time(again) + seconds},asetpts=PTS-STARTPTS[after]`,
    `[before][after]acrossfade=d=${JOIN},volume=-3dB,afade=in:d=0.08,afade=out:st=${seconds - FADE}:d=${FADE}[sound]`,
  ];
  return run("ffmpeg", ["-y", "-v", "error", "-framerate", `${FPS}`, "-i", join(folder, "%05d.jpg"), "-i", MUSIC,
    "-filter_complex", ["[0:v]scale=in_color_matrix=bt601:in_range=full:out_color_matrix=bt709:out_range=tv,format=yuv420p[image]", ...sound].join(";"),
    "-map", "[image]", "-map", "[sound]", "-t", `${seconds}`,
    "-c:v", "libx264", "-profile:v", "high", "-c:a", "aac", ...look,
    "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709",
    // Ni la date ni les étiquettes de la musique, et l'index d'abord : le film commence avant d'être chargé (R1).
    "-map_metadata", "-1", "-movflags", "+faststart", join(folder, name)]);
}

/** Met le film et ses images à la place des anciens, s'ils ne sont pas trop lourds, et ceux du Store dans leur dossier. */
function publish() {
  const names = { "film.mp4": HEAVIEST, "film.jpg": HEAVIEST_PICTURE, "film-play.jpg": HEAVIEST_PICTURE }, weight = (name) => statSync(join(folder, name)).size;
  for (const [name, most] of Object.entries(names)) if (weight(name) > most) throw new Error(`${name} pèse ${weight(name)} octets, plus que ${most}`);
  for (const name of Object.keys(names)) copyFileSync(join(folder, name), join(SITE, name));
  if (store) {
    mkdirSync(store, { recursive: true });
    for (const name of ["trailer.mp4", "trailer.png", "hero.png"]) copyFileSync(join(folder, name), join(store, name));
  }
  console.log(`film : ${seconds.toFixed(1)} s, ${(weight("film.mp4") / 1e6).toFixed(1)} Mo, fait en ${((Date.now() - started) / 1000).toFixed(0)} s : ${join(SITE, "film.mp4")}`);
}
