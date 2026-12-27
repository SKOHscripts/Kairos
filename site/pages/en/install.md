# Install

The [download page](https://skohscripts.github.io/Kairos/en/) offers the right
file for your system. All files, and their checksums (`SHA256SUMS`), are also
in the [GitHub releases](https://github.com/SKOHscripts/Kairos/releases).

| System | File | Note |
|---|---|---|
| Android 8 or later | `Kairos-android.apk`, or [F-Droid](https://f-droid.org/packages/com.skohscripts.kairos/) | The same signed APK as on F-Droid: you can switch from one to the other without uninstalling. |
| Windows 10 or 11 | [Microsoft Store](https://apps.microsoft.com/detail/9MX45HFZ42TF) ("Kairos Planner") | Signed by Microsoft, no SmartScreen warning, updated by the Store. Same data as the `.msi`. |
| Windows 10 or 11 | `Kairos-windows-x64.msi` | Per-user install, no administrator rights needed. Coming from 4.11.0 or older: [read this first](#your-data). |
| Windows, locked-down PC | `Kairos-windows-x64-portable.zip` | Unzip, run `Kairos.exe`: nothing is installed. Kairos offers to add its shortcuts (Start menu, Desktop). |
| Linux (x86-64) | `Kairos-linux-x64.deb`, or `Kairos-linux-x64-portable.tar.gz` | Portable version: Kairos offers to add itself to the applications menu, with its icon. |
| Arch Linux (x86-64) | [AUR `kairos-bin`](https://aur.archlinux.org/packages/kairos-bin): `yay -S kairos-bin` | Updated by your package manager (`yay -Syu`), like the rest of the system. |
| macOS | `Kairos-macos-arm64.dmg` (Apple Silicon), `Kairos-macos-x64.dmg` (Intel) | |
| Browser | [Kairos online](https://skohscripts.github.io/Kairos/app/) | Recent Edge or Chrome; nothing to install. |
| Your own server (amd64, arm64) | Container image `ghcr.io/skohscripts/kairos` | The web version, served by your machine: see [below](#your-own-server-docker). |

**First install.**

- **macOS**: the app is not notarized by Apple, so macOS blocks it on first
  launch. Open System Settings → Privacy & Security and click "Open Anyway"
  next to Kairos, then confirm (up to macOS 14, right-clicking Kairos and
  choosing "Open" also works).
- **Windows**: the Microsoft Store version installs without any warning and
  updates itself. With the `.msi` or the zip, which are not signed, SmartScreen
  may show "Windows protected your PC": click "More info", then "Run anyway".
- **Android**: allow installation from the browser or the file manager when
  Android asks (not needed from F-Droid).

**Updates.** On Android, through F-Droid or a new APK; with an APK installed
by hand, Settings → General → Updates shows your version and "See the latest
version" opens the download page (Kairos still never connects). On the desktop, Kairos
checks every 6 hours for a new version and announces it in a banner
("Download" opens its page); setting in Settings → General → Updates. Installed from the AUR,
Kairos leaves this to your package manager and never checks itself. The online web version is
always the latest; on your own server, it is the version of the image you run.

## Your data

On the desktop, your tasks and their backups are in a folder of their own:

- **Windows**: `%LOCALAPPDATA%\Kairos`, the same for the `.msi`, the Microsoft
  Store version and the portable copy;
- **macOS**: `~/Library/Application Support/Kairos`;
- **Linux**: `~/.local/share/Kairos`.

Updating or removing Kairos leaves it alone. Settings → Data shows this folder
and lets you choose another one.

**Windows, coming from 4.11.0 or older.** Up to 4.11.0, updating or removing
the `.msi` deleted this folder, and your tasks with it. Since 4.12.0, the
program is elsewhere, in `%LOCALAPPDATA%\Kairos-app`, and your tasks stay.
Install 4.12.0 or later **over** your version, and:

- never remove the old version first, even if you now use the Microsoft Store
  version or a portable copy: install the new `.msi` over it, then remove it if
  you want. If that Store version or portable copy is later than 4.12.0, closing
  the old version and leaving the new one open for a minute is enough, unless a
  banner says that the old version is still there;
- do not install 4.11.0 or older again;
- if Kairos was pinned to the taskbar, pin it again.

## Your own server (Docker)

Since 4.9.0, the web version also comes as a container image, for amd64 and
arm64 (a Raspberry Pi, a NAS): `ghcr.io/skohscripts/kairos`. It only serves
the application. **Your tasks stay in your browser**, as on the online
version: the container stores nothing, and two devices still share their tasks
through a [linked file](features.md).

Copy [`compose.yaml`](../../../packaging/docker/compose.yaml),
then start it:

```sh
docker compose up -d
```

and open <http://localhost:8080>. Or, without Compose:
`docker run -d -p 127.0.0.1:8080:8080 ghcr.io/skohscripts/kairos:latest`.

**HTTPS from your other devices.** The browser keeps your tasks only on a page
served over **HTTPS** or on `localhost`. Opened as `http://<address of the
NAS>:8080`, Kairos works but keeps nothing, and says so. To open it from
another device, put it behind an HTTPS reverse proxy: your own (Traefik,
nginx, Caddy…), pointed at port 8080, or the example
[`compose.https.yaml`](../../../packaging/docker/compose.https.yaml),
where Caddy gets the certificate for your domain by itself.

**Choosing the version.** The image tags are `4.9.0` (one version), `4.9` (the
latest fix of a minor version) and `latest` (the latest final version); a beta
has only its own tag. To update: `docker compose pull && docker compose up -d`.
A new version shows at the next opening of the page, without clearing the
browser cache.

**Where the data lives, and bringing it over.** The tasks are in the browser,
tied to the address of the page: `http://localhost:8080`,
`https://kairos.example.org` and the online version are three separate places.
To move your tasks from one address to another: Settings → Data → Export on the
old one, then Import on the new one (or link the same file on both, in Edge or
Chrome).

The image runs as a non-root user, on port 8080, and works with a read-only
file system. It loads nothing from other sites.

