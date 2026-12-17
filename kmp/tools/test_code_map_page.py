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
        # Aucune ressource tierce : seuls des liens (a href) vers GitHub, et les polices du site lui-même.
        for marker in ("<script src", "<link rel=\"stylesheet\"", "@import", "url(\"http", "url(http"):
            self.assertNotIn(marker, self.page)
        self.assertIn("../fonts/roboto_regular.ttf", self.page)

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
        """carte-du-code R3 : sombre sous le choix « dark » de la barre de la suite, et sous le système sombre sauf
        choix « light »."""
        self.assertRegex(self.page, r'@media \(prefers-color-scheme: dark\) \{ :root:not\(\[data-theme="light"\]\) \{')
        self.assertIn(':root[data-theme="dark"] {', self.page)


if __name__ == "__main__":
    unittest.main()
