param(
    [switch] $Ejecutar,

    [string] $AppExe,

    [string] $InstallerMysqlScript
)

$ErrorActionPreference = "Stop"

$ServicioMysql =
    "GombethMySQL84"

$VersionMysql =
    "8.4.13"

$UrlMysql =
    "https://cdn.mysql.com/Downloads/MySQL-8.4/mysql-8.4.13-winx64.msi"

$Sha256Mysql =
    "5D568C5D6525A0297C20EA3293EC221973413026ED763503237B953D5DE77C37"

$ConfigDir =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\config"

$CredencialRuntime =
    Join-Path `
        $ConfigDir `
        "mysql-local.properties"

$BootstrapRoot =
    Join-Path `
        $ConfigDir `
        "mysql-root-bootstrap.dat"

$MsiTemporal =
    Join-Path `
        $env:TEMP `
        "mysql-8.4.13-winx64.msi"

if (
    [string]::IsNullOrWhiteSpace(
        $InstallerMysqlScript
    )
) {

    $InstallerMysqlScript =
        Join-Path `
            $PSScriptRoot `
            "instalar-mysql84-local.ps1"
}

Write-Host "============================================================"
Write-Host " GOMBETH FACTURA - MYSQL LOCAL"
Write-Host "============================================================"
Write-Host ""

$servicio =
    Get-Service `
        -Name $ServicioMysql `
        -ErrorAction SilentlyContinue

$credencialExiste =
    Test-Path `
        -LiteralPath $CredencialRuntime

Write-Host "MySQL servicio         :" (
    $null -ne $servicio
)

if ($null -ne $servicio) {
    Write-Host "MySQL estado           :" $servicio.Status
}

Write-Host "Credencial runtime     :" $credencialExiste
Write-Host "Modo ejecutar          :" $Ejecutar
Write-Host ""

# ============================================================
# INSTALACION YA COMPLETA
# ============================================================

if (
    $null -ne $servicio `
        -and
    $servicio.Status -eq "Running" `
        -and
    $credencialExiste
) {

    Write-Host "============================================================"
    Write-Host " MYSQL LOCAL: YA CONFIGURADO"
    Write-Host "============================================================"
    Write-Host "Servicio               : RUNNING"
    Write-Host "Credencial runtime     : PRESENTE"
    Write-Host "Accion necesaria       : NO"
    Write-Host "============================================================"

    exit 0
}

# ============================================================
# SIMULACION
# ============================================================

if (-not $Ejecutar) {

    Write-Host "============================================================"
    Write-Host " BOOTSTRAP MYSQL: SIMULACION OK"
    Write-Host "============================================================"
    Write-Host "Descarga MySQL         : NO"
    Write-Host "Instalacion MySQL      : NO"
    Write-Host "BBDD creada            : NO"
    Write-Host "Credencial creada      : NO"
    Write-Host "AEAT contactada        : NO"
    Write-Host "============================================================"

    exit 0
}

# ============================================================
# EJECUCION REAL
# ============================================================

if (
    [string]::IsNullOrWhiteSpace(
        $AppExe
    )
) {

    throw "Debe indicarse AppExe en modo -Ejecutar."
}

if (-not (Test-Path -LiteralPath $AppExe)) {
    throw "No existe Gombeth Factura.exe: $AppExe"
}

$identidad =
    [Security.Principal.WindowsIdentity]::GetCurrent()

$principal =
    [Security.Principal.WindowsPrincipal]::new(
        $identidad
    )

$esAdministrador =
    $principal.IsInRole(
        [Security.Principal.WindowsBuiltInRole]::Administrator
    )

if (-not $esAdministrador) {

    Write-Host "Elevacion UAC          : SOLICITADA"

    $argumentosElevados =
        @(
            "-NoProfile",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            "`"$PSCommandPath`"",
            "-Ejecutar",
            "-AppExe",
            "`"$AppExe`"",
            "-InstallerMysqlScript",
            "`"$InstallerMysqlScript`""
        )

    $procesoElevado =
        Start-Process `
            -FilePath "powershell.exe" `
            -ArgumentList $argumentosElevados `
            -Verb RunAs `
            -Wait `
            -PassThru

    if ($procesoElevado.ExitCode -ne 0) {

        throw (
            "El bootstrap MySQL elevado ha fallado. " +
            "ExitCode=" +
            $procesoElevado.ExitCode
        )
    }

    Write-Host "Elevacion UAC          : OK"

    exit 0
}

Write-Host "Privilegios            : ADMINISTRADOR"
if (
    $null -eq $servicio
) {

    if (
        -not (
            Test-Path `
                -LiteralPath $InstallerMysqlScript
        )
    ) {

        throw (
            "No existe el instalador MySQL local: " +
            $InstallerMysqlScript
        )
    }

    Write-Host "Descargando MySQL $VersionMysql..."

    Remove-Item `
        -LiteralPath $MsiTemporal `
        -Force `
        -ErrorAction SilentlyContinue

    Invoke-WebRequest `
        -Uri $UrlMysql `
        -OutFile $MsiTemporal `
        -UseBasicParsing

    if (-not (Test-Path -LiteralPath $MsiTemporal)) {
        throw "No se ha descargado el MSI MySQL."
    }

    $sha =
        (
            Get-FileHash `
                -LiteralPath $MsiTemporal `
                -Algorithm SHA256
        ).Hash.ToUpperInvariant()

    if ($sha -ne $Sha256Mysql) {

        Remove-Item `
            -LiteralPath $MsiTemporal `
            -Force `
            -ErrorAction SilentlyContinue

        throw "SHA256 incorrecto para MySQL MSI."
    }

    Write-Host "MySQL MSI              : SHA256 OK"

    & $InstallerMysqlScript `
        -Ejecutar `
        -MsiPath $MsiTemporal

    if ($LASTEXITCODE -ne 0) {
        throw "La instalacion local de MySQL ha fallado."
    }

    Remove-Item `
        -LiteralPath $MsiTemporal `
        -Force `
        -ErrorAction SilentlyContinue

    $servicio =
        Get-Service `
            -Name $ServicioMysql `
            -ErrorAction Stop
}

if ($servicio.Status -ne "Running") {
    throw "GombethMySQL84 no esta Running."
}

# ============================================================
# APROVISIONAMIENTO DE GOMBETHFACTURA
# ============================================================

if (
    Test-Path `
        -LiteralPath $CredencialRuntime
) {

    Write-Host "Credencial runtime     : YA EXISTE"

    exit 0
}

if (-not (Test-Path -LiteralPath $BootstrapRoot)) {

    throw (
        "MySQL esta instalado pero no existe " +
        "la credencial bootstrap root."
    )
}

$rootProtegido =
    [System.IO.File]::ReadAllText(
        $BootstrapRoot
    ).Trim()

$rootSecure =
    ConvertTo-SecureString `
        $rootProtegido

$rootPassword =
    [System.Net.NetworkCredential]::new(
        "",
        $rootSecure
    ).Password

if (
    [string]::IsNullOrWhiteSpace(
        $rootPassword
    )
) {

    throw "No se pudo recuperar la password root."
}

try {

    $env:GOMBETH_MYSQL_ROOT_PASSWORD =
        $rootPassword

    Write-Host "Aprovisionando GombethFactura..."

    $proceso =
        Start-Process `
            -FilePath $AppExe `
            -ArgumentList @(
                "--gombeth.mysql-local.aprovisionar"
            ) `
            -Wait `
            -PassThru

    if ($proceso.ExitCode -ne 0) {

        throw (
            "El aprovisionamiento de GombethFactura " +
            "ha fallado. ExitCode=" +
            $proceso.ExitCode
        )
    }
}
finally {

    Remove-Item `
        Env:GOMBETH_MYSQL_ROOT_PASSWORD `
        -ErrorAction SilentlyContinue

    $rootPassword =
        $null
}

if (
    -not (
        Test-Path `
            -LiteralPath $CredencialRuntime
    )
) {

    throw (
        "El aprovisionamiento termino pero no existe " +
        "mysql-local.properties."
    )
}

Remove-Item `
    -LiteralPath $BootstrapRoot `
    -Force

if (Test-Path -LiteralPath $BootstrapRoot) {
    throw "No se pudo eliminar el bootstrap root."
}

Write-Host ""
Write-Host "============================================================"
Write-Host " MYSQL LOCAL: CONFIGURACION COMPLETADA"
Write-Host "============================================================"
Write-Host "MySQL                  : 8.4.13"
Write-Host "Servicio               : GombethMySQL84 RUNNING"
Write-Host "BBDD                    : GombethFactura"
Write-Host "Usuario runtime        : gombeth_app"
Write-Host "Credencial runtime     : DPAPI"
Write-Host "Bootstrap root         : ELIMINADO"
Write-Host "AEAT contactada        : NO"
Write-Host "============================================================"