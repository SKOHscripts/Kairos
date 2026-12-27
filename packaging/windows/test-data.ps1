# L'installeur Windows garde les données (docs/spec/windows-data.md) : installe pour de vrai des versions publiées, les met
# à jour vers l'installeur de la branche, le retire, et compare chaque fichier avant et après ; puis les retire à côté d'une
# copie portable et de la version du Microsoft Store. Vide le dossier des données entre deux cas : machine de CI seulement.
param(
    # L'installeur de la branche, et le même construit sous un numéro plus grand.
    [Parameter(Mandatory)][string]$Msi,
    [Parameter(Mandatory)][string]$Next,
    # La copie portable de la branche, et le dossier de son paquet du Microsoft Store (sans lui, ce cas est sauté).
    [Parameter(Mandatory)][string]$Portable,
    [string]$Store,
    # Les deux dernières versions d'avant la correction, la plus téléchargée, la première.
    [string[]]$From = @('4.11.0', '4.10.0', '4.6.1', '3.0.0')
)
$ErrorActionPreference = 'Stop'
if ($env:GITHUB_ACTIONS -ne 'true') { throw 'Ce test efface les données de Kairos : machine de CI seulement.' }

$data = "$env:LOCALAPPDATA\Kairos"
$app = "$env:LOCALAPPDATA\Kairos-app"
$journal = "$data\v3\diagnostics.log"
$registry = 'HKCU:\Software\Corentin Michel'
# Le nom de la valeur par laquelle une version publiée retrouve le dossier qu'elle vide quand on la retire.
$value = 'RM_RF48431AECBD69377EA800D62616352F20'
$work = "$env:RUNNER_TEMP\windows-data"
$seed = "$work\seed"
$program = @{}
$failures = [Collections.Generic.List[string]]::new()
New-Item -ItemType Directory -Force "$work\logs" | Out-Null

function Confirm-That([bool]$ok, [string]$what) {
    Write-Host "$($ok ? 'ok   ' : 'ÉCHEC') $what"
    if (-not $ok) { $failures.Add("$case, $what") }
}

# « /qr » passe par la préparation des pages de l'installeur, comme un double-clic, sans attendre qu'on y réponde.
function Invoke-Msi([string]$verb, [string]$file, [int]$expected, [string]$step, [string]$options = '/qn') {
    $arguments = "/$verb `"$file`" $options /norestart /l*v `"$work\logs\$case, $step.log`""
    $code = (Start-Process msiexec.exe $arguments -Wait -PassThru).ExitCode
    Confirm-That ($code -eq $expected) "$step : code $code (attendu : $expected)"
}

# Chaque fichier d'un dossier, par son chemin relatif, et son empreinte ; sauf ceux dont le chemin répond à $except.
function Get-Files([string]$folder, [string]$except = '^$') {
    $files = @{}
    if (Test-Path $folder -PathType Container) {
        foreach ($file in Get-ChildItem $folder -Recurse -File -Force) {
            $path = $file.FullName.Substring($folder.Length + 1)
            if ($path -notmatch $except) { $files[$path] = (Get-FileHash $file.FullName).Hash }
        }
    }
    $files
}

function Confirm-Same([hashtable]$before, [hashtable]$after, [string]$what) {
    $lost = @($before.Keys | Where-Object { -not $after.ContainsKey($_) } | Sort-Object)
    $changed = @($before.Keys | Where-Object { $after.ContainsKey($_) -and $after[$_] -ne $before[$_] } | Sort-Object)
    $added = @($after.Keys | Where-Object { -not $before.ContainsKey($_) } | Sort-Object)
    $same = $before.Count -gt 0 -and $lost.Count + $changed.Count + $added.Count -eq 0
    $detail = $same ? 'identiques' : "$($lost.Count) perdus, $($changed.Count) changés, $($added.Count) en trop : $($lost + $changed + $added | Select-Object -First 8 | Join-String -Separator ', ')"
    Confirm-That $same "$what : $($before.Count) fichiers, $detail"
}

function Get-Installed {
    $keys = foreach ($hive in 'HKCU:', 'HKLM:') { Get-ChildItem "$hive\Software\Microsoft\Windows\CurrentVersion\Uninstall" -ErrorAction SilentlyContinue }
    $keys | Where-Object { $_.GetValue('DisplayName') -eq 'Kairos' } | Select-Object -ExpandProperty PSChildName -Unique
}

# Ce qu'ouvrent les raccourcis du menu Démarrer et du Bureau.
function Get-Shortcuts {
    $shell = New-Object -ComObject WScript.Shell
    $targets = foreach ($link in "$env:APPDATA\Microsoft\Windows\Start Menu\Programs\Kairos\Kairos.lnk", "$env:USERPROFILE\Desktop\Kairos.lnk") {
        if (Test-Path $link) { $shell.CreateShortcut($link).TargetPath } else { 'absent' }
    }
    $targets -join ' | '
}

# Ouvre Kairos, attend $until dans son journal (la base ouverte), fait $meanwhile, ferme sa fenêtre, et rend les lignes de cette
# ouverture.
function Start-Kairos([string]$exe, [string]$until = 'db\.open', [scriptblock]$meanwhile = {}) {
    $seen = @(Get-Content $journal -ErrorAction SilentlyContinue).Count
    Start-Process $exe
    foreach ($second in 1..120) {
        Start-Sleep 1
        $lines = @(Get-Content $journal -ErrorAction SilentlyContinue | Select-Object -Skip $seen)
        if ($lines -match $until) { break }
    }
    Start-Sleep 5
    & $meanwhile
    Get-Process Kairos -ErrorAction SilentlyContinue | Where-Object MainWindowHandle -ne 0 | ForEach-Object { [void]$_.CloseMainWindow() }
    Get-Process Kairos -ErrorAction SilentlyContinue | Wait-Process -Timeout 30 -ErrorAction SilentlyContinue
    Get-Process Kairos -ErrorAction SilentlyContinue | Stop-Process -Force
    @(Get-Content $journal -ErrorAction SilentlyContinue | Select-Object -Skip $seen) -join ' | '
}

# Les données d'une personne, dans le dossier où une version publiée vient de s'installer : écrites par elle, puis recopiées.
function New-Data {
    if (Test-Path $seed) { Copy-Item "$seed\*" $data -Recurse; return }
    New-Item -ItemType Directory "$data\v3\backups", "$data\secrets\exemple" | Out-Null
    Set-Content "$data\v3\diagnostics.on" 'on'
    Write-Host (Start-Kairos "$data\Kairos.exe")
    if (-not (Test-Path "$data\v3\kairos.db")) { throw 'Kairos n''a pas créé sa base.' }
    Set-Content "$data\v3\backups\exemple.json" '{}'
    Set-Content "$data\secrets\exemple\secrets.bin" 'exemple'
    # Un dossier choisi dans les Réglages (bureau-avance.md) : ici le même, l'ouverture suivante dira « folder=chosen ».
    Set-Content "$data\data-location.txt" "$data\v3"
    New-Item -ItemType Directory $seed | Out-Null
    Get-ChildItem $data | Where-Object Name -notin 'Kairos.exe', 'app', 'runtime' | Copy-Item -Destination $seed -Recurse
}

# Installe $file : les données $kept ne changent pas, le programme est complet et seul, et ouvre la même base.
function Confirm-Install([string]$file, [hashtable]$kept, [string]$step) {
    Invoke-Msi i $file 0 $step '/qr'
    Confirm-Same $kept (Get-Files $data) "$step, données"
    Confirm-Same $program[$file] (Get-Files $app) "$step, programme"
    Confirm-That (@(Get-Installed).Count -eq 1) "$step, une seule version installée"
    $links = Get-Shortcuts
    Confirm-That ($links -eq "$app\Kairos.exe | $app\Kairos.exe") "$step, raccourcis : $links"
    $opened = Start-Kairos "$app\Kairos.exe"
    Confirm-That ($opened -match 'folder=chosen' -and $opened -match 'db\.open schema') "$step, même base : $opened"
}

# Ce que les installeurs notent dans le registre, une ligne par valeur.
function Get-Registry {
    foreach ($key in Get-ChildItem $registry -Recurse) { foreach ($name in $key.Property) { "$($key.Name)\$name = $($key.GetValue($name))" } }
}

# windows-data R7 : la version publiée $old est restée à côté de Kairos. Ouvert une fois par $exe, il la rend inoffensive : elle
# s'en va sans toucher aux données.
function Confirm-Harmless([string]$exe, [string]$old) {
    # Une seconde version publiée a noté son dossier ; une version corrigée aussi, sous le même nom mais dans sa propre clé.
    foreach ($key in 'Kairos\1.0.0', 'Kairos-app\1.0.0') { New-Item "$registry\$key" -Force | New-ItemProperty -Name $value -Value 'exemple' | Out-Null }
    $before = @(Get-Registry)
    $opened = Start-Kairos $exe 'old-msi'
    Confirm-That ($opened -match 'folder=chosen.*db\.open schema.*old-msi disarmed 2') "ouverture, même base : $opened"
    # Lu d'ici, pas par Kairos : dans un paquet du Store, Windows peut ne retirer la valeur que pour lui.
    $changes = @(Compare-Object $before @(Get-Registry) | ForEach-Object { "$($_.SideIndicator) $($_.InputObject)" })
    $others = $changes -notlike "<= *\Kairos\*\$value = *"
    Confirm-That ($changes.Count -eq 2 -and -not $others) "registre, une valeur en moins par version publiée, rien d'autre : $($changes -join ', ')"
    $kept = Get-Files $data '^(app|runtime)\\|^Kairos\.exe$'
    Invoke-Msi x $old 0 "retrait de l'ancienne version"
    Confirm-Same $kept (Get-Files $data) 'ancienne version retirée, données'
}

# Un cas part d'une machine sans Kairos ; une erreur l'arrête, pas les suivants.
function Test-Case([string]$name, [scriptblock]$steps) {
    $script:case = $name
    Write-Host "::group::$name"
    try {
        foreach ($product in @(Get-Installed)) { Start-Process msiexec.exe "/x $product /qn /norestart" -Wait }
        Remove-Item $data, $app -Recurse -Force -ErrorAction SilentlyContinue
        Remove-Item $registry -Recurse -ErrorAction SilentlyContinue
        & $steps
    } catch { Confirm-That $false "arrêt : $_" }
    Write-Host '::endgroup::'
}

# windows-data R5 : le programme a son dossier, celui des données n'est pas touché.
foreach ($file in $Msi, $Next) {
    Test-Case "machine neuve, $(Split-Path $file -Leaf)" {
        Invoke-Msi i $file 0 'installation'
        $program[$file] = Get-Files $app
        Confirm-That ($program[$file].ContainsKey('Kairos.exe')) "programme dans Kairos-app, $($program[$file].Count) fichiers"
        Confirm-That (-not (Test-Path $data)) 'rien dans le dossier des données'
    }
}

foreach ($version in $From) {
    Test-Case "depuis la $version" {
        $old = "$work\Kairos-$version.msi"
        curl.exe -sSfL --retry 3 -o $old "https://github.com/SKOHscripts/Kairos/releases/download/v$version/Kairos-windows-x64.msi"
        if ($LASTEXITCODE) { throw "téléchargement de la $version" }
        Invoke-Msi i $old 0 'installation'
        New-Data
        # windows-data R1 : mise à jour depuis une version publiée.
        Confirm-Install $Msi (Get-Files $seed) 'mise à jour'
        Confirm-That (-not (Test-Path "$data\app") -and -not (Test-Path "$data\runtime")) 'mise à jour, ancien programme retiré'
        # windows-data R3 : retrait.
        $kept = Get-Files $data
        Invoke-Msi x $Msi 0 'retrait'
        Confirm-Same $kept (Get-Files $data) 'retrait, données'
        Confirm-That (-not (Test-Path $app)) 'retrait, programme retiré'
    }
}

# windows-data R4 : d'une version corrigée à une plus récente, puis à une plus ancienne, dans le même dossier.
Test-Case 'entre versions corrigées' {
    Invoke-Msi i $Msi 0 'installation'
    Copy-Item $seed $data -Recurse
    Confirm-Install $Next (Get-Files $data) 'version suivante'
    Confirm-Install $Msi (Get-Files $data) 'retour'
    # windows-data R3 : réparation, retrait, nouvelle installation.
    $kept = Get-Files $data
    Invoke-Msi f $Msi 0 'réparation'
    Confirm-Same $kept (Get-Files $data) 'réparation, données'
    Confirm-Same $program[$Msi] (Get-Files $app) 'réparation, programme'
    Invoke-Msi x $Msi 0 'retrait'
    Confirm-Install $Msi $kept 'nouvelle installation'
}

# windows-data R3, R4 : l'installeur laisse choisir son dossier ; même de celui des données, seul le programme s'en va.
Test-Case 'programme dans le dossier des données' {
    $chosen = "/qn INSTALLDIR=`"$data`""
    Invoke-Msi i $Msi 0 'installation' $chosen
    Confirm-That (Test-Path "$data\Kairos.exe") 'programme dans le dossier choisi'
    Copy-Item "$seed\*" $data -Recurse
    Invoke-Msi x $Msi 0 'retrait'
    Confirm-Same (Get-Files $seed) (Get-Files $data) 'retrait, données'
    Invoke-Msi i $Msi 0 'nouvelle installation' $chosen
    Invoke-Msi i $Next 0 'version suivante'
    Confirm-Same (Get-Files $seed) (Get-Files $data) 'version suivante, données'
}

# windows-data R7, R8 : la première version publiée, à côté d'une copie portable.
Test-Case 'copie portable' {
    $old = "$work\Kairos-$($From[-1]).msi"
    Invoke-Msi i $old 0 'installation'
    New-Data
    # windows-data R8 : Windows refuse d'abord de retirer la valeur ; Kairos le dit et ne change rien.
    $name = (Get-ChildItem "$registry\Kairos").Name.Substring('HKEY_CURRENT_USER\'.Length)
    $key = [Microsoft.Win32.Registry]::CurrentUser.OpenSubKey($name, 'ReadWriteSubTree', 'ReadPermissions, ChangePermissions')
    $access = $key.GetAccessControl('Access')
    $refusal = [Security.AccessControl.RegistryAccessRule]::new([Security.Principal.SecurityIdentifier]::new('S-1-1-0'), 'SetValue', 'Deny')
    $access.AddAccessRule($refusal)
    $key.SetAccessControl($access)
    $before = @(Get-Registry)
    $opened = Start-Kairos "$Portable\Kairos.exe" 'old-msi'
    Confirm-That ($opened -match 'folder=chosen.*db\.open schema.*old-msi failed') "valeur refusée, même base : $opened"
    Confirm-That (-not (Compare-Object $before @(Get-Registry))) "valeur refusée, registre inchangé : $($before -join ', ')"
    [void]$access.RemoveAccessRule($refusal)
    $key.SetAccessControl($access)
    Confirm-Harmless "$Portable\Kairos.exe" $old
}

# windows-data R7 : la dernière version d'avant la correction, à côté de celle du Microsoft Store, dont le paquet, non signé,
# demande le mode développeur, donc le compte de la machine.
if ($Store) {
    Test-Case 'version du Microsoft Store' {
        $old = "$work\Kairos-$($From[0]).msi"
        Invoke-Msi i $old 0 'installation'
        New-Data
        New-Item 'HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\AppModelUnlock' -Force |
            New-ItemProperty -Name AllowDevelopmentWithoutDevLicense -Value 1 -PropertyType DWord | Out-Null
        Add-AppxPackage -Register "$Store\AppxManifest.xml"
        $package = Get-AppxPackage SKOHscripts.KairosPlanner
        try {
            $kairos = "shell:AppsFolder\$($package.PackageFamilyName)!Kairos"
            # L'ancienne version est ouverte : Kairos lui laisse la place, sans rien noter, mais la rend inoffensive avant de s'arrêter.
            $noted = Get-ChildItem "$registry\Kairos"
            $folder = $noted.GetValue($value)
            $opened = Start-Kairos "$data\Kairos.exe" -meanwhile {
                Start-Process $kairos
                foreach ($second in 1..60) { Start-Sleep 1; if ($value -notin (Get-Item $noted.PSPath).Property) { break } }
            }
            Confirm-That ($opened -match 'db\.open' -and $opened -notmatch ' start .* start ') "ancienne version ouverte, seule : $opened"
            Confirm-That ($value -notin (Get-Item $noted.PSPath).Property) 'ancienne version ouverte, valeur retirée'
            # Remise en place, et l'ancienne version est fermée.
            Set-ItemProperty $noted.PSPath $value $folder
            Confirm-Harmless $kairos $old
            $opened = Start-Kairos $kairos 'old-msi'
            Confirm-That ($opened -match 'folder=chosen.*db\.open schema.*old-msi disarmed 0') "nouvelle ouverture, même base : $opened"
            $kept = Get-Files $data
        } finally { Remove-AppxPackage $package.PackageFullName }
        Confirm-Same $kept (Get-Files $data) 'version du Microsoft Store retirée, données'
    }
}

# windows-data R6 : un installeur qui n'est pas celui que la correction attend (ici, un installeur déjà corrigé) est refusé.
Test-Case 'installeur inattendu' {
    Copy-Item $Msi "$work\inattendu.msi"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$PSScriptRoot\keep-data.ps1" -Msi "$work\inattendu.msi" *>&1 | Write-Host
    Confirm-That ($LASTEXITCODE -eq 1) "correction refusée, code $LASTEXITCODE (attendu : 1)"
}

# windows-data R2 : un fichier qui porte le nom du dossier du programme fait échouer la mise à jour. En dernier : dans un compte
# sans droits, Windows ne remet pas tout ce qu'il savait de la version d'avant, et la suite en porterait la trace.
Test-Case 'mise à jour en échec' {
    Invoke-Msi i "$work\Kairos-$($From[0]).msi" 0 'installation'
    New-Data
    $before = Get-Files $data
    $links = Get-Shortcuts
    Set-Content $app 'obstacle'
    Invoke-Msi i $Msi 1603 'mise à jour'
    Remove-Item $app
    Confirm-Same $before (Get-Files $data) 'ancien programme et données'
    Confirm-That ((Get-Shortcuts) -eq $links) "raccourcis : $links"
    Write-Host "Version d'avant dans les applications installées : $(@(Get-Installed).Count -eq 1)"
    $opened = Start-Kairos "$data\Kairos.exe"
    Confirm-That ($opened -match 'db\.open schema') "version d'avant, même base : $opened"
    $kept = Get-Files $data '^(app|runtime)\\|^Kairos\.exe$'
    Invoke-Msi i $Msi 0 'nouvel essai'
    Confirm-Same $kept (Get-Files $data '^(app|runtime)\\|^Kairos\.exe$') 'nouvel essai, données'
    Invoke-Msi x $Msi 0 'retrait'
    Confirm-Same $kept (Get-Files $data '^(app|runtime)\\|^Kairos\.exe$') 'retrait, données'
}

$failures | ForEach-Object { Write-Host "::error::$_" }
Write-Host "$($failures.Count) échec(s)."
exit [int]($failures.Count -gt 0)
