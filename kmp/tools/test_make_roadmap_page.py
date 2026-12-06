"""Tests de la feuille de route du site (make_roadmap_page.py, docs/spec/site-utilisateur.md) :
python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import contextlib
import io
import json
import pathlib
import tempfile
import unittest

import make_roadmap_page as rp

DATA = {"milestones": [
    {"number": 20, "title": "4.10.0", "issues": [{"number": 316, "title": "Adopt the <theme>", "state": "open"}]},
    {"number": 19, "title": "Backlog", "issues": [{"number": 119, "title": "Someday", "state": "open"}]},
    {"number": 17, "title": "4.7.0", "issues": [{"number": 313, "title": "Code map", "state": "open"},
                                                 {"number": 312, "title": "Labels", "state": "closed"}]},
    {"number": 18, "title": "4.8.0", "issues": []},
]}


def api(path):
    """Un `gh api` de test : deux milestones (une version, « Backlog »), une pull request à écarter."""
    if "/milestones?" in path:
        return [{"number": 17, "title": "4.7.0"}, {"number": 19, "title": "Backlog"}]
    if "milestone=17" in path:
        return [{"number": 312, "title": "Labels", "state": "closed"}, {"number": 400, "title": "PR", "state": "open",
                                                                         "pull_request": {}}]
    raise AssertionError(path)


class RoadmapTest(unittest.TestCase):
    def test_versions_et_issues(self):
        """Versions dans l'ordre, « Backlog » écarté, chaque issue liée, fermées marquées, titres échappés."""
        page = rp.body(DATA, "en")
        self.assertLess(page.index(">4.7.0<"), page.index(">4.8.0<"))
        self.assertLess(page.index(">4.8.0<"), page.index(">4.10.0<"))  # 4.10 après 4.8 : ordre des versions
        self.assertNotIn("Backlog", page)
        self.assertNotIn("#119", page)
        self.assertIn('<a href="https://github.com/SKOHscripts/Kairos/issues/312">#312</a> <span lang="en">Labels</span> '
                      "<strong>(done)</strong>", page)
        self.assertIn("1 of 2 issue(s) closed", page)
        self.assertIn("No issue yet.", page)
        self.assertIn("Adopt the &lt;theme&gt;", page)
        self.assertIn('href="https://github.com/SKOHscripts/Kairos/blob/main/CHANGELOG.md"', page)
        fr = rp.body(DATA, "fr")
        self.assertIn("<strong>(fait)</strong>", fr)
        self.assertIn("1 issue(s) fermée(s) sur 2", fr)
        self.assertIn("Aucune version n’est planifiée pour le moment.", rp.body({"milestones": []}, "fr"))

    def test_lecture_de_github(self):
        """fetch : seulement les milestones de version, sans les pull requests."""
        self.assertEqual({"milestones": [{"number": 17, "title": "4.7.0",
                                          "issues": [{"number": 312, "title": "Labels", "state": "closed"}]}]},
                         rp.fetch(api))

    def test_from_ecrit_les_deux_pages(self):
        """--from FICHIER : les deux pages écrites, sans réseau."""
        with tempfile.TemporaryDirectory() as tmp:
            source = pathlib.Path(tmp, "data.json")
            source.write_text(json.dumps(DATA), encoding="utf-8")
            with contextlib.redirect_stdout(io.StringIO()):
                self.assertEqual(0, rp.main(["make_roadmap_page.py", tmp, "--from", str(source)]))
            self.assertIn("Feuille de route", pathlib.Path(tmp, "feuille-de-route/index.html").read_text(encoding="utf-8"))
            self.assertIn("<title>Kairos · Roadmap</title>",
                          pathlib.Path(tmp, "en/roadmap/index.html").read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
