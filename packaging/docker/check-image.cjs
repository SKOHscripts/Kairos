// Essai de l'image dans un Chromium sans écran (docs/spec/container-image.md R2, R3, R4 ; docs/spec/web-fonts.md R2,
// R3, R4 ; docs/spec/export-import.md R19, R20) :
//   node check-image.cjs http://localhost:8080/
// 1. l'application se charge (le bloc de chargement de index.html disparaît) ;
// 2. Kairos écrit ses données dans le navigateur (OPFS, kairos.json), et elles y sont encore après un rechargement ;
// 3. un titre de tâche fait des symboles embarqués ne fait demander aucune police ; avec un émoji et du chinois, Compose
//    demande des polices à Google, et la page les refuse avant qu'elles partent ;
// 4. aucune requête ne part ailleurs que vers l'adresse du conteneur ;
// 5. la même page sous un autre nom que localhost (HTTP simple), puis avec un stockage que le navigateur refuse (fenêtre
//    de navigation privée) : Kairos le détecte et n'essaie pas d'écrire ses données.
// Sort avec le code 1 et un message à la première vérification qui échoue.
const { chromium } = require("playwright");

const url = process.argv[2] || "http://localhost:8080/";
const origin = new URL(url).origin;
// Un nom qui n'est pas localhost, résolu vers la même machine : une page en HTTP simple, hors contexte sécurisé.
const PLAIN_HOST = "kairos.test";
const FONT_HOSTS = ["fonts.gstatic.com", "fonts.googleapis.com"];
// Dans les polices embarquées (make_web_fonts.py), puis hors d'elles : un émoji et du chinois.
const BUNDLED = "→ ▷ ⚠ ↪";
const MISSING = " 🎉 中文";

// Posé avant les scripts de la page. `window.fetch` : kairos-web.js y installe sa garde par affectation ; on l'enveloppe à
// ce moment, pour voir tout ce que l'application demande, y compris ce que la garde refuse. `KairosWeb.opfsWrite` : les
// fichiers que Kairos essaie d'écrire dans le navigateur.
function record() {
  window.__kairosAsked = [];
  window.__kairosWrites = [];
  let current = window.fetch;
  Object.defineProperty(window, "fetch", {
    configurable: true,
    get: () => current,
    set: (guard) => {
      current = function (input, init) {
        try {
          window.__kairosAsked.push(String(typeof input === "string" ? input : (input && input.url) || input));
        } catch (e) {
          // Une adresse illisible : la garde la traitera.
        }
        return guard.call(this, input, init);
      };
    },
  });
  let web;
  Object.defineProperty(globalThis, "KairosWeb", {
    configurable: true,
    get: () => web,
    set: (value) => {
      web = value;
      const write = value.opfsWrite;
      value.opfsWrite = function (name) {
        window.__kairosWrites.push(name);
        return write.apply(this, arguments);
      };
    },
  });
}

// Une fenêtre de navigation privée de Firefox : la fonction existe, son appel est refusé.
function refuseStorage() {
  navigator.storage.getDirectory = () => Promise.reject(new DOMException("Security error when calling GetDirectory", "SecurityError"));
}

async function dataFile(page) {
  return page.evaluate(async () => {
    try {
      const root = await navigator.storage.getDirectory();
      const file = await (await root.getFileHandle("kairos.json")).getFile();
      return await file.text();
    } catch (e) {
      return null;
    }
  });
}

async function waitFor(page, read, seconds) {
  for (let i = 0; i < seconds; i++) {
    const value = await read();
    if (value) return value;
    await page.waitForTimeout(1000);
  }
  return null;
}

function fail(message) {
  console.error(`check-image: ${message}`);
  process.exit(1);
}

// `watch` reçoit la page avant qu'elle ne charge quoi que ce soit : les requêtes du démarrage comptent aussi.
async function open(browser, address, init, watch) {
  const page = await browser.newPage({ locale: "en-US", viewport: { width: 1200, height: 800 } });
  await page.addInitScript(record);
  if (init) await page.addInitScript(init);
  if (watch) watch(page);
  await page.goto(address);
  await page.waitForSelector("#kairos-loading", { state: "detached", timeout: 90000 }).catch(() => fail(`the application did not load at ${address}`));
  return page;
}

// Compose dessine dans un canevas ; ses textes et ses champs sont aussi dans la page (arbre d'accessibilité), d'où l'on
// tire leur place pour y cliquer.
async function click(page, locator, what) {
  await locator.first().waitFor({ state: "attached", timeout: 30000 }).catch(() => fail(`${what} is not on the page`));
  const box = await locator.first().boundingBox();
  if (!box) fail(`${what} has no place on the page`);
  await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
}

const fontsAsked = (page) => page.evaluate((hosts) => window.__kairosAsked.filter((u) => {
  try {
    return hosts.includes(new URL(u, location.href).hostname);
  } catch (e) {
    return false;
  }
}), FONT_HOSTS);

// Polices (web-fonts.md R2, R3) : la fiche de la première tâche, ouverte depuis l'accueil de la première visite.
async function checkFonts(page) {
  await click(page, page.getByText("Create my first task", { exact: true }), "the button “Create my first task”");
  await click(page, page.locator("#edit-field-TITLE"), "the title field of the first task");
  await page.keyboard.type("Check ");
  await page.keyboard.insertText(BUNDLED);
  await page.waitForTimeout(4000);
  const early = await fontsAsked(page);
  if (early.length) fail(`a bundled symbol (${BUNDLED}) made the page ask for a font: ${early[0]}`);
  await page.keyboard.insertText(MISSING);
  const asked = await waitFor(page, async () => { const a = await fontsAsked(page); return a.length ? a : null; }, 30);
  // Sans cette demande, la garde de kairos-web.js n'est plus ce qui retient les polices : à relire avec cette version de
  // Compose (web-fonts.md R3), puis cet essai avec elle.
  if (!asked) fail("Compose asked for no font after an emoji was typed: read the guard of kairos-web.js again (web-fonts.md R3)");
  await click(page, page.getByText("Save", { exact: true }), "the button “Save”");
  const title = `Check ${BUNDLED}${MISSING}`;
  const saved = await waitFor(page, async () => { const text = await dataFile(page); return text && JSON.parse(text).tasks.some((t) => t.title === title); }, 30);
  if (!saved) fail("the task typed in the page was not saved");
  return asked.length;
}

// Page où le navigateur ne garde rien (export-import.md R19, R20) : `state` attendu de la détection ; null si cette
// version de Kairos n'a pas encore la détection à trois réponses (avant la 4.11.0).
async function checkNothingKept(browser, address, init, state) {
  const page = await open(browser, address, init);
  const found = await page.evaluate(() => (typeof KairosWeb.storageState === "function" ? KairosWeb.storageState() : null));
  if (found !== null) {
    if (found !== state) fail(`at ${address}, the storage is “${found}”, expected “${state}”`);
    await page.waitForTimeout(5000);
    const writes = await page.evaluate(() => window.__kairosWrites);
    if (writes.includes("kairos.json")) fail(`at ${address}, Kairos tried to save its data although the browser keeps nothing`);
  }
  await page.close();
  return found;
}

(async () => {
  const browser = await chromium.launch({ args: [`--host-resolver-rules=MAP ${PLAIN_HOST} 127.0.0.1`] });
  const elsewhere = [];
  const errors = [];
  const page = await open(browser, url, null, (p) => {
    p.on("request", (r) => {
      const u = new URL(r.url());
      if ((u.protocol === "http:" || u.protocol === "https:") && u.origin !== origin) elsewhere.push(r.url());
    });
    p.on("console", (m) => { if (/Saving in the browser failed|getDirectory/.test(m.text())) errors.push(m.text()); });
  });

  const before = await waitFor(page, () => dataFile(page), 60);
  if (!before) fail("Kairos wrote no data in the browser (kairos.json)");
  const tasks = (JSON.parse(before).tasks || []).length;
  if (tasks === 0) fail("the data written in the browser holds no task");
  if ((await page.evaluate(() => window.__kairosWrites)).indexOf("kairos.json") < 0) fail("the check did not see Kairos write its data: it no longer watches the right function");

  const refused = await checkFonts(page);

  // Un fichier témoin, en plus de celui de Kairos : il doit survivre au rechargement.
  await page.evaluate(async () => {
    const root = await navigator.storage.getDirectory();
    const w = await (await root.getFileHandle("check-image.txt", { create: true })).createWritable();
    await w.write("kept");
    await w.close();
  });
  await page.reload();
  await page.waitForSelector("#kairos-loading", { state: "detached", timeout: 90000 }).catch(() => fail("the application did not load after a reload"));
  await page.waitForTimeout(3000);
  const after = await dataFile(page);
  const kept = await page.evaluate(async () => {
    try {
      const root = await navigator.storage.getDirectory();
      return await (await (await root.getFileHandle("check-image.txt")).getFile()).text();
    } catch (e) {
      return null;
    }
  });
  if (!after || kept !== "kept") fail("the data in the browser did not survive a reload");
  const keptTasks = (JSON.parse(after).tasks || []).length;
  if (keptTasks <= tasks) fail("tasks were lost after a reload");
  if (errors.length) fail(`storage error: ${errors[0]}`);
  if (elsewhere.length) fail(`requests left ${origin}: ${elsewhere.slice(0, 5).join(", ")}`);
  await page.close();

  const plain = new URL(url);
  plain.hostname = PLAIN_HOST;
  const states = [
    await checkNothingKept(browser, plain.href, null, "insecure"),
    await checkNothingKept(browser, url, refuseStorage, "refused"),
  ];
  const storage = states.includes(null) ? "storage detection not in this version" : "a page that keeps nothing is detected";

  console.log(`check-image: ok (${keptTasks} tasks kept after a reload, ${refused} font requests refused, no request outside ${origin}, ${storage})`);
  await browser.close();
})().catch((e) => fail(String(e)));
