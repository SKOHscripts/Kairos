#!/usr/bin/env python3
"""Étiquettes de l'image de conteneur d'une version (docs/spec/container-image.md R6).

    python3 kmp/tools/image_tags.py ghcr.io/skohscripts/kairos 4.10.1 < versions-publiees.txt

Lit sur l'entrée standard les tags des versions publiées (un par ligne, « v4.10.0 » ou « 4.10.0 »), écrit les étiquettes
complètes séparées par des virgules : `X.Y.Z` toujours ; pour une version finale, `X.Y` si aucune version finale de la même
mineure n'est plus récente, et `latest` si aucune version finale ne l'est. Une beta ne porte que sa propre étiquette.
Republier à la main une version plus ancienne ne ramène donc ni `X.Y` ni `latest` sur elle.
"""
import re
import sys

VERSION = re.compile(r"^v?(\d+)\.(\d+)\.(\d+)(-beta\.(\d+))?$")


def parse(text: str) -> tuple[tuple[int, int, int], bool] | None:
    """(numéro, finale ?) d'un tag ou d'une version, ou None s'il n'en est pas un."""
    m = VERSION.match(text.strip())
    return ((int(m[1]), int(m[2]), int(m[3])), m[4] is None) if m else None


def tags(version: str, released: list[str]) -> list[str]:
    """Les étiquettes de `version`, d'après les versions publiées (finales et betas mêlées, elle-même comprise ou non)."""
    parsed = parse(version)
    if parsed is None or version.startswith("v"):
        raise ValueError(f"version invalide : {version}")
    number, final = parsed
    out = [version]
    if not final:
        return out
    finals = [p[0] for p in map(parse, released) if p and p[1]]
    if not any(f[:2] == number[:2] and f > number for f in finals):
        out.append(f"{number[0]}.{number[1]}")
    if not any(f > number for f in finals):
        out.append("latest")
    return out


def main(argv: list[str]) -> int:
    if len(argv) != 3:
        print(__doc__)
        return 2
    try:
        print(",".join(f"{argv[1]}:{t}" for t in tags(argv[2], sys.stdin.read().split())))
    except ValueError as e:
        print(e, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
