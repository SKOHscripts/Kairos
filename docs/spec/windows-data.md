# Windows installer: the data outlive an update and a removal

_Role: keep the data of whoever installs Kairos on Windows with the `.msi`, whichever version is replaced or removed.
Files covered: `packaging/windows/keep-data.ps1`, `kmp/desktopApp/build.gradle.kts` (folder of the program, correction of
the built `.msi`), `kmp/tools/validate_identity.py` (frozen names), `.github/workflows/windows-data.yml`. Tests:
`packaging/windows/test-data.ps1`, on a Windows machine of GitHub Actions; `kmp/tools/test_validate_identity.py`._

Status: R1 to R6 implemented on 2026-12-27, for 4.12.0; R7 and R8 specified the same day, not implemented. Ticket: #395.

## 1. Business need

### Problem and goal

Up to 4.11.0, the `.msi` puts the program in `%LOCALAPPDATA%\Kairos`, the folder that also holds the data
(`distribution.md` § Bureau). The installers that jpackage writes empty their whole folder when a version is removed, and
an update removes the version in place first. So every update and every removal deletes the tasks, the backups, the secrets
of the online connections, and the note that says which data folder was chosen in the settings.

A correct new installer is not enough: the version being replaced is the one that deletes, and the 35 published installers
that do it, 3.0.0 to 4.11.0, can no longer be changed. The new installer has to make them harmless before it removes them.

### Users and roles

Whoever installs Kairos on Windows with the `.msi`, in their own account and without administrator rights: the only role.

### Requirements

- **R1.** When the installer replaces a published version, from 3.0.0 to 4.11.0, every file of the data folder stays as it
  was, byte for byte, and the new version opens the same tasks, in the default folder or in the one chosen in the settings.
- **R2.** When that update fails, the program of the previous version, its shortcuts and the data are as they were, and Kairos
  opens them.
- **R3.** When a corrected version is repaired or removed, the data stay as they are and only the program leaves, even if it
  was put in their folder; installed again, Kairos opens them.
- **R4.** When a corrected version replaces another one, newer or older, the same is true, and every file of the new program
  is there.
- **R5.** When the installer puts Kairos on a machine, the program goes to `%LOCALAPPDATA%\Kairos-app` and nothing goes to
  the data folder, `%LOCALAPPDATA%\Kairos`.
- **R6.** When the correction does not recognise the installer that jpackage wrote, the build fails and no `.msi` comes out.
- **R7.** When the Microsoft Store version or a portable copy starts on Windows, a version up to 4.11.0 that the `.msi`
  left on the machine becomes harmless: removing it afterwards keeps every file of the data folder as it was, byte for
  byte, and only its program leaves.
- **R8.** When Kairos cannot make it harmless, it says so: in the diagnostic log, and, if the program of an old version
  is in the data folder, in a banner above every screen: "An older Kairos is still installed on this computer: removing
  it would delete your tasks. Before you remove it, install the .msi of version 4.12.0 or later over it."

### Business rules and data

- The data are everything under `%LOCALAPPDATA%\Kairos`: `v3\` (database, backups, journals), `secrets\` and
  `data-location.txt`. They do not move: the Microsoft Store version and the portable copies use the same folder.
- The folder of the program and the registry key that the correction deletes are frozen (`distribution.md` § Identité de
  l'app): an installer that changed them would no longer protect the data.
- To make the old versions harmless, the Microsoft Store version and the portable copies remove one named value of the
  registry, under each version up to 4.11.0: the one by which it finds the folder to empty. They remove no key, no other
  value, and nothing that belongs to a corrected version or to another program.

### Errors and edge cases

- **Kairos is open during the update**: the data stay. Windows puts the new version, whose shortcuts work at once, and asks
  for a restart of the machine to delete the files of the old program that were in use (code 3010).
- **The update fails in an account without administrator rights**, the case of nearly everybody: Windows Installer puts
  the files of the previous version back, but cannot write in the registry of the machine, so that version is no longer
  among the installed applications. Started again, the installer works and keeps the data; it no longer knows the
  previous version, and leaves its program (`app`, `runtime`, `Kairos.exe`) in the data folder, where it can be deleted
  by hand. If the new version is removed one day, most of its own program stays too, in `Kairos-app` (233 files of 238),
  since Windows still counts the old version among the users of these files. It can be deleted by hand as well.
- **The installer is stopped half way**: the data stay. Started again, it finishes.
- **The registry key cannot be deleted**: Windows refuses the update (code 1603) and the previous version stays.
- **An installer up to 4.11.0 is put over a corrected version**: the data stay, but they are in danger again until a
  corrected version replaces it.
- **An old version is replaced by another one up to 4.11.0, or removed first**, before 4.12.0 or later was installed
  over it and before R7 made it harmless: the data are deleted. Nothing published later can prevent it; the installation
  page and the notes of the version say so.
- **An old version made harmless by R7 is repaired, or installed again**: it notes its folder again, and the next start
  of the Microsoft Store version or of the portable copy makes it harmless again.
- **The old version is open when the Microsoft Store version or the portable copy starts**: only one Kairos opens at a
  time, so the window of the old version comes to the front and the other one stops, but not before it has made the old
  version harmless. Nothing says whether that worked, since the window and the log are those of the old version: the
  next start does it again, and says it (R8).
- **Kairos is closed before it is done**, one or two seconds after the tasks appear: the next start does it.
- **Windows refuses to remove the value, or a policy forbids `reg.exe`**: R8. If the program of an old version is not in
  the data folder, only the log says it: Kairos then cannot tell whether there is an old version, and nearly everybody
  who read the banner would look for one that they do not have. A portable copy unzipped into the data folder has its
  own marker, and is not taken for an old version.
- **The program of a version up to 4.11.0 was put in another folder**: the data stay, and so does that program, since the old
  version has forgotten where it is. It can be deleted by hand.
- **Kairos was pinned to the taskbar**: the pin holds the path of the old program, and has to be made again. The shortcuts of
  the Start menu and of the desktop follow by themselves.

### Non-functional requirements

- **Rights**: no administrator right, as before.
- **Safety**: the correction only uses actions that Windows Installer has itself. It adds neither a script nor a program to
  the installer, which a policy or an antivirus could stop.

### Success criteria

On a Windows machine of GitHub Actions, the installer of the branch meets published installers
(`packaging/windows/test-data.ps1`; the name between quotes is the one of the case in its journal), first in the account of
the machine, an administrator, then in an account without rights (`packaging/windows/test-data-standard.ps1`):

- R1: "depuis la 4.11.0" and "depuis la 4.10.0" (the last two before the correction), "depuis la 4.6.1" (the most
  downloaded of the others) and "depuis la 3.0.0" (the first). The data are written by a real 4.11.0. After the update they
  are identical file by file, one version is installed, and the journal of the new version says `folder=chosen` and
  `db.open schema`: it read the chosen folder, and found a database instead of creating one.
- R2: "mise à jour en échec", from 4.11.0: a file that bears the name of the folder of the program makes the installation fail
  (code 1603). The files and the shortcuts are the same as before, 4.11.0 opens the same database, and a second try keeps the
  data.
- R3: "depuis la …", "retrait"; "entre versions corrigées", "réparation", "retrait" and "nouvelle installation"; "programme
  dans le dossier des données", the folder that the installer lets people choose: after "retrait", nothing but the data is
  left in it.
- R4: "entre versions corrigées": the version of the branch is replaced by the same one built as 99.0.0, then put back.
  Each time the program is compared, file by file, with what the installer puts on a new machine. "Programme dans le dossier
  des données", "version suivante": the new program goes to `Kairos-app`, and nothing but the data is left in their folder.
- R5: "machine neuve".
- R6: "installeur inattendu": an installer already corrected is refused (code 1). The frozen names:
  `kmp/tools/test_validate_identity.py::ValidateIdentityTest::test_the_windows_program_stays_out_of_the_data_folder`.
- R7: "copie portable", beside 3.0.0, in both accounts, and "version du Microsoft Store", beside 4.11.0, in the
  administrator account only, since registering a package without its signature takes a setting of the machine. The
  version of the branch is opened once. The registry, read from outside Kairos, has then lost the value of each of the
  two old versions noted in it, and nothing else, the same value of a corrected version included. The old version is
  removed: the data are identical file by file, and nothing else is left in their folder. The Microsoft Store version,
  opened again, finds the same tasks; removed in its turn, it leaves the data as they are. Before all this, it is
  started while 4.11.0 is open: the log only shows 4.11.0, and the value is gone all the same (the test then puts it
  back).
- R8: "copie portable", opened first when Windows refuses to remove the value: the log says so, and the registry is as
  before.
- Seen failing first, on 2026-12-27: the installer before the correction loses 8 files of 8 from each of the four versions
  (run 52127386997), and a corrected installer that still emptied its folder loses them when that folder is the one of the
  data (run 52132280183).
- Measured once, on the same day, before the correction covered a chosen folder. On Windows 11 (arm64, which runs the x64
  installer), from 4.11.0 and 4.6.1, in both accounts: no file lost by an update, a repair or a removal (runs 52129982603 and
  52132280183). In the administrator account only, with the published 4.11.0 renumbered, moved and corrected by the same
  script (run 52116892798): Kairos open during the update, installer stopped half way, registry key refused, 4.11.0 put back
  over the corrected version; 8 files of 8 kept each time.

### Out of scope / deferred

- The betas called "Kairos Preview", up to 4.1: their program had its own folder, so their removal deletes no data.

## 2. Technical solution

### Design

- **What deletes.** jpackage gives every installer a component that writes the path of its folder in the registry:
  `HKEY_CURRENT_USER\Software\Corentin Michel\Kairos\<version>`, value `RM_RF48431AECBD69377EA800D62616352F20`. When the
  version is removed, `AppSearch` reads this path and the action `WixRemoveFoldersEx` adds everything under it to what is
  deleted. Without the value, that action fails, which the installer ignores, and Windows only deletes the files that the
  installer had put.
- **The correction**, `keep-data.ps1`, edits the `.msi` that jpackage has just written:
  1. it adds a `RemoveRegistry` row, by which the installation deletes the whole key `Software\Corentin Michel\Kairos`,
     whichever version is in place;
  2. it starts the transaction with it: `RemoveRegistryValues` moves to 1501, right after `InstallInitialize` (1500);
     `InstallExecute` (1502) carries the deletion out; `RemoveExistingProducts`, which jpackage puts at 798, before the
     transaction, moves to 1503.

  The old version is removed once it has forgotten its folder, inside the transaction of the new one: a failure puts back the
  key and the old version.
- **A corrected version never empties a folder**, since the installer lets people choose the folder of the program, the one of
  the data included. The script empties the `WixRemoveFolderEx` table, so the version only removes the files that it has put.
  Windows Installer would look for them in the default folder: the version notes its folder under another key,
  `Software\Corentin Michel\Kairos-app`, which the correction does not delete, and the action `KairosFolder` (801), a property
  that takes the value of another one, gives it back to `INSTALLDIR` when the version is repaired, replaced or removed.
- **It recognises its installer or stops** (R6): exactly one component holds the value above, the tables that the script edits
  exist and the `RemoveRegistry` table does not yet, and the order read back at the end is the expected one. Anything else is
  an error, and the file is not written.
- **Gradle**: `installationPath = "Kairos-app"` (jpackage `--install-dir`, R5). Every task that writes a `.msi` then runs the
  script on it, so the release, the test build and a build on one's own machine give the same installer, and their
  workflows have nothing to do.
- **CI**: `windows-data.yml` builds the installer twice, as the version of the branch and as 99.0.0, and, as the release
  does, the portable copy and the folder of the Microsoft Store package. It gives them to `test-data.ps1`, then to
  `test-data-standard.ps1`, which runs the same cases in an account that it creates. One Windows job, on a pull request
  that changes what makes the installer or what disarms an old one: `packaging/windows/`, the manifest of the Microsoft
  Store and `make_msix.py`, the Gradle build of the desktop application, the version number, the versions of the tools,
  the data folder, the start of the application, `OldInstaller`, what runs its commands, what recognises a portable
  copy, or the workflow. When it fails, the journals of Windows Installer are kept 7 days.

### Data model and migrations

None: the data do not move.

### Interfaces

- `keep-data.ps1 -Msi <file>`, for Windows PowerShell 5.1: corrects the file in place; code 1 and a message otherwise.
- `test-data.ps1 -Msi <file> -Next <file> -Portable <folder> [-Store <folder>] [-From <versions>]`, for PowerShell 7:
  refuses to run outside GitHub Actions, since it empties the data folder between two cases. `-Store` is the folder that
  `make_msix.py` writes; without it, the case of the Microsoft Store version is not run.
- `test-data-standard.ps1 -Msi <file> -Next <file> -Portable <folder>`: the same, in an account without administrator
  rights that it creates.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `packaging/windows/keep-data.ps1`; `kmp/desktopApp/build.gradle.kts` | `packaging/windows/test-data.ps1` ("depuis la …") |
| R2 | the same | `packaging/windows/test-data.ps1` ("mise à jour en échec") |
| R3 | the same | `packaging/windows/test-data.ps1` ("depuis la …", "entre versions corrigées", "programme dans le dossier des données") |
| R4 | the same | `packaging/windows/test-data.ps1` ("entre versions corrigées", "programme dans le dossier des données") |
| R5 | `kmp/desktopApp/build.gradle.kts` (`installationPath`) | `packaging/windows/test-data.ps1` ("machine neuve"); `kmp/tools/test_validate_identity.py` |
| R6 | `packaging/windows/keep-data.ps1`; `kmp/tools/validate_identity.py` | `packaging/windows/test-data.ps1` ("installeur inattendu"); `kmp/tools/test_validate_identity.py` |

### Decisions and pitfalls

- **The program moves, the data stay** (2026-12-27). Every published version, the Microsoft Store version and the portable
  copies read `%LOCALAPPDATA%\Kairos`. Rejected: moving the data, which needs a migration that can fail in each of them, and
  looks like a loss to whoever goes back to an older version.
- **Another folder is not enough** (measured on 2026-12-27): the version being replaced still empties its own, and 8 files
  of 8 are lost. Hence the correction.
- **Disarm the old installer, do not hide the data from it** (2026-12-27). Rejected: renaming the data folder before the
  removal and back after it, since a cut between the two leaves the tasks elsewhere, and it takes a script in the installer;
  another `upgradeUuid`, since the old version then stays in the menus and deletes the data the day it is removed.
- **Edit the built `.msi`, not the template of jpackage** (2026-12-27): the Compose plugin empties the folder that it gives
  to `--resource-dir` before each package, and has no setting to put a `main.wxs` there.
- **The old version leaves after Windows Installer has counted the files** (2026-12-27). An update can then miss files: a
  component whose key file exists in a higher version is skipped, and the removal of the old version leaves a hole. The
  components of jpackage have a registry value as their key, so this does not apply to them; R4 measures it both ways.
- **The old version leaves inside the transaction**, although Windows forgets it when the update then fails without
  administrator rights (2026-12-27). Rejected: removing it after the transaction, since both versions give their components
  the same identifiers, and the files of the old program would stay after every update; removing it before, as jpackage does,
  since only a program or a script added to the installer could then make it harmless first, and a failure would leave no
  Kairos at all.
- **Both accounts in CI** (2026-12-27): the machine of GitHub Actions installs as an administrator, which nearly nobody does,
  and Windows Installer does not do quite the same thing in both.
- **Windows Installer forgets a chosen folder** (measured on 2026-12-27, run 52134457117). It finds the folder of a component
  again by its key file, but the components of jpackage have a registry value as their key: a removal then looks for the
  program in the default folder, and leaves its 238 files. jpackage does not see it, since it empties the folder; whoever
  stops the emptying has to give the folder back.
- **The whole key, not the value of one version** (2026-12-27): the installer does not know which version is in place. The
  key of a corrected version goes too, without harm: it notes its folder elsewhere.
- **`powershell.exe` and the `WindowsInstaller.Installer` object** (2026-12-27): both are part of Windows. Rejected: Python,
  whose `msilib` module left the standard library with 3.13.
- **A real 99.0.0 rather than a renumbered copy** (2026-12-27): the second build takes a few minutes more and tests the
  installer that the next version will really have.

### Open questions

None.
