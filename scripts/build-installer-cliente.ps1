$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        $PSScriptRoot `
        -Parent

Set-Location $backend

$version =
    "1.0.4.0"

$wixDir =
    "C:\Tools\WiX-3.14.1"

$upgradeUuid =
    "7F0A604B-E8DA-4D20-AD43-4D3C7DE58A11"

$buildAppImage =
    Join-Path `
        $PSScriptRoot `
        "build-app-image.ps1"

$appImage =
    Join-Path `
        $backend `
        "target\jpackage\output\Gombeth Factura"

$appExe =
    Join-Path `
        $appImage `
        "Gombeth Factura.exe"

$cfg =
    Join-Path `
        $appImage `
        "app\Gombeth Factura.cfg"

$jar =
    Join-Path `
        $backend `
        "target\facturacion-1.0.0.jar"

$destino =
    Join-Path `
        $backend `
        "target\jpackage\cliente-exe"

$trabajoLocal =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\build-cliente-exe"

$appImageLocal =
    Join-Path `
        $trabajoLocal `
        "Gombeth Factura"

$tempLocal =
    Join-Path `
        $trabajoLocal `
        "temp"

Write-Host "============================================================"
Write-Host " BUILD EXE CLIENTE - GOMBETH FACTURA $version"
Write-Host " MODO VALIDACION - AEAT BLOQUEADA"
Write-Host "============================================================"
Write-Host ""

# ============================================================
# 1. HERRAMIENTAS
# ============================================================

if (-not (Test-Path $wixDir)) {
    throw "WiX no existe en $wixDir"
}

$env:Path =
    "$wixDir;$env:Path"

$candle =
    Get-Command `
        candle.exe `
        -ErrorAction Stop

$light =
    Get-Command `
        light.exe `
        -ErrorAction Stop

$jpackage =
    Get-Command `
        jpackage.exe `
        -ErrorAction Stop

Write-Host "candle.exe : $($candle.Source)"
Write-Host "light.exe  : $($light.Source)"
Write-Host "jpackage   : $($jpackage.Source)"
Write-Host ""

# ============================================================
# 2. RECONSTRUIR JAR DESDE EL CODIGO ACTUAL
# ============================================================

# ============================================================
# LIMPIAR RECURSOS ANGULAR ANTERIORES
#
# El nombre de los bundles Angular contiene hash.
# maven-resources-plugin copia los recursos nuevos pero no
# elimina bundles antiguos de target/classes/static.
#
# No se usa "mvn clean" porque target/mysql-local contiene
# el payload offline necesario para construir el instalador.
# ============================================================

$staticAnterior =
    Join-Path `
        $backend `
        "target\classes\static"

if (Test-Path -LiteralPath $staticAnterior) {

    Remove-Item `
        -LiteralPath $staticAnterior `
        -Recurse `
        -Force

    Write-Host "Static Angular anterior: ELIMINADO"
}
else {

    Write-Host "Static Angular anterior: NO EXISTIA"
}

Write-Host "Generando JAR actual..."

if (Test-Path ".\mvnw.cmd") {
    $maven = ".\mvnw.cmd"
}
else {
    $maven = "mvn"
}

& $maven `
    "-DskipTests" `
    package

if ($LASTEXITCODE -ne 0) {
    throw "Maven package ha fallado."
}

if (-not (Test-Path $jar)) {
    throw "No existe $jar"
}

Write-Host "JAR: OK"
Write-Host ""

# ============================================================
# 3. VERIFICAR DECLARACION DENTRO DEL JAR
# ============================================================

Add-Type `
    -AssemblyName System.IO.Compression.FileSystem

$zip =
    [System.IO.Compression.ZipFile]::OpenRead(
        $jar
    )

try {

    $entrada =
        $zip.Entries |
        Where-Object {
            $_.FullName -eq `
                "BOOT-INF/classes/static/declaracion-responsable.html"
        } |
        Select-Object -First 1

    if ($null -eq $entrada) {
        throw "La Declaracion Responsable no esta dentro del JAR."
    }

    $reader =
        New-Object `
            System.IO.StreamReader(
                $entrada.Open(),
                [System.Text.Encoding]::UTF8
            )

    try {
        $declaracion =
            $reader.ReadToEnd()
    }
    finally {
        $reader.Dispose()
    }

    if (
        -not $declaracion.Contains(
            "1.0.4.0"
        )
    ) {
        throw "La Declaracion del JAR no contiene la version 1.0.4.0."
    }

    if (
        -not $declaracion.Contains(
            "27 de noviembre de 2026"
        )
    ) {
        throw "Fecha incorrecta en la Declaracion del JAR."
    }
}
finally {
    $zip.Dispose()
}

Write-Host "Declaracion JAR : 1.0.4.0 OK"
Write-Host ""

# ============================================================
# 4. CREAR APP-IMAGE
# ============================================================

Write-Host "Generando app-image..."

$perfilAnterior =
    $env:GOMBETH_SPRING_PROFILES

$codigoBuildAppImage =
    $null

try {

    $env:GOMBETH_SPRING_PROFILES =
        "prod,desktop,mysql-local"

    & $buildAppImage

    $codigoBuildAppImage =
        $LASTEXITCODE
}
finally {

    if ($null -eq $perfilAnterior) {

        Remove-Item `
            Env:\GOMBETH_SPRING_PROFILES `
            -ErrorAction SilentlyContinue
    }
    else {

        $env:GOMBETH_SPRING_PROFILES =
            $perfilAnterior
    }
}

if ($codigoBuildAppImage -ne 0) {
    throw "build-app-image.ps1 ha fallado."
}

if (-not (Test-Path $appExe)) {
    throw "No existe Gombeth Factura.exe en la app-image."
}

if (-not (Test-Path $cfg)) {
    throw "No existe Gombeth Factura.cfg."
}

Write-Host "App-image: OK"
Write-Host ""

# ============================================================
# 5. GUARDIA DE SEGURIDAD AEAT
# ============================================================

$configLauncher =
    Get-Content `
        $cfg `
        -Raw `
        -Encoding UTF8

$perfilComercialEsperado =
    "-Dspring.profiles.active=prod,desktop,mysql-local"

if (
    -not $configLauncher.Contains(
        $perfilComercialEsperado
    )
) {

    throw (
        "SEGURIDAD: el launcher no usa " +
        "prod,desktop,mysql-local."
    )
}

Write-Host "Perfil comercial : prod,desktop,mysql-local"

$propiedadesLauncherProhibidas = @(
    "-Dverifactu.envio-habilitado=",
    "-Dverifactu.consulta-habilitada=",
    "-Dverifactu.qr.entorno="
)

foreach ($prefijo in $propiedadesLauncherProhibidas) {

    if ($configLauncher.Contains($prefijo)) {

        throw (
            "SEGURIDAD: la distribucion comercial no debe " +
            "fijar en el launcher: $prefijo"
        )
    }
}

$applicationProperties =
    Join-Path `
        $backend `
        "src\main\resources\application.properties"

if (-not (Test-Path -LiteralPath $applicationProperties)) {
    throw "No existe application.properties."
}

$defaults =
    Get-Content `
        $applicationProperties `
        -Raw `
        -Encoding UTF8

$defaultsSeguros = @(
    'verifactu.envio-habilitado=${VERIFACTU_ENVIO_HABILITADO:false}',
    'verifactu.consulta-habilitada=${VERIFACTU_CONSULTA_HABILITADA:false}',
    'verifactu.qr.entorno=${VERIFACTU_QR_ENTORNO:PRUEBAS}'
)

foreach ($valor in $defaultsSeguros) {

    if (-not $defaults.Contains($valor)) {

        throw (
            "SEGURIDAD: falta default seguro: " +
            $valor
        )
    }
}

Write-Host "Envio AEAT      : BLOQUEADO POR DEFAULT"
Write-Host "Consulta AEAT   : BLOQUEADA POR DEFAULT"
Write-Host "QR              : PRUEBAS POR DEFAULT"
Write-Host "Launcher        : ACTIVABLE"
Write-Host ""

# ============================================================
# 6. PREPARAR COPIA LOCAL
# ============================================================

if (Test-Path $trabajoLocal) {

    Remove-Item `
        $trabajoLocal `
        -Recurse `
        -Force
}

New-Item `
    -ItemType Directory `
    -Path $trabajoLocal `
    -Force |
    Out-Null

Copy-Item `
    -Path $appImage `
    -Destination $trabajoLocal `
    -Recurse `
    -Force

if (-not (Test-Path $appImageLocal)) {
    throw "La copia local de la app-image ha fallado."
}

New-Item `
    -ItemType Directory `
    -Path $tempLocal `
    -Force |
    Out-Null

if (Test-Path $destino) {

    Remove-Item `
        $destino `
        -Recurse `
        -Force
}

New-Item `
    -ItemType Directory `
    -Path $destino `
    -Force |
    Out-Null

Write-Host "App-image local : OK"
Write-Host ""

# ============================================================
# 7. GENERAR EXE
# ============================================================

Write-Host "Generando instalador EXE..."
Write-Host ""

$argumentos =
    @(
        "--type",
        "exe",

        "--name",
        "Gombeth Factura",

        "--app-version",
        $version,

        "--vendor",
        "Gombeth Software Solutions",

        "--description",
        "Gombeth Factura - Facturacion y VERI*FACTU",

        "--app-image",
        $appImageLocal,

        "--dest",
        $destino,

        "--temp",
        $tempLocal,

        "--win-menu",

        "--win-menu-group",
        "Gombeth Factura",

        "--win-shortcut",

        "--win-dir-chooser",

        "--win-upgrade-uuid",
        $upgradeUuid
    )

& $jpackage.Source @argumentos

if ($LASTEXITCODE -ne 0) {
    throw "jpackage EXE ha fallado."
}

# ============================================================
# 8. LOCALIZAR Y RENOMBRAR RESULTADO
# ============================================================

$generados =
    @(
        Get-ChildItem `
            $destino `
            -File `
            -Filter "*.exe"
    )

if ($generados.Count -ne 1) {

    $generados |
        Select-Object Name, FullName

    throw `
        "Se esperaba exactamente un EXE y hay $($generados.Count)."
}

$exeGenerado =
    $generados[0]

$nombreFinal =
    "Gombeth-Factura-$version-Setup.exe"

$exeFinal =
    Join-Path `
        $destino `
        $nombreFinal

if ($exeGenerado.FullName -ne $exeFinal) {

    Move-Item `
        $exeGenerado.FullName `
        $exeFinal `
        -Force
}

if (-not (Test-Path $exeFinal)) {
    throw "No existe el instalador final."
}

# ============================================================
# 9. HASH
# ============================================================

$hash =
    Get-FileHash `
        $exeFinal `
        -Algorithm SHA256

Write-Host ""
Write-Host "============================================================"
Write-Host " EXE CLIENTE GENERADO CORRECTAMENTE"
Write-Host "============================================================"
Write-Host "Version          : $version"
Write-Host "Archivo          : $exeFinal"
Write-Host "SHA256           : $($hash.Hash)"
Write-Host "Envio AEAT       : BLOQUEADO"
Write-Host "Consulta AEAT    : BLOQUEADA"
Write-Host "QR               : PRUEBAS"
Write-Host "BBDD contactada  : NO"
Write-Host "AEAT contactada  : NO"
Write-Host "============================================================"