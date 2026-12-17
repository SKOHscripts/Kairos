"""Vérifie le menu du site (docs/spec/publication.md § Menu du site) : chaque page versionnée porte les douze entrées, dans
l'ordre, avec la bonne cible et la bonne entrée courante, dans ses deux formes (rangée `nav.menu` et bouton
`details.menu-narrow`). La carte du code, générée depuis le gabarit code-map.html, est vérifiée par test_code_map_page.py ; les pages générées depuis
`site/pages/` reprennent le menu de la page de téléchargement de leur langue (make_site_pages.py).

    python3 kmp/tools/validate_menu.py
"""
import html.parser
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2] / "site"
SOURCE = "https://github.com/SKOHscripts/Kairos"
DONATE = "https://skohscripts.github.io/donate.github.io/"
LABELS = {
    "fr": ["Télécharger", "Fonctionnalités", "Installer", "Feuille de route", "Apprentissage", "Réglages", "Histoire",
           "Version web", "Carte du code", "Spécifications", "Code source", "Soutenir"],
    "en": ["Download", "Features", "Install", "Roadmap", "Machine learning", "Settings", "Story", "Web version",
           "Code map", "Specifications", "Source code", "Support"],
    "es": ["Descargar", "Funciones (en inglés)", "Instalar (en inglés)", "Hoja de ruta (en inglés)",
           "Aprendizaje automático (en inglés)", "Ajustes (en inglés)", "Historia (en inglés)", "Versión web",
           "Mapa del código", "Especificaciones", "Código fuente", "Apoyar"],
    "de": ["Herunterladen", "Funktionen (auf Englisch)", "Installieren (auf Englisch)", "Fahrplan (auf Englisch)",
           "Maschinelles Lernen (auf Englisch)", "Einstellungen (auf Englisch)", "Geschichte (auf Englisch)",
           "Webversion", "Code-Karte", "Spezifikationen", "Quellcode", "Unterstützen"],
    "ru": ["Скачать", "Возможности (на английском)", "Установка (на английском)", "Дорожная карта (на английском)",
           "Машинное обучение (на английском)", "Настройки (на английском)", "История (на английском)", "Веб-версия",
           "Карта кода", "Спецификации", "Исходный код", "Поддержать"],
    "it": ["Scarica", "Funzionalità (in inglese)", "Installare (in inglese)", "Tabella di marcia (in inglese)",
           "Apprendimento automatico (in inglese)", "Impostazioni (in inglese)", "Storia (in inglese)", "Versione web",
           "Mappa del codice", "Specifiche", "Codice sorgente", "Sostieni"],
}
# Les pages utilisateur générées (make_site_pages.py, make_roadmap_page.py), dans l'ordre du menu : dossier français,
# dossier anglais (celui des quatre autres langues).
USER_PAGES = [("fonctionnalites/", "en/features/"), ("installer/", "en/install/"), ("feuille-de-route/", "en/roadmap/"),
              ("apprentissage/", "en/machine-learning/"), ("reglages/", "en/settings/")]
# Page → (langue, chemin vers la racine du site, page « histoire », index de l'entrée courante, None si aucune).
PAGES = {
    "index.html": ("fr", "", "histoire/", 0),
    "en/index.html": ("en", "../", "story/", 0),
    "es/index.html": ("es", "../", "../en/story/", 0),
    "de/index.html": ("de", "../", "../en/story/", 0),
    "ru/index.html": ("ru", "../", "../en/story/", 0),
    "it/index.html": ("it", "../", "../en/story/", 0),
    "histoire/index.html": ("fr", "../", "./", 6),
    "en/story/index.html": ("en", "../../", "./", 6),
    # Politique de confidentialité : pas une entrée du menu, donc aucune entrée courante.
    "en/privacy/index.html": ("en", "../../", "../story/", None),
}


def expected(page):
    lang, up, story, current = PAGES[page]
    download = "./" if current == 0 else "../"
    users = [up + (fr if lang == "fr" else en) for fr, en in USER_PAGES]
    hrefs = [download, *users, story, up + "@@WEB@@", up + "code/", up + "docs/", SOURCE, DONATE]
    return [(label, href, i == current) for i, (label, href) in enumerate(zip(LABELS[lang], hrefs))]


class Menus(html.parser.HTMLParser):
    """Les liens de chaque menu (`nav.menu`, `nav` d'un `details.menu-narrow`) : (libellé, cible, courante)."""

    def __init__(self):
        super().__init__()
        self.menus, self.depth, self.link, self.in_details = [], 0, None, False

    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if tag == "details" and "menu-narrow" in (a.get("class") or "").split():
            self.in_details = True
        if tag == "nav" and ("menu" in (a.get("class") or "").split() or self.in_details):
            self.menus.append([])
            self.depth = 1
        elif tag == "a" and self.depth:
            self.link = [a.get("href"), a.get("aria-current") == "page", ""]

    def handle_data(self, data):
        if self.link is not None:
            self.link[2] += data

    def handle_endtag(self, tag):
        if tag == "a" and self.link is not None:
            href, current, label = self.link
            self.menus[-1].append((label.strip(), href, current))
            self.link = None
        elif tag == "nav" and self.depth:
            self.depth = 0
        elif tag == "details":
            self.in_details = False


def check(root=ROOT):
    errors = []
    for page in PAGES:
        parser = Menus()
        parser.feed((root / page).read_text(encoding="utf-8"))
        if len(parser.menus) != 2:
            errors.append(f"{page} : {len(parser.menus)} menu(s) au lieu de 2 (rangée et bouton)")
            continue
        for menu in parser.menus:
            if menu != expected(page):
                errors.append(f"{page} : menu {menu} au lieu de {expected(page)}")
    return errors


if __name__ == "__main__":
    problems = check()
    for p in problems:
        print(p)
    print("menus : ok" if not problems else f"menus : {len(problems)} erreur(s)")
    sys.exit(1 if problems else 0)
