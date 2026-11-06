$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        $PSScriptRoot `
        -Parent

Set-Location $backend

$version =
    "1.0.2.0"

$wixDir =
    "C:\Tools\WiX-3.14.1"

$upgradeUuid =
    "7B0F87DF-94D2-4AE2-9E7E-5981D305D89C"

$buildAppImage =
    Join-Path `
        $PSScriptRoot `
        "build-app-image.ps1"

$appImage =
    Join-Path `
        $backend `
        "target\jpackage\output\Gombeth Factura"

$launcherCfg =
    Join-Path `
        $appImage `
        "app\Gombeth Factura.cfg"

$destino =
    Join-Path `
        $backend `
        "target\jpackage\aeat-prod-validacion-exe"

$trabajoLocal =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\build-aeat-prod-validacion-exe"

$appImageLocal =
    Join-Path `
        $trabajoLocal `
        "Gombeth Factura"

$tempLocal =
    Join-Path `
        $trabajoLocal `
        "temp"

$nombreFinal =
    "Gombeth-Factura-1.0.2.0-AEAT-PROD-VALIDACION-Setup.exe"

Write-Host "============================================================"
Write-Host " BUILD EXE AEAT PROD VALIDACION"
Write-Host " GOMBETH FACTURA $version"
Write-Host " ENVIO Y CONSULTA AEAT BLOQUEADOS"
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

Write-Host "candle.exe :" $candle.Source
Write-Host "light.exe  :" $light.Source
Write-Host "jpackage   :" $jpackage.Source
Write-Host ""

# ============================================================
# 2. COMPILAR JAR ACTUAL
#
# No arranca Spring Boot.
# No conecta BBDD.
# No conecta AEAT.
# ============================================================

Write-Host "===== COMPILAR JAR ====="
Write-Host ""

mvn `
    -DskipTests `
    package

if ($LASTEXITCODE -ne 0) {
    throw "mvn package ha fallado."
}

$jar =
    Join-Path `
        $backend `
        "target\facturacion-1.0.0.jar"

if (-not (Test-Path $jar)) {
    throw "No existe el JAR generado: $jar"
}

Write-Host ""
Write-Host "JAR actual : OK"
Write-Host ""

# ============================================================
# 3. GENERAR APP-IMAGE AEAT PROD
# ============================================================

$valorAnterior =
    $env:GOMBETH_SPRING_PROFILES

try {

    $env:GOMBETH_SPRING_PROFILES =
        "prod,desktop,aeat-prod"

    & $buildAppImage

    if ($LASTEXITCODE -ne 0) {
        throw "build-app-image.ps1 ha fallado."
    }
}
finally {

    if ($null -eq $valorAnterior) {

        Remove-Item `
            Env:GOMBETH_SPRING_PROFILES `
            -ErrorAction SilentlyContinue
    }
    else {

        $env:GOMBETH_SPRING_PROFILES =
            $valorAnterior
    }
}

if (-not (Test-Path $appImage)) {
    throw "No existe la app-image AEAT PROD."
}

if (-not (Test-Path $launcherCfg)) {
    throw "No existe Gombeth Factura.cfg"
}

Write-Host ""
Write-Host "App-image AEAT PROD : OK"
Write-Host ""

# ============================================================
# 4. CERROJOS DE SEGURIDAD DEL LAUNCHER
# ============================================================

$cfg =
    Get-Content `
        $launcherCfg `
        -Raw `
        -Encoding UTF8

$esperados = @(
    "-Dspring.profiles.active=prod,desktop,aeat-prod",
    "-Dserver.address=127.0.0.1",
    "-Dspring.jpa.hibernate.ddl-auto=validate",
    "-Dspring.flyway.enabled=false",
    "-Dspring.flyway.clean-disabled=true",
    "-Dverifactu.envio-habilitado=false",
    "-Dverifactu.consulta-habilitada=false",
    "-Dverifactu.qr.entorno=PRUEBAS"
)

foreach ($esperado in $esperados) {

    if (-not $cfg.Contains($esperado)) {
        throw "Falta en launcher: $esperado"
    }
}

foreach ($prohibido in @(
    "-Dverifactu.envio-habilitado=true",
    "-Dverifactu.consulta-habilitada=true",
    "-Dverifactu.qr.entorno=PRODUCCION"
)) {

    if ($cfg.Contains($prohibido)) {
        throw "SEGURIDAD: valor prohibido en launcher: $prohibido"
    }
}

Write-Host "Perfil aeat-prod       : SI"
Write-Host "Envio AEAT             : BLOQUEADO"
Write-Host "Consulta AEAT          : BLOQUEADA"
Write-Host "QR                     : PRUEBAS"
Write-Host ""

# ============================================================
# 5. COPIA LOCAL DE APP-IMAGE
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
    -Destination $appImageLocal `
    -Recurse `
    -Force

if (-not (Test-Path $appImageLocal)) {
    throw "No se pudo copiar la app-image a local."
}

Write-Host "App-image local        : OK"
Write-Host ""

# ============================================================
# 6. PREPARAR DESTINO
# ============================================================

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

if (Test-Path $tempLocal) {

    Remove-Item `
        $tempLocal `
        -Recurse `
        -Force
}

New-Item `
    -ItemType Directory `
    -Path $tempLocal `
    -Force |
    Out-Null

# ============================================================
# 7. GENERAR EXE
# ============================================================

Write-Host "===== JPACKAGE EXE ====="
Write-Host ""

$jpackageArgs =
    @(
        "--type",
        "exe",

        "--app-image",
        $appImageLocal,

        "--dest",
        $destino,

        "--name",
        "Gombeth Factura AEAT PROD Validacion",

        "--app-version",
        $version,

        "--vendor",
        "Gombeth Software Solutions",

        "--description",
        "Gombeth Factura - validacion segura del perfil AEAT PROD",

        "--win-upgrade-uuid",
        $upgradeUuid,

        "--win-dir-chooser",

        "--win-menu",

        "--win-shortcut",

        "--temp",
        $tempLocal
    )

& $jpackage.Source @jpackageArgs

if ($LASTEXITCODE -ne 0) {
    throw "jpackage EXE ha fallado."
}

# ============================================================
# 8. LOCALIZAR Y RENOMBRAR EXE
# ============================================================

$exes =
    @(
        Get-ChildItem `
            $destino `
            -File `
            -Filter "*.exe"
    )

if ($exes.Count -ne 1) {

    Write-Host "EXE encontrados:"
    $exes.FullName

    throw "Se esperaba exactamente un EXE generado."
}

$exeGenerado =
    $exes[0]

$exeFinal =
    Join-Path `
        $destino `
        $nombreFinal

if (
    $exeGenerado.FullName -ne
    $exeFinal
) {

    Move-Item `
        $exeGenerado.FullName `
        $exeFinal `
        -Force
}

if (-not (Test-Path $exeFinal)) {
    throw "No existe el EXE final."
}

# ============================================================
# 9. HASH + FIRMA
# ============================================================

$hash =
    Get-FileHash `
        $exeFinal `
        -Algorithm SHA256

$firma =
    Get-AuthenticodeSignature `
        $exeFinal

Write-Host ""
Write-Host "===== EXE GENERADO ====="
Write-Host "Ruta    :" $exeFinal
Write-Host "Bytes   :" (Get-Item $exeFinal).Length
Write-Host "SHA256  :" $hash.Hash
Write-Host "Firma   :" $firma.Status
Write-Host ""

Write-Host "============================================================"
Write-Host " EXE AEAT PROD VALIDACION GENERADO"
Write-Host "============================================================"
Write-Host "Perfil                 : prod,desktop,aeat-prod"
Write-Host "Envio AEAT             : BLOQUEADO"
Write-Host "Consulta AEAT          : BLOQUEADA"
Write-Host "QR                     : PRUEBAS"
Write-Host "Instalador ejecutado   : NO"
Write-Host "Aplicacion ejecutada   : NO"
Write-Host "BBDD contactada        : NO"
Write-Host "AEAT contactada        : NO"
Write-Host "============================================================"