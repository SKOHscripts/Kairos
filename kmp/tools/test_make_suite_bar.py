"""Tests de la barre de la suite et de l'index de recherche du site (make_suite_bar.py, docs/spec/publication.md
§ Barre de la suite et recherche) : python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import contextlib
import html
import io
import json
import pathlib
import re
import shutil
import subprocess
import tempfile
import unittest

import make_roadmap_page as rp
import make_science_pages
import make_site_pages as sp
import make_suite_bar as sb
from test_make_roadmap_page import DATA

try:  # le générateur du site des spécifications et ses dépendances (wip/tools/requirements-site.txt)
    import make_site
except ImportError:
    make_site = None

NODE = shutil.which("node")
needs_docs = unittest.skipUnless(make_site, "dépendances du site des spécifications absentes "
                                            "(pip install --require-hashes -r wip/tools/requirements-site.txt)")
FOREIGN = re.compile(r'<(?:script|link|img|iframe|source)\b[^>]*\b(?:src|href)="(?:https?:)?//|url\(["\']?(?:https?:)?//')


def assembled(tmp):
    """Le site comme pages.yml l'assemble, sans Gradle ni réseau : site/, une application web factice, les pages
    « Habitudes » et « Pomodoro », les pages utilisateur, une feuille de route d'exemple, le gabarit de la carte et, si
    ses dépendances sont là, le site des spécifications sous docs/."""
    out = pathlib.Path(tmp, "site")
    shutil.copytree(sb.ROOT / "site", out)
    (out / "preview").mkdir()
    (out / "preview" / "index.html").write_text("<!doctype html><html lang=\"en\"><body></body></html>")
    with contextlib.redirect_stdout(io.StringIO()):
        make_science_pages.main([str(out)])
    pages = {**sp.build(out), **rp.build(out, DATA)}
    pages["code/index.html"] = (sb.ROOT / "kmp" / "tools" / "code-map.html").read_text(encoding="utf-8")
    for name, text in pages.items():
        (out / name).parent.mkdir(parents=True, exist_ok=True)
        (out / name).write_text(text, encoding="utf-8")
    if make_site:
        for name, data in make_site.build(sb.ROOT, "0" * 40, "2026-12-18")[0].items():
            (out / "docs" / name).parent.mkdir(parents=True, exist_ok=True)
            (out / "docs" / name).write_bytes(data)
    return out


def run(out):
    with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()) as err:
        code = sb.main(["make_suite_bar.py", str(out)])
    return code, err.getvalue()


class SuiteBarTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        cls.out = assembled(cls.tmp.name)
        cls.code, cls.err = run(cls.out)

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def test_every_page_carries_the_bar(self):
        """Chaque page, écrite à la main ou générée, porte la barre une fois en tête de <body>, son en-tête avant la
        feuille de style du site et la racine qui lui revient ; l'application web reste intacte ; les fichiers de la
        barre sont ceux du wip épinglé."""
        self.assertEqual(0, self.code, self.err)
        pages = [p for p in sorted(self.out.rglob("*.html")) if p.relative_to(self.out).parts[0] not in sb.APP + (sb.DOCS,)]
        names = {p.relative_to(self.out).as_posix() for p in pages}
        for expected in ("index.html", "de/index.html", "histoire/index.html", "en/story/index.html",
                         "en/privacy/index.html", "fonctionnalites/index.html", "en/roadmap/index.html",
                         "habitudes/index.html", "it/pomodoro/index.html", "code/index.html"):
            self.assertIn(expected, names)
        for page in pages:
            name = page.relative_to(self.out).as_posix()
            text = page.read_text(encoding="utf-8")
            root = "../" * name.count("/") or "./"
            self.assertEqual(1, text.count('class="suite-bar"'), name)
            self.assertRegex(text, r"<body[^>]*>\n<div class=\"suite-bar\" data-site=\"Kairos\" "
                                   rf"data-root=\"{re.escape(root)}\"", name)
            self.assertLess(text.index(f'href="{root}suite/suite.css"'),
                            re.search(r'<link rel="stylesheet" href="[^"]*style\.css"|<style', text).start(), name)
            lang = re.search(r'<html lang="([^"]+)"', text).group(1)
            texts = sb.suite_bar.TEXT  # ceux du wip épinglé : la langue de la page, sinon l'anglais
            self.assertIn(texts.get(lang, texts["en"])["search"], text, name)
        self.assertNotIn("suite-bar", (self.out / "preview" / "index.html").read_text())
        for name, text in sb.suite_bar.files().items():
            self.assertEqual(text, (self.out / name).read_text(encoding="utf-8"), name)
        for name, data in sb.suite_bar.fonts().items():
            self.assertEqual(data, (self.out / name).read_bytes(), name)

    @needs_docs
    def test_docs_pages_carry_the_generator_bar(self):
        """Les pages du site des spécifications portent la barre du générateur (clé `site` de docs-site.json), une fois,
        de Kairos, et l'étape n'y touche pas."""
        built = make_site.build(sb.ROOT, "0" * 40, "2026-12-18")[0]
        pages = sorted((self.out / sb.DOCS).rglob("*.html"))
        self.assertGreater(len(pages), 70)
        for page in pages:
            name = page.relative_to(self.out / sb.DOCS).as_posix()
            text = page.read_text(encoding="utf-8")
            self.assertEqual(1, text.count('class="suite-bar"'), name)
            self.assertIn('<div class="suite-bar" data-site="Kairos"', text, name)
            self.assertEqual(built[name].decode("utf-8"), text, name)

    def test_nothing_from_another_origin(self):
        """Aucune page du site (pages du site des spécifications comprises) ne charge un script, une feuille de style,
        une image ou une police d'un autre site."""
        for page in sorted(self.out.rglob("*.html")):
            if page.relative_to(self.out).parts[0] in sb.APP:
                continue
            self.assertIsNone(FOREIGN.search(page.read_text(encoding="utf-8")), page.relative_to(self.out))
        for css in sorted(self.out.rglob("*.css")):
            self.assertIsNone(FOREIGN.search(css.read_text(encoding="utf-8")), css.relative_to(self.out))

    @needs_docs
    def test_docs_index(self):
        """L'index de la racine ne porte que les pages utilisateur ; celui de docs/ est celui du générateur, sans
        langue, que l'étape ne réécrit pas, moins de 1,5 Mo (le générateur coupe les textes) ; chaque adresse mène à une
        page et une ancre du site des spécifications."""
        root = json.loads((self.out / "search-index.json").read_text(encoding="utf-8"))
        self.assertFalse([e["u"] for e in root if e["u"].startswith("docs/")])
        raw = (self.out / sb.DOCS / "search-index.json").read_text(encoding="utf-8")
        self.assertLess(len(raw.encode()), 1_500_000)
        docs = json.loads(raw)
        built = json.loads(make_site.build(sb.ROOT, "0" * 40, "2026-12-18")[0]["search-index.json"])
        self.assertEqual(built, docs)
        for e in docs:
            self.assertNotIn("l", e)
            self.assertNotRegex(e["u"], r"^([a-z][a-z0-9+.-]*:|/|\.\.)", e)
            path, _, anchor = e["u"].partition("#")
            page = (self.out / sb.DOCS / path / "index.html").read_text(encoding="utf-8")
            if anchor:
                self.assertIn(f'id="{html.escape(anchor)}"', page, e)
        self.assertTrue(any(e["u"].startswith("spec/publication/") for e in docs))

    def test_page_without_the_bar_fails(self):
        """Une page qui ne peut pas recevoir la barre (sans <body>, sans feuille de style, sans langue), ou une page de
        docs/ sans exactement une barre de Kairos, fait échouer l'étape, qui n'écrit rien."""
        for page in ('<html lang="fr"><head><link rel="stylesheet" href="style.css"></head></html>',
                     '<html lang="fr"><head></head><body></body></html>',
                     '<html><head><link rel="stylesheet" href="style.css"></head><body></body></html>'):
            self.assert_fails("x/index.html", page)
        bar = '<div class="suite-bar" data-site="Kairos" data-root="../">'
        for page in ('<html lang="en"><head></head><body></body></html>', f'<html lang="en"><body>{bar}{bar}</body></html>',
                     '<html lang="en"><body><div class="suite-bar" data-site="hermes" data-root="../"></body></html>'):
            self.assert_fails("docs/index.html", page)

    def assert_fails(self, name, page):
        """L'étape lancée sur un site d'une page saine et de `page` échoue en la nommant et n'écrit rien."""
        with tempfile.TemporaryDirectory() as tmp:
            out = pathlib.Path(tmp)
            (out / "index.html").write_text("<!doctype html>\n<html lang=\"en\"><head><link rel=\"stylesheet\" "
                                            "href=\"style.css\"></head><body><main></main></body></html>")
            (out / name).parent.mkdir()
            (out / name).write_text(page)
            code, err = run(out)
            self.assertEqual(1, code, page)
            self.assertIn(name, err)
            self.assertFalse((out / "search-index.json").exists())
            self.assertNotIn("suite-bar", (out / "index.html").read_text())

    def test_index_format(self):
        """L'index suit le format commun (suite-bar § Business rules), en français et en anglais, sans la carte du
        code ; chaque adresse mène à une page et une ancre du site ; moins de 1,5 Mo."""
        raw = (self.out / "search-index.json").read_text(encoding="utf-8")
        self.assertLess(len(raw.encode()), 1_500_000)
        index = json.loads(raw)
        self.assertIsInstance(index, list)
        for e in index:
            self.assertEqual({"u", "p", "s", "h", "x", "i", "l"}, set(e), e)
            self.assertTrue(all(isinstance(e[k], str) for k in "upshxl"), e)
            self.assertEqual([], e["i"])
            self.assertNotRegex(e["u"], r"^([a-z][a-z0-9+.-]*:|/)", e)
            self.assertTrue(e["h"] and e["p"] and e["s"], e)
            path, _, anchor = e["u"].partition("#")
            page = (self.out / path / "index.html").read_text(encoding="utf-8")
            if anchor:
                self.assertIn(f'id="{anchor}"', page, e)
        self.assertEqual({"fr", "en"}, {e["l"] for e in index})
        pages = {e["u"].partition("#")[0] for e in index}
        self.assertLessEqual({"", "en/", "histoire/", "en/story/", "en/privacy/", "fonctionnalites/", "en/features/",
                              "en/roadmap/", "habitudes/", "en/pomodoro/"}, pages)
        self.assertNotIn("code/", pages)
        features = next(e for e in index if e["u"] == "en/features/#in-short")
        self.assertEqual(("Kairos · Features", "Features", "In short"), (features["p"], features["s"], features["h"]))
        self.assertNotIn("<", features["x"])
        self.assertNotIn("Machine learning Settings Story", raw)  # pas le menu : seulement le <main>

    @unittest.skipUnless(NODE, "node n'est pas installé")
    def test_bar_engine_reads_the_index(self):
        """Le moteur de la barre (prepare et search de wip/tools/suite/suite.js) garde toutes les entrées et trouve
        la page Pomodoro dans chaque langue."""
        script = sb.ROOT / "wip" / "tools" / "suite" / "suite.js"
        program = (f"const w = require({json.dumps(str(script))}).wipSuite;"
                   f"const raw = require('fs').readFileSync({json.dumps(str(self.out / 'search-index.json'))}, 'utf8');"
                   "const index = w.prepare(JSON.parse(raw));"
                   "const fr = w.search(w.language(index, 'fr'), 'pomodoro'), de = w.search(w.language(index, 'de'), 'pomodoro');"
                   "console.log(JSON.stringify([JSON.parse(raw).length, index.length, fr[0].e.u, de[0].e.u]));")
        total, kept, fr, de = json.loads(subprocess.run([NODE, "-e", program], capture_output=True, text=True,
                                                        check=True).stdout)
        self.assertEqual(total, kept)
        self.assertTrue(fr.startswith("pomodoro/"), fr)
        self.assertTrue(de.startswith("en/pomodoro/"), de)  # pas d'entrée allemande : l'anglais (R10 de suite-bar)

    @needs_docs
    @unittest.skipUnless(NODE, "node n'est pas installé")
    def test_docs_engine_finds_the_specs(self):
        """Le moteur de la barre, depuis une page du site des spécifications (lang="en"), trouve les specs françaises
        sans langue dans l'index de docs/."""
        script = sb.ROOT / "wip" / "tools" / "suite" / "suite.js"
        program = (f"const w = require({json.dumps(str(script))}).wipSuite;"
                   f"const raw = require('fs').readFileSync({json.dumps(str(self.out / sb.DOCS / 'search-index.json'))}, 'utf8');"
                   "const index = w.prepare(JSON.parse(raw));"
                   "console.log(JSON.stringify(w.search(w.language(index, 'en'), 'ordonnancement WSJF').map((h) => h.e.u)));")
        urls = json.loads(subprocess.run([NODE, "-e", program], capture_output=True, text=True, check=True).stdout)
        self.assertTrue(urls and urls[0].startswith("spec/ordonnancement/"), urls[:5])

    def test_stylesheet_honours_the_theme_choice(self):
        """style.css : rôles sombres sous le choix « dark », et sous le système sombre sauf choix « light » ; aucune
        couleur de survol en dur."""
        css = (sb.ROOT / "site" / "style.css").read_text(encoding="utf-8")
        self.assertRegex(css, r":root \{[^}]*color-scheme: light dark;")
        system = re.search(r'@media \(prefers-color-scheme: dark\) \{\s*:root:not\(\[data-theme="light"\]\) \{([^}]*)\}',
                           css)
        chosen = re.search(r':root\[data-theme="dark"\] \{([^}]*)\}', css)
        self.assertTrue(system and chosen)
        self.assertEqual(system.group(1).split(), chosen.group(1).split())  # les deux blocs sombres identiques
        self.assertIn("--md-surface: #121318;", chosen.group(1))
        self.assertIn(".button:hover { background: var(--md-hover); }", css)
        self.assertIn(".button.filled:hover { background: var(--md-primary-hover); }", css)


if __name__ == "__main__":
    unittest.main()
