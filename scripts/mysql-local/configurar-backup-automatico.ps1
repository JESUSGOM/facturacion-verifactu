param(
    [string] $AppExe =
        "C:\Program Files\Gombeth Factura\Gombeth Factura.exe",

    [string] $Hora =
        "20:00",

    [switch] $Ejecutar
)

$ErrorActionPreference =
    "Stop"

$NombreTarea =
    "Gombeth Factura - Backup diario"

$ArgumentoBackup =
    "--gombeth.mysql-local.backup"

if (
    [string]::IsNullOrWhiteSpace(
        $AppExe
    )
) {
    throw "AppExe es obligatorio."
}

if (
    -not (
        Test-Path `
            -LiteralPath $AppExe `
            -PathType Leaf
    )
) {
    throw "No existe Gombeth Factura.exe: $AppExe"
}

try {

    $HoraProgramada =
        [DateTime]::ParseExact(
            $Hora,
            "HH:mm",
            [System.Globalization.CultureInfo]::InvariantCulture
        )
}
catch {

    throw "Hora invalida. Formato esperado HH:mm."
}

$Usuario =
    [System.Security.Principal.WindowsIdentity]::
        GetCurrent().
        Name

if (
    [string]::IsNullOrWhiteSpace(
        $Usuario
    )
) {
    throw "No se puede determinar el usuario Windows."
}

$Action =
    New-ScheduledTaskAction `
        -Execute $AppExe `
        -Argument $ArgumentoBackup

$Trigger =
    New-ScheduledTaskTrigger `
        -Daily `
        -At $HoraProgramada

$Settings =
    New-ScheduledTaskSettingsSet `
        -StartWhenAvailable `
        -MultipleInstances IgnoreNew

$Principal =
    New-ScheduledTaskPrincipal `
        -UserId $Usuario `
        -LogonType Interactive `
        -RunLevel Limited

Write-Host "Tarea                  :" $NombreTarea
Write-Host "Usuario                :" $Usuario
Write-Host "Aplicacion             :" $AppExe
Write-Host "Argumento              :" $ArgumentoBackup
Write-Host "Periodicidad           : DIARIA"
Write-Host "Hora                   :" $Hora
Write-Host "Si PC estaba apagado   : EJECUTAR AL ESTAR DISPONIBLE"
Write-Host "Instancias simultaneas : IGNORAR NUEVA"

if (-not $Ejecutar) {

    Write-Host ""
    Write-Host "SIMULACION             : OK"
    Write-Host "Tarea registrada       : NO"

    exit 0
}

Register-ScheduledTask `
    -TaskName $NombreTarea `
    -Action $Action `
    -Trigger $Trigger `
    -Settings $Settings `
    -Principal $Principal `
    -Force |
Out-Null

$Tarea =
    Get-ScheduledTask `
        -TaskName $NombreTarea `
        -ErrorAction Stop

if ($null -eq $Tarea) {
    throw "La tarea no aparece registrada."
}

$Accion =
    @(
        $Tarea.Actions
    )[0]

if (
    [string]$Accion.Execute -ne
    $AppExe
) {
    throw "La tarea apunta a otro ejecutable."
}

if (
    [string]$Accion.Arguments -ne
    $ArgumentoBackup
) {
    throw "Argumentos de tarea incorrectos."
}

Write-Host ""
Write-Host "BACKUP AUTOMATICO      : CONFIGURADO"
Write-Host "Tarea registrada       : SI"