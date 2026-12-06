# Installer

La [page de téléchargement](https://skohscripts.github.io/Kairos/) propose le
bon fichier pour ton système. Tous les fichiers, et leurs sommes de contrôle
(`SHA256SUMS`), sont aussi dans les
[releases GitHub](https://github.com/SKOHscripts/Kairos/releases).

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
