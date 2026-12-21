// Essai de l'image dans un Chromium sans écran (docs/spec/container-image.md R2, R3, R4) :
//   node check-image.cjs http://localhost:8080/
// 1. l'application se charge (le bloc de chargement de index.html disparaît) ;
// 2. Kairos écrit ses données dans le navigateur (OPFS, kairos.json), et elles y sont encore après un rechargement ;
// 3. aucune requête ne part ailleurs que vers l'adresse du conteneur.
// Sort avec le code 1 et un message à la première vérification qui échoue.
const { chromium } = require("playwright");

const url = process.argv[2] || "http://localhost:8080/";
const origin = new URL(url).origin;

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

async function waitForData(page) {
  for (let i = 0; i < 60; i++) {
    const text = await dataFile(page);
    if (text) return text;
    await page.waitForTimeout(1000);
  }
  return null;
}

function fail(message) {
  console.error(`check-image: ${message}`);
  process.exit(1);
}

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ locale: "en-US", viewport: { width: 1200, height: 800 } });
  const elsewhere = [];
  page.on("request", (r) => {
    const u = new URL(r.url());
    if ((u.protocol === "http:" || u.protocol === "https:") && u.origin !== origin) elsewhere.push(r.url());
  });
  const errors = [];
  page.on("console", (m) => { if (/Saving in the browser failed|getDirectory/.test(m.text())) errors.push(m.text()); });

  await page.goto(url);
  await page.waitForSelector("#kairos-loading", { state: "detached", timeout: 90000 }).catch(() => fail("the application did not load"));
  const before = await waitForData(page);
  if (!before) fail("Kairos wrote no data in the browser (kairos.json)");
  const tasks = (JSON.parse(before).tasks || []).length;
  if (tasks === 0) fail("the data written in the browser holds no task");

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
  if ((JSON.parse(after).tasks || []).length < tasks) fail("tasks were lost after a reload");
  if (errors.length) fail(`storage error: ${errors[0]}`);
  if (elsewhere.length) fail(`requests left ${origin}: ${elsewhere.slice(0, 5).join(", ")}`);

  console.log(`check-image: ok (${tasks} tasks kept after a reload, no request outside ${origin})`);
  await browser.close();
})().catch((e) => fail(String(e)));
