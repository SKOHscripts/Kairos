# Rend un .msi construit par jpackage inoffensif pour les données (docs/spec/windows-data.md R1 à R4, R6) : il fait oublier leur
# dossier aux versions déjà publiées avant de les retirer, dans la transaction de l'installation.
param([Parameter(Mandatory)][string]$Msi)
$ErrorActionPreference = 'Stop'

# Écrite par les versions publiées : figée avec elles.
$key = 'Software\Corentin Michel\Kairos'
# Le dossier du programme, que chaque version note dans le registre et relit dans une propriété du même nom.
$folder = 'RM_RF48431AECBD69377EA800D62616352F20'

$installer = New-Object -ComObject WindowsInstaller.Installer
$db = $installer.OpenDatabase((Resolve-Path -LiteralPath $Msi).ProviderPath, 1)
function Invoke-Sql([string]$sql) {
    try { $view = $db.OpenView($sql); [void]$view.Execute() } catch { throw "$sql : $_" }
    if ($sql -like 'SELECT*') { while ($record = $view.Fetch()) { $record.StringData(1) } }
    [void]$view.Close()
}

# Le composant qui note ce dossier : installé avec chaque version.
$component = @(Invoke-Sql "SELECT ``Component_`` FROM ``Registry`` WHERE ``Name`` = '$folder'")
if ($component.Count -ne 1) { throw "composant introuvable dans $Msi : $component" }

Invoke-Sql ('CREATE TABLE `RemoveRegistry` (`RemoveRegistry` CHAR(72) NOT NULL, `Root` SHORT NOT NULL, ' +
    '`Key` CHAR(255) NOT NULL LOCALIZABLE, `Name` CHAR(255) LOCALIZABLE, `Component_` CHAR(72) NOT NULL PRIMARY KEY `RemoveRegistry`)')
# Racine 1 : HKEY_CURRENT_USER ; nom « - » : la clé entière, sous-clés comprises.
Invoke-Sql ('INSERT INTO `RemoveRegistry` (`RemoveRegistry`, `Root`, `Key`, `Name`, `Component_`) ' +
    "VALUES ('KairosKeepData', 1, '$key', '-', '$component')")
# L'installeur laisse choisir ce dossier : cette version n'en retirera que ses fichiers, sans jamais le vider. Windows Installer
# les chercherait dans le dossier par défaut : elle note le sien hors de la clé effacée, puis le relit (action 51 : une propriété).
Invoke-Sql 'DELETE FROM `WixRemoveFolderEx`'
Invoke-Sql "UPDATE ``Registry`` SET ``Key`` = '${key}-app' WHERE ``Name`` = '$folder'"
Invoke-Sql "UPDATE ``RegLocator`` SET ``Key`` = '${key}-app' WHERE ``Name`` = '$folder'"
Invoke-Sql "INSERT INTO ``CustomAction`` (``Action``, ``Type``, ``Source``, ``Target``) VALUES ('KairosFolder', 51, 'INSTALLDIR', '[$folder]')"
Invoke-Sql "INSERT INTO ``InstallExecuteSequence`` (``Action``, ``Condition``, ``Sequence``) VALUES ('KairosFolder', 'Installed AND $folder', 801)"
Invoke-Sql 'UPDATE `InstallExecuteSequence` SET `Sequence` = 1501 WHERE `Action` = ''RemoveRegistryValues'''
Invoke-Sql 'INSERT INTO `InstallExecuteSequence` (`Action`, `Sequence`) VALUES (''InstallExecute'', 1502)'
Invoke-Sql 'UPDATE `InstallExecuteSequence` SET `Sequence` = 1503 WHERE `Action` = ''RemoveExistingProducts'''

$order = (Invoke-Sql 'SELECT `Action` FROM `InstallExecuteSequence` WHERE `Sequence` > 1499 AND `Sequence` < 1601 ORDER BY `Sequence`') -join ' '
if ($order -ne 'InstallInitialize RemoveRegistryValues InstallExecute RemoveExistingProducts ProcessComponents') { throw "ordre inattendu dans $Msi : $order" }
[void]$db.Commit()
Write-Host "$Msi : $order"
