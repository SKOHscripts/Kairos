"""Génère les pages scientifiques du site dans les six langues : « Habitudes »
(docs/spec/habitudes.md § README, site, magasins) et « Pomodoro »
(docs/spec/pauses-pomodoro.md § Site).

Source unique : les affirmations, leurs niveaux et leurs références de chaque base
(`core/.../habit/HabitScience.kt`, `core/.../alerts/PomodoroScience.kt`), et les
textes des `strings.xml` de l'interface (mêmes phrases que l'écran « Sources
scientifiques »). Rien n'est recopié : les pages suivent l'application.
Bibliothèque standard seulement.

    python3 kmp/tools/make_science_pages.py <dossier du site assemblé>

écrit `habitudes/index.html` (français) et `<langue>/habits/index.html` (en, es,
de, ru, it), puis `pomodoro/index.html` et `<langue>/pomodoro/index.html`.
`--check` vérifie seulement que tout se lit (aucune affirmation sans texte, aucune
référence inconnue).
"""
import html
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

KMP = pathlib.Path(__file__).resolve().parent.parent
CORE = KMP / "core/src/commonMain/kotlin/com/skohscripts/kairos/core"
RES = KMP / "ui/src/commonMain/composeResources"
LANGS = {"fr": "values-fr", "en": "values", "es": "values-es", "de": "values-de", "ru": "values-ru", "it": "values-it"}
LEVEL_KEY = {"SOLID": "science_level_solid", "MODERATE": "science_level_moderate", "WEAK": "science_level_weak"}
# Chaque page : sa base (source Kotlin), le préfixe de ses affirmations et de leurs textes, ses clés de titre, de corps,
# d'introduction et de notes, et son emplacement par langue, relatif à la racine du site (le français à la racine, comme la
# page de téléchargement).
PAGES = [
    {
        "name": "habitudes",
        "source": CORE / "habit/HabitScience.kt",
        "claim": "H",
        "text": "habit_claim_",
        "title": "settings_section_habits",
        "body": "settings_section_habits_body",
        "intro": "habit_sources_intro",
        "notes": ["habit_sources_not_claimed", "settings_habits_limits", "habit_sources_translation"],
        "paths": {"fr": "habitudes", "en": "en/habits", "es": "es/habits", "de": "de/habits", "ru": "ru/habits", "it": "it/habits"},
    },
    {
        "name": "pomodoro",
        "source": CORE / "alerts/PomodoroScience.kt",
        "claim": "P",
        "text": "pomodoro_claim_",
        "title": "pomodoro_page_title",
        "body": "pomodoro_page_body",
        "intro": "pomodoro_sources_intro",
        "notes": ["pomodoro_sources_not_claimed"],
        "paths": {"fr": "pomodoro", "en": "en/pomodoro", "es": "es/pomodoro", "de": "de/pomodoro", "ru": "ru/pomodoro", "it": "it/pomodoro"},
    },
]


def science(spec):
    text = spec["source"].read_text(encoding="utf-8")
    refs = {
        m[0]: (m[1].replace('\\"', '"'), m[2])
        for m in re.findall(r'Reference\(\s*"(R\d+)",\s*"((?:[^"\\]|\\.)*)",\s*"([^"]+)",?\s*\)', text, re.S)
    }
    pattern = r'Claim\("(' + spec["claim"] + r'\d+)", EvidenceLevel\.(\w+), listOf\(([^)]*)\)\)'
    claims = [(m[0], m[1], re.findall(r'"(R\d+)"', m[2])) for m in re.findall(pattern, text)]
    return refs, claims


def strings(lang):
    root = ET.parse(RES / LANGS[lang] / "strings.xml").getroot()
    return {e.get("name"): "".join(e.itertext()) for e in root.iter("string")}


def fmt(template, *args):
    for i, a in enumerate(args, 1):
        template = template.replace(f"%{i}$s", a)
    return template


def site_menu(out, lang):
    """Le menu de la page de téléchargement de la langue (docs/spec/publication.md § Menu du site), un niveau plus bas :
    ses liens relatifs prennent « ../ », et aucune entrée n'est la page courante. Vide hors du site assemblé (--check)."""
    if out is None:
        return ""
    index = out / ("index.html" if lang == "fr" else f"{lang}/index.html")
    if not index.exists():
        return ""
    text = index.read_text(encoding="utf-8")
    parts = [m.group(0) for m in re.finditer(r'<nav class="menu".*?</nav>|<details class="menu-narrow">.*?</details>', text, re.S)]
    menu = "\n  ".join(parts)
    menu = re.sub(r'href="(?!https?:|//|#|mailto:)([^"]*)"', r'href="../\1"', menu)
    return menu.replace(' aria-current="page"', "")


def page(spec, lang, refs, claims, t, menu=""):
    paths = spec["paths"]
    depth = paths[lang].count("/") + 1
    up = "../" * depth
    alternates = "\n".join(
        f'<link rel="alternate" hreflang="{l}" href="{up}{paths[l]}/">' for l in paths if l != lang
    )
    langs = " · ".join(
        f'<a href="{up}{paths[l]}/" hreflang="{l}" lang="{l}">{html.escape(strings(l)["language_" + l])}</a>' for l in paths if l != lang
    )
    items = []
    for cid, level, ids in claims:
        cites = "".join(
            f'<li>{html.escape(refs[r][0])} <a href="https://doi.org/{html.escape(refs[r][1])}">doi:{html.escape(refs[r][1])}</a></li>'
            for r in ids
        )
        items.append(
            f'  <h3>{html.escape(t[spec["text"] + cid.lower()])}</h3>\n'
            f'  <p class="sources">{html.escape(fmt(t["science_level"], t[LEVEL_KEY[level]]))}</p>\n'
            f'  <ul class="plain">{cites}</ul>'
        )
    title = t[spec["title"]]
    notes = "\n".join(f"  <p>{html.escape(t[k])}</p>" for k in spec["notes"])
    return f"""<!doctype html>
<html lang="{lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Kairos · {html.escape(title)}</title>
<meta name="description" content="{html.escape(t[spec["intro"]])}">
<link rel="icon" href="{up}favicon.png">
{alternates}
<link rel="stylesheet" href="{up}style.css">
</head>
<body>
<header class="site-header frame">
  <img src="{up}icon.png" alt="">
  <span class="name">Kairos</span>
  {menu}
  <nav class="langs lang">{langs}</nav>
</header>
<main class="frame story">
  <section class="hero">
    <h1>{html.escape(title)}</h1>
  </section>
  <p>{html.escape(t[spec["body"]])}</p>
  <h2>{html.escape(t["science_sources_title"])}</h2>
  <p>{html.escape(t[spec["intro"]])}</p>
{chr(10).join(items)}
{notes}
  <p class="cta"><a class="button button-primary" href="{up if lang == "fr" else up + lang + "/"}">Kairos</a></p>
</main>
</body>
</html>
"""


def main(argv):
    pages = []
    for spec in PAGES:
        refs, claims = science(spec)
        if not claims:
            sys.exit(f"{spec['name']} : aucune affirmation lue dans {spec['source'].name}")
        for _, _, ids in claims:
            for r in ids:
                if r not in refs:
                    sys.exit(f"{spec['name']} : référence inconnue : {r}")
        for lang in spec["paths"]:
            t = strings(lang)
            keys = [spec["text"] + c.lower() for c, _, _ in claims] + [spec["title"], spec["body"], spec["intro"], *spec["notes"]]
            missing = [k for k in keys if k not in t]
            if missing:
                sys.exit(f"{spec['name']}, {lang} : textes manquants {missing}")
            pages.append((spec, lang, refs, claims, t))
        if argv[:1] == ["--check"]:
            print(f"{spec['name']} : {len(claims)} affirmations, {len(refs)} références, {len(spec['paths'])} langues")
    if argv[:1] == ["--check"]:
        return
    out = pathlib.Path(argv[0])
    for spec, lang, refs, claims, t in pages:
        text = page(spec, lang, refs, claims, t, menu=site_menu(out, lang))
        target = out / spec["paths"][lang] / "index.html"
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text, encoding="utf-8")
        print(f"Écrit : {target}")


if __name__ == "__main__":
    main(sys.argv[1:])
