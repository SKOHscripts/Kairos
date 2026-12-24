"""Barre de la suite [wip] et index de recherche du site assemblé (docs/spec/publication.md § Barre de la suite et
recherche ; contrat d'intégration : wip/docs/spec/suite-bar.md).

Dernière étape de `pages.yml` qui touche aux pages : toutes les pages du site, écrites à la main ou générées, reçoivent
la barre par ce seul mécanisme. Le balisage et les fichiers de la barre viennent de `wip/tools/suite_bar.py`, dans le
sous-module `wip` à la version épinglée : jamais recopiés dans le dépôt. Bibliothèque standard seulement.

    python3 kmp/tools/make_suite_bar.py <dossier du site assemblé>

ajoute la barre à chaque page (sauf `preview/` et `app/`, l'application web), écrit `suite/suite.css`,
`suite/suite.js` et `search-index.json` ; une page qui ne peut pas la recevoir fait échouer l'étape, sans rien écrire.
"""
import json
import re
import sys
from html.parser import HTMLParser
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "wip" / "tools"))
import suite_bar  # noqa: E402  (wip épinglé : `git submodule update --init` s'il est vide)

SITE = "Kairos"
APP = ("preview", "app")  # l'application web : ni barre, ni index
INDEXED = ("fr", "en")  # R10 de suite-bar : sans entrée allemande, une page allemande cherche dans l'anglais
NOT_INDEXED = ("code/index.html",)  # la carte du code : des milliers de noms, son propre filtre
BUDGET = 1_500_000  # octets, R6 de suite-bar
# Site des spécifications (make_site.py de wip, publication.md § Site des spécifications) : ses pages portent déjà la
# barre, écrite par le générateur ; elles sont vérifiées, pas modifiées.
DOCS = "docs"
LANG = re.compile(r'<html\b[^>]*\blang="([^"]+)"')
BODY = re.compile(r"<body\b[^>]*>")
STYLE = re.compile(r'<link\b[^>]*\brel="stylesheet"|<style\b')


class Errors(Exception):
    """Toutes les pages qui ne peuvent pas recevoir la barre, chacune avec sa raison."""

    def __init__(self, errors):
        super().__init__("\n".join(errors))
        self.errors = errors


def root_of(name):
    """Le chemin relatif de la racine du site depuis la page `name` (« fr/index.html » → « ../ »)."""
    return "../" * name.count("/") or "./"


def with_bar(text, name):
    """La page `name` avec l'en-tête de la barre avant sa première feuille de style et la barre en tête de <body>."""
    lang, body, style = LANG.search(text), BODY.search(text), STYLE.search(text)
    reason = ("porte déjà la barre" if 'class="suite-bar"' in text else "sans <html lang>" if not lang
              else "sans <body>" if not body else "sans feuille de style dans <head>"
              if not style or style.start() > body.start() else None)
    if reason:
        raise ValueError(f"{name} : {reason}")
    root = root_of(name)
    # Après les jetons et la barre, les composants communs de la suite (en-tête, carte, boutons, tableau), puis la
    # feuille du site, qui ne fait que la mise en page (docs/spec/site-theme.md R3).
    theme = f'<link rel="stylesheet" href="{root}suite/theme.css">\n'
    return (text[:style.start()] + suite_bar.head(root) + "\n" + theme + text[style.start():body.end()] + "\n"
            + suite_bar.bar(SITE, lang.group(1), root) + text[body.end():])


class Sections(HTMLParser):
    """Les sections de titre (h1 à h3) du <main> d'une page : [ancre, titre, texte], sans balise, script ni style ;
    plus le <title> et l'entrée courante du menu."""

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.title, self.current, self.sections = "", None, []
        # where : ce que reçoit le texte (title, menu, heading) jusqu'à la fermeture de la balise `until`
        self.where, self.until, self.skip, self.depth = None, None, 0, 0

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "title":
            self.where, self.until = "title", tag
        elif tag == "a" and attrs.get("aria-current") == "page" and self.current is None and self.depth == 0:
            self.where, self.until, self.current = "menu", tag, ""
        elif tag == "main":
            self.depth += 1
        elif self.depth and tag in ("script", "style"):
            self.skip += 1
        elif self.depth and tag in ("h1", "h2", "h3"):
            self.sections.append([attrs.get("id") or "", "", ""])
            self.where, self.until = "heading", tag

    def handle_endtag(self, tag):
        if tag == self.until:
            self.where, self.until = None, None
        elif tag == "main":
            self.depth -= 1
        elif tag in ("script", "style") and self.skip:
            self.skip -= 1

    def handle_data(self, data):
        if self.where == "title":
            self.title += data
        elif self.where == "menu":
            self.current += data
        elif self.depth and not self.skip:
            if not self.sections:
                self.sections.append(["", "", ""])  # le texte avant le premier titre
            self.sections[-1][1 if self.where == "heading" else 2] += data + " "


def entries(name, text):
    """Les entrées de l'index d'une page (format de suite-bar § Business rules)."""
    parser = Sections()
    parser.feed(text)
    flat = lambda s: " ".join(s.split())  # noqa: E731
    title = flat(parser.title)
    part = flat(parser.current or "") or title
    url = name[:-len("index.html")] if name.endswith("index.html") else name
    lang = LANG.search(text).group(1)
    return [{"u": url + (f"#{anchor}" if anchor else ""), "p": title, "s": part, "h": flat(heading) or title,
             "x": flat(body), "i": [], "l": lang}
            for anchor, heading, body in parser.sections if anchor or flat(body)]


def build(out):
    """{chemin relatif : texte} de ce que l'étape écrit ; lève Errors si une page ne peut pas recevoir la barre."""
    files, index, errors = {}, [], []
    for path in sorted(out.rglob("*.html")):
        name = path.relative_to(out).as_posix()
        if name.split("/")[0] in APP:
            continue
        text = path.read_text(encoding="utf-8")
        if name.split("/")[0] == DOCS:
            bars = re.findall(r'<div class="suite-bar" data-site="([^"]*)"', text)
            if bars != [SITE]:
                errors.append(f"{name} : {len(bars)} barre(s) de la suite au lieu d'une, de {SITE}")
            continue
        try:
            files[name] = with_bar(text, name)
        except ValueError as error:
            errors.append(str(error))
            continue
        if LANG.search(text).group(1) in INDEXED and name not in NOT_INDEXED:
            index += entries(name, text)
    if errors:
        raise Errors(errors)
    files.update(suite_bar.files())
    dump = lambda entries: json.dumps(entries, ensure_ascii=False, separators=(",", ":"))  # noqa: E731
    files["search-index.json"] = dump(index)
    # L'index de docs/ est celui du générateur, qui le coupe lui-même vers le budget, jamais sous 2 000 caractères
    # par texte (docs-site R24 de wip) : seul l'index de la racine est tenu ici.
    if len(files["search-index.json"].encode()) > BUDGET:
        raise Errors([f"search-index.json : plus de {BUDGET} octets"])
    return files


def main(argv):
    if len(argv) != 2 or argv[1].startswith("-"):
        print(__doc__)
        return 2
    out = Path(argv[1])
    try:
        files = build(out)
    except Errors as error:
        for line in error.errors:
            print(line, file=sys.stderr)
        return 1
    for name, text in files.items():
        (out / name).parent.mkdir(parents=True, exist_ok=True)
        (out / name).write_text(text, encoding="utf-8")
    # Les polices du thème de la suite, que tokens.css cherche sous suite/fonts/ (wip 1.4.0) : sans elles, la barre
    # s'écrit dans la police à chasse fixe du système.
    for name, data in suite_bar.fonts().items():
        (out / name).parent.mkdir(parents=True, exist_ok=True)
        (out / name).write_bytes(data)
    pages = sum(name.endswith(".html") for name in files)
    print(f"barre de la suite : {pages} page(s), {len(json.loads(files['search-index.json']))} entrée(s) d'index")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
