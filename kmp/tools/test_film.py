"""Tests du film (docs/spec/film.md) : python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import hashlib
import html
import json
import pathlib
import re
import shutil
import struct
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
FILM, SITE = ROOT / "kmp" / "tools" / "film", ROOT / "site"
SCRIPT = json.loads((FILM / "script.json").read_text(encoding="utf-8"))
SPEC = (ROOT / "docs" / "spec" / "film.md").read_text(encoding="utf-8")
UI_TEST = (ROOT / "kmp/desktopApp/src/jvmTest/kotlin/com/skohscripts/kairos/desktop/FilmUiTest.kt").read_text(encoding="utf-8")
HOME = "https://skohscripts.github.io/Kairos/"
PAGES = {"fr": "index.html", **{lang: f"{lang}/index.html" for lang in ("en", "es", "de", "ru", "it")}}


def second(bar: float) -> float:
    """Une mesure de la musique, en secondes du film."""
    return bar * 240 / SCRIPT["music"]["beats"]


def sentence(part: dict) -> str:
    """Ce que dit une partie, sans la marque de l'accent ni les retours à la ligne."""
    return " ".join(part["say"]).replace("*", "").replace("\n", " ")


def boxes(data: bytes, start: int = 0, end: int = None):
    """Les boîtes d'un fichier MP4 : leur nom, le début et la fin de leur contenu."""
    end = len(data) if end is None else end
    while start < end:
        size, name = struct.unpack(">I4s", data[start:start + 8])
        yield name.decode("latin-1"), start + 8, start + size
        start += size


def box(data: bytes, *path: str) -> list:
    """Le contenu des boîtes au bout de [path]."""
    found = [(0, len(data))]
    for name in path:
        found = [(first, last) for start, end in found for it, first, last in boxes(data, start, end) if it == name]
    return [data[start:end] for start, end in found]


class FilmTest(unittest.TestCase):
    def test_film(self):
        """film R1: the film lasts what its script says, 60 s at most, in 1920 by 1080 at 30 images a second, in H.264 and AAC, weighs 9 MB at most, starts to play before its end is loaded, and carries no date and no tag."""
        film = (SITE / "film.mp4").read_bytes()
        self.assertLessEqual(len(film), 9e6)
        self.assertLessEqual(second(SCRIPT["end"]), 60)
        order = [name for name, _, _ in boxes(film)]
        self.assertLess(order.index("moov"), order.index("mdat"))
        created, _, scale, length = struct.unpack(">4I", box(film, "moov", "mvhd")[0][4:20])
        self.assertEqual(0, created)
        self.assertAlmostEqual(second(SCRIPT["end"]), length / scale, delta=.1)
        width, height = struct.unpack(">2I", box(film, "moov", "trak", "tkhd")[0][-8:])
        self.assertEqual((1920, 1080), (width >> 16, height >> 16))
        formats = box(film, "moov", "trak", "mdia", "minf", "stbl", "stsd")
        self.assertEqual([b"avc1", b"mp4a"], [it[12:16] for it in formats])
        images = struct.unpack(">2I", box(film, "moov", "trak", "mdia", "minf", "stbl", "stsz")[0][4:12])[1]
        self.assertEqual(round(second(SCRIPT["end"]) * 30), images)
        for tag in (b"\xa9nam", b"\xa9day", b"\xa9ART", b"\xa9cmt"):
            self.assertNotIn(tag, film[:film.index(b"mdat")])

    def test_script_says_what_the_spec_says(self):
        """film R2: the sentences of the film and their times are those of the table of the spec."""
        rows = re.findall(r"^  \| ([\d.]+) s \| \"([^|]+)\" \|", SPEC, re.MULTILINE)
        self.assertEqual([(f"{second(part['at']):.1f}" if part["at"] else "0", sentence(part)) for part in SCRIPT["parts"]], rows)

    def test_each_part_can_be_read(self):
        """film R3: each part lasts long enough for its sentence, at 17 characters a second."""
        ends = [part["at"] for part in SCRIPT["parts"][1:]] + [SCRIPT["end"]]
        for part, end in zip(SCRIPT["parts"], ends):
            self.assertGreaterEqual(second(end - part["at"]), len(sentence(part)) / 17, part["id"])

    def test_the_command_looks_for_the_views_that_are_drawn(self):
        """film R5: the test of the application draws every view that the film takes."""
        taken = re.search(r"const VIEWS = (\[[^\]]+\])", (FILM / "film.mjs").read_text(encoding="utf-8")).group(1)
        self.assertEqual(sorted(json.loads(taken)), sorted(re.findall(r'View\(\s*"(\w+)", State', UI_TEST)))

    @unittest.skipUnless(shutil.which("node"), "node absent")
    def test_makes_nothing_without_its_music(self):
        """film R6, R7: without the music that MUSIC.md describes, the command says so before it draws anything; a wrong use says how to use it."""
        def film(*args, folder=FILM):
            done = subprocess.run(["node", str(folder / "film.mjs"), *args], capture_output=True, text=True, timeout=60)
            return done.returncode, done.stderr.strip()

        with tempfile.TemporaryDirectory() as folder:
            copy = pathlib.Path(folder).resolve() / "kmp" / "tools" / "film"
            shutil.copytree(FILM, copy)
            music = copy / "morning-coffee.mp3"
            music.write_bytes(b"another music")
            self.assertEqual((1, f"film : {music} n'est pas le fichier de MUSIC.md"), film(folder=copy))
            music.unlink()
            self.assertEqual((1, f"film : {music} est absent"), film(folder=copy))
        for args in (("--store",), ("--stor", "/tmp"), ("--store", "a", "b")):
            self.assertEqual((2, "film : node kmp/tools/film/film.mjs [--store <dossier>]"), film(*args))

    def test_music(self):
        """film R7: the repository keeps the music, with its title, author, address, licence, day and checksum."""
        notes = (FILM / "MUSIC.md").read_text(encoding="utf-8")
        for said in ('"Morning Coffee"', "HoliznaCC0", "https://freemusicarchive.org/music/holiznacc0/", "CC0 1.0", "2026-12-31"):
            self.assertIn(said, notes)
        self.assertEqual([hashlib.sha256((FILM / "morning-coffee.mp3").read_bytes()).hexdigest()], re.findall(r"`([0-9a-f]{64})`", notes))

    def test_home_pages_show_the_film(self):
        """film R8: each home page shows the film under its download buttons, plays nothing by itself, loads only a picture of 200 kB at most, and says in its language what the film says; the English page gives its very sentences."""
        for lang, name in PAGES.items():
            with self.subTest(lang=lang):
                page = (SITE / name).read_text(encoding="utf-8")
                film = re.search(r'<section class="film" id="film">(.*?)</section>', page, re.S)
                self.assertLess(page.index('class="badges"'), film.start())
                self.assertLess(film.end(), page.index("<h2>"))
                video = re.search(r"<video ([^>]*)></video>", film.group(1)).group(1)
                self.assertRegex(video, r"^controls playsinline preload=\"none\" ")
                self.assertNotRegex(video, r"autoplay|loop")
                for key, file in (("src", "film.mp4"), ("poster", "film.jpg")):
                    self.assertEqual(SITE / file, ((SITE / name).parent / re.search(rf'{key}="([^"]+)"', video).group(1)).resolve())
                said = [html.unescape(it) for it in re.findall(r"<li><strong>([^<]+)</strong> [^<]+</li>", film.group(1))]
                self.assertEqual(len(SCRIPT["parts"]), len(said))
                if lang == "en":
                    self.assertEqual([sentence(part) for part in SCRIPT["parts"]][:-1], said[:-1])
                    self.assertTrue(sentence(SCRIPT["parts"][-1]).startswith(said[-1].replace("Kairos. ", "Kairos ")))
        self.assertLessEqual((SITE / "film.jpg").stat().st_size, 200_000)

    def test_readmes_show_the_film_under_the_buttons(self):
        """film R9: the two README files show the picture of the film below the logo, the badges, the introduction and the download buttons, and lead to it on the home page of their language."""
        for name, page in (("README.md", "en/"), ("README.fr.md", "")):
            text = (ROOT / name).read_text(encoding="utf-8")
            title, logo, *badges, languages, introduction, platforms, buttons, more, film, first = text.split("\n\n")[:11]
            self.assertEqual("# Kairos", title)
            self.assertIn('src="site/icon.png"', logo)
            self.assertTrue(all(it.startswith("[![") for it in badges))
            self.assertIn("README", languages)
            self.assertTrue(introduction.startswith("**") and platforms.startswith("**Android"))
            self.assertRegex(film, rf"^\[!\[[^\]]+\]\(site/film-play\.jpg\)\]\({re.escape(HOME + page)}#film\)$")
            self.assertTrue(buttons.startswith("<p>") and more.startswith("[") and first.startswith("## "))
        self.assertLessEqual((SITE / "film-play.jpg").stat().st_size, 200_000)

    def test_fdroid_listing_gives_the_address_of_the_film(self):
        """film R10: the F-Droid listing in English, which the other languages fall back to, gives the address of the film on the site."""
        found = sorted((ROOT / "fastlane" / "metadata" / "android").glob("*/video.txt"))
        self.assertEqual(["en-US"], [it.parent.name for it in found])
        self.assertEqual(f"{HOME}film.mp4", found[0].read_text(encoding="utf-8").strip())


if __name__ == "__main__":
    unittest.main()
