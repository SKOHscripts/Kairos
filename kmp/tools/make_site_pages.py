"""Génère les pages utilisateur du site à partir de leurs sources Markdown (docs/spec/site-utilisateur.md).

Le site est l'endroit où les utilisateurs lisent (décision wip 0002) : fonctionnalités, apprentissage automatique,
installation et réglages, en français et en anglais. Leur texte vit dans `site/pages/<langue>/<page>.md`, seule
source (il a quitté les README le 2026-12-06). Chaque page reprend la mise en page du site : en-tête, menu de la page
de téléchargement de sa langue, lien vers l'autre langue, pied de page. Bibliothèque standard seulement, comme
`make_science_pages.py` ; le rendu couvre le sous-ensemble de Markdown que ces pages emploient.

    python3 kmp/tools/make_site_pages.py <dossier du site assemblé>   # écrit les pages
    python3 kmp/tools/make_site_pages.py --check                      # vérifie les sources, n'écrit rien

`make_roadmap_page.py` écrit la feuille de route avec le même gabarit (`page`).
"""
import html
import posixpath
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCES = ROOT / "site" / "pages"
REPO = "https://github.com/SKOHscripts/Kairos"
LANGS = ("fr", "en")
# Clé de page → dossier de la page dans le site, par langue. Le français est à la racine, comme la page de
# téléchargement ; l'anglais sous en/. Les quatre autres langues mènent aux pages anglaises (menu, « en anglais »).
PATHS = {
    "features": {"fr": "fonctionnalites", "en": "en/features"},
    "install": {"fr": "installer", "en": "en/install"},
    "roadmap": {"fr": "feuille-de-route", "en": "en/roadmap"},
    "machine-learning": {"fr": "apprentissage", "en": "en/machine-learning"},
    "settings": {"fr": "reglages", "en": "en/settings"},
}
# Pages écrites en Markdown (la feuille de route est générée depuis GitHub, make_roadmap_page.py).
MARKDOWN_PAGES = ("features", "machine-learning", "install", "settings")
DESCRIPTIONS = {
    "features": {"fr": "Tout ce que fait Kairos, chapitre par chapitre, et la liste complète de ses fonctionnalités.",
                 "en": "Everything Kairos does, chapter by chapter, and the full list of its features."},
    "machine-learning": {"fr": "Comment Kairos apprend, sur ton appareil, combien de temps tes tâches prennent vraiment.",
                         "en": "How Kairos learns, on your device, how long your tasks really take."},
    "install": {"fr": "Installer Kairos sur Android, Windows, Linux, macOS ou l’utiliser dans le navigateur.",
                "en": "Install Kairos on Android, Windows, Linux, macOS, or use it in the browser."},
    "settings": {"fr": "Les réglages de Kairos, section par section.",
                 "en": "The settings of Kairos, section by section."},
    "roadmap": {"fr": "Les prochaines versions de Kairos et ce qu’elles apportent.",
                "en": "The next versions of Kairos and what they bring."},
}
OTHER = {"fr": ("en", "English"), "en": ("fr", "Français")}
FOOTER = {
    "fr": "Logiciel libre sous licence GNU AGPL v3 ou ultérieure",
    "en": "Free software under the GNU AGPL v3 or later",
}
SOURCE_LABEL = {"fr": "code source", "en": "source code"}


class Errors(Exception):
    """Toutes les erreurs d'un rendu, chacune avec son fichier."""

    def __init__(self, errors):
        super().__init__("\n".join(errors))
        self.errors = errors


# --- Markdown (sous-ensemble) -------------------------------------------------------------------------------------
# Titres avec ancre, paragraphes, listes imbriquées, tableaux, citations, blocs de code, gras, italique, code, liens,
# images. Le même rendu existe dans le dépôt wip (tools/make_portal.py) jusqu'au générateur commun (wip #18).

LIST_ITEM = re.compile(r"( *)([-*]|\d+\.) +(.*)")
INLINE = re.compile(r"`([^`]+)`|!\[([^\]]*)\]\(([^)\s]+)\)|\[((?:[^\[\]]|\[[^\]]*\])+)\]\(([^)\s]+)\)|<(https?://[^>\s]+)>")


def slug(text):
    """Ancre d'un titre, comme GitHub : minuscules, ponctuation retirée, espaces en tirets."""
    return re.sub(r"[^\w\- ]", "", text.lower()).strip().replace(" ", "-")


def plain(markdown_text):
    """Texte d'un titre sans balisage, pour son ancre (comme GitHub)."""
    text = re.sub(r"!?\[((?:[^\[\]]|\[[^\]]*\])+)\]\([^)]*\)", r"\1", markdown_text)
    return re.sub(r"[`*_]", "", text)


def emphasis(text):
    text = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", text)
    text = re.sub(r"(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])", r"<em>\1</em>", text)
    return re.sub(r"(?<!\w)_(?!\s)(.+?)(?<!\s)_(?!\w)", r"<em>\1</em>", text)


def inline(text, href):
    out, last = [], 0
    for m in INLINE.finditer(text):
        out.append(emphasis(html.escape(text[last:m.start()], quote=False)))
        code, alt, src, label, url, auto = m.groups()
        if code is not None:
            out.append(f"<code>{html.escape(code, quote=False)}</code>")
        elif src is not None:
            out.append(f'<img src="{html.escape(href(src))}" alt="{html.escape(alt)}">')
        elif url is not None:
            out.append(f'<a href="{html.escape(href(url))}">{inline(label, href)}</a>')
        else:
            out.append(f'<a href="{html.escape(auto)}">{html.escape(auto)}</a>')
        last = m.end()
    out.append(emphasis(html.escape(text[last:], quote=False)))
    return "".join(out)


def cells(line):
    line = line.strip()
    line = line[1:] if line.startswith("|") else line
    line = line[:-1] if line.endswith("|") and not line.endswith("\\|") else line
    return [c.strip().replace("\\|", "|") for c in re.split(r"(?<!\\)\|", line)]


def starts_block(line):
    return bool(re.match(r"(#{1,6} |```|> ?|\|)", line)) or bool(LIST_ITEM.fullmatch(line)) or line.strip() == "---"


class Renderer:
    """Rendu d'une page : `href(url)` réécrit chaque cible de lien ; `anchors` reçoit les ancres des titres."""

    def __init__(self, href):
        self.href = href
        self.anchors = []

    def heading(self, level, text):
        anchor = base = slug(plain(text)) or "section"
        n = 1
        while anchor in self.anchors:  # deux titres identiques : -1, -2…, comme GitHub
            anchor, n = f"{base}-{n}", n + 1
        self.anchors.append(anchor)
        return f'<h{level} id="{anchor}">{inline(text, self.href)}</h{level}>'

    def list(self, lines):
        first = LIST_ITEM.fullmatch(lines[0])
        indent, ordered = len(first.group(1)), first.group(2)[0].isdigit()
        items, i = [], 0
        while i < len(lines):
            m = LIST_ITEM.fullmatch(lines[i])
            content = len(m.group(0)) - len(m.group(3))  # colonne où commence le texte de l'élément
            body = [m.group(3)]
            i += 1
            while i < len(lines):
                item = LIST_ITEM.fullmatch(lines[i])
                if item and len(item.group(1)) <= indent:
                    break
                spaces = len(lines[i]) - len(lines[i].lstrip(" "))
                body.append(lines[i][min(spaces, content):])
                i += 1
            while body and not body[-1].strip():
                body.pop()
            inner = self.blocks(body)
            # Élément serré (un seul paragraphe, suivi peut-être d'une sous-liste) : sans <p>.
            if inner.startswith("<p>") and inner.count("<p>") == 1:
                inner = inner.replace("<p>", "", 1).replace("</p>", "", 1)
            items.append(f"<li>{inner}</li>")
        tag = "ol" if ordered else "ul"
        return f"<{tag}>\n" + "\n".join(items) + f"\n</{tag}>"

    def blocks(self, lines):
        out, i = [], 0
        while i < len(lines):
            line = lines[i]
            if not line.strip() or re.fullmatch(r"\s*<!--.*-->\s*", line):
                i += 1
            elif line.startswith("```"):
                j = i + 1
                while j < len(lines) and not lines[j].startswith("```"):
                    j += 1
                out.append("<pre><code>" + html.escape("\n".join(lines[i + 1:j]), quote=False) + "</code></pre>")
                i = j + 1
            elif re.match(r"#{1,6} ", line):
                level = len(line.split(" ")[0])
                out.append(self.heading(level, line[level + 1:].strip()))
                i += 1
            elif line.strip() == "---":
                out.append("<hr>")
                i += 1
            elif line.startswith(">"):
                j = i
                while j < len(lines) and lines[j].startswith(">"):
                    j += 1
                out.append("<blockquote>\n" + self.blocks([re.sub(r"^> ?", "", l) for l in lines[i:j]]) + "\n</blockquote>")
                i = j
            elif line.startswith("|") and i + 1 < len(lines) and re.fullmatch(r"\|?[\s:|-]+\|?", lines[i + 1].strip()):
                head, j, rows = cells(line), i + 2, []
                while j < len(lines) and lines[j].startswith("|"):
                    rows.append(cells(lines[j]))
                    j += 1
                table = ['<div class="table-card"><table class="data">',
                         "<thead><tr>" + "".join(f"<th>{inline(c, self.href)}</th>" for c in head) + "</tr></thead>",
                         "<tbody>"]
                table += ["<tr>" + "".join(f"<td>{inline(c, self.href)}</td>" for c in row) + "</tr>" for row in rows]
                out.append("\n".join(table + ["</tbody>", "</table></div>"]))
                i = j
            elif LIST_ITEM.fullmatch(line):
                indent = len(LIST_ITEM.fullmatch(line).group(1))
                ordered = LIST_ITEM.fullmatch(line).group(2)[0].isdigit()
                j = i + 1
                while j < len(lines):
                    nxt = lines[j]
                    if not nxt.strip():
                        # Une ligne vide ne continue la liste que si une ligne en retrait ou un élément suit.
                        k = j + 1
                        if k < len(lines) and (lines[k].startswith(" " * (indent + 2)) or LIST_ITEM.fullmatch(lines[k])):
                            j += 1
                            continue
                        break
                    item = LIST_ITEM.fullmatch(nxt)
                    if not (item or nxt.startswith(" ") or not starts_block(nxt)):
                        break
                    if item and (len(item.group(1)) < indent or len(item.group(1)) == indent
                                 and item.group(2)[0].isdigit() != ordered):
                        break  # élément moins en retrait, ou liste de l'autre sorte : nouveau bloc
                    j += 1
                out.append(self.list(lines[i:j]))
                i = j
            else:
                j = i + 1
                while j < len(lines) and lines[j].strip() and not starts_block(lines[j]):
                    j += 1
                out.append("<p>" + inline(" ".join(l.strip() for l in lines[i:j]), self.href) + "</p>")
                i = j
        return "\n".join(out)


def markdown(text, href=lambda url: url):
    """(HTML, ancres des titres) d'un texte Markdown."""
    renderer = Renderer(href)
    return renderer.blocks(text.splitlines()), renderer.anchors


# --- Pages ---------------------------------------------------------------------------------------------------------

def relative(from_dir, to_dir):
    """Lien relatif entre deux dossiers du site ("" = la racine)."""
    rel = posixpath.relpath(to_dir.strip("/") or ".", from_dir.strip("/") or ".")
    return "./" if rel == "." else rel.rstrip("/") + "/"


def site_menu(out, lang, page_dir):
    """Le menu de la page de téléchargement de la langue (docs/spec/publication.md § Menu du site), ses liens relatifs
    recalculés depuis `page_dir`, l'entrée de la page courante marquée. Vide hors du site assemblé (--check)."""
    if out is None:
        return ""
    home = "" if lang == "fr" else lang
    index = out / home / "index.html"
    if not index.exists():
        return ""
    text = index.read_text(encoding="utf-8")
    parts = [m.group(0) for m in re.finditer(r'<nav class="menu".*?</nav>|<details class="menu-narrow">.*?</details>', text, re.S)]
    menu = "\n  ".join(parts).replace(' aria-current="page"', "")

    def move(m):
        target = posixpath.normpath(posixpath.join(home or ".", m.group(1)))
        if target.strip("./") == page_dir:
            return 'href="./" aria-current="page"'
        if target == ".":
            target = ""
        # Une cible de fichier (« @@WEB@@ » remplacé, ou un dossier) garde sa forme de dossier.
        rel = posixpath.relpath(target or ".", page_dir)
        return f'href="{rel}/"' if m.group(1).endswith("/") else f'href="{rel}"'

    return re.sub(r'href="(?!https?:|//|#|mailto:)([^"]*)"', move, menu)


def page(out, key, lang, title, body):
    """La page complète d'une clé de `PATHS`, dans une langue."""
    page_dir = PATHS[key][lang]
    up = relative(page_dir, "")
    up = "" if up == "./" else up
    other, other_name = OTHER[lang]
    other_href = relative(page_dir, PATHS[key][other])
    return f"""<!doctype html>
<html lang="{lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Kairos · {html.escape(title)}</title>
<meta name="description" content="{html.escape(DESCRIPTIONS[key][lang])}">
<link rel="icon" href="{up}favicon.png">
<link rel="alternate" hreflang="{other}" href="{other_href}">
<link rel="stylesheet" href="{up}style.css">
</head>
<body>
<header class="site-header frame">
  <img src="{up}icon.png" alt="">
  <span class="name">Kairos</span>
  {site_menu(out, lang, page_dir)}
  <nav class="langs lang"><a href="{other_href}" hreflang="{other}" lang="{other}">{other_name}</a></nav>
</header>
<main class="frame story doc">
{body}
</main>
<footer class="site-footer frame">
  {FOOTER[lang]} · <a href="{REPO}">{SOURCE_LABEL[lang]}</a>
</footer>
</body>
</html>
"""


def page_of_source(path):
    """La page (clé, langue) qu'un fichier de `site/pages/` devient, ou None."""
    m = re.fullmatch(r"site/pages/(fr|en)/([\w-]+)\.md", path)
    if m and m.group(2) in MARKDOWN_PAGES:
        return m.group(2), m.group(1)
    return None


def make_href(source, page_dir, errors, anchors=None):
    """Réécrit les liens d'une source : une autre source devient sa page, un autre fichier du dépôt son adresse GitHub ;
    une adresse externe ou une ancre restent telles quelles. `anchors` (page → ancres) sert à vérifier les ancres."""

    def href(url):
        if re.match(r"[a-z][a-z0-9+.-]*:", url) or url.startswith("#") or url.startswith("//"):
            return url
        target, _, anchor = url.partition("#")
        path = posixpath.normpath(posixpath.join(posixpath.dirname(source), target))
        if path.startswith("..") or not (ROOT / path).exists():
            errors.append(f"{source} : lien cassé {url}")
            return url
        published = page_of_source(path)
        if published is not None:
            key, lang = published
            if anchors is not None and anchor and anchor not in anchors.get(published, ()):
                errors.append(f"{source} : ancre inconnue {url}")
            return relative(page_dir, PATHS[key][lang]) + (f"#{anchor}" if anchor else "")
        kind = "tree" if (ROOT / path).is_dir() else "blob"
        return f"{REPO}/{kind}/main/{path}" + (f"#{anchor}" if anchor else "")

    return href


def outside_subset(source, text):
    """Les lignes que le rendu ne sait pas montrer : HTML brut et schémas Mermaid."""
    errors, fence = [], False
    for n, line in enumerate(text.splitlines(), 1):
        if line.startswith("```"):
            if not fence and line[3:].strip() == "mermaid":
                errors.append(f"{source}:{n} : schéma Mermaid, hors du sous-ensemble (le site n'a pas de script)")
            fence = not fence
        elif not fence and re.match(r"\s*<(?!!--|https?://)[a-zA-Z/]", line):
            errors.append(f"{source}:{n} : HTML brut, hors du sous-ensemble")
    return errors


def build(out=None, sources=SOURCES):
    """{chemin relatif : HTML} de chaque page Markdown ; lève Errors avec toutes les erreurs."""
    errors, texts = [], {}
    for key in MARKDOWN_PAGES:
        for lang in LANGS:
            path = sources / lang / f"{key}.md"
            if not path.exists():
                errors.append(f"site/pages/{lang}/{key}.md : absente (chaque page existe en français et en anglais)")
                continue
            texts[(key, lang)] = path.read_text(encoding="utf-8")
    # Premier passage : les ancres de chaque page, pour vérifier les liens « page.md#ancre » du second.
    anchors = {k: markdown(t)[1] for k, t in texts.items()}
    files = {}
    for (key, lang), text in texts.items():
        source = f"site/pages/{lang}/{key}.md"
        errors += outside_subset(source, text)
        body, _ = markdown(text, make_href(source, PATHS[key][lang], errors, anchors))
        title = next((l[2:].strip() for l in text.splitlines() if l.startswith("# ")), key)
        files[f"{PATHS[key][lang]}/index.html"] = page(out, key, lang, plain(title), body)
    if errors:
        raise Errors(errors)
    return files


def main(argv):
    if argv[1:] == ["--check"]:
        out = None
    elif len(argv) == 2 and not argv[1].startswith("-"):
        out = Path(argv[1])
    else:
        print(__doc__)
        return 2
    try:
        files = build(out)
    except Errors as error:
        for line in error.errors:
            print(line, file=sys.stderr)
        return 1
    if out is not None:
        for name, text in files.items():
            (out / name).parent.mkdir(parents=True, exist_ok=True)
            (out / name).write_text(text, encoding="utf-8")
    print(f"pages du site : {len(files)} page(s)" + ("" if out else " vérifiée(s)"))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
