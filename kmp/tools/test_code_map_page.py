"""Tests du gabarit de la carte du code (docs/spec/carte-du-code.md), rempli par wip/tools/make_code_map.py --html :
python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import pathlib
import unittest

TEMPLATE = pathlib.Path(__file__).resolve().parent / "code-map.html"


class CodeMapPageTest(unittest.TestCase):
    def setUp(self):
        self.page = TEMPLATE.read_text(encoding="utf-8")

    def test_holds_the_generator_placeholders(self):
        for marker in ("@@SVG@@", "@@LIST@@", "@@STAMP@@", "@@DATA@@"):
            self.assertEqual(1, self.page.count(marker), marker)

    def test_is_self_contained(self):
        # Aucune ressource tierce : seuls des liens (a href) vers GitHub, et la feuille de style du site lui-même.
        for marker in ("<script src", "@import", "url(\"http", "url(http", "@font-face"):
            self.assertNotIn(marker, self.page)
        self.assertEqual(['<link rel="stylesheet" href="../style.css">'], [l for l in self.page.splitlines() if "stylesheet" in l])

    def test_carries_the_site_menu(self):
        # Les douze entrées du menu du site (publication.md § Menu du site), deux fois (rangée et bouton), « Code map »
        # courant ; « Web version » reçoit app/ ou preview/ de pages.yml, comme les autres pages.
        for label, href in [("Download", "../en/"), ("Features", "../en/features/"), ("Install", "../en/install/"),
                            ("Roadmap", "../en/roadmap/"), ("Machine learning", "../en/machine-learning/"),
                            ("Settings", "../en/settings/"), ("Story", "../en/story/"), ("Web version", "../@@WEB@@"),
                            ("Code map", "./"), ("Specifications", "../docs/")]:
            self.assertEqual(2, self.page.count(f'href="{href}"'), label)
        self.assertEqual(2, self.page.count('href="./" aria-current="page">Code map<'))

    def test_honours_the_theme_choice(self):
        """carte-du-code R3 : clair et sombre viennent des jetons de la suite (choix de la barre, sinon le système) ; le
        gabarit ne définit aucune couleur (test_site_theme.py pour le détail)."""
        self.assertNotIn("prefers-color-scheme", self.page)
        self.assertIn("var(--card)", self.page)


if __name__ == "__main__":
    unittest.main()
