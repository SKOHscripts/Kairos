"""Génère les polices de repli de la version web (docs/spec/web-fonts.md R2).

Roboto, embarquée, n'a pas quelques symboles de l'interface (`→`, `▷`, `⚠`, `↪`…). Sur Android et le bureau, le système
les fournit ; sur le web, Compose 1.12 irait les chercher chez Google (#359). Ce script découpe dans deux polices Noto
(OFL 1.1, paquets npm d'Expo, comme Roboto) les seuls blocs Unicode utiles, servis par le site avec l'application :

    npm install --prefix /tmp/noto @expo-google-fonts/noto-sans-math@0.4.2 @expo-google-fonts/noto-sans-symbols-2@0.4.1
    pip install fonttools
    python3 kmp/tools/make_web_fonts.py /tmp/noto/node_modules/@expo-google-fonts

Ajouter un bloc : l'ajouter à `FONTS`, relancer, puis `python3 -m unittest kmp/tools/test_web_fonts.py`.
"""
import pathlib
import sys

OUT = pathlib.Path(__file__).resolve().parent.parent / "webApp/src/wasmJsMain/resources/fonts"

# Fichier produit -> (police source sous le dossier d'Expo, blocs gardés). Un caractère pris par la première police
# n'est pas repris par la seconde : ▷ vient de Noto Sans Math, comme les flèches, pour un dessin homogène.
FONTS = {
    "kairos-symbols-math.ttf": ("noto-sans-math/400Regular/NotoSansMath_400Regular.ttf", [
        (0x2190, 0x21FF),  # Flèches : → ← ↔ ↪
        (0x25A0, 0x25FF),  # Formes géométriques : ▷
    ]),
    "kairos-symbols-2.ttf": ("noto-sans-symbols-2/400Regular/NotoSansSymbols2_400Regular.ttf", [
        (0x2600, 0x26FF),  # Symboles divers : ⚠
    ]),
}


def main(source: pathlib.Path) -> None:
    from fontTools import subset
    from fontTools.ttLib import TTFont

    taken: set[int] = set()
    for name, (path, blocks) in FONTS.items():
        # recalcTimestamp=False : sans lui, fontTools récrit `head.modified` à l'heure de la génération.
        font = TTFont(source / path, recalcTimestamp=False)
        cmap = font.getBestCmap()
        wanted = sorted(cp for lo, hi in blocks for cp in range(lo, hi + 1) if cp in cmap and cp not in taken)
        taken.update(wanted)
        options = subset.Options()
        options.layout_features = ["*"]
        options.name_IDs = ["*"]
        options.notdef_outline = True
        subsetter = subset.Subsetter(options)
        subsetter.populate(unicodes=wanted)
        subsetter.subset(font)
        # Fichier reproductible : aucune date de génération dans l'en-tête.
        font["head"].modified = font["head"].created
        font.save(OUT / name, reorderTables=True)
        print(f"{name}: {len(wanted)} caractères, {(OUT / name).stat().st_size} octets")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(pathlib.Path(sys.argv[1]))
