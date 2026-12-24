#!/usr/bin/env python3
"""Tests de la détection du stockage par kairos-web.js (docs/spec/export-import.md R19, R20) : le script de la page est
chargé dans Node avec un faux navigateur, et `KairosWeb.storageState()` répond pour chaque cas."""
import json
import pathlib
import shutil
import subprocess
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "kmp" / "webApp" / "src" / "wasmJsMain" / "resources" / "kairos-web.js"

# Le faux navigateur : ce que kairos-web.js touche en se chargeant (fetch, document) et ce que storageState lit.
HARNESS = """
const vm = require("vm");
const fs = require("fs");
const [script, secure, storage] = process.argv.slice(1);
const calls = [];
const getDirectory = {
  ok: () => { calls.push("getDirectory"); return Promise.resolve({}); },
  refused: () => { calls.push("getDirectory"); return Promise.reject(new Error("Security error when calling GetDirectory")); },
}[storage];
const context = {
  window: { isSecureContext: secure === "secure", fetch() {} },
  document: { addEventListener() {} },
  navigator: storage === "none" ? {} : { storage: storage === "old" ? {} : { getDirectory } },
  location: { href: "http://localhost/" },
  URL, Promise, TypeError, Date, Blob: function () {},
};
vm.createContext(context);
vm.runInContext(fs.readFileSync(script, "utf8"), context);
context.KairosWeb.storageState().then((state) => console.log(JSON.stringify({ state, calls })));
"""


def storage_state(secure: str, storage: str) -> dict:
    out = subprocess.run(["node", "-e", HARNESS, str(SCRIPT), secure, storage], capture_output=True, text=True, timeout=60)
    if out.returncode != 0:
        raise AssertionError(out.stderr)
    return json.loads(out.stdout)


@unittest.skipUnless(shutil.which("node"), "Node absent")
class WebStorageTest(unittest.TestCase):
    def test_a_page_that_keeps_its_data(self):
        """export-import R19: sur une page sûre dont le stockage répond, la détection dit « ok » : aucun bandeau."""
        self.assertEqual("ok", storage_state("secure", "ok")["state"])

    def test_plain_http_outside_localhost(self):
        """export-import R19: hors contexte sécurisé, ou sans stockage privé, la page est « insecure », sans appel du
        stockage."""
        for secure, storage in (("plain", "ok"), ("plain", "none"), ("secure", "none"), ("secure", "old")):
            with self.subTest(secure=secure, storage=storage):
                self.assertEqual({"state": "insecure", "calls": []}, storage_state(secure, storage))

    def test_a_storage_that_the_browser_refuses(self):
        """export-import R20: la fonction existe, son appel est refusé (fenêtre de navigation privée de Firefox) : la page
        est « refused », et l'erreur du navigateur ne sort pas de la détection."""
        self.assertEqual({"state": "refused", "calls": ["getDirectory"]}, storage_state("secure", "refused"))


if __name__ == "__main__":
    unittest.main()
