# Kairos

<img align="right" src="site/icon.png" width="140" alt="Logo Kairos">

[![CI](https://img.shields.io/github/actions/workflow/status/SKOHscripts/Kairos/kmp.yml?label=CI&branch=main&logo=githubactions&logoColor=white)](https://github.com/SKOHscripts/Kairos/actions/workflows/kmp.yml)
[![Build reproductible](https://img.shields.io/github/actions/workflow/status/SKOHscripts/Kairos/fdroid-check.yml?label=build%20reproductible&branch=main&logo=fdroid&logoColor=white)](https://github.com/SKOHscripts/Kairos/actions/workflows/fdroid-check.yml)
[![Release](https://img.shields.io/github/v/release/SKOHscripts/Kairos?label=version&logo=github&logoColor=white)](https://github.com/SKOHscripts/Kairos/releases/latest)
[![Beta](https://img.shields.io/github/v/release/SKOHscripts/Kairos?label=derni%C3%A8re%20%28beta%20comprise%29&include_prereleases)](https://github.com/SKOHscripts/Kairos/releases)
[![F-Droid](https://img.shields.io/f-droid/v/com.skohscripts.kairos?label=F-Droid&logo=fdroid&logoColor=white)](https://f-droid.org/packages/com.skohscripts.kairos/)
[![Téléchargements](https://img.shields.io/github/downloads/SKOHscripts/Kairos/total?label=t%C3%A9l%C3%A9chargements)](https://github.com/SKOHscripts/Kairos/releases)
[![Activité](https://img.shields.io/github/commit-activity/m/SKOHscripts/Kairos?label=commits)](https://github.com/SKOHscripts/Kairos/commits/main)
[![Licence : AGPL-3.0-or-later](https://img.shields.io/github/license/SKOHscripts/Kairos?label=licence)](LICENSE)

[![vie privée: sans compte · sans pub · sans pistage](https://img.shields.io/badge/vie%20priv%C3%A9e-sans%20compte%20%C2%B7%20sans%20pub%20%C2%B7%20sans%20pistage-2F6FED?labelColor=1C2F59)](#données)
[![données: sur ton appareil, hors ligne](https://img.shields.io/badge/donn%C3%A9es-sur%20ton%20appareil%2C%20hors%20ligne-2F6FED?labelColor=1C2F59)](#données)
[![machine learning: sur l’appareil](https://img.shields.io/badge/machine%20learning-sur%20l%E2%80%99appareil-2F6FED?labelColor=1C2F59)](#machine-learning-sur-lappareil-pour-la-vraie-durée-de-tes-tâches)
[![habitudes: repère stable · sources scientifiques](https://img.shields.io/badge/habitudes-rep%C3%A8re%20stable%20%C2%B7%20sources%20scientifiques-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/habitudes/)
[![méthodes: WSJF · GTD · time blocking](https://img.shields.io/badge/m%C3%A9thodes-WSJF%20%C2%B7%20GTD%20%C2%B7%20time%20blocking-2F6FED?labelColor=1C2F59)](#ordonnancement)
[![plateformes: Android · Windows · Linux · macOS · Web](https://img.shields.io/badge/plateformes-Android%20%C2%B7%20Windows%20%C2%B7%20Linux%20%C2%B7%20macOS%20%C2%B7%20Web-2F6FED?labelColor=1C2F59)](#installer)
[![langues: EN · FR · ES · DE · RU · IT](https://img.shields.io/badge/langues-EN%20%C2%B7%20FR%20%C2%B7%20ES%20%C2%B7%20DE%20%C2%B7%20RU%20%C2%B7%20IT-2F6FED?labelColor=1C2F59)](#traduire-kairos)
[![Kotlin: Multiplatform + Compose](https://img.shields.io/badge/Kotlin-Multiplatform%20%2B%20Compose-2F6FED?labelColor=1C2F59&logo=kotlin&logoColor=white)](#développement)
[![specs: d’abord, bijectives](https://img.shields.io/badge/specs-d%E2%80%99abord%2C%20bijectives-2F6FED?labelColor=1C2F59)](docs/spec/)

[English](README.md) · **Français**

**Le bon moment pour chaque tâche.** Kairos répond à une question concrète :
« qu’est-ce que je fais maintenant, et dans quel ordre, sachant qu’une réunion
de 13 h à 14 h m’empêche de traiter le sujet urgent avant 14 h 05 ? » Il range
tes tâches dans l’ordre où les faire, les place dans les trous de ta journée,
et apprend par **machine learning, sur ton appareil,** combien de temps elles
prennent vraiment. Il t’aide aussi à ancrer des **habitudes** : une heure
stable, une phrase « Après… » et une question validée, avec les sources
scientifiques dans l’appli. Sans compte, sans publicité, sans pistage : tes données
restent sur ton appareil. Le réseau ne sert qu’aux
[connexions de calendrier en ligne](#données) facultatives, désactivées par défaut,
et à la vérification des mises à jour sur le bureau
([politique de confidentialité](https://skohscripts.github.io/Kairos/en/privacy/), en anglais).

**Android, Windows, Linux, macOS, et dans le navigateur.**

<p>
  <a href="https://f-droid.org/packages/com.skohscripts.kairos/"><img src="site/badges/fr/fdroid.svg" alt="Disponible sur F-Droid" height="56"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/SKOHscripts/Kairos"><img src="site/badges/fr/obtainium.svg" alt="Disponible sur Obtainium" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-android.apk"><img src="site/badges/fr/apk.svg" alt="Télécharger l’APK (GitHub)" height="56"></a>
  <a href="https://apps.microsoft.com/detail/9MX45HFZ42TF"><img src="site/badges/fr/msstore.svg" alt="Disponible sur Microsoft Store" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-windows-x64.msi"><img src="site/badges/fr/windows.svg" alt="Télécharger pour Windows" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-linux-x64.deb"><img src="site/badges/fr/linux.svg" alt="Télécharger pour Linux" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-macos-arm64.dmg"><img src="site/badges/fr/macos.svg" alt="Télécharger pour macOS" height="56"></a>
  <a href="https://skohscripts.github.io/Kairos/app/"><img src="site/badges/fr/web.svg" alt="Utiliser dans le Navigateur" height="56"></a>
</p>

[Plus d’options sur la page de téléchargement](https://skohscripts.github.io/Kairos/)

## En bref

- **Du machine learning, sur ton appareil, apprend
  combien de temps prennent vraiment tes tâches.** Une tâche au titre nouveau
  reçoit une durée d’après tes tâches faites qui lui ressemblent, avec une
  fourchette et la liste de ces tâches, et seulement une fois que cela fait
  mieux que la durée par défaut sur ton propre historique.
  [Comment ça marche](#machine-learning-sur-lappareil-pour-la-vraie-durée-de-tes-tâches).
- **Des habitudes, sur des bases scientifiques.** Fais d’une tâche récurrente
  quotidienne, de jours ouvrés ou hebdomadaire une habitude : Kairos propose
  l’heure où tu la fais déjà, puis ne la déplace plus, et une phrase « Après… »
  l’accroche à ta routine. De temps en temps, une question validée demande si tu
  le fais automatiquement, et ta courbe montre quand l’habitude est installée.
  Pas de série de jours, pas de culpabilité : un oubli isolé ne compte pas.
  Chaque affirmation est sourcée, dans l’appli et sur la
  [page des habitudes](https://skohscripts.github.io/Kairos/habitudes/).
- **La synchronisation entre tes appareils.** Lie le même
  fichier sur chaque appareil, dans un dossier Syncthing ou Nextcloud par
  exemple : Kairos le fusionne avec les données de chaque appareil, garde tout
  ce qui existe des deux côtés, et liste ce qui a été changé sur deux appareils
  à la fois. Sans compte, sans serveur : cette synchronisation n’utilise jamais le
  réseau.
- Il classe les tâches du jour par un score de priorité, affiché sur chacune,
  et explique ce score en un toucher.
- Il pose chaque tâche dans les trous de l’agenda, autour des réunions, avec
  une marge après chacune.
- Il protège des blocs de deep work et allège le creux de l’après-midi.
- Il chronomètre le temps réel, alerte en cas de dépassement, de chrono
  oublié ou de pause à prendre, et compare tes estimations au temps passé.

Le score de priorité vient de la méthode WSJF (« Weighted Shortest Job First ») :

```
              valeur(priorité) + criticité(échéance)
  score  =  ──────────────────────────────────────────
                   effort (points de Fibonacci)
```

- `valeur(priorité)` est exponentielle : `4^(2 − p)`, donc P0 = 16, P1 = 4, P2 = 1.
- `criticité(échéance)` monte en rampe à l’approche de l’échéance, ou de la
  date programmée si elle est plus proche. Une tâche en retard reste un palier
  à part : elle passe toujours devant, hors score.
- `effort` est la taille en points de Fibonacci (1 à 21).

Le petit et prioritaire passe donc devant le gros et lointain. Tous les poids
se règlent dans les **Réglages**.

> **Pourquoi « Kairos » ?** En grec, *καιρός* désigne le moment opportun,
> l’instant juste où agir, par opposition à *Chronos*, le temps qui défile.
> C’est le métier de l’outil : trouver le bon créneau pour chaque tâche. Nom de
> code : **14h55**, le creux post-déjeuner, l’heure la moins productive de la
> journée.

## Pourquoi j’ai construit Kairos

**Tu captures. Kairos décide.**

Les outils de todo gèrent une liste, mais ne la trient pas : la pile est
infinie. J’ai fusionné le développement agile, un outil de todo et la méthode
GTD pour que la liste évolue toute seule : tu te concentres sur GTD, et Kairos
te dit par quoi commencer, pour te décharger l’esprit. Pas d’IA : de
l’algorithmique locale qui s’affine avec l’usage, et indique toujours la tâche
à faire **maintenant**. D’un script Python en terminal à une application
Android, Windows, Linux, macOS et navigateur, reconstruite en Kotlin avec
Claude Code.

**[Lire l’histoire de Kairos](https://skohscripts.github.io/Kairos/histoire/)**

## Machine learning sur l’appareil, pour la vraie durée de tes tâches

Un modèle de machine learning qui apprend de tes tâches faites
combien de temps prendront les suivantes. Il est entraîné et exécuté entièrement
sur ton appareil : plus proches voisins sur ton historique, régression ridge en
repli, et une vérification sur tes propres données avant de changer quoi que ce
soit.

> **Une IA ? Non, du machine learning.** Pas de chatbot, pas de modèle géant,
> pas de cloud : juste du bon vieux machine learning, robuste et local, qui
> s’entraîne à chaque tâche que tu termines. Il ne garde que tes 500 dernières
> tâches faites et calcule 200 estimations en moins d’une seconde (mesuré à
> chaque build). Ton téléphone ne chauffera pas.

- **Par ressemblance, avec sa preuve.** Une tâche jamais faite (« Rapport
  trimestriel pour le conseil ») est comparée à tes tâches faites : mots du
  titre, type, points, projet. Sa durée est la médiane pondérée des plus proches,
  avec une fourchette (« ~45 min, entre 30 et 60 ») et la liste de ces tâches,
  leur temps réel et leur degré de ressemblance. Sans tâche proche, une petite
  régression sur le type et les points prend le relais, et le dit.
- **Seulement une fois qu’il a fait ses preuves.** Kairos rejoue le modèle sur
  tes 30 dernières tâches faites, sans lui montrer leur temps réel, et ne
  l’applique que s’il bat nettement la durée par défaut. Les Réglages montrent le
  résultat (« erreur médiane 12 %, contre 48 % pour la durée par défaut ») ;
  sinon l’estimation s’affiche « pas encore fiable » et ne change rien.
- **Ton rythme.** Si tu vas régulièrement moins vite le lundi matin ou plus vite
  le soir, il l’apprend de tes séances chronométrées et ajuste les tâches
  planifiées (« Ton rythme : +20 % le lundi »).
- **Il te tient au courant.** Quand des tâches faites déplacent l’estimation de
  tâches à faire, un bandeau (et au plus une notification par jour) le dit, avec
  l’avant et l’après. Les estimations saisies que le modèle conteste nettement te
  sont proposées à la revue, jamais changées sans toi.
- **Partout où la durée compte** : le plan de la journée, la carte
  « Maintenant », l’alerte de dépassement, le tri dans « À traiter », et les
  prévisions d’équipe, où chaque tâche estimée par le modèle est tirée dans sa
  propre fourchette apprise.
- **Privé et explicable par construction.** Rien n’est envoyé nulle part, pas de poids
  pré-entraînés, pas de boîte noire : seulement ton historique, et le même
  résultat au bit près sur Android, le bureau et le web. Mesuré sur des
  historiques simulés, il divise par plus de deux l’erreur médiane sur les titres
  nouveaux, et quand il n’y a rien à apprendre il reste à moins de 10 % de la
  durée par défaut. On peut le couper dans les Réglages.

### Comment l’estimation est choisie

Pour une tâche sans estimation saisie, Kairos suit ce chemin et s’arrête au
premier niveau dont la réponse est **fiable**. Un niveau qui a quelque chose à
dire mais trop peu d’exemples s’affiche « pas encore fiable », n’est jamais
appliqué, et la recherche continue.

```mermaid
flowchart TD
    begin(["Tâche à estimer"]) --> typed("Estimation saisie<br/>par toi ?")
    typed -- oui --> typedOk["Ton estimation l’emporte.<br/>Rien n’est calculé"]
    typed -- non --> guard("Apprentissage activé et tâche<br/>non reçue d’un manager ?")
    guard -- non --> fallback
    guard -- oui --> bySeries("1 · Même série :<br/>au moins 3 occurrences<br/>chronométrées ?")
    bySeries -- oui --> median["Médiane des 5 dernières,<br/>chronos oubliés écartés,<br/>arrondie à 5 min"]
    bySeries -- non --> byTitle("2 · Même titre :<br/>au moins 3 tâches<br/>chronométrées ?")
    byTitle -- oui --> median
    byTitle -- non --> corpus
    subgraph mdl["3 · Modèle, sur ton appareil"]
        corpus("Au moins 12 tâches faites<br/>et chronométrées ?")
        corpus -- oui --> neighbours("Au moins 3 voisins<br/>(ressemblance ≥ 25 %) ?")
        neighbours -- oui --> proof
        neighbours -- non --> regression("Type connu<br/>ou points ?")
        regression -- oui --> proof
        proof("Preuve : erreur ≤ 85 % de celle<br/>du défaut, sur tes 30 dernières<br/>tâches (≥ 6 testées) ?")
        proof -- oui --> pace["Facteur de rythme :<br/>jour et moment de la journée"]
    end
    corpus -- non --> fallback
    regression -- non --> fallback
    proof -- non --> fallback
    pace --> modelOk["Durée avec fourchette"]
    fallback["4 · Durée par défaut<br/>(30 min par défaut)"]
```

- **Ce qui compte comme exemple.** Tes tâches faites avec au moins 2 minutes de
  temps réel, dans le même espace (perso ou équipe). Une tâche reçue d’un
  manager n’est jamais estimée ainsi.
- **Niveaux 1 et 2.** Médiane des 5 dernières occurrences (Réglages :
  « occurrences considérées »), sans celles qui dépassent 3 fois la médiane (un
  chrono oublié), arrondie à 5 minutes. Fiable à partir de 3 exemples
  (Réglages : « occurrences nécessaires »). Une série suit une tâche récurrente
  même renommée ; les titres se comparent sans tenir compte de la casse ni des
  espaces autour.
- **Ressemblance (niveau 3).** Le titre pèse la moitié (mots entiers et groupes
  de trois lettres), le type 20 %, les points 20 %, l’étiquette de projet 10 %,
  comptés seulement sur ce que la tâche a renseigné. Les voisins sont les 5 plus
  proches, au-dessus de 25 %.
- **La preuve.** Le modèle est rejoué sur tes 30 dernières tâches faites, à
  chaque fois entraîné sur les seules plus anciennes. Au moins 6 doivent être
  testables, et son erreur médiane doit valoir au plus 85 % de celle de la durée
  par défaut. Si presque toutes tes tâches durent à peu près la durée par
  défaut, le modèle ne peut pas la battre et reste éteint : rien n’est perdu.
- **Ton rythme.** Un facteur par jour de la semaine ou par moment de la journée,
  appliqué aux seules estimations du modèle, seulement s’il est appris sur au
  moins 8 séances chronométrées du groupe, déplace l’estimation d’au moins 10 %
  et baisse nettement l’erreur. Il lui faut un jour planifié (et une heure fixe
  pour la partie « moment de la journée »).

**Ce que tu peux faire pour en tirer le meilleur**

| Tu peux | Ce que ça change |
|---|---|
| **Chronométrer tes tâches** avec le minuteur | Tout s’apprend des tâches faites et chronométrées : 3 suffisent pour une série ou un titre, le modèle démarre à 12. |
| **Renseigner type et points** | 20 % de la ressemblance chacun. Le repli par régression demande des points, ou un type utilisé sur au moins 3 tâches. |
| **Garder des titres cohérents** | Les mots du titre font la moitié de la ressemblance, et un titre identique est repris au niveau 2 sans le modèle. |
| **Ajouter une étiquette de projet** | 10 % de la ressemblance, quand la tâche en a une. |
| **Éviter les chronos oubliés** | Les durées au-delà de 3 fois la médiane sont ignorées. |
| **Planifier à une date, fixer une heure** | Le facteur de rythme demande un jour planifié, et une heure fixe pour le moment de la journée. |
| **Baisser « occurrences nécessaires »** | Les niveaux 1 et 2 répondent plus tôt (minimum 2), avec des estimations moins fiables. Les voisins restent à 3 au moins. |
| **Lire la ligne des Réglages** | « Erreur médiane 12 %, contre 48 % pour la durée par défaut » dit si la preuve est faite. |

## Installer

La [page de téléchargement](https://skohscripts.github.io/Kairos/) propose le
bon fichier pour ton système. Tous les fichiers, et leurs sommes de contrôle
(`SHA256SUMS`), sont aussi dans les
[releases GitHub](https://github.com/SKOHscripts/Kairos/releases).

<p>
  <a href="https://f-droid.org/packages/com.skohscripts.kairos/"><img src="site/badges/fr/fdroid.svg" alt="Disponible sur F-Droid" height="56"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/SKOHscripts/Kairos"><img src="site/badges/fr/obtainium.svg" alt="Disponible sur Obtainium" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-android.apk"><img src="site/badges/fr/apk.svg" alt="Télécharger l’APK (GitHub)" height="56"></a>
  <a href="https://apps.microsoft.com/detail/9MX45HFZ42TF"><img src="site/badges/fr/msstore.svg" alt="Disponible sur Microsoft Store" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-windows-x64.msi"><img src="site/badges/fr/windows.svg" alt="Télécharger pour Windows" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-linux-x64.deb"><img src="site/badges/fr/linux.svg" alt="Télécharger pour Linux" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-macos-arm64.dmg"><img src="site/badges/fr/macos.svg" alt="Télécharger pour macOS" height="56"></a>
  <a href="https://skohscripts.github.io/Kairos/app/"><img src="site/badges/fr/web.svg" alt="Utiliser dans le Navigateur" height="56"></a>
</p>

| Système | Fichier | Remarque |
|---|---|---|
| Android 8 ou plus récent | `Kairos-android.apk`, ou [F-Droid](https://f-droid.org/packages/com.skohscripts.kairos/) | Le même APK signé que sur F-Droid : on passera de l’un à l’autre sans désinstaller. |
| Windows 10 ou 11 | [Microsoft Store](https://apps.microsoft.com/detail/9MX45HFZ42TF) (« Kairos Planner ») | Signé par Microsoft, sans avertissement SmartScreen, mis à jour par le Store. Mêmes données que le `.msi`. |
| Windows 10 ou 11 | `Kairos-windows-x64.msi` | Installation pour l’utilisateur courant, sans droit administrateur. |
| Windows, poste verrouillé | `Kairos-windows-x64-portable.zip` | Dézipper, lancer `Kairos.exe` : rien n’est installé. Kairos propose ses raccourcis (menu Démarrer, Bureau). |
| Linux (x86-64) | `Kairos-linux-x64.deb`, ou `Kairos-linux-x64-portable.tar.gz` | Version portable : Kairos propose de s’ajouter au menu des applications, avec son icône. |
| Arch Linux (x86-64) | [AUR `kairos-bin`](https://aur.archlinux.org/packages/kairos-bin) : `yay -S kairos-bin` | Mis à jour par ton gestionnaire de paquets (`yay -Syu`), comme le reste du système. |
| macOS | `Kairos-macos-arm64.dmg` (Apple Silicon), `Kairos-macos-x64.dmg` (Intel) | |
| Navigateur | [Kairos en ligne](https://skohscripts.github.io/Kairos/app/) | Edge ou Chrome récents ; rien à installer. |

**Première installation.**

- **macOS** : l’application n’est pas notariée par Apple, donc macOS la bloque
  au premier lancement. Ouvre Réglages Système → Confidentialité et sécurité et
  clique sur « Ouvrir quand même » à côté de Kairos, puis confirme (jusqu’à
  macOS 14, un clic droit sur Kairos puis « Ouvrir » suffit aussi).
- **Windows** : la version du Microsoft Store s’installe sans avertissement et se
  met à jour seule. Avec le `.msi` ou le zip, qui ne sont pas signés, SmartScreen
  peut afficher « Windows a protégé votre ordinateur » : « Informations
  complémentaires », puis « Exécuter quand même ».
- **Android** : autoriser l’installation depuis le navigateur ou le
  gestionnaire de fichiers quand Android le demande (inutile depuis F-Droid).

**Mises à jour.** Sur Android, par F-Droid ou un nouvel APK ; avec un APK
installé à la main, Réglages → Général → Mises à jour montre ta version et « Voir
la dernière version » ouvre la page de téléchargement (Kairos ne se connecte
toujours pas). Sur
le bureau, Kairos vérifie toutes les 6 heures s’il existe une nouvelle version
et l’annonce dans un bandeau (« Télécharger » ouvre sa page) ; réglage dans
Réglages → Général → Mises à jour. Installé depuis l’AUR, Kairos laisse ce soin à ton
gestionnaire de paquets et ne vérifie jamais lui-même. La version web est toujours la dernière.

## Fonctionnalités

### Notes (capture)

Un écran pour se décharger l’esprit sans réfléchir à la structure : un seul
champ de texte libre, aucune priorité ni échéance à choisir sur le moment
(Ctrl/Cmd+Entrée capture sans lâcher le clavier). Quand une idée est prête,
**« → Tâche »** la convertit : la première ligne devient le titre, le reste la
description, et la tâche arrive dans « À traiter ». La note est archivée,
jamais perdue. Une note peut aussi être modifiée, archivée sans suite ou
supprimée.

- **Partager vers Kairos** (Android) : partage un article, un lien ou un texte
  depuis n’importe quelle appli et choisis Kairos. Il devient aussitôt une note,
  sans ouvrir Kairos : le titre de la page en première ligne, le lien dessous ;
  « → Tâche » donne donc une tâche au nom de l’article. Rien n’est téléchargé. On
  peut aussi partager des images.
- **Images dans les notes** : ajoute jusqu’à quatre images à une note quand tu la
  captures ou la modifies : depuis la galerie ou l’appareil photo sur Android, un
  fichier sur le bureau et le web, ou le presse-papiers partout (Ctrl/Cmd+V dans le
  champ, ou « Coller depuis le presse-papiers »). Chaque image est réduite
  (1 600 px, JPEG) et perd ses métadonnées, lieu compris ; un toucher l’ouvre en
  plein écran. Les images suivent tes données : export, sauvegardes et
  synchronisation par fichier lié. « → Tâche » les garde sur la note d’origine,
  que la fiche de la tâche relie.
- **Notes vocales** : enregistre jusqu’à quatre notes vocales de deux minutes dans
  une note, depuis Notes sur Android, le bureau et le web, ou sur Android d’un
  toucher depuis la tuile « Note vocale » des réglages rapides (Réglages → Général →
  « Ajouter la tuile »). Chaque note vocale a son lecteur. Les enregistrements sont
  encodés sur ton appareil (Opus, environ 240 Ko pour deux minutes), jamais envoyés,
  et suivent tes données comme les images. Android demande le micro au premier
  enregistrement.
- **GTD expliqué** : Kairos suit GTD (capturer, clarifier, organiser, faire le
  point, faire). Chaque écran dit de quelle étape il s’agit, et « La méthode GTD »
  sur Notes explique les cinq étapes, où elles sont dans Kairos et ce que Kairos
  fait autrement (il calcule l’ordre lui-même ; Notes est aussi ta liste « un jour
  peut-être »).

### Tâches

- **Capture en une ligne** : la tâche arrive dans « À traiter », le champ
  reste prêt pour la suivante.
- **Édition complète** : titre, description, priorité, points, échéance, date
  programmée, projet, durée estimée, type, récurrence, heure fixe, lien,
  sous-tâches, bloqueurs. Un seul « Enregistrer ». Les champs date ont un
  sélecteur de date, des raccourcis (aujourd’hui, demain, lundi prochain, dans
  une semaine) et une saisie souple (`2026-9-30`, ou `30/09/2026`).
- **Sous-tâches modifiables** : la fiche d’une tâche liste ses sous-tâches pour
  les renommer, les cocher ou les supprimer, en plus d’en ajouter.
- **Raccourcis clavier** (bureau et web) : `N` pour capturer, `/` pour
  chercher.
- **Sous-tâches** : découpent un travail (là où « Bloquée par » en enchaîne de
  distincts ; les deux sont dans la section « Découpage et enchaînement » de la
  fiche). Seules les feuilles sont planifiées. Une sous-tâche n’est jamais moins
  prioritaire que sa mère (monter la mère la monte) et, sans échéance propre,
  est planifiée avec celle de sa mère ; elle ne finit jamais plus tard. La mère
  affiche son avancement n/m et la somme des durées et du temps passé de ses
  sous-tâches ; les lignes montrent toute la lignée (« A › C › D »). Un
  interrupteur enchaîne les nouvelles sous-tâches en file, dans l’ordre des
  lignes : chacune attend la précédente (il retient le dernier choix).
- **Récurrence** : quotidienne, jours ouvrés, hebdomadaire, mensuelle (terminer
  une occurrence crée la suivante), et « le N du mois » (décalée au jour ouvré
  précédent si week-end ou férié).
- **Habitudes** : fais d’une tâche récurrente quotidienne, de jours ouvrés ou
  hebdomadaire une habitude, avec une heure fixe (Kairos propose l’heure où tu la
  fais d’habitude, puis ne la déplace plus) et une phrase « Après… » facultative
  qui l’accroche à ta routine. De temps en temps, quand tu la coches, Kairos pose
  une question validée : « c’est quelque chose que je fais automatiquement », de
  1 à 7. Tes réponses tracent sa courbe ; Kairos dit « installée » quand elles
  restent hautes, et ne compte jamais de jours d’affilée. Réglages →
  Planification → Habitudes explique la démarche et donne les sources
  scientifiques de chaque affirmation (pas de « 21 jours » : il faut des
  semaines à des mois). Les mêmes sources sur la
  [page des habitudes](https://skohscripts.github.io/Kairos/habitudes/).
- **Mois sautés** : si Kairos n’a pas été ouvert pendant un mois entier, une
  tâche « le N du mois » n’a pas d’occurrence ce mois-là. La vue Jour
  d’aujourd’hui le dit alors, une ligne par série (« 2 occurrences mensuelles
  ont été sautées : Note de frais ») : les recréer (déjà en retard) ou les
  ignorer, avec annulation. Rien n’est recréé sans demander.
- **Décaler et déplacer** : le bouton calendrier d’une ligne de tâche propose
  d’abord **« Décaler au prochain jour ouvré »** (l’échéance passe toujours à
  un jour ouvré, et la tâche quitte « Aujourd’hui » jusque-là), puis des dates
  où la programmer (demain, lundi prochain, dans une semaine, ou une date au
  choix) sans toucher son échéance, avec annulation.
- **Bloqueurs** : après avoir bloqué une tâche, Kairos dit où elle est allée
  (« Bloquées » s’ouvre) ; la tâche qui bloque porte un badge « Bloque … ». Une
  recherche retrouve la tâche à attendre dans une longue liste.

### « À traiter »

Une tâche n’entre dans le tri qu’une fois sa **priorité** et ses **points**
posés, en un toucher sur des pastilles qui disent ce que vaut chaque choix
(**P0 Critique**, **P1 Important**, **P2 Utile** ; de « 1 trivial » à
« 21 énorme »). « Comment qualifier ? » rappelle la règle. Le **type** se choisit
aussi sur place. Une fois priorité, points et type posés, une tâche sans durée
reçoit la médiane de son type (ou de ses points) d’après tes tâches terminées,
annoncée avec « Annuler » ; une durée saisie n’est jamais touchée. Dans le
backlog d’équipe, « À qualifier » propose la **catégorie** de la même façon, et
son estimation vient des seules tâches d’équipe terminées.

### Ordonnancement

- **Score** affiché sur chaque tâche ; **« Pourquoi à cette place ? »** détaille
  le calcul : ce que vaut la priorité, ce que l’échéance ajoute, l’effort qui
  divise le tout.
- **Placement** : les tâches sont posées dans les trous de la journée avec
  leur durée, une marge après chaque réunion, le débordement signalé. Une
  tâche **épinglée** à une heure n’est jamais déplacée ; un conflit est
  signalé. Une tâche **programmée** plus tard reste masquée, sauf si son
  échéance approche.
- **Points de Fibonacci** : une taille relative (1, 2, 3, 5, 8, 13, 21). Le
  guide « Comment estimer les points ? » montre, pour chaque palier, le temps
  réel médian de tes propres tâches terminées et deux exemples ; l’édition
  suggère une durée d’après ton historique.
- **Conseil de découpage** : quand tes tâches terminées montrent qu’un niveau
  de points est mal estimé (temps réels dispersés de plus de ×2,5, estimations
  décalées de plus de ×1,5, ou moins de 5 tâches pour le savoir), la fiche
  conseille de découper en sous-tâches, avec un bouton qui ouvre le champ. Le
  seuil est le tien : 8 points peut être fiable et 5 non. Jamais à 1 ou 2 points.
- **Noms des niveaux** (Réglages → Planification) : appelle les priorités et
  les points avec tes mots (« Urgent », S/M/L…). Le badge montre ton nom, la
  fiche et le guide le montrent avec sa valeur (« M (3) ») ; P0 reste rouge et
  Kairos calcule toujours avec les valeurs.
- **Creux de l’après-midi (14h55)** : pendant une fenêtre réglable (13 h → 16 h
  par défaut), Kairos évite d’y placer les tâches complexes et y fait remonter
  les légères. Les échéances et le chemin critique priment toujours ; le score
  affiché ne change pas.
- **Horaires par jour de la semaine** (Réglages) : chaque jour peut garder la
  journée de travail habituelle, avoir ses propres heures, ou être un jour libre
  où rien n’est planifié automatiquement (les tâches épinglées gardent leur
  heure). Rien ne change tant que tu n’en règles pas un.
- **Plusieurs plages et contextes** (Réglages) : un jour peut avoir plusieurs
  plages de travail (matin, soir…), et une plage peut être réservée à un
  contexte (« Travail », « Maison ») qui regroupe des types de tâche. Une tâche
  ne va que dans une plage de son contexte ; une tâche sans contexte va
  partout, et un contexte sans plage ce jour-là le dit sur ses tâches. Rien ne
  change tant que tu n’en règles pas.
- **Durées apprises** : une tâche sans estimation reprend la médiane du temps
  réellement passé sur ses dernières occurrences chronométrées (une tâche
  récurrente, ou des tâches de même titre) dès qu’il y en a assez. Elle
  s’affiche `~45 min` avec sa source dans « Pourquoi à cette place ? », et une
  estimation saisie l’emporte toujours. On peut la couper ou la régler dans les
  Réglages.
- **Estimation par machine learning** : un modèle de machine learning
  entraîné sur l’appareil donne à une tâche au titre nouveau une durée d’après
  tes tâches faites qui lui ressemblent (mots du titre, type, points), avec une
  fourchette (« entre 30 et 60 min ») et la liste de ces tâches avec leur temps
  réel. Il ne s’applique qu’une fois qu’il fait mieux que la durée par défaut
  sur tes dernières tâches, ce que montrent les Réglages. Il apprend ton rythme
  selon le jour et l’heure, te prévient quand les estimations changent et propose
  de revoir les estimations saisies qu’il conteste. Tout se calcule sur
  l’appareil, à partir de ton seul historique
  ([détails](#machine-learning-sur-lappareil-pour-la-vraie-durée-de-tes-tâches)).
- **Fin probable d’une tâche** : « quand sera-t-elle finie ? » Kairos rejoue
  ta file de tâches avec le temps que tu chronomètres vraiment sur tes
  8 dernières semaines, jours sans travail compris, et des durées tirées dans
  leurs fourchettes ; « Pourquoi à cette place ? » donne alors une fourchette
  (« entre mar. 17/11 et ven. 20/11, si rien de plus urgent n’arrive »), jamais
  une date seule, et combien de fois l’échéance est tenue. La vue Semaine dit
  ce qu’une semaine peut réellement contenir (« Réaliste : 12 h à 22 h »), le
  chrono ce qu’ont pris les tâches comparables quand la tienne dérape, une
  tâche qui traîne combien de ses semblables ont fini par être faites, et les
  prévisions d’équipe donnent à chaque tâche sa fourchette de fin et sa marge.
  Les fourchettes sont vérifiées sur tes dernières tâches faites et ajustées
  pour tenir 8 fois sur 10. Avant de dire oui à une tâche de plus, « Et si
  j’accepte ? », dans la fiche, rejoue la file sans elle puis avec elle et
  nomme les échéances qu’elle mettrait en danger. Rien n’est affiché sans
  assez d’historique chronométré, et rien n’est jamais écrit dans une tâche.
- **Chronos à vérifier** : un chrono oublié fausse tout ce qui apprend de ton
  temps réel. Dans les Stats, « Chronos à vérifier… » liste les sessions bien
  plus longues que ce que leur tâche prend d’habitude (plus de trois fois, et
  au moins une heure de plus) et propose de les ramener à la durée
  habituelle ; rien n’est coché d’office, et « Annuler » rend les durées
  d’avant.
- **Bilan de la semaine et du mois** : dans les vues Semaine et Mois, la carte
  « Bilan » résume la période en quatre chiffres (tâches faites, temps
  chronométré, temps en réunion, ce qui reste à échéance) ; « Détail » liste
  ce qui a été fait avec son temps, ce qui a avancé, les réunions et créneaux
  regroupés par titre, et ce qui reste. « Copier le bilan » le met en texte
  dans le presse-papiers, prêt pour la réunion hebdomadaire.
- **Ce que Kairos apprend** : dans l’onglet Bilan (ex-Semaine), une seconde
  carte dit où en est le modèle des durées : tâches apprises, son erreur
  médiane face à la durée par défaut, combien de fois le temps réel est tombé
  dans sa fourchette, et comment il a convergé semaine après semaine,
  reconstruit tel qu’il était à chaque date. Elle dit aussi comment tes
  estimations ont tenu sur la période et quelles durées saisies le modèle
  conteste.
- **Ce qui traîne** : une tâche sans date ne s’enfonce plus pour toujours sous
  les tâches datées : plus vieille que 4 de tes tâches sans date sur 5 une fois
  faites, elle compte comme si elle était due (une échéance implicite, apprise
  de ton rythme, 30 jours tant que l’historique ne suffit pas ; pour son score
  seulement, jamais « en retard » ; réglable, 0 la coupe). Dans l’onglet Bilan, la liste « Backlog,
  sans date » met les plus anciennes d’abord, compte et signale celles qui
  traînent, et un toucher en programme une, aujourd’hui compris.
- **Jours ouvrés et fériés** : jours fériés de ton pays intégrés, dates
  supplémentaires dans les Réglages.
- **Les jours fériés de ton pays** : Réglages → Journée et horaires → Jours
  fériés choisit le pays (Allemagne, Autriche, Belgique, Canada, Espagne,
  États-Unis, France, Irlande, Italie, Luxembourg, Royaume-Uni, Russie,
  Suisse) ; ses fériés nationaux, jours de remplacement compris, sont sautés
  par les tâches et créneaux « jours ouvrés », le planning et la capacité de
  l’équipe, hors ligne. Une nouvelle installation part du pays de l’appareil.
- **Les fériés d’un calendrier** : dans Réglages → Données → Calendriers, un
  calendrier importé (fichier, lien ou CalDAV) peut compter ses journées entières
  comme fériés : fermetures de l’entreprise, vacances scolaires, fériés
  régionaux. Ils sont sautés comme ceux du pays.

### Dépendances

« Bloqué par » : une tâche dont un bloqueur est encore à faire sort du planning
(section « Bloquées », levée automatique). Un bloqueur d’une tâche urgente
remonte dans l’ordre (chemin critique). Les cycles sont refusés.

### Créneaux et deep work

- **Créneaux occupés** (réunions, déjeuner…), ponctuels ou récurrents
  (quotidien, jours ouvrés, hebdomadaire), modifiables et supprimables.
- **Créneaux « jours ouvrés » sans les fériés** : un créneau « jours ouvrés »,
  comme le point quotidien, saute les jours fériés et les jours de repos
  ajoutés, comme une tâche « jours ouvrés ».
- **Créneaux mensuels, un jour à part** : un créneau peut revenir chaque mois,
  un jour donné (« le 15 », ramené au jour ouvré précédent comme une tâche
  mensuelle) ou un jour de la semaine (« le 3e mardi », « le dernier vendredi »).
  Sur tout créneau récurrent, « Seulement celle-ci » saute ce jour ou en change
  le titre et les heures pour ce jour seulement ; « Rétablir » remet la série.
- **Import de calendrier** : Réglages → Données → Calendriers → « Importer un
  calendrier… » (ou Importer) lit un fichier `.ics` (Outlook, Google Agenda,
  Thunderbird, Nextcloud…). Un aperçu vient d’abord ; chaque événement devient
  un créneau occupé en lecture seule dans ton fuseau horaire (événements répétés
  dépliés sur les 6 prochains mois, annulés et « disponible » écartés, provisoires
  gardés, titres masquables), et ceux sur la journée entière un badge sur le
  jour, sans bloquer de temps. La description, le lieu et les participants ne
  sont jamais gardés. « Réimporter » remplace les créneaux du calendrier à
  partir d’aujourd’hui, jamais les tiens ; « Retirer » l’enlève tout entier ; un
  créneau importé se supprime seul. Sans compte ; l’import du fichier n’utilise jamais
  le réseau.
- **Calendriers du téléphone** (Android) : Réglages → Données → « Utiliser les
  calendriers du téléphone » montre les événements des calendriers cochés
  (Google, Exchange, DAVx⁵, ICSx⁵, Outlook avec « Synchroniser les
  calendriers ») en créneaux occupés en lecture seule, lus en direct, jamais
  stockés ni exportés. Kairos ne demande l’accès au calendrier qu’à ce moment
  (une permission facultative, pas une permission réseau).
- **Connexions en ligne** : Réglages → Données permet de s’abonner à un lien
  ICS après consentement et aperçu. La synchronisation reste en lecture seule,
  peut être suspendue ou lancée à la main, et garde le lien sur cet appareil.
  Dans la version web, seuls les serveurs qui autorisent les pages web à lire
  le calendrier fonctionnent (souvent ni Outlook ni Google), et le lien est
  gardé dans le navigateur.
- **Calendriers CalDAV** (Android, bureau) : Réglages → Données → Ajouter une
  connexion → Serveur CalDAV (Nextcloud, Radicale, Fastmail…). Kairos liste
  les calendriers du serveur, aucun coché ; tu choisis ceux à lire, tu vérifies
  l’aperçu, puis ils se synchronisent en lecture seule comme un lien. Le mot
  de passe reste chiffré sur cet appareil ; un mot de passe d’application est
  préférable.
- **Deep work** : un créneau réservé à une seule tâche, la plus urgente ; les
  autres le contournent.
- **Frise** de la journée : planifié, occupé, épinglé, deep work, conflits, et
  un rail du temps réellement chronométré.

### Temps réel et alertes

- **Chrono par tâche** (un seul à la fois), en direct sur la ligne, dans
  « Maintenant », la carte « En ce moment » et le titre de la fenêtre ; il
  survit à la fermeture de l’application et au redémarrage du téléphone. Le
  temps passé se corrige dans la fiche (« Dates et temps ») : à la hausse pour
  du travail non chronométré, à la baisse après un chrono oublié (les sessions
  les plus récentes sont raccourcies, avec annulation).
- **Trois alertes** : dépassement de l’estimé, chrono oublié, pause
  suggérée. Un bandeau dans l’application, et une notification système :
  Android (notification permanente avec chronomètre, même application
  fermée), zone de notification du bureau, notification du navigateur.
- **Garde-fou du chrono** : un chrono oublié s’arrête seul après 4 heures
  (Réglages → Chrono et statistiques, 0 = jamais), à cet instant précis, même
  Kairos fermé ou le téléphone éteint. Un bandeau ou une notification le dit. La
  tâche ne reçoit jamais une nuit de temps non travaillé.
- **Cloches du pomodoro** (Réglages → Chrono et statistiques, désactivées par
  défaut) : une cloche légère quand vient la pause, deux quand un chrono est
  oublié, une pour l’estimation dépassée ou l’arrêt automatique. On les distingue
  sans regarder, sur Android (même application fermée), le bureau et le web.
- **Le temps passé en un toucher** : coche une tâche faite sans le chrono et
  Kairos demande combien de temps elle a pris (15 min, 30 min, 45 min, 1 h, 2 h
  ou une autre valeur), avec « Annuler ». Des coches à moins d’une minute
  d’écart ne posent pas la question. Le Bilan liste les tâches faites ces 7
  derniers jours encore sans temps, un toucher chacune, ou « Ignorer ». Chrono
  lancé, « Fait, suivante » coche la tâche et lance le chrono sur la suivante
  du plan. Plus de temps réels, ce sont des durées apprises plus justes (Réglages
  → Chrono et statistiques, activé par défaut).
- **Dérangements** : tu viens d’être dérangé ? « Dérangé » sur la carte
  « Maintenant » (ou la touche `D` sur le bureau et le web) le dit en un geste,
  après coup : à peu près combien de temps (2 min à 1 h, ou une autre valeur),
  par quoi si tu veux (quelqu’un, un appel, un message, toi-même) et, au besoin,
  une note. Un chrono en cours est mis en pause après coup : le temps des tâches
  reste leur vrai temps. Les statistiques montrent combien, le temps perdu, sa part
  du temps de travail mesuré, quand et d’où, la plus longue plage calme et les
  créneaux de deep work dérangés ; le Bilan ajoute une ligne. Avec assez
  d’historique, les dérangements habituels sont retranchés du temps disponible, de
  la frise et de la prévision par tâche ; les créneaux de deep work sont supposés
  non dérangés.
- **Ta journée** : une carte en tête de la vue Jour présente ta journée le matin,
  puis le reste de ta journée : les tâches restantes et leur estimation, ce qui
  est fait et le temps travaillé, les échéances du jour et de la semaine, le temps
  disponible, la part des dérangements habituels et le temps effectif qui reste,
  et si ça tient. Sinon, elle propose de réserver un créneau de deep work en un
  toucher (avec « Annuler »), ou nomme une tâche à reporter. Elle se replie en
  une ligne et ne disparaît jamais ; la notification du récapitulatif du jour
  porte les mêmes chiffres.
- **Rappels** (Réglages, désactivés par défaut) : une notification quelques
  minutes avant une tâche à heure fixe et, si tu le veux, quand le plan passe à
  la tâche suivante. Sur Android même Kairos fermé (quelques minutes de retard
  possibles téléphone en veille, aucune permission de plus) ; sur le bureau et
  le web tant que Kairos est ouvert.
- **Récapitulatif du jour** (Réglages, désactivé par défaut) : une notification
  « Ta journée » à l’heure choisie, avec le nombre de tâches et de créneaux que
  le plan prévoit et les trois premières tâches avec leur heure ; rien un jour
  où rien n’est prévu. Un toucher ouvre la vue Jour.

### Vues

- **Jour** : « Maintenant », agenda ordonné, sections « À traiter »,
  « Bloquées », « Programmées plus tard », filtres (dont « Incomplètes » :
  les tâches sans type, sans points ou sans durée), backlog, frise ; badge
  « traîne depuis N j » et bandeau de surcharge de P0. On peut regarder un
  autre jour.
- **Widgets de l’écran d’accueil** (Android) : « Maintenant » montre la tâche du
  moment, ses heures et la suivante, avec « Fait » (deux touchers pour
  confirmer), le chrono et la capture ; « Journée » liste la journée heure par
  heure, les échéances en tête et les tâches faites barrées. Aux couleurs de
  l’application, sans permission de plus ; un toucher ouvre la vue Jour.
- **Semaine** : sept jours (échéances, tâches programmées, tâches faites, créneaux), temps réel de
  la semaine par type.
- **Déplacer depuis la semaine** : toucher une tâche de la vue Semaine la
  déplace vers un autre jour (fériés et jours libres signalés), avec « Annuler ».
- **Mois** : la bascule « Mois » de la vue Semaine montre le mois entier, une
  case par jour avec le nombre de tâches prévues, un drapeau pour les échéances,
  un avertissement pour les journées trop chargées et une icône pour les fériés et
  jours libres, et la même information en listes dessous ; toucher un jour l’ouvre.
- **Statistiques** : débit hebdomadaire, calibration des estimations (temps
  réel médian par palier, biais), temps par type, flux, complétude. L’effectif
  est affiché ; un petit échantillon est marqué « peu fiable ».
- **Des statistiques à ta façon** : à resserrer par période (4, 8, 12 semaines
  ou tout) et avec la même recherche et les mêmes filtres que la vue Jour
  (type, projet, priorité…) ; rien n’est enregistré. « Exporter… » enregistre
  ce que l’écran montre : les tableaux dans un fichier CSV (prêt pour un
  tableur), ou une carte en image PNG avec sa date, sa période et son filtre.
- **Évolutions** (Statistiques) : le temps chronométré jour par jour (semaine
  par semaine au-delà de 8 semaines) et le biais d’estimation semaine par
  semaine, chaque graphique avec son résumé écrit et son effectif.
- **Corriger les estimations** (Statistiques) : remplace l’estimation de tâches
  terminées et chronométrées par le temps réellement passé, après un aperçu où
  l’on décoche celles à garder ; « Annuler » rend les anciennes estimations.
- **Quand tu travailles chaque type** (Statistiques) : pour chaque type de
  tâche, les tranches de 2 h où tu travailles vraiment (d’après tes sessions de
  chrono), comparées à ton rythme habituel. Cette carte observe seulement.
- **Tes heures les plus efficaces** (Statistiques) : pour chaque type, la
  tranche où tu le finis le plus vite au regard de tes estimations ; les
  Meilleures heures peuvent s’en servir (mesurer par l’efficacité, ou les deux).
- **Meilleures heures** (Réglages, désactivé par défaut) : le planning préfère,
  entre des tâches de score voisin, les heures où tu travailles d’habitude chaque
  type, celles où tu le finis plus vite que prévu, ou les deux (détectées avec le
  chrono, force Faible / Moyenne / Forte), ou l’heure préférée que tu donnes à un
  type. Les tâches en retard et l’urgence passent
  toujours avant ; la vue Jour dit quand cela a joué.

### Données

- Tout reste sur l’appareil, sans compte. Le réseau ne sert qu’aux **connexions en
  ligne** facultatives (Réglages → Données, désactivées par défaut, un
  consentement par calendrier), pour lesquelles Android déclare la permission `INTERNET`,
  et, sur le bureau, à la vérification des mises à jour (Réglages → Général → Mises à
  jour). Détail dans la [politique de confidentialité](https://skohscripts.github.io/Kairos/en/privacy/)
  (en anglais).
- **Export et import** JSON (Réglages → Données) ; une sauvegarde automatique
  précède chaque import.
- Sur le bureau, le **dossier des données** peut changer (Réglages → Données →
  « Changer de dossier… », pour un dossier synchronisé ou chiffré) ou être fixé
  au lancement avec `--data-dir=<dossier>` ; il sert au prochain démarrage, et
  tes données sont copiées, jamais déplacées. Réglages → À propos →
  **Diagnostic** : un journal local facultatif (désactivé par défaut, sans le
  contenu de tes tâches) et « Copier le diagnostic » pour un rapport de bug.
  La vérification des mises à jour suit le proxy du système.
- **Fichier lié** : sur le bureau et Android aussi, Réglages → Données →
  « Créer un fichier » tient à jour une copie de tes données (un export, qui
  s’ouvre partout) dans le dossier de ton choix, par exemple un dossier
  Syncthing ou Nextcloud, écrite 2 secondes après chaque changement. Quand
  un autre appareil a modifié le fichier, Kairos le fusionne avec tes
  données au lieu de s’arrêter.
- **Synchronisation entre appareils** : lie le même fichier sur chaque
  appareil (Réglages → Données → « Créer un fichier » sur le premier, « Ouvrir
  un fichier Kairos » puis « Fusionner » sur les autres). Chaque changement est
  fusionné champ par champ : deux appareils qui changent des champs différents
  d’une tâche gardent chacun le leur, une tâche supprimée sur l’un et modifiée
  sur l’autre est conservée et signalée, et une valeur changée des deux côtés
  avant qu’ils se rencontrent va dans **À revoir** (garder celle-ci ou prendre
  l’autre). La première rencontre de deux appareils demande avant de fusionner ;
  les suivantes sont silencieuses et disent en une ligne ce qui a changé. Un
  chrono lancé se voit sur chaque appareil, et une sauvegarde précède une fusion
  qui modifie ou supprime. « Fusionner un fichier Kairos… » fusionne n’importe
  quel export à la main, sur toutes les plateformes. L’espace Équipe n’est
  jamais synchronisé. Mets d’abord tous tes appareils à jour en 4.0.
- **Version web** : données enregistrées dans le navigateur, et, dans Edge ou
  Chrome, **liées à un fichier** tenu à jour à chaque modification.
- **Langues** : l’interface parle **anglais, français, espagnol, allemand, russe
  et italien**. Kairos suit la langue du système quand elle en fait partie
  (l’anglais sinon), ou celle que tu choisis dans Réglages → Général → Langue.
  Les dates, les heures et les nombres la suivent, ainsi que les tâches d’exemple
  d’une première installation. Une autre langue ? Voir
  [Traduire Kairos](#traduire-kairos).

### S’y retrouver

- Kairos s’ouvre sur la page **Accueil**, premier onglet de la navigation :
  elle rappelle à quoi sert Kairos et ce qu’il sait faire, avec un accès
  direct à chaque écran ; elle explique aussi comment travailler avec un
  manager ou une équipe.
- Les **Réglages** s’ouvrent par la roue crantée, en haut à droite de chaque
  écran.
- **Réglages par catégorie** : chaque catégorie a son icône et le résumé de ce
  qu’elle contient ; en fenêtre large, la liste et la catégorie sont côte à côte.
- Un bouton **« ? »** en haut de chaque écran : l’aide de l’écran où tu te
  trouves, l’accès à l’Accueil et à la visite guidée.
- Une **visite guidée** pas à pas (six étapes), proposée au premier
  lancement et à revoir quand on veut ; une seconde visite présente l’espace
  Équipe quand il est activé.
- **Première tâche guidée** : au premier lancement (ou depuis la vue Jour tant
  que tu n’as aucune tâche à toi), Kairos te guide dans la vraie fiche d’une
  tâche, champ par champ (titre, priorité, points de Fibonacci, type,
  dates et temps, découpage), puis te montre où elle se place dans la
  journée et te félicite une fois qu’elle est réellement créée. Rien n’est
  écrit si tu renonces.
- **Démonstration interactive** : « Essayer en démonstration » dans
  « Découvrir Kairos » ouvre les vrais écrans sur des exemples jetables, en
  mémoire, et te guide pour capturer, qualifier, chronométrer et déplacer une
  tâche. Chaque étape propose « Faire pour moi » ou « À moi de jouer » ;
  un bandeau et « Quitter » restent visibles, et tes données ne sont jamais
  touchées.
- **Découvrir Kairos** : des chapitres sur chaque fonctionnalité (Réglages,
  aide ou Accueil), à rouvrir quand tu veux, et une section **« Nouveau dans
  cette version »** sur l’Accueil.
- **Le guide se souvient** : un chapitre lu jusqu’au bout est coché, « Nouveau
  dans cette version » reste masqué pour la version une fois fermé, et « Voir
  l’écran » défile jusqu’à l’endroit dont parle la carte et le met en valeur un
  instant. Réglages → À propos → « Revoir le guide depuis le début » fait tout
  revenir.
- **Récurrente et Réglages pas à pas** : dans « Découvrir Kairos », « Créer ma
  première tâche récurrente » te guide dans la vraie fiche et montre, pour
  chaque règle, la prochaine échéance qu’elle produirait ; « Régler Kairos pas à
  pas » passe par la journée de travail, les horaires, les contextes et les
  meilleures heures, une carte à la fois, et n’enregistre rien avant que tu
  appuies sur Enregistrer.
- **Donner un avis** : depuis l’aide (« ? ») ou « À propos et guide », un court
  formulaire (titre, contexte, besoin, observation ou commentaire) ouvre une
  issue préremplie sur GitHub, dans ton navigateur, avec la version de Kairos et
  ta plateforme déjà indiquées ; il reste à te connecter à GitHub et à
  l’envoyer. Kairos n’envoie rien lui-même.
- **Des conseils au bon moment** : de temps en temps, et seulement quand c’est
  utile, Kairos te propose une chose à regarder, avec tes chiffres : tes
  statistiques une fois assez de tâches chronométrées, un réglage (horaires,
  rappels, thème sombre…) ou une fonctionnalité pas encore essayée, et dans
  l’espace Équipe un membre surchargé ou des tâches à surveiller. « Montre-moi »
  t’emmène à l’endroit, « Plus tard » le ramène dans deux semaines, « Ne plus me
  le proposer » l’écarte. Jamais plus d’un par jour et de deux par semaine, rien
  les trois premiers jours, jamais pendant un chrono, une visite ou un autre
  dialogue ; l’interrupteur « Conseils » de Réglages → À propos les coupe.

### Gestion d’équipe (facultative)

- À activer dans **Réglages → Équipe** ; désactivée, rien ne change dans
  Kairos. Activée, un sélecteur **Perso | Équipe** apparaît en haut.
- **Première tâche d’équipe guidée** : depuis « Découvrir Kairos » (espace
  Équipe activé), Kairos te guide dans la fiche d’une tâche d’équipe, champ par
  champ (titulaire et sa charge, priorité et taille, effort, échéance,
  catégorie), puis dit où la tâche est arrivée. Rien n’est écrit si tu renonces.
- **Membres** : quotité, heures par jour (ou des heures différentes du lundi
  au vendredi, un jour à 0 étant libre, pour une semaine de quatre jours),
  absences ; « C’est moi » fait
  apparaître dans votre vue Jour les tâches d’équipe qui vous sont
  assignées.
- **Backlog d’équipe** trié par le même score WSJF, catégories = types de
  tâche.
- **Assignation** et **réaffectation** des tâches aux membres, une à une ou en
  lot.
- **Suivi** : une ligne par membre (en cours, à faire, faites), avancement
  par pas de 10 %, signaux « en retard », « sans avancement », « ballottée »,
  limite de tâches en cours ; **historique** complet de chaque tâche.
- **Charge** : capacité de chacun (quotité, absences, jours fériés, taux de
  focus), charge et taux par membre, pour l’équipe et par catégorie, date
  de fin prévue de chaque tâche et échéances en danger ;
  **suggestion de répartition** du backlog, à accepter ligne à ligne.
- **Prévisions** par simulation (Monte Carlo) sur l’historique réel de
  l’équipe : date de fin à 50, 85 et 95 % de chances, probabilité de tenir
  chaque échéance, sujets les plus à risque, membre goulot, issue la plus
  probable ; **scénarios « Et si… ? »** (absence, renfort, réaffectation,
  tâches en plus…) comparés côte à côte, puis appliqués si on le souhaite.
- **Votre travail perso compte** : si un membre est « C’est moi », vos tâches
  personnelles entrent dans votre charge et vos prévisions d’équipe (marquées
  « Perso »), sans quitter l’espace Perso ; « Compter dans l’équipe » (fiche
  de la tâche, « Qualification ») en exclut une. Vos réunions de la vue Jour
  réduisent votre capacité, et les prévisions proposent « Mon travail ».
- Les prévisions et la charge tiennent compte des **tâches récurrentes**
  (chaque occurrence à venir sur l’horizon) et du **temps déjà passé** sur
  une tâche.
- **Échanges par fichier** avec les membres qui ont Kairos, réunis dans
  l’onglet **Échanges** de l’écran Équipe : « Envoyer ses tâches… » produit un
  paquet que le membre reçoit par **Importer** (ses tâches rejoignent sa
  journée, marquées « de <manager> ») ; il renvoie son avancement
  (« Renvoyer l’avancement… »), que le manager reçoit au même endroit et
  intègre après un aperçu. Pour chaque membre, l’onglet montre la date du
  dernier paquet et du dernier rapport, et signale « En attente de son
  rapport ». Chacun garde la main sur ses champs ; rien n’est supprimé sans
  qu’on le choisisse. Chaque tâche peut porter une **note** courte dans chaque
  sens (« Bloquée en attendant la clé d’API »), affichée avec son auteur et sa
  date et gardée dans l’historique de la tâche. Un membre peut aussi
  **proposer** une de ses tâches au manager : elle part avec le prochain
  rapport (titre, description, durée, type), et le manager l’ajoute au
  backlog, la refuse ou décide plus tard.
- Un seul utilisateur, le manager : tout reste sur l’appareil, sans compte
  ni réseau ; les fichiers circulent comme on veut (courriel, clé USB…).

### Soutenir

- Un **cœur** dans la barre du haut (et un bouton dans « À propos et guide »)
  ouvre la [page de don](https://skohscripts.github.io/donate.github.io/) de
  l’auteur. Kairos reste gratuit et identique pour tous.

### Apparence

- **Couleur du thème** au choix (Réglages → Général → Apparence) : l’océan par défaut,
  sept autres couleurs proposées (dont le miel, couleur du logo), ou une couleur libre (`#RRGGBB`). Tout le
  thème en est dérivé (Material Design 3), contrastes compris.
- Sur **Android 12 et plus**, « Couleurs du système » suit les couleurs du
  fond d’écran (Material You).
- **Thème sombre** : Kairos suit le système (sombre quand ton téléphone, ton
  ordinateur ou ton navigateur l’est). L’interrupteur « Thème sombre » (Réglages →
  Général → Apparence) choisit l’autre thème ; le rebasculer suit à nouveau le
  système. Les images exportées des statistiques restent claires.
- **Taille du texte** : un zoom à quatre paliers (100 %, 115 %, 130 %, 150 %) dans
  Réglages → Général → Apparence, pour un écran de bureau mis à l’échelle ou par
  simple confort. 100 % par défaut ; sur Android, il s’ajoute à la taille de police
  du système. Les cibles tactiles gardent leur taille.
- **Style Cadran** : un second style à côté de Material, dans Réglages → Général →
  Apparence. Cadran est épuré et inspiré d’iOS : gris neutres, cartes blanches
  groupées, titres en gras, boutons qui pâlissent sous le doigt, segments et
  interrupteurs à la iOS. Il garde ta couleur (en accent), le thème sombre et la
  taille du texte ; le rouge, le vert et le violet gardent leur sens. Material reste
  le style par défaut.
- Au lancement, une **page de démarrage** (Android, bureau, web) : l’aiguille
  du cadran solaire fait un tour et se pose sur le logo, puis l’application
  apparaît en fondu. Un toucher l’abrège.

## Liste des fonctionnalités

Toutes les fonctionnalités en un tableau, dans l’ordre de la liste de l’application (Accueil →
« Liste de fonctionnalités »), avec la version qui l’a apportée et les plateformes où elle existe.

| Chapitre | Fonctionnalité | Depuis | Plateformes |
|---|---|---|---|
| Premiers pas | Capturer sans réfléchir | 3.0.0 | Toutes |
| Premiers pas | Partager vers Kairos | 4.6.0 | Android |
| Premiers pas | Images dans les notes | 4.6.0 | Toutes |
| Premiers pas | Notes vocales | 4.6.0 | Toutes |
| Premiers pas | La méthode GTD dans Kairos | 4.1.0 | Toutes |
| Premiers pas | Raccourcis clavier | 3.0.0 | Bureau, Web |
| Premiers pas | Qualifier en un clic | 3.0.0 | Toutes |
| Premiers pas | Faire dans l’ordre | 3.0.0 | Toutes |
| Premiers pas | Découvrir Kairos | 3.4.0 | Toutes |
| Premiers pas | Créer ta première tâche | 3.4.0 | Toutes |
| Premiers pas | Démonstration interactive | 3.13.0 | Toutes |
| Premiers pas | Le guide retient et montre l’endroit | 3.7.0 | Toutes |
| Premiers pas | Récurrente et Réglages pas à pas | 3.9.0 | Toutes |
| Premiers pas | Donner un avis | 4.1.0 | Toutes |
| Premiers pas | Des conseils au bon moment | 4.2.0 | Toutes |
| Planifier | Priorité, points et estimation | 3.0.0 | Toutes |
| Planifier | Conseil de découpage | 4.1.0 | Toutes |
| Planifier | Noms des niveaux | 3.9.0 | Toutes |
| Planifier | Score | 3.0.0 | Toutes |
| Planifier | Placement dans la journée | 3.0.0 | Toutes |
| Planifier | Creux de l’après-midi | 3.0.0 | Toutes |
| Planifier | Plusieurs plages et contextes | 3.5.0 | Toutes |
| Planifier | Planifier autour de tes meilleures heures | 3.6.0 | Toutes |
| Planifier | Horaires par jour de la semaine | 3.4.0 | Toutes |
| Planifier | Jours ouvrés et fériés | 3.0.0 | Toutes |
| Planifier | Les jours fériés de ton pays | 4.4.0 | Toutes |
| Planifier | Les fériés d’un calendrier | 4.4.0 | Toutes |
| Suivre | Frise de la journée | 3.0.0 | Toutes |
| Suivre | Suivre le temps | 3.0.0 | Toutes |
| Suivre | Trois alertes du chrono | 3.0.0 | Toutes |
| Suivre | Garde-fou du chrono | 4.1.0 | Toutes |
| Suivre | Cloches du pomodoro | 4.1.0 | Toutes |
| Suivre | Le temps passé en un toucher | 4.5.0 | Toutes |
| Suivre | Dérangements | 4.5.0 | Toutes |
| Suivre | Ta journée | 4.5.0 | Toutes |
| Suivre | Durées apprises | 3.4.0 | Toutes |
| Suivre | Estimation par machine learning | 4.0.0 | Toutes |
| Suivre | Fin probable d’une tâche | 4.1.0 | Toutes |
| Suivre | Chronos à vérifier | 4.1.0 | Toutes |
| Suivre | Bilan de la semaine et du mois | 4.1.0 | Toutes |
| Suivre | Ce que Kairos apprend | 4.1.0 | Toutes |
| Suivre | Ce qui traîne | 4.1.0 | Toutes |
| Suivre | Quand tu travailles chaque type | 3.5.0 | Toutes |
| Suivre | Tes heures les plus efficaces | 3.9.0 | Toutes |
| Suivre | Ta journée sur l’écran d’accueil | 3.12.0 | Android |
| Suivre | Planifier la semaine | 3.0.0 | Toutes |
| Suivre | Le mois d’un coup d’œil | 3.8.0 | Toutes |
| Suivre | Déplacer une tâche depuis la semaine | 3.7.0 | Toutes |
| Suivre | Bilan et statistiques | 3.0.0 | Toutes |
| Suivre | Voir les choses évoluer | 3.8.0 | Toutes |
| Suivre | Corriger ses estimations | 3.8.0 | Toutes |
| Suivre | Des statistiques à ta mesure | 3.7.0 | Toutes |
| Organiser | Sous-tâches | 3.0.0 | Toutes |
| Organiser | Sous-tâches modifiables | 3.3.0 | Toutes |
| Organiser | Récurrence | 3.0.0 | Toutes |
| Organiser | Habitudes | 4.6.0 | Toutes |
| Organiser | Mois sautés | 3.13.0 | Toutes |
| Organiser | Décaler et déplacer | 3.0.0 | Toutes |
| Organiser | Bloqueurs | 3.0.0 | Toutes |
| Organiser | Créneaux occupés | 3.0.0 | Toutes |
| Organiser | Deep work | 3.0.0 | Toutes |
| Organiser | Les créneaux des jours ouvrés sautent les fériés | 3.7.0 | Toutes |
| Organiser | Créneaux mensuels, et un seul jour à part | 3.8.0 | Toutes |
| Organiser | Importer tes réunions d’un agenda | 3.10.0 | Toutes |
| Organiser | Calendriers du téléphone | 3.10.0 | Android |
| Organiser | Connexions en ligne | 4.2.0 | Toutes |
| Organiser | Calendriers CalDAV | 4.4.0 | Android, Bureau |
| Organiser | Synchroniser tes appareils | 4.0.0 | Toutes |
| Équipe | Première tâche d’équipe guidée | 3.8.0 | Toutes |
| Équipe | Les membres | 3.1.0 | Toutes |
| Équipe | Ton travail perso compte | 3.3.0 | Toutes |
| Équipe | Le backlog | 3.1.0 | Toutes |
| Équipe | Assigner | 3.1.0 | Toutes |
| Équipe | Le suivi | 3.1.0 | Toutes |
| Équipe | Charge de l’équipe | 3.1.0 | Toutes |
| Équipe | Les prévisions | 3.1.0 | Toutes |
| Équipe | Les échanges | 3.1.0 | Toutes |
| Réglages | Des réglages clairs, les valeurs par défaut à portée | 3.4.0 | Toutes |
| Réglages | Des réglages rangés par catégories | 3.7.0 | Toutes |
| Réglages | Des rappels avant l’heure | 3.8.0 | Toutes |
| Réglages | Ta journée en une notification | 3.12.0 | Toutes |
| Réglages | Couleur du thème | 3.1.0 | Toutes |
| Réglages | Thème sombre | 3.7.0 | Toutes |
| Réglages | Taille du texte | 4.1.0 | Toutes |
| Réglages | Style Cadran | 4.3.0 | Toutes |
| Réglages | Langues | 3.11.0 | Toutes |
| Réglages | Tes données et ton manager | 3.0.0 | Toutes |
| Réglages | Une copie de tes données dans un dossier synchronisé | 3.10.0 | Toutes |
| Réglages | Version web | 3.0.0 | Web |

## Réglages

Les réglages sont rangés par catégorie, chacune avec son icône et le résumé de
ce qu’elle contient : on en touche une pour l’ouvrir (en fenêtre large, la liste
et la catégorie sont côte à côte). Chaque réglage est expliqué sous son champ ;
un seul « Enregistrer » pour toutes les catégories (une modification est
gardée d’une catégorie à l’autre), et un champ invalide dit pourquoi : un
enregistrement refusé ouvre sa catégorie et y défile. Le score de priorité et
le creux de l’après-midi sont dans un groupe replié « Avancé : comment les
tâches sont ordonnées », et « Restaurer les valeurs par défaut » (Données)
remplit le formulaire des valeurs par défaut (l’espace Équipe n’est pas
touché ; rien n’est enregistré avant « Enregistrer »).

| Catégorie | Section | Réglages | Défaut |
|---|---|---|---|
| Général | Langue | Langue de l’interface (Système, Français, English, Español, Deutsch, Русский, Italiano) | Système |
| | Apparence | Style (Material ou Cadran) | Material |
| | Apparence | Couleur du thème (proposée, libre, ou du système sur Android 12+) | océan `#2F6FED` |
| | Apparence | Thème sombre (interrupteur à deux états) | suit le système |
| | Apparence | Taille du texte (100, 115, 130 ou 150 %) | 100 % |
| | Mises à jour (bureau) | Vérifier les nouvelles versions | activé |
| | Mises à jour (Android, APK installé à la main) | Version installée, « Voir la dernière version » | |
| | Raccourci (bureau, version portable) | Créer, mettre à jour ou retirer le raccourci | proposé au lancement |
| Journée et horaires | Journée de travail | Durée par défaut, marge après un créneau, début et fin | 30 min, 5 min, 9 h – 18 h |
| | Horaires par jour de la semaine | Comme d’habitude, personnalisé (une à quatre plages) ou jour libre | comme d’habitude |
| | Contextes | Jusqu’à quatre, chacun avec ses types de tâche | aucun |
| | Jours fériés | Calendrier français, dates supplémentaires | activé |
| Planification | Types de tâches | Liste des types | |
| | Noms des niveaux | Un nom par priorité et par palier de points (16 caractères au plus) | noms par défaut |
| | Meilleures heures | Préférer mes heures habituelles, force, mesurer par (fréquence, efficacité, les deux), heure préférée par type | désactivé, moyenne, fréquence |
| | Durées apprises | Activé, occurrences considérées, occurrences nécessaires, estimer par machine learning | activé, 5, 3, activé |
| | Garde-fous | Seuils « traîne » (en retard, sans date), surcharge P0 | 7 j, 14 j, 5 |
| | Score de priorité (WSJF), avancé | Base de valeur, horizon et poids de l’urgence, points par défaut | 4, 14 j, 8, 3 |
| | Creux de l’après-midi, avancé | Activé, début, creux, fin, force | activé, 13 h – 15 h – 16 h, 1 |
| Chrono et statistiques | Alertes du chrono | Pause du pomodoro, chrono oublié, cloches avec les alertes | 50 min, 180 min, désactivées |
| | Rappels | Tâches à heure fixe et avance, tâche suivante, récapitulatif du jour et son heure | désactivé, 10 min, désactivé, désactivé, 08:30 |
| | Statistiques | Fenêtre des indicateurs | 8 semaines |
| Équipe | Équipe | Gestion d’équipe, puis ses seuils, sa charge et ses prévisions | désactivé |
| Données | Données, calendriers, réglages par défaut | Export, import, importer un calendrier (réimporter, retirer), restaurer les valeurs par défaut | |
| | Dossier des données (bureau) | Changer de dossier…, revenir au dossier par défaut (prochain démarrage) | dossier du système |
| À propos | | Découvrir Kairos, À propos et guide, revoir le guide depuis le début | |
| | Diagnostic (bureau) | Tenir un journal de diagnostic, copier le diagnostic | désactivé |

## Traduire Kairos

L’interface existe en anglais, français, espagnol, allemand, russe et italien.
L’anglais et le français font référence ; l’espagnol, l’allemand, le russe et
l’italien ont été produits avec l’aide d’un modèle d’IA et n’ont pas été relus
par des locuteurs natifs : **les corrections sont les bienvenues**, de même qu’une
nouvelle langue écrite en alphabet latin ou cyrillique (portugais, néerlandais,
polonais, ukrainien…).

- Tous les textes sont dans
  [`kmp/ui/src/commonMain/composeResources/values-xx/strings.xml`](kmp/ui/src/commonMain/composeResources/values-es/strings.xml)
  (`values/` est l’anglais, la langue de repli) : un fichier par langue, les mêmes
  clés partout. Corrige un texte dans le fichier de ta langue, ou copie
  `values/strings.xml` dans `values-xx/` et traduis-le. Garde les paramètres
  (`%1$s`, `%1$d`) et l’apostrophe typographique `’` ; le test `StringsParityTest`
  le vérifie.
- Une nouvelle langue demande aussi quelques lignes de code (noms des mois, tâches
  d’exemple, nom dans la liste des langues) et une fiche de magasin : la liste
  des étapes est dans [`docs/spec/i18n.md`](docs/spec/i18n.md), section « Ajouter une langue ».
- Ouvre une pull request en anglais, ou une issue si tu préfères ne pas toucher au
  code : envoyer le fichier traduit suffit.
- Les langues dont l’écriture n’est pas couverte par la police embarquée (chinois,
  japonais, coréen, arabe, hébreu, hindi…) demandent plus de travail : voir
  l’[issue #147](https://github.com/SKOHscripts/Kairos/issues/147).

## Développement

Kairos 3 est écrit en **Kotlin Multiplatform** et **Compose Multiplatform**
(dossier `kmp/`) : un seul code pour Android, le bureau (JVM) et le web
(Kotlin/Wasm). Dépendances libres uniquement, versions figées dans
`kmp/gradle/libs.versions.toml`.

```bash
cd kmp
./gradlew :core:jvmTest :data:jvmTest :ui:jvmTest :desktopApp:jvmTest   # tests
./gradlew :desktopApp:run                                                 # application de bureau
./gradlew :desktopApp:run --args=--self-test=/tmp/captures                # rendu hors écran
./gradlew :androidApp:assembleRelease                                     # APK
./gradlew :webApp:wasmJsBrowserDistribution                               # version web
```

- Architecture, modules et décisions : [`docs/spec/architecture.md`](docs/spec/architecture.md) ;
  une spécification par domaine dans [`docs/spec/`](docs/spec/README.md).
- Carte du code, régénérée depuis `main` : paquets, fichiers, dépendances et
  specs qui les décrivent, sur [skohscripts.github.io/Kairos/code](https://skohscripts.github.io/Kairos/code/).
- Charte graphique (Material Design 3, thème « océan ») :
  [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md).
- Versions, releases et paquets : [`docs/spec/distribution.md`](docs/spec/distribution.md) ;
  F-Droid et page de téléchargement :
  [`docs/spec/publication.md`](docs/spec/publication.md).
- Règles de contribution : [`CLAUDE.md`](CLAUDE.md).

## On en parle

<a href="https://alternativeto.net/software/kairos-by-skohstripts/about/?utm_source=badge&utm_medium=referral"><img src="https://alternativeto.net/static/badges/badge-compact-color.svg" alt="Kairos | AlternativeTo" width="150"></a>

- [AlternativeTo](https://alternativeto.net/software/kairos-by-skohstripts/about/) : la fiche de Kairos, pour la noter ou la proposer
  comme alternative à une autre application.
- [r/foss](https://www.reddit.com/r/foss/comments/1xiohaj/kairos_a_foss_task_manager_that_schedules_your/) : post de présentation (octobre 2026, en anglais).
- [WhatWeMade](https://www.whatwemade.app/p/kairos) : article de présentation (en anglais).
- [open-source-android-apps](https://github.com/pcqpcq/open-source-android-apps/blob/master/categories/productivity.md) : liste d’applications Android libres, catégorie Productivity (en anglais).
- [awesome-mac](https://github.com/jaywcjlove/awesome-mac#to-do-lists) : liste d’applications macOS, catégorie To-Do Lists (en anglais).
- [awesome-open-source-saas-alternatives](https://github.com/Anil-matcha/awesome-open-source-saas-alternatives) : alternatives libres aux services en ligne payants, comme alternative à Todoist (en anglais).

## Licence

- **Code** : [GNU AGPL v3 ou ultérieure](LICENSE) (AGPL-3.0-or-later). Un
  logiciel qui reprend le code de Kairos et qui est distribué, ou proposé à des
  utilisateurs à travers un réseau, publie ses sources sous la même licence.
- **Attribution** (condition additionnelle de la section 7(b), voir
  [NOTICE](NOTICE), en anglais) : une œuvre fondée sur Kairos garde dans ses
  mentions légales (son écran « À propos ») la ligne « Based on Kairos, by
  Corentin Michel — https://github.com/SKOHscripts/Kairos ».
- **Documentation** (ce README, `docs/`, textes des fiches et de la page,
  captures) : [CC BY-SA 4.0](LICENSES/CC-BY-SA-4.0.txt), avec la mention
  « Kairos documentation, by Corentin Michel ».
- Les versions publiées jusqu’au 2026-11-20 (v4.3.0 comprise) l’ont été sous
  licence MIT.
