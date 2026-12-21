"""Tests du thème de la suite sur le site de Kairos (docs/spec/site-theme.md) :
python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import pathlib
import re
import tempfile
import unittest

import test_make_suite_bar as bar

ROOT = pathlib.Path(__file__).resolve().parents[2]
TOKENS = (ROOT / "wip" / "tools" / "suite" / "tokens.css").read_text(encoding="utf-8")
STYLE = (ROOT / "site" / "style.css").read_text(encoding="utf-8")
CODE_MAP = re.search(r"<style>(.*?)</style>", (ROOT / "kmp" / "tools" / "code-map.html").read_text(encoding="utf-8"), re.S).group(1)


def rules(css):
    """La feuille sans ses commentaires."""
    return re.sub(r"/\*.*?\*/", "", css, flags=re.S)


class SiteThemeTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        cls.out = bar.assembled(cls.tmp.name)
        cls.code, cls.err = bar.run(cls.out)
        cls.pages = {p.relative_to(cls.out).as_posix(): p.read_text(encoding="utf-8") for p in sorted(cls.out.rglob("*.html"))
                     if p.relative_to(cls.out).parts[0] not in bar.sb.APP + (bar.sb.DOCS,)}

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def test_stylesheets_take_every_colour_and_font_from_the_tokens(self):
        """site-theme R1: the site's stylesheet and the code map's own rules name no colour and no font, define no
        theme of their own, and use only tokens that the pinned suite defines."""
        defined = set(re.findall(r"(--[a-z0-9-]+):", TOKENS))
        for name, css in (("style.css", rules(STYLE)), ("code-map.html", rules(CODE_MAP))):
            self.assertNotRegex(css, r"#[0-9A-Fa-f]{3,8}\b", name)
            self.assertNotRegex(css, r"\b(?:rgba?|hsla?)\(", name)
            for word in ("@font-face", "Roboto", "prefers-color-scheme", "data-theme", "color-scheme"):
                self.assertNotIn(word, css, name)
            for family in re.findall(r"font-family:\s*([^;}]+)", css):
                self.assertRegex(family, r"^var\(--font-(?:text|mono)\)$", name)
            self.assertFalse(re.findall(r"(--[a-z0-9-]+)\s*:", css), name)  # aucune variable propre : seulement des jetons
            self.assertEqual(set(), set(re.findall(r"var\((--[a-z0-9-]+)", css)) - defined, name)

    def test_every_page_loads_the_shared_components_before_the_site_stylesheet(self):
        """site-theme R2: on the assembled site, every page loads the suite's tokens, then its shared components, then
        the site's stylesheet, all from the site itself."""
        self.assertEqual(0, self.code, self.err)
        self.assertGreater(len(self.pages), 20)
        for name, text in self.pages.items():
            root = "../" * name.count("/") or "./"
            order = [text.find(f'href="{root}suite/tokens.css"'), text.find(f'href="{root}suite/theme.css"'),
                     getattr(re.search(r'href="(?:\.\./)*style\.css"', text), "start", lambda: -1)()]
            self.assertNotIn(-1, order, name)
            self.assertEqual(sorted(order), order, name)
            self.assertEqual(1, text.count(f'href="{root}suite/theme.css"'), name)

    def test_every_page_wears_the_shared_header_and_footer(self):
        """site-theme R3: every page has the suite's header with the logo, the name and the menu twice (row and "Menu"
        button), and the suite's page frame; a page with a footer wears the suite's."""
        for name, text in self.pages.items():
            self.assertEqual(1, text.count('<header class="site-header frame">'), name)
            self.assertEqual(1, len(re.findall(r'<main class="frame[ "]', text)), name)
            self.assertEqual(1, text.count('<nav class="menu"'), name)
            self.assertEqual(1, text.count('<details class="menu-narrow"><summary class="button button-secondary">'), name)
            self.assertEqual(text.count("<footer"), text.count('<footer class="site-footer'), name)

    def test_buttons_cards_and_tables_are_the_shared_components(self):
        """site-theme R4: every button is a primary or a secondary button of the suite, and every table of a generated
        page is the suite's data table in its card."""
        buttons = 0
        for name, text in self.pages.items():
            for classes in re.findall(r'class="(button[^"]*)"', text):
                self.assertIn(classes, ("button button-primary", "button button-secondary"), name)
                buttons += 1
            self.assertEqual(text.count("<table"), text.count('<div class="table-card"><table class="data">'), name)
        self.assertGreater(buttons, 60)
        self.assertIn('<div class="table-card"><table class="data">', self.pages["en/features/index.html"])
        self.assertNotRegex(rules(STYLE), r"(?m)^\.(?:button|card)\s*\{")  # définis par la suite, pas redéfinis ici

    def test_the_site_serves_no_font_of_its_own(self):
        """site-theme R5: the publishing workflow copies no font into the site; the text is in the system's font and the
        monospace comes with the suite's files."""
        workflow = (ROOT / ".github" / "workflows" / "pages.yml").read_text(encoding="utf-8")
        self.assertNotIn("composeResources/font", workflow)
        for name, text in self.pages.items():
            self.assertNotIn("fonts/roboto", text, name)


if __name__ == "__main__":
    unittest.main()
