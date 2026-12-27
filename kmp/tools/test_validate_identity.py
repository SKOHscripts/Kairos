"""Tests du contrôle de l'identité de l'app (validate_identity.py) : python3 -m unittest discover -s kmp/tools -p 'test_*.py'."""
import pathlib
import shutil
import tempfile
import unittest

import validate_identity as vi


class ValidateIdentityTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = pathlib.Path(self.tmp.name)
        for name in {n for n, *_ in vi.IDENTITY} | set(vi.FILES):
            (self.root / name).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy(vi.ROOT / name, self.root / name)

    def tearDown(self):
        self.tmp.cleanup()

    def test_the_versioned_repository_passes(self):
        self.assertEqual([], vi.check(self.root))

    def test_a_renamed_package_or_a_dropped_legacy_name_is_caught(self):
        gradle = self.root / vi.DESKTOP / "build.gradle.kts"
        gradle.write_text(gradle.read_text(encoding="utf-8").replace('packageName = "kairos"', 'packageName = "kairos-next"'), encoding="utf-8")
        shortcuts = self.root / vi.KOTLIN / "PortableShortcuts.kt"
        shortcuts.write_text(shortcuts.read_text(encoding="utf-8").replace('listOf("Kairos Preview")', "listOf()"), encoding="utf-8")
        errors = vi.check(self.root)
        self.assertEqual(2, len(errors))
        self.assertIn("paquet Linux", errors[0])
        self.assertIn("anciens noms", errors[1])

    def test_the_windows_program_stays_out_of_the_data_folder(self):
        """windows-data R5, R6: the program back in the data folder, or a correction that misses the published versions, is caught."""
        gradle = self.root / vi.DESKTOP / "build.gradle.kts"
        gradle.write_text(gradle.read_text(encoding="utf-8").replace('installationPath = "Kairos-app"', 'installationPath = "Kairos"'), encoding="utf-8")
        script = self.root / "packaging/windows/keep-data.ps1"
        script.write_text(script.read_text(encoding="utf-8").replace("Corentin Michel", "Kairos"), encoding="utf-8")
        errors = vi.check(self.root)
        self.assertEqual(2, len(errors))
        self.assertIn("dossier du programme", errors[0])
        self.assertIn("clé de registre", errors[1])

    def test_only_the_value_of_the_published_installers_is_removed(self):
        """windows-data R7: another key or another value in what removes it from the registry is caught."""
        code = self.root / vi.KOTLIN / "OldInstaller.kt"
        code.write_text(code.read_text(encoding="utf-8").replace("Michel\\Kairos", "Michel\\Kairos-app").replace("RM_RF", "RM_"), encoding="utf-8")
        errors = vi.check(self.root)
        self.assertEqual(2, len(errors))
        self.assertIn("clé de registre", errors[0])
        self.assertIn("valeur de registre", errors[1])


if __name__ == "__main__":
    unittest.main()
