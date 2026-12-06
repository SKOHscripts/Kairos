"""Tests des pages utilisateur du site (make_site_pages.py, docs/spec/site-utilisateur.md) :
python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import contextlib
import io
import pathlib
import re
import shutil
import tempfile
import unittest

import make_site_pages as sp
import validate_menu as vm


def assembled(tmp):
    """Une copie des pages de téléchargement, comme dans le site assemblé (marqueur de la version web remplacé)."""
    out = pathlib.Path(tmp)
    for page in ("index.html", "en/index.html", "es/index.html"):
        (out / page).parent.mkdir(parents=True, exist_ok=True)
        (out / page).write_text((vm.ROOT / page).read_text(encoding="utf-8").replace("@@WEB@@", "app/"), encoding="utf-8")
    return out


def menu(page_html):
    found = re.search(r'<nav class="menu"[^>]*>(.*?)</nav>', page_html, re.S).group(1)
    return re.findall(r'<a href="([^"]+)"( aria-current="page")?[^>]*>([^<]+)</a>', found)


class SitePagesTest(unittest.TestCase):
    def test_pages_et_menu(self):
        """Les quatre pages Markdown dans les deux langues, avec le menu de leur langue, l'entrée courante et l'autre langue."""
        with tempfile.TemporaryDirectory() as tmp:
            files = sp.build(assembled(tmp))
        self.assertEqual(sorted(files), sorted(f"{sp.PATHS[k][l]}/index.html" for k in sp.MARKDOWN_PAGES for l in sp.LANGS))
        en = menu(files["en/features/index.html"])
        self.assertEqual([label for _, _, label in en], vm.LABELS["en"])
        self.assertEqual(("./", ' aria-current="page"', "Features"), en[1])
        self.assertEqual(("../", "", "Download"), en[0])
        self.assertEqual(("../machine-learning/", "", "Machine learning"), en[4])
        self.assertEqual(("../../app/", "", "Web version"), en[7])
        fr = menu(files["apprentissage/index.html"])
        self.assertEqual([label for _, _, label in fr], vm.LABELS["fr"])
        self.assertEqual(("./", ' aria-current="page"', "Apprentissage"), fr[4])
        self.assertEqual(("../", "", "Télécharger"), fr[0])
        self.assertEqual(2, files["reglages/index.html"].count('aria-current="page"'))  # rangée et bouton
        self.assertIn('<a href="../en/settings/" hreflang="en" lang="en">English</a>', files["reglages/index.html"])
        self.assertIn('<a href="../../reglages/" hreflang="fr" lang="fr">Français</a>', files["en/settings/index.html"])
        self.assertIn('<html lang="fr">', files["installer/index.html"])
        self.assertIn("<title>Kairos · Install</title>", files["en/install/index.html"])
        # Un lien vers une autre source devient sa page.
        self.assertIn('href="../machine-learning/"', files["en/features/index.html"])
        self.assertIn('href="../apprentissage/"', files["fonctionnalites/index.html"])
        for text in files.values():
            self.assertNotIn("<script", text)
            self.assertNotIn("@@", text)

    def test_rendu_markdown(self):
        """Titres avec ancre, paragraphes, listes imbriquées, tableaux, citations, code, gras, italique et liens."""
        text = ("# Titre\n\nUn *mot*, un **fort**, `code <x>` et un [lien](https://example.org).\nSuite.\n\n"
                "- un\n  suite\n  - imbriqué\n- deux\n\n1. premier\n2. second\n\n"
                "| A | B |\n|---|---|\n| `x \\| y` | [[wip]](https://example.org/wip) |\n\n```\na < b\n```\n\n"
                "> cité\n\n### Données\n\n### Données\n")
        out, anchors = sp.markdown(text)
        self.assertIn('<h1 id="titre">Titre</h1>', out)
        self.assertIn("<p>Un <em>mot</em>, un <strong>fort</strong>, <code>code &lt;x&gt;</code> et un "
                      '<a href="https://example.org">lien</a>. Suite.</p>', out)
        self.assertIn("<li>un suite\n<ul>\n<li>imbriqué</li>\n</ul></li>\n<li>deux</li>", out)
        self.assertIn("<ol>\n<li>premier</li>\n<li>second</li>\n</ol>", out)
        self.assertIn('<td><code>x | y</code></td><td><a href="https://example.org/wip">[wip]</a></td>', out)
        self.assertIn("<pre><code>a &lt; b</code></pre>", out)
        self.assertIn("<blockquote>\n<p>cité</p>\n</blockquote>", out)
        self.assertEqual(["titre", "données", "données-1"], anchors)  # comme GitHub

    def test_check_signale_les_erreurs(self):
        """Source absente dans une langue, lien ou ancre cassés, HTML brut et Mermaid : signalés, rien n'est écrit."""
        with tempfile.TemporaryDirectory() as tmp:
            sources = pathlib.Path(tmp)
            shutil.copytree(sp.SOURCES, sources, dirs_exist_ok=True)
            (sources / "fr" / "settings.md").unlink()
            (sources / "en" / "settings.md").write_text(
                "# Settings\n\n[gone](nowhere.md) and [ML](machine-learning.md#nowhere).\n\n<p>raw</p>\n\n"
                "```mermaid\nflowchart TD\n```\n", encoding="utf-8")
            with self.assertRaises(sp.Errors) as caught:
                sp.build(None, sources)
        errors = "\n".join(caught.exception.errors)
        self.assertIn("site/pages/fr/settings.md : absente", errors)
        self.assertIn("site/pages/en/settings.md : lien cassé nowhere.md", errors)
        self.assertIn("site/pages/en/settings.md : ancre inconnue machine-learning.md#nowhere", errors)
        self.assertIn("site/pages/en/settings.md:5 : HTML brut", errors)
        self.assertIn("site/pages/en/settings.md:7 : schéma Mermaid", errors)

    def test_sources_du_depot(self):
        """Les sources du dépôt passent la vérification (--check)."""
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(0, sp.main(["make_site_pages.py", "--check"]))

    def test_readme_renvoie_au_site(self):
        """Chaque README garde ses titres, renvoie à chaque page, et aucune de ses ancres `#…` n'est orpheline."""
        pages = {"README.md": ["en/features/", "en/install/", "en/roadmap/", "en/machine-learning/", "en/settings/",
                               "en/story/"],
                 "README.fr.md": ["fonctionnalites/", "installer/", "feuille-de-route/", "apprentissage/", "reglages/",
                                  "histoire/"]}
        for name, targets in pages.items():
            text = (vm.ROOT.parent / name).read_text(encoding="utf-8")
            for target in targets:
                self.assertTrue(f"https://skohscripts.github.io/Kairos/{target}" in text, f"{name} : pas de lien vers {target}")
            anchors = sp.markdown("\n".join(l for l in text.splitlines() if l.startswith("#")))[1]
            for anchor in re.findall(r"\]\(#([^)]+)\)", text):
                self.assertIn(anchor, anchors, f"{name} : ancre orpheline #{anchor}")


if __name__ == "__main__":
    unittest.main()
