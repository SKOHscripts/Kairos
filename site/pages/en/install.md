# Install

The [download page](https://skohscripts.github.io/Kairos/en/) offers the right
file for your system. All files, and their checksums (`SHA256SUMS`), are also
in the [GitHub releases](https://github.com/SKOHscripts/Kairos/releases).

| System | File | Note |
|---|---|---|
| Android 8 or later | `Kairos-android.apk`, or [F-Droid](https://f-droid.org/packages/com.skohscripts.kairos/) | The same signed APK as on F-Droid: you can switch from one to the other without uninstalling. |
| Windows 10 or 11 | [Microsoft Store](https://apps.microsoft.com/detail/9MX45HFZ42TF) ("Kairos Planner") | Signed by Microsoft, no SmartScreen warning, updated by the Store. Same data as the `.msi`. |
| Windows 10 or 11 | `Kairos-windows-x64.msi` | Per-user install, no administrator rights needed. |
| Windows, locked-down PC | `Kairos-windows-x64-portable.zip` | Unzip, run `Kairos.exe`: nothing is installed. Kairos offers to add its shortcuts (Start menu, Desktop). |
| Linux (x86-64) | `Kairos-linux-x64.deb`, or `Kairos-linux-x64-portable.tar.gz` | Portable version: Kairos offers to add itself to the applications menu, with its icon. |
| Arch Linux (x86-64) | [AUR `kairos-bin`](https://aur.archlinux.org/packages/kairos-bin): `yay -S kairos-bin` | Updated by your package manager (`yay -Syu`), like the rest of the system. |
| macOS | `Kairos-macos-arm64.dmg` (Apple Silicon), `Kairos-macos-x64.dmg` (Intel) | |
| Browser | [Kairos online](https://skohscripts.github.io/Kairos/app/) | Recent Edge or Chrome; nothing to install. |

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
Kairos leaves this to your package manager and never checks itself. The web version is
always the latest.
