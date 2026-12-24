#!/usr/bin/env python3
"""Tests des étiquettes de l'image de conteneur (docs/spec/container-image.md R6)."""
import io
import contextlib
import unittest
from unittest import mock

import image_tags

RELEASED = ["v4.10.0", "v4.10.0-beta.1", "v4.9.1", "v4.9.0", "v4.8.0", "v3.0.0", "notes"]


class ImageTagsTest(unittest.TestCase):
    def test_the_newest_final_version_moves_every_tag(self):
        """container-image R6: la version finale la plus récente porte `X.Y.Z`, `X.Y` et `latest`, qu'elle soit déjà dans
        la liste des versions publiées ou non."""
        self.assertEqual(["4.10.0", "4.10", "latest"], image_tags.tags("4.10.0", RELEASED))
        self.assertEqual(["4.11.0", "4.11", "latest"], image_tags.tags("4.11.0", RELEASED))
        self.assertEqual(["4.10.1", "4.10", "latest"], image_tags.tags("4.10.1", RELEASED))

    def test_an_older_version_does_not_take_the_moving_tags_back(self):
        """container-image R6: republier une version plus ancienne ne ramène ni `X.Y` ni `latest` sur elle."""
        self.assertEqual(["4.9.0"], image_tags.tags("4.9.0", RELEASED))
        self.assertEqual(["4.8.0", "4.8"], image_tags.tags("4.8.0", RELEASED))

    def test_the_newest_patch_of_an_older_minor_keeps_its_minor_tag(self):
        """container-image R6: le dernier correctif d'une mineure plus ancienne garde `X.Y`, jamais `latest`."""
        self.assertEqual(["4.9.1", "4.9"], image_tags.tags("4.9.1", RELEASED))
        self.assertEqual(["4.9.2", "4.9"], image_tags.tags("4.9.2", RELEASED))

    def test_a_beta_only_carries_its_own_tag(self):
        """container-image R6: une beta ne porte que sa propre étiquette, et ne compte pas parmi les versions finales."""
        self.assertEqual(["4.11.0-beta.2"], image_tags.tags("4.11.0-beta.2", RELEASED))
        self.assertEqual(["4.10.0", "4.10", "latest"], image_tags.tags("4.10.0", RELEASED + ["v4.11.0-beta.1"]))

    def test_versions_compare_as_numbers(self):
        """container-image R6: 4.10 est après 4.9, et 4.9.10 après 4.9.9."""
        self.assertEqual(["4.9.9"], image_tags.tags("4.9.9", ["v4.9.10"]))
        self.assertEqual(["4.9.0", "4.9"], image_tags.tags("4.9.0", ["v4.10.0"]))

    def test_an_invalid_version_is_refused(self):
        """container-image R6: une version qui n'en est pas une est refusée, sans étiquette."""
        for version in ("v4.10.0", "4.10", "latest", "4.10.0-rc.1", ""):
            with self.subTest(version=version), self.assertRaises(ValueError):
                image_tags.tags(version, RELEASED)

    def test_the_command_writes_the_full_names(self):
        """container-image R6: la commande écrit les noms complets, séparés par des virgules, et sort en erreur sur une
        version invalide."""
        out = io.StringIO()
        with mock.patch("sys.stdin", io.StringIO("\n".join(RELEASED))), contextlib.redirect_stdout(out):
            self.assertEqual(0, image_tags.main(["image_tags.py", "ghcr.io/x/kairos", "4.9.1"]))
        self.assertEqual("ghcr.io/x/kairos:4.9.1,ghcr.io/x/kairos:4.9\n", out.getvalue())
        with mock.patch("sys.stdin", io.StringIO("")), contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(1, image_tags.main(["image_tags.py", "ghcr.io/x/kairos", "v4.9.1"]))


if __name__ == "__main__":
    unittest.main()
