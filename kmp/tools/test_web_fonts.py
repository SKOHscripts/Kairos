"""Tests des polices de la version web (docs/spec/web-fonts.md), sans dépendance : la table `cmap` est lue à la main."""
import pathlib
import re
import struct
import unittest

KMP = pathlib.Path(__file__).resolve().parent.parent
ROBOTO = sorted((KMP / "ui/src/commonMain/composeResources/font").glob("roboto_*.ttf"))
WEB_FONTS = KMP / "webApp/src/wasmJsMain/resources/fonts"
STRINGS = sorted((KMP / "ui/src/commonMain/composeResources").glob("values*/strings.xml"))
SOURCES = sorted(KMP.glob("*/src/*Main/kotlin/**/*.kt"))


def codepoints(path: pathlib.Path) -> set[int]:
    """Caractères d'une police TrueType : sous-tables `cmap` Unicode de formats 4 et 12."""
    data = path.read_bytes()
    count = struct.unpack(">H", data[4:6])[0]
    tables = {data[12 + 16 * i:16 + 16 * i]: struct.unpack(">I", data[20 + 16 * i:24 + 16 * i])[0] for i in range(count)}
    cmap = tables[b"cmap"]
    found: set[int] = set()
    for i in range(struct.unpack(">H", data[cmap + 2:cmap + 4])[0]):
        platform, encoding, offset = struct.unpack(">HHI", data[cmap + 4 + 8 * i:cmap + 12 + 8 * i])
        if not (platform == 0 or (platform == 3 and encoding in (1, 10))):
            continue
        sub = cmap + offset
        fmt = struct.unpack(">H", data[sub:sub + 2])[0]
        if fmt == 4:
            segs = struct.unpack(">H", data[sub + 6:sub + 8])[0] // 2
            ends = struct.unpack(f">{segs}H", data[sub + 14:sub + 14 + 2 * segs])
            starts = struct.unpack(f">{segs}H", data[sub + 16 + 2 * segs:sub + 16 + 4 * segs])
            for start, end in zip(starts, ends):
                if start != 0xFFFF:
                    found.update(range(start, end + 1))
        elif fmt == 12:
            groups = struct.unpack(">I", data[sub + 12:sub + 16])[0]
            for g in range(groups):
                start, end, _ = struct.unpack(">III", data[sub + 16 + 12 * g:sub + 28 + 12 * g])
                found.update(range(start, end + 1))
    return found


def interface_text() -> dict[str, str]:
    """Textes affichés : valeurs des `strings.xml` (six langues) et littéraux Kotlin, hors commentaires."""
    texts = {}
    for path in STRINGS:
        texts[str(path.relative_to(KMP))] = "".join(re.findall(r"<string[^>]*>(.*?)</string>", path.read_text("utf-8"), re.S))
    for path in SOURCES:
        lines = [line for line in path.read_text("utf-8").splitlines() if not line.lstrip().startswith(("//", "*", "/*"))]
        texts[str(path.relative_to(KMP))] = "".join(re.findall(r'"(?:[^"\\]|\\.)*"', "\n".join(lines)))
    return texts


class WebFontsTest(unittest.TestCase):
    def test_interface_characters_are_covered(self):
        """web-fonts R1: every character of the interface text is in Roboto or in a bundled fallback font."""
        covered = set(range(0x80))
        for path in ROBOTO + sorted(WEB_FONTS.glob("*.ttf")):
            covered |= codepoints(path)
        # Caractères de mise en forme sans dessin, et émojis choisis par l'utilisateur ailleurs (hors interface).
        invisible = {0x200B, 0x200C, 0x200D, 0x2060, 0xFE0F, 0xFEFF}
        missing = {}
        for name, text in interface_text().items():
            for ch in text:
                if ord(ch) not in covered and ord(ch) not in invisible:
                    missing.setdefault(f"U+{ord(ch):04X} {ch}", name)
        self.assertEqual({}, missing)

    def test_font_hosts_are_refused_before_the_application_starts(self):
        """web-fonts R3: the page refuses Google's font hosts in `fetch`, in a script loaded before the application."""
        resources = KMP / "webApp/src/wasmJsMain/resources"
        guard = (resources / "kairos-web.js").read_text("utf-8")
        hosts = re.search(r"const FONT_HOSTS = \[(.*?)\];", guard).group(1)
        # Les deux hôtes d'où Compose 1.12 tire ses polices de repli : à revoir à chaque montée de Compose.
        self.assertEqual({"fonts.gstatic.com", "fonts.googleapis.com"}, set(re.findall(r'"([^"]+)"', hosts)))
        self.assertIn("if (FONT_HOSTS.includes(host))", guard)
        page = (resources / "index.html").read_text("utf-8")
        self.assertLess(page.index('src="kairos-web.js"'), page.index('src="kairos.js"'))

    def test_fallback_fonts_are_small(self):
        """web-fonts R2: the bundled fallback fonts stay under 128 KiB together."""
        self.assertLess(sum(p.stat().st_size for p in WEB_FONTS.glob("*.ttf")), 128 * 1024)

    def test_licence_ships_with_the_fonts(self):
        """web-fonts R2: the OFL of the Noto fonts is served next to them and kept in kmp/licenses."""
        self.assertEqual((KMP / "licenses/Noto-OFL.txt").read_text("utf-8"), (WEB_FONTS / "OFL.txt").read_text("utf-8"))


if __name__ == "__main__":
    unittest.main()
