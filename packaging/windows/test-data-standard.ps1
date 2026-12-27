# Relance test-data.ps1 dans un compte sans droits d'administrateur, celui de presque tout le monde : Windows Installer n'y fait
# pas tout comme dans le compte de la machine de CI (docs/spec/windows-data.md). Crée ce compte : machine de CI seulement.
param([Parameter(Mandatory)][string]$Msi, [Parameter(Mandatory)][string]$Next, [Parameter(Mandatory)][string]$Portable)
$ErrorActionPreference = 'Stop'
if ($env:GITHUB_ACTIONS -ne 'true') { throw 'Ce test crée un compte : machine de CI seulement.' }

# Windows Server refuse un installeur lancé sans droits (code 1625), un poste de travail l'accepte.
New-Item 'HKLM:\SOFTWARE\Policies\Microsoft\Windows\Installer' -Force | New-ItemProperty -Name DisableMSI -Value 0 -PropertyType DWord | Out-Null
$password = ConvertTo-SecureString "Aa1!$(New-Guid)" -AsPlainText -Force
New-LocalUser essai -Password $password | Out-Null
Add-LocalGroupMember -SID S-1-5-32-545 -Member essai -ErrorAction SilentlyContinue

$work = 'C:\essai'
New-Item -ItemType Directory $work | Out-Null
icacls $work /grant 'essai:(OI)(CI)F' | Out-Null
Copy-Item "$PSScriptRoot\*.ps1" $work
Copy-Item $Msi "$work\branche.msi"
Copy-Item $Next "$work\suivante.msi"
Copy-Item $Portable "$work\portable" -Recurse
# Le compte reçoit l'environnement de celui qui le lance : un premier PowerShell remet ses dossiers, un second fait les essais.
Set-Content "$work\lance.ps1" @"
`$sid = [Security.Principal.WindowsIdentity]::GetCurrent().User.Value
`$env:USERPROFILE = (Get-ItemProperty "HKLM:\SOFTWARE\Microsoft\Windows NT\CurrentVersion\ProfileList\`$sid").ProfileImagePath
`$env:LOCALAPPDATA = "`$env:USERPROFILE\AppData\Local"
`$env:APPDATA = "`$env:USERPROFILE\AppData\Roaming"
`$env:TEMP = `$env:TMP = "`$env:LOCALAPPDATA\Temp"
`$env:RUNNER_TEMP = '$work'
New-Item -ItemType Directory -Force `$env:TEMP | Out-Null
pwsh -NoProfile -Command '& $work\test-data.ps1 -Msi $work\branche.msi -Next $work\suivante.msi -Portable $work\portable *> $work\journal.txt; exit `$LASTEXITCODE'
exit `$LASTEXITCODE
"@
$account = [pscredential]::new('essai', $password)
$process = Start-Process (Get-Command pwsh).Source "-NoProfile -File $work\lance.ps1" -Credential $account -LoadUserProfile -WorkingDirectory $work -Wait -PassThru
Get-Content "$work\journal.txt"
Copy-Item "$work\windows-data\logs" "$env:RUNNER_TEMP\windows-data\logs\compte sans droits" -Recurse
exit $process.ExitCode
