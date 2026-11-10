param(
    [switch] $Ejecutar,

    [string] $MsiPath
)

$ErrorActionPreference = "Stop"

$Servicio =
    "GombethMySQL84"

$Puerto =
    3306

$Sha256Esperado =
    "5D568C5D6525A0297C20EA3293EC221973413026ED763503237B953D5DE77C37"

if ([string]::IsNullOrWhiteSpace($MsiPath)) {

    $scripts =
        Split-Path `
            $PSScriptRoot `
            -Parent

    $repo =
        Split-Path `
            $scripts `
            -Parent

    $MsiPath =
        Join-Path `
            $repo `
            "target\mysql-local\mysql-8.4.13-winx64.msi"
}

if (-not (Test-Path -LiteralPath $MsiPath)) {
    throw "No existe el MSI de MySQL."
}

$Sha256 =
    (
        Get-FileHash `
            -LiteralPath $MsiPath `
            -Algorithm SHA256
    ).Hash.ToUpperInvariant()

if ($Sha256 -ne $Sha256Esperado) {
    throw "SHA256 del MSI MySQL incorrecto."
}

$ServicioExistente =
    Get-Service `
        -Name $Servicio `
        -ErrorAction SilentlyContinue

$Listener =
    @(
        Get-NetTCPConnection `
            -LocalPort $Puerto `
            -State Listen `
            -ErrorAction SilentlyContinue
    )

$InstallDir =
    Join-Path `
        $env:ProgramFiles `
        "MySQL\MySQL Server 8.4"

$BinDir =
    Join-Path `
        $InstallDir `
        "bin"

$MyIni =
    Join-Path `
        $env:ProgramData `
        "MySQL\MySQL Server 8.4\my.ini"

$BootstrapDir =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\config"

$BootstrapRoot =
    Join-Path `
        $BootstrapDir `
        "mysql-root-bootstrap.dat"

$VcRuntime =
    Join-Path `
        $env:SystemRoot `
        "System32\vcruntime140.dll"

Write-Host "============================================================"
Write-Host " MYSQL LOCAL - PRECHECK"
Write-Host "============================================================"
Write-Host "MSI                    : OK"
Write-Host "SHA256                 : OK"
Write-Host "Servicio objetivo      :" $Servicio
Write-Host "Puerto                  :" $Puerto
Write-Host "Servicio existente     :" ($null -ne $ServicioExistente)
Write-Host "Puerto ocupado         :" ($Listener.Count -gt 0)
Write-Host "VC++ runtime detectado :" (Test-Path -LiteralPath $VcRuntime)
Write-Host "Modo ejecutar          :" $Ejecutar
Write-Host ""

if (-not $Ejecutar) {

    Write-Host "============================================================"
    Write-Host " MYSQL LOCAL: SIMULACION OK"
    Write-Host "============================================================"
    Write-Host "Instalacion ejecutada  : NO"
    Write-Host "Servicio creado        : NO"
    Write-Host "BBDD creada            : NO"
    Write-Host "AEAT contactada        : NO"
    Write-Host "============================================================"

    exit 0
}

# ============================================================
# DESDE AQUI SI MODIFICA EL EQUIPO
# ============================================================

$Principal =
    New-Object `
        Security.Principal.WindowsPrincipal(
            [Security.Principal.WindowsIdentity]::GetCurrent()
        )

if (
    -not $Principal.IsInRole(
        [Security.Principal.WindowsBuiltInRole]::Administrator
    )
) {
    throw "La instalacion requiere PowerShell como Administrador."
}

if ($null -ne $ServicioExistente) {
    throw "Ya existe el servicio $Servicio."
}

if ($Listener.Count -gt 0) {
    throw "El puerto 3306 ya esta ocupado. No se modifica nada."
}

if (-not (Test-Path -LiteralPath $VcRuntime)) {
    throw "Falta Microsoft Visual C++ Runtime requerido por MySQL."
}

# ============================================================
# INSTALAR BINARIOS MYSQL
# ============================================================

$LogDir =
    Join-Path `
        $env:ProgramData `
        "Gombeth Factura\logs"

New-Item `
    -ItemType Directory `
    -Path $LogDir `
    -Force |
    Out-Null

$InstallLog =
    Join-Path `
        $LogDir `
        "mysql84-install.log"

$MsiArgs =
    @(
        "/i",
        "`"$MsiPath`"",
        "/qn",
        "/norestart",
        "/L*v",
        "`"$InstallLog`""
    )

$ProcesoMsi =
    Start-Process `
        -FilePath "msiexec.exe" `
        -ArgumentList $MsiArgs `
        -Wait `
        -PassThru

if (
    $ProcesoMsi.ExitCode -ne 0 -and
    $ProcesoMsi.ExitCode -ne 3010
) {
    throw "Instalacion MSI fallo. ExitCode=$($ProcesoMsi.ExitCode)"
}

# ============================================================
# LOCALIZAR CONFIGURATOR
# ============================================================

$Configuradores =
    @(
        Join-Path $BinDir "mysql_configurator.exe"
        Join-Path $BinDir "mysql-configurator.exe"
    )

$Configurador =
    $Configuradores |
        Where-Object {
            Test-Path -LiteralPath $_
        } |
        Select-Object -First 1

if ([string]::IsNullOrWhiteSpace($Configurador)) {
    throw "No se encontro MySQL Configurator."
}

# ============================================================
# PASSWORD ROOT ALEATORIA
# ============================================================

$Bytes =
    New-Object byte[] 32

$Rng =
    [Security.Cryptography.RandomNumberGenerator]::Create()

try {

    $Rng.GetBytes(
        $Bytes
    )
}
finally {

    $Rng.Dispose()
}

$RootPassword =
    [Convert]::ToBase64String($Bytes).
        TrimEnd("=").
        Replace("+", "-").
        Replace("/", "_")

# Configurator admite MYSQL_PWD.
$env:MYSQL_PWD =
    $RootPassword

try {

    $ConfigArgs =
        @(
            "--console",
            "--action=configure",
            "--config-type=Developer",
            "--enable-tcp-ip=true",
            "--port=3306",
            "--open_win_firewall=false",
            "--enable-named-pipes=false",
            "--shared-memory=false",
            "--configure-as-service=true",
            "--windows-service-name=GombethMySQL84",
            "--windows-service-auto-start=true",
            "--install-sample-database=None",
            "--enable-log-bin=false"
        )

    $ProcesoConfig =
        Start-Process `
            -FilePath $Configurador `
            -ArgumentList $ConfigArgs `
            -Wait `
            -PassThru `
            -NoNewWindow

    if ($ProcesoConfig.ExitCode -ne 0) {
        throw (
            "MySQL Configurator fallo. ExitCode=" +
            $ProcesoConfig.ExitCode
        )
    }
}
finally {

    Remove-Item `
        Env:MYSQL_PWD `
        -ErrorAction SilentlyContinue
}

# ============================================================
# FORZAR ESCUCHA EXCLUSIVAMENTE LOCAL
# ============================================================

if (-not (Test-Path -LiteralPath $MyIni)) {
    throw "No existe my.ini despues de configurar MySQL."
}

$Ini =
    [System.IO.File]::ReadAllText(
        $MyIni
    )

if (
    $Ini -match
    '(?im)^\s*bind-address\s*='
) {

    $Ini =
        [regex]::Replace(
            $Ini,
            '(?im)^\s*bind-address\s*=.*$',
            'bind-address=127.0.0.1'
        )
}
else {

    $Ini =
        $Ini -replace
            '(?im)^\[mysqld\]\s*$',
            "[mysqld]`r`nbind-address=127.0.0.1"
}

# Deshabilitar X Plugin: Gombeth Factura no utiliza X Protocol.
if (
    $Ini -match
    '(?im)^\s*mysqlx\s*='
) {

    $Ini =
        [regex]::Replace(
            $Ini,
            '(?im)^\s*mysqlx\s*=.*$',
            'mysqlx=0'
        )
}
else {

    $Ini =
        $Ini -replace
            '(?im)^\[mysqld\]\s*$',
            "[mysqld]`r`nmysqlx=0"
}
[System.IO.File]::WriteAllText(
    $MyIni,
    $Ini,
    [System.Text.UTF8Encoding]::new($false)
)

Restart-Service `
    -Name $Servicio `
    -Force

Start-Sleep `
    -Seconds 2

$ServicioFinal =
    Get-Service `
        -Name $Servicio `
        -ErrorAction Stop

if ($ServicioFinal.Status -ne "Running") {
    throw "El servicio MySQL no esta Running."
}

$ListenersFinales =
    @(
        Get-NetTCPConnection `
            -LocalPort 3306 `
            -State Listen `
            -ErrorAction SilentlyContinue
    )

if ($ListenersFinales.Count -eq 0) {
    throw "MySQL no escucha en el puerto 3306."
}

$Expuesto =
    @(
        $ListenersFinales |
        Where-Object {
            $_.LocalAddress -eq "0.0.0.0" -or
            $_.LocalAddress -eq "::"
        }
    )

if ($Expuesto.Count -gt 0) {
    throw "SEGURIDAD: MySQL esta escuchando externamente."
}

# ============================================================
# GUARDAR ROOT TEMPORAL CON DPAPI
# ============================================================

New-Item `
    -ItemType Directory `
    -Path $BootstrapDir `
    -Force |
    Out-Null

$SecureRoot =
    ConvertTo-SecureString `
        $RootPassword `
        -AsPlainText `
        -Force

$RootProtegido =
    ConvertFrom-SecureString `
        $SecureRoot

[System.IO.File]::WriteAllText(
    $BootstrapRoot,
    $RootProtegido,
    [System.Text.UTF8Encoding]::new($false)
)

$RootPassword =
    $null

Write-Host ""
Write-Host "============================================================"
Write-Host " MYSQL LOCAL: INSTALACION OK"
Write-Host "============================================================"
Write-Host "Servicio               :" $Servicio
Write-Host "Estado                 :" $ServicioFinal.Status
Write-Host "Puerto                 : 3306"
Write-Host "Bind                   : 127.0.0.1"
Write-Host "Firewall abierto       : NO"
Write-Host "Root visible           : NO"
Write-Host "Root bootstrap DPAPI   : SI"
Write-Host "BBDD GombethFactura    : TODAVIA NO"
Write-Host "AEAT                   : NO"
Write-Host "============================================================"