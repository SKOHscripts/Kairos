"""Génère la page « Feuille de route » du site, en français et en anglais (docs/spec/site-utilisateur.md).

Source : les milestones de version ouverts du dépôt (`X.Y.Z`, dans l'ordre des versions) et leurs issues, ouvertes et
fermées, lus par `gh api` (le jeton de `pages.yml`). « Backlog » et tout milestone qui n'est pas une version n'y
figurent pas. Chaque issue est un lien, son titre est celui de GitHub (en anglais). Les versions publiées renvoient
au journal (`CHANGELOG.md`) et aux releases. Même gabarit que les autres pages (`make_site_pages.page`).

    python3 kmp/tools/make_roadmap_page.py <dossier du site assemblé>                  # lit GitHub
    python3 kmp/tools/make_roadmap_page.py <dossier du site assemblé> --from FICHIER   # lit une réponse enregistrée

FICHIER : `{"milestones": [{"number": 17, "title": "4.7.0", "issues": [{"number": 312, "title": "…", "state": "open"}]}]}`.
"""
import html
import json
import re
import subprocess
import sys
from pathlib import Path

import make_site_pages as sp

OWNER_REPO = "SKOHscripts/Kairos"
VERSION = re.compile(r"(\d+)\.(\d+)\.(\d+)")
TEXT = {
    "fr": {
        "title": "Feuille de route",
        "intro": "Les prochaines versions de Kairos, dans l’ordre, avec les issues que chacune prend. Les titres sont "
                 "ceux de GitHub, en anglais. La page se met à jour à chaque publication du site et chaque jour.",
        "closed": "{done} issue(s) fermée(s) sur {total}",
        "done": "fait", "empty": "Aucune version n’est planifiée pour le moment.", "no_issue": "Aucune issue pour le moment.",
        "published": "Versions publiées",
        "published_text": "Ce que chaque version publiée a apporté : le {changelog} et les {releases}.",
        "changelog": "journal des modifications", "releases": "releases GitHub",
        "ideas": "Une idée, un besoin ? {issue}.", "issue": "Ouvrir une issue",
    },
    "en": {
        "title": "Roadmap",
        "intro": "The next versions of Kairos, in order, with the issues each one takes, as titled on GitHub. The page "
                 "is updated at each publication of the site and every day.",
        "closed": "{done} of {total} issue(s) closed",
        "done": "done", "empty": "No version is planned right now.", "no_issue": "No issue yet.",
        "published": "Published versions",
        "published_text": "What each published version brought: the {changelog} and the {releases}.",
        "changelog": "changelog", "releases": "GitHub releases",
        "ideas": "An idea, a need? {issue}.", "issue": "Open an issue",
    },
}


def gh_api(path):
    return json.loads(subprocess.run(["gh", "api", path], check=True, capture_output=True, text=True).stdout)


def fetch(api=gh_api):
    """Les milestones de version ouverts et leurs issues (pull requests exclues)."""
    milestones = []
    for m in api(f"repos/{OWNER_REPO}/milestones?state=open&per_page=100"):
        if not VERSION.fullmatch(m["title"]):
            continue
        issues, page = [], 1
        while True:
            batch = api(f"repos/{OWNER_REPO}/issues?milestone={m['number']}&state=all&per_page=100&page={page}")
            issues += [{"number": i["number"], "title": i["title"], "state": i["state"]}
                       for i in batch if "pull_request" not in i]
            if len(batch) < 100:
                break
            page += 1
        milestones.append({"number": m["number"], "title": m["title"], "issues": issues})
    return {"milestones": milestones}


def versions(data):
    """Les versions à montrer, dans l'ordre : seulement les titres `X.Y.Z` (ni « Backlog », ni autre)."""
    kept = [m for m in data["milestones"] if VERSION.fullmatch(m["title"])]
    return sorted(kept, key=lambda m: tuple(int(n) for n in VERSION.fullmatch(m["title"]).groups()))


def body(data, lang):
    t = TEXT[lang]
    repo = f"https://github.com/{OWNER_REPO}"
    out = [f'<h1 id="{sp.slug(t["title"])}">{html.escape(t["title"])}</h1>', f"<p>{html.escape(t['intro'])}</p>"]
    shown = versions(data)
    if not shown:
        out.append(f"<p>{html.escape(t['empty'])}</p>")
    for m in shown:
        issues = sorted(m["issues"], key=lambda i: i["number"])
        done = sum(i["state"] == "closed" for i in issues)
        out.append(f'<h2 id="{sp.slug(m["title"])}"><a href="{repo}/milestone/{m["number"]}">{html.escape(m["title"])}</a></h2>')
        out.append(f"<p>{html.escape(t['closed'].format(done=done, total=len(issues)))}</p>")
        if not issues:
            out.append(f"<p>{html.escape(t['no_issue'])}</p>")
            continue
        items = []
        for i in issues:
            state = f" <strong>({html.escape(t['done'])})</strong>" if i["state"] == "closed" else ""
            items.append(f'<li><a href="{repo}/issues/{i["number"]}">#{i["number"]}</a> '
                         f'<span lang="en">{html.escape(i["title"])}</span>{state}</li>')
        out.append("<ul>\n" + "\n".join(items) + "\n</ul>")
    links = {"changelog": f'<a href="{repo}/blob/main/CHANGELOG.md">{html.escape(t["changelog"])}</a>',
             "releases": f'<a href="{repo}/releases">{html.escape(t["releases"])}</a>'}
    out.append(f'<h2 id="{sp.slug(t["published"])}">{html.escape(t["published"])}</h2>')
    out.append("<p>" + html.escape(t["published_text"]).format(**links) + "</p>")
    issue = f'<a href="{repo}/issues/new/choose">{html.escape(t["issue"])}</a>'
    out.append("<p>" + html.escape(t["ideas"]).format(issue=issue) + "</p>")
    return "\n".join(out)


def build(out, data):
    """{chemin relatif : HTML} des deux pages."""
    return {f"{sp.PATHS['roadmap'][lang]}/index.html": sp.page(out, "roadmap", lang, TEXT[lang]["title"], body(data, lang))
            for lang in sp.LANGS}


def main(argv, api=gh_api):
    args = argv[1:]
    if len(args) == 1:
        source = None
    elif len(args) == 3 and args[1] == "--from":
        source = Path(args[2])
    else:
        print(__doc__)
        return 2
    out = Path(args[0])
    try:
        data = json.loads(source.read_text(encoding="utf-8")) if source else fetch(api)
    except subprocess.CalledProcessError as error:
        print(f"gh a échoué : {error.stderr or error}", file=sys.stderr)
        return 1
    for name, text in build(out, data).items():
        (out / name).parent.mkdir(parents=True, exist_ok=True)
        (out / name).write_text(text, encoding="utf-8")
        print(f"Écrit : {out / name}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
