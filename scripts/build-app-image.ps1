param()

$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        -Parent `
        $PSScriptRoot

$jar =
    Join-Path `
        $backend `
        "target\facturacion-1.0.0.jar"

$work =
    Join-Path `
        $backend `
        "target\jpackage"

$inputDir =
    Join-Path `
        $work `
        "input"

$outputDir =
    Join-Path `
        $work `
        "output"

$image =
    Join-Path `
        $outputDir `
        "Gombeth Factura"

$jarName =
    "facturacion-1.0.0.jar"


if (-not (Test-Path $jar)) {

    throw (
        "No existe el JAR. " +
        "Ejecuta antes scripts\build-distribucion.ps1"
    )
}


$jpackage =
    Get-Command `
        jpackage.exe `
        -ErrorAction Stop

$jdkHome =
    Split-Path `
        (Split-Path $jpackage.Source -Parent) `
        -Parent

$jmods =
    Join-Path `
        $jdkHome `
        "jmods"

if (-not (Test-Path $jmods)) {
    throw "No existe el directorio jmods del JDK."
}


if (Test-Path $work) {

    Remove-Item `
        $work `
        -Recurse `
        -Force
}


New-Item `
    -ItemType Directory `
    -Path $inputDir `
    -Force |
    Out-Null


New-Item `
    -ItemType Directory `
    -Path $outputDir `
    -Force |
    Out-Null


Copy-Item `
    -Path $jar `
    -Destination (
        Join-Path `
            $inputDir `
            $jarName
    ) `
    -Force


# ============================================================
# PERFILES SPRING DEL APP-IMAGE
#
# Por defecto se conserva la distribucion segura habitual:
#     prod,desktop
#
# Para construir expresamente una imagen de validacion del
# contexto AEAT de produccion:
#
#     GOMBETH_SPRING_PROFILES=prod,desktop,aeat-prod
#
# Para construir la app-image del agente multitenant:
#
#     GOMBETH_SPRING_PROFILES=prod,desktop,multitenant-agent
#
# Este selector NO habilita envio ni consulta AEAT.
# ============================================================

$springProfiles =
    if (
        [string]::IsNullOrWhiteSpace(
            $env:GOMBETH_SPRING_PROFILES
        )
    ) {
        "prod,desktop"
    }
    else {
        $env:GOMBETH_SPRING_PROFILES.Trim()
    }

$perfilesPermitidos =
    @(
        "prod,desktop",
        "prod,desktop,mysql-local",
        "prod,desktop,aeat-prod",
        "prod,desktop,multitenant-agent"
    )

if ($springProfiles -notin $perfilesPermitidos) {

    throw (
        "Perfiles Spring no autorizados para app-image: " +
        $springProfiles
    )
}

Write-Host "Perfiles Spring app-image : $springProfiles"
Write-Host ""
$jpackageArgs =
    @(
        "--type",
        "app-image",

        "--name",
        "Gombeth Factura",

        "--dest",
        $outputDir,

        "--input",
        $inputDir,

        "--main-jar",
        $jarName,

        "--app-version",
        "1.0.2.0",

        "--vendor",
        "Gombeth Software Solutions",

        "--description",
        "Gombeth Factura - Facturacion y VERI*FACTU",

        "--java-options",
        "-Dfile.encoding=UTF-8",

        "--module-path",
        $jmods,

        "--add-modules",
        "ALL-MODULE-PATH",

                "--java-options",
        "-Dgombeth.desktop.abrir-navegador=true",

        "--java-options",
        "-Dspring.profiles.active=$springProfiles",

        "--java-options",
        "-Dgombeth.app.dir=`$APPDIR",

        "--java-options",
        "-Dserver.address=127.0.0.1",

        "--java-options",
        "-Dspring.jpa.hibernate.ddl-auto=validate",

        "--java-options",
        "-Dspring.flyway.enabled=false",

        "--java-options",
        "-Dspring.flyway.clean-disabled=true",

        "--java-options",
        "-Dverifactu.envio-habilitado=false",

        "--java-options",
        "-Dverifactu.consulta-habilitada=false",

        "--java-options",
        "-Dverifactu.qr.entorno=PRUEBAS"
    )


& $jpackage.Source @jpackageArgs


if ($LASTEXITCODE -ne 0) {
    throw "jpackage ha fallado."
}


if (-not (Test-Path $image)) {
    throw "No se ha generado la app-image."
}


# ============================================================
# APP-IMAGE - SCRIPTS MYSQL LOCAL
# ============================================================

$mysqlLocalOrigen =
    Join-Path `
        $backend `
        "scripts\mysql-local"

$bootstrapMysqlOrigen =
    Join-Path `
        $mysqlLocalOrigen `
        "bootstrap-mysql84-local.ps1"

$instalarMysqlOrigen =
    Join-Path `
        $mysqlLocalOrigen `
        "instalar-mysql84-local.ps1"

foreach ($archivo in @(
    $bootstrapMysqlOrigen,
    $instalarMysqlOrigen
)) {

    if (-not (Test-Path -LiteralPath $archivo)) {
        throw "Falta script MySQL para app-image: $archivo"
    }
}

$mysqlLocalDestino =
    Join-Path `
        $image `
        "app\mysql-local"

New-Item `
    -ItemType Directory `
    -Path $mysqlLocalDestino `
    -Force |
    Out-Null

Copy-Item `
    -LiteralPath $bootstrapMysqlOrigen `
    -Destination (
        Join-Path `
            $mysqlLocalDestino `
            "bootstrap-mysql84-local.ps1"
    ) `
    -Force

Copy-Item `
    -LiteralPath $instalarMysqlOrigen `
    -Destination (
        Join-Path `
            $mysqlLocalDestino `
            "instalar-mysql84-local.ps1"
    ) `
    -Force

Write-Host "Scripts MySQL app-image : OK"

Write-Output $image