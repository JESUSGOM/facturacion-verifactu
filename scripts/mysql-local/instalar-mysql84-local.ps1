param(
    [switch] $Ejecutar,

    [string] $ZipPath
)

$ErrorActionPreference = "Stop"

$Servicio =
    "GombethMySQL84"

$Puerto =
    3306

$Sha256Esperado =
    "E9CD98B1D23F122987B1AFCA26AD942EFEC5891481103D48AE3CDE237FA3EA54"

$InstallDir =
    Join-Path `
        $env:ProgramFiles `
        "MySQL\MySQL Server 8.4"

$BinDir =
    Join-Path `
        $InstallDir `
        "bin"

$Mysqld =
    Join-Path `
        $BinDir `
        "mysqld.exe"

$Mysql =
    Join-Path `
        $BinDir `
        "mysql.exe"

$ProgramDataRoot =
    Join-Path `
        $env:ProgramData `
        "Gombeth Factura\mysql"

$DataDir =
    Join-Path `
        $ProgramDataRoot `
        "data"

$MyIni =
    Join-Path `
        $ProgramDataRoot `
        "my.ini"

$ErrorLog =
    Join-Path `
        $ProgramDataRoot `
        "mysql.err"

$BootstrapDir =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\config"

$BootstrapRoot =
    Join-Path `
        $BootstrapDir `
        "mysql-root-bootstrap.dat"

if ([string]::IsNullOrWhiteSpace($ZipPath)) {

    $scripts =
        Split-Path `
            $PSScriptRoot `
            -Parent

    $repo =
        Split-Path `
            $scripts `
            -Parent

    $ZipPath =
        Join-Path `
            $repo `
            "target\mysql-local\mysql-8.4.13-winx64.zip"
}

if (-not (Test-Path -LiteralPath $ZipPath)) {
    throw "No existe el ZIP MySQL 8.4.13."
}

$Sha256 =
    (
        Get-FileHash `
            -LiteralPath $ZipPath `
            -Algorithm SHA256
    ).Hash.ToUpperInvariant()

if ($Sha256 -ne $Sha256Esperado) {
    throw "SHA256 del ZIP incorrecto."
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

$VersionInstalada =
    $null

if (Test-Path -LiteralPath $Mysqld) {

    $VersionInstalada =
        (Get-Item -LiteralPath $Mysqld).
            VersionInfo.
            ProductVersion
}

Write-Host "============================================================"
Write-Host " MYSQL LOCAL - PRECHECK"
Write-Host "============================================================"
Write-Host "ZIP                    : OK"
Write-Host "Binarios instalados    :" $VersionInstalada
Write-Host "Servicio existente     :" ($null -ne $ServicioExistente)
Write-Host "Puerto 3306 ocupado    :" ($Listener.Count -gt 0)
Write-Host "Datos Gombeth existentes:" (
    Test-Path -LiteralPath $ProgramDataRoot
)
Write-Host "Modo ejecutar          :" $Ejecutar
Write-Host ""

if (-not $Ejecutar) {

    Write-Host "============================================================"
    Write-Host " MYSQL LOCAL: SIMULACION OK"
    Write-Host "============================================================"
    Write-Host "Configurator utilizado : NO"
    Write-Host "mysqld nativo          : SI"
    Write-Host "Instalacion ejecutada  : NO"
    Write-Host "Servicio creado        : NO"
    Write-Host "BBDD creada            : NO"
    Write-Host "AEAT contactada        : NO"
    Write-Host "============================================================"

    exit 0
}

# ============================================================
# DESDE AQUI MODIFICA WINDOWS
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
    throw "PowerShell debe ejecutarse como Administrador."
}

if ($null -ne $ServicioExistente) {
    throw "Ya existe el servicio $Servicio."
}

if ($Listener.Count -gt 0) {
    throw "Puerto 3306 ocupado."
}

if (Test-Path -LiteralPath $ProgramDataRoot) {
    throw "Ya existe el directorio de datos Gombeth MySQL."
}

# ============================================================
# INSTALAR BINARIOS DESDE ZIP SOLO SI HACE FALTA
# ============================================================

$NecesitaZip =
    $true

if (Test-Path -LiteralPath $Mysqld) {

    $VersionActual =
        (Get-Item -LiteralPath $Mysqld).
            VersionInfo.
            ProductVersion

    if ($VersionActual -match '^8\.4\.13') {
        $NecesitaZip = $false
    }
    else {
        throw "Ya existen binarios MySQL de otra version: $VersionActual"
    }
}

if ($NecesitaZip) {

    if (Test-Path -LiteralPath $InstallDir) {
        throw "Ya existe el directorio MySQL sin una instalacion 8.4.13 valida."
    }

    $ExtractRoot =
        Join-Path `
            $env:TEMP `
            ("GombethFactura-mysql-8.4.13-" + $PID)

    Remove-Item `
        -LiteralPath $ExtractRoot `
        -Recurse `
        -Force `
        -ErrorAction SilentlyContinue

    New-Item `
        -ItemType Directory `
        -Path $ExtractRoot `
        -Force |
        Out-Null

    try {

        Write-Host "Extrayendo MySQL 8.4.13..."

        Expand-Archive `
            -LiteralPath $ZipPath `
            -DestinationPath $ExtractRoot `
            -Force

        $Origen =
            Join-Path `
                $ExtractRoot `
                "mysql-8.4.13-winx64"

        $MysqldOrigen =
            Join-Path `
                $Origen `
                "bin\mysqld.exe"

        $MysqlOrigen =
            Join-Path `
                $Origen `
                "bin\mysql.exe"

        if (-not (Test-Path -LiteralPath $MysqldOrigen)) {
            throw "El ZIP no contiene bin\mysqld.exe."
        }

        if (-not (Test-Path -LiteralPath $MysqlOrigen)) {
            throw "El ZIP no contiene bin\mysql.exe."
        }

        $InstallParent =
            Split-Path `
                $InstallDir `
                -Parent

        New-Item `
            -ItemType Directory `
            -Path $InstallParent `
            -Force |
            Out-Null

        Move-Item `
            -LiteralPath $Origen `
            -Destination $InstallDir
    }
    finally {

        Remove-Item `
            -LiteralPath $ExtractRoot `
            -Recurse `
            -Force `
            -ErrorAction SilentlyContinue
    }
}
if (-not (Test-Path -LiteralPath $Mysqld)) {
    throw "No existe mysqld.exe."
}

if (-not (Test-Path -LiteralPath $Mysql)) {
    throw "No existe mysql.exe."
}

$VersionFinal =
    (Get-Item -LiteralPath $Mysqld).
        VersionInfo.
        ProductVersion

if ($VersionFinal -notmatch '^8\.4\.13') {
    throw "Version MySQL inesperada: $VersionFinal"
}

# ============================================================
# CREAR MY.INI
# ============================================================

New-Item `
    -ItemType Directory `
    -Path $ProgramDataRoot `
    -Force |
    Out-Null

$InstallIni =
    $InstallDir.Replace(
        "\",
        "/"
    )

$DataIni =
    $DataDir.Replace(
        "\",
        "/"
    )

$LogIni =
    $ErrorLog.Replace(
        "\",
        "/"
    )

$Ini =
@"
[mysqld]
basedir="$InstallIni"
datadir="$DataIni"
port=3306
bind-address=127.0.0.1
mysqlx=0
character-set-server=utf8mb4
collation-server=utf8mb4_0900_ai_ci
log-error="$LogIni"
"@

[System.IO.File]::WriteAllText(
    $MyIni,
    $Ini,
    [System.Text.UTF8Encoding]::new($false)
)

# ============================================================
# INICIALIZAR DATA DIRECTORY
# Todavia no hay servidor escuchando.
# ============================================================

& $Mysqld `
    "--defaults-file=$MyIni" `
    --initialize-insecure `
    --console

if ($LASTEXITCODE -ne 0) {
    throw "mysqld --initialize-insecure ha fallado."
}

# ============================================================
# INSTALAR SERVICIO WINDOWS
# ============================================================

& $Mysqld `
    --install `
    $Servicio `
    "--defaults-file=$MyIni"

if ($LASTEXITCODE -ne 0) {
    throw "No se pudo crear el servicio $Servicio."
}

Set-Service `
    -Name $Servicio `
    -StartupType Automatic

# ============================================================
# PASSWORD ROOT ALEATORIA COMPATIBLE WINDOWS POWERSHELL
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

# ============================================================
# ARRANCAR SOLO EN LOOPBACK
# ============================================================

Start-Service `
    -Name $Servicio

$Escuchando =
    $false

for ($i = 0; $i -lt 40; $i++) {

    $Actual =
        @(
            Get-NetTCPConnection `
                -LocalPort 3306 `
                -State Listen `
                -ErrorAction SilentlyContinue
        )

    if ($Actual.Count -gt 0) {

        $Escuchando =
            $true

        break
    }

    Start-Sleep `
        -Milliseconds 250
}

if (-not $Escuchando) {
    throw "MySQL no comenzo a escuchar en 3306."
}

# ============================================================
# ASIGNAR PASSWORD ROOT INMEDIATAMENTE
# SQL entra por STDIN, no como argumento del proceso.
# ============================================================

$SqlRoot =
    "ALTER USER 'root'@'localhost' IDENTIFIED BY '$RootPassword';"

$SqlRoot |
    & $Mysql `
        --protocol=TCP `
        --host=127.0.0.1 `
        --port=3306 `
        --user=root `
        --batch `
        --silent

if ($LASTEXITCODE -ne 0) {
    throw "No se pudo proteger la cuenta root."
}

# ============================================================
# VALIDAR PASSWORD NUEVA
# ============================================================

$env:MYSQL_PWD =
    $RootPassword

try {

    $VersionServidor =
        & $Mysql `
            --protocol=TCP `
            --host=127.0.0.1 `
            --port=3306 `
            --user=root `
            --batch `
            --skip-column-names `
            --execute "SELECT VERSION();"

    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo validar root con password."
    }
}
finally {

    Remove-Item `
        Env:MYSQL_PWD `
        -ErrorAction SilentlyContinue
}

$VersionServidor =
    "$VersionServidor".Trim()

if ($VersionServidor -notmatch '^8\.4\.13') {
    throw "Version servidor inesperada: $VersionServidor"
}

# ============================================================
# COMPROBAR RED
# ============================================================

$ListenersFinales =
    @(
        Get-NetTCPConnection `
            -LocalPort 3306 `
            -State Listen `
            -ErrorAction SilentlyContinue
    )

$Externos =
    @(
        $ListenersFinales |
        Where-Object {
            $_.LocalAddress -ne "127.0.0.1"
        }
    )

if ($Externos.Count -gt 0) {
    throw "SEGURIDAD: MySQL escucha fuera de 127.0.0.1."
}

$MysqlX =
    @(
        Get-NetTCPConnection `
            -LocalPort 33060 `
            -State Listen `
            -ErrorAction SilentlyContinue
    )

if ($MysqlX.Count -gt 0) {
    throw "SEGURIDAD: X Plugin esta escuchando."
}

# ============================================================
# GUARDAR ROOT CON DPAPI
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
Write-Host "MySQL                  :" $VersionServidor
Write-Host "Servicio               :" $Servicio
Write-Host "Puerto                 : 3306"
Write-Host "Bind                   : 127.0.0.1"
Write-Host "X Plugin               : DESHABILITADO"
Write-Host "Configurator           : NO UTILIZADO"
Write-Host "Root                   : DPAPI"
Write-Host "GombethFactura         : TODAVIA NO"
Write-Host "AEAT                   : NO"
Write-Host "============================================================"