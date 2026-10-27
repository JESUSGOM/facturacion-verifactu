$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        $PSScriptRoot `
        -Parent

$raiz =
    Split-Path `
        $backend `
        -Parent

$frontend =
    Join-Path `
        $raiz `
        "frontend"

$dist =
    Join-Path `
        $frontend `
        "dist\gombeth-factura"

$browser =
    Join-Path `
        $dist `
        "browser"

$mvnw =
    Join-Path `
        $backend `
        "mvnw.cmd"


Write-Host "============================================================"
Write-Host " BUILD DISTRIBUCION GOMBETH FACTURA"
Write-Host " ANGULAR + SPRING BOOT JAR"
Write-Host " SIN ARRANCAR APLICACION"
Write-Host "============================================================"
Write-Host ""


# ============================================================
# SEGURIDAD
# ============================================================

$env:VERIFACTU_ENVIO_HABILITADO =
    "false"

$env:VERIFACTU_CONSULTA_HABILITADA =
    "false"

$env:VERIFACTU_QR_ENTORNO =
    "PRUEBAS"


Write-Host "VERIFACTU_ENVIO_HABILITADO=false"
Write-Host "VERIFACTU_CONSULTA_HABILITADA=false"
Write-Host "VERIFACTU_QR_ENTORNO=PRUEBAS"
Write-Host ""


# ============================================================
# 1. BUILD ANGULAR LIMPIO
# ============================================================

Remove-Item `
    $dist `
    -Recurse `
    -Force `
    -ErrorAction SilentlyContinue


Write-Host "===== BUILD ANGULAR ====="
Write-Host ""


Push-Location $frontend

try {

    & $env:ComSpec /d /c "npm run build"

    if ($LASTEXITCODE -ne 0) {
        throw "El build Angular ha fallado."
    }
}
finally {

    Pop-Location
}


$index =
    Join-Path `
        $browser `
        "index.html"


if (-not (Test-Path $index)) {
    throw "No se ha generado browser\index.html."
}


$mainJs =
    @(
        Get-ChildItem `
            $browser `
            -File `
            -Filter "main-*.js"
    )


$stylesCss =
    @(
        Get-ChildItem `
            $browser `
            -File `
            -Filter "styles-*.css"
    )


if ($mainJs.Count -lt 1) {
    throw "No se ha generado main-*.js."
}


if ($stylesCss.Count -lt 1) {
    throw "No se ha generado styles-*.css."
}


Write-Host ""
Write-Host "Angular generado: OK"
Write-Host "index.html: OK"
Write-Host "main JS: OK"
Write-Host "styles CSS: OK"
Write-Host ""


# ============================================================
# 2. PACKAGE SPRING BOOT
#    TESTS OMITIDOS EN ESTE SCRIPT DE EMPAQUETADO
#    NO SE ARRANCA SPRING
# ============================================================

Write-Host "===== MAVEN CLEAN PACKAGE ====="
Write-Host ""


Push-Location $backend

try {

    & $env:ComSpec /d /c `
        "mvnw.cmd -DskipTests clean package"

    if ($LASTEXITCODE -ne 0) {
        throw "Maven package ha fallado."
    }
}
finally {

    Pop-Location
}


# ============================================================
# 3. LOCALIZAR JAR
# ============================================================

$jars =
    @(
        Get-ChildItem `
            (Join-Path $backend "target") `
            -File `
            -Filter "facturacion-*.jar" |
        Where-Object {
            $_.Name -notlike "*.original"
        }
    )


if ($jars.Count -ne 1) {

    $jars |
        Select-Object FullName

    throw "Se esperaba exactamente un JAR ejecutable."
}


$jar =
    $jars[0]


Write-Host ""
Write-Host "JAR:" $jar.FullName
Write-Host "Bytes:" $jar.Length
Write-Host ""


# ============================================================
# 4. COMPROBAR ANGULAR DENTRO DEL JAR
# ============================================================

$comandoJar =
    'jar tf "' +
    $jar.FullName +
    '"'


$entradas =
    @(
        & $env:ComSpec /d /c $comandoJar
    )


if ($LASTEXITCODE -ne 0) {
    throw "No se ha podido inspeccionar el JAR."
}


$tieneIndex =
    $entradas -contains `
        "BOOT-INF/classes/static/index.html"


$tieneFavicon =
    $entradas -contains `
        "BOOT-INF/classes/static/favicon.ico"


$tieneMain =
    @(
        $entradas |
        Where-Object {
            $_ -like `
                "BOOT-INF/classes/static/main-*.js"
        }
    ).Count -ge 1


$tieneStyles =
    @(
        $entradas |
        Where-Object {
            $_ -like `
                "BOOT-INF/classes/static/styles-*.css"
        }
    ).Count -ge 1


$jarIncorrecto =
    (-not $tieneIndex) -or
    (-not $tieneFavicon) -or
    (-not $tieneMain) -or
    (-not $tieneStyles)


if ($jarIncorrecto) {

    Write-Host "index.html:" $tieneIndex
    Write-Host "favicon.ico:" $tieneFavicon
    Write-Host "main JS:" $tieneMain
    Write-Host "styles CSS:" $tieneStyles

    throw "El JAR no contiene el frontend Angular completo."
}


Write-Host "============================================================"
Write-Host " JAR INTEGRADO: OK"
Write-Host "============================================================"
Write-Host "index.html: OK"
Write-Host "favicon.ico: OK"
Write-Host "main-*.js: OK"
Write-Host "styles-*.css: OK"
Write-Host "Spring arrancado: False"
Write-Host "BD contactada: False"
Write-Host "AEAT contactada: False"
Write-Host "============================================================"