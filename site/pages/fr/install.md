# Installer

La [page de téléchargement](https://skohscripts.github.io/Kairos/) propose le
bon fichier pour ton système. Tous les fichiers, et leurs sommes de contrôle
(`SHA256SUMS`), sont aussi dans les
[releases GitHub](https://github.com/SKOHscripts/Kairos/releases).

| Système | Fichier | Remarque |
|---|---|---|
| Android 8 ou plus récent | `Kairos-android.apk`, ou [F-Droid](https://f-droid.org/packages/com.skohscripts.kairos/) | Le même APK signé que sur F-Droid : on passera de l’un à l’autre sans désinstaller. |
| Windows 10 ou 11 | [Microsoft Store](https://apps.microsoft.com/detail/9MX45HFZ42TF) (« Kairos Planner ») | Signé par Microsoft, sans avertissement SmartScreen, mis à jour par le Store. Mêmes données que le `.msi`. |
| Windows 10 ou 11 | `Kairos-windows-x64.msi` | Installation pour l’utilisateur courant, sans droit administrateur. Tu viens de la 4.11.0 ou d’une plus ancienne : [lis ceci d’abord](#tes-données). |
| Windows, poste verrouillé | `Kairos-windows-x64-portable.zip` | Dézipper, lancer `Kairos.exe` : rien n’est installé. Kairos propose ses raccourcis (menu Démarrer, Bureau). |
| Linux (x86-64) | `Kairos-linux-x64.deb`, ou `Kairos-linux-x64-portable.tar.gz` | Version portable : Kairos propose de s’ajouter au menu des applications, avec son icône. |
| Arch Linux (x86-64) | [AUR `kairos-bin`](https://aur.archlinux.org/packages/kairos-bin) : `yay -S kairos-bin` | Mis à jour par ton gestionnaire de paquets (`yay -Syu`), comme le reste du système. |
| macOS | `Kairos-macos-arm64.dmg` (Apple Silicon), `Kairos-macos-x64.dmg` (Intel) | |
| Navigateur | [Kairos en ligne](https://skohscripts.github.io/Kairos/app/) | Edge ou Chrome récents ; rien à installer. |
| Ton propre serveur (amd64, arm64) | Image de conteneur `ghcr.io/skohscripts/kairos` | La version web, servie par ta machine : voir [plus bas](#ton-propre-serveur-docker). |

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
gestionnaire de paquets et ne vérifie jamais lui-même. La version web en ligne est toujours la dernière ; sur ton propre serveur, c’est celle de l’image que tu lances.

## Tes données

Sur le bureau, tes tâches et leurs sauvegardes ont leur propre dossier :

- **Windows** : `%LOCALAPPDATA%\Kairos`, le même pour le `.msi`, la version du
  Microsoft Store et la copie portable ;
- **macOS** : `~/Library/Application Support/Kairos` ;
- **Linux** : `~/.local/share/Kairos`.

Mettre Kairos à jour ou le retirer n’y touche pas. Réglages → Données montre ce
dossier et permet d’en choisir un autre.

**Windows, depuis la 4.11.0 ou une version plus ancienne.** Jusqu’à la 4.11.0,
mettre à jour ou retirer le `.msi` effaçait ce dossier, et tes tâches avec.
Depuis la 4.12.0, le programme est ailleurs, dans
`%LOCALAPPDATA%\Kairos-app`, et tes tâches restent. Installe la 4.12.0 ou une
plus récente **par-dessus** ta version, et :

- ne retire jamais l’ancienne version avant, même si tu utilises maintenant
  celle du Microsoft Store ou une copie portable : installe le nouveau `.msi`
  par-dessus, puis retire-le si tu veux. Si cette version du Store ou cette
  copie portable est plus récente que la 4.12.0, fermer l’ancienne version et
  laisser la nouvelle ouverte une minute suffit, sauf si un bandeau dit que
  l’ancienne version est toujours là ;
- ne réinstalle pas la 4.11.0 ni une plus ancienne ;
- si Kairos était épinglé à la barre des tâches, épingle-le de nouveau.

## Ton propre serveur (Docker)

Depuis la 4.9.0, la version web existe aussi en image de conteneur, pour amd64
et arm64 (un Raspberry Pi, un NAS) : `ghcr.io/skohscripts/kairos`. Elle ne fait
que servir l’application. **Tes tâches restent dans ton navigateur**, comme
avec la version en ligne : le conteneur ne garde rien, et deux appareils
partagent toujours leurs tâches par un [fichier lié](features.md).

Copie [`compose.yaml`](../../../packaging/docker/compose.yaml),
puis lance-le :

```sh
docker compose up -d
```

et ouvre <http://localhost:8080>. Ou, sans Compose :
`docker run -d -p 127.0.0.1:8080:8080 ghcr.io/skohscripts/kairos:latest`.

**HTTPS depuis tes autres appareils.** Le navigateur ne garde tes tâches que
sur une page servie en **HTTPS** ou sur `localhost`. Ouvert en
`http://<adresse du NAS>:8080`, Kairos fonctionne mais ne garde rien, et le
dit. Pour l’ouvrir depuis un autre appareil, place-le derrière un proxy
HTTPS : le tien (Traefik, nginx, Caddy…), dirigé vers le port 8080, ou
l’exemple [`compose.https.yaml`](../../../packaging/docker/compose.https.yaml),
où Caddy obtient seul le certificat de ton domaine.

**Choisir la version.** Les étiquettes de l’image sont `4.9.0` (une version),
`4.9` (le dernier correctif d’une version mineure) et `latest` (la dernière
version finale) ; une beta n’a que la sienne. Pour mettre à jour :
`docker compose pull && docker compose up -d`. Une nouvelle version s’affiche à
la prochaine ouverture de la page, sans vider le cache du navigateur.

**Où sont les données, et comment les reprendre.** Les tâches sont dans le
navigateur, liées à l’adresse de la page : `http://localhost:8080`,
`https://kairos.example.org` et la version en ligne sont trois endroits
distincts. Pour passer d’une adresse à l’autre : Réglages → Données → Exporter
sur l’ancienne, puis Importer sur la nouvelle (ou lie le même fichier aux deux,
dans Edge ou Chrome).

L’image tourne avec un utilisateur sans droits root, sur le port 8080, et
accepte un système de fichiers en lecture seule. Elle ne charge rien depuis
d’autres sites.

