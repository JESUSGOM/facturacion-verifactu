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
        "prod,desktop,mysql-local,aeat-pre",
        "prod,desktop,mysql-local,aeat-prod",
        "prod,desktop,aeat-prod",
        "prod,desktop,multitenant-agent"
    )

if ($springProfiles -notin $perfilesPermitidos) {

    throw (
        "Perfiles Spring no autorizados para app-image: " +
        $springProfiles
    )
}

$modoAeat =
    "BLOQUEADO"

if (
    -not [string]::IsNullOrWhiteSpace(
        $env:GOMBETH_AEAT_MODO
    )
) {

    $modoAeat =
        $env:GOMBETH_AEAT_MODO.Trim().ToUpperInvariant()
}

$envioAeat =
    "false"

$consultaAeat =
    "false"

$qrEntorno =
    "PRUEBAS"

if ($modoAeat -eq "PRE") {

    if (
        $springProfiles -ne
        "prod,desktop,mysql-local,aeat-pre"
    ) {
        throw "Modo PRE requiere perfil aeat-pre + mysql-local."
    }

    $envioAeat =
        "true"

    $consultaAeat =
        "true"

    $qrEntorno =
        "PRUEBAS"
}
elseif ($modoAeat -eq "PRODUCCION") {

    if (
        $springProfiles -ne
        "prod,desktop,mysql-local,aeat-prod"
    ) {
        throw "Modo PRODUCCION requiere perfil aeat-prod + mysql-local."
    }

    $envioAeat =
        "true"

    $consultaAeat =
        "true"

    $qrEntorno =
        "PRODUCCION"
}
elseif ($modoAeat -ne "BLOQUEADO") {

    throw (
        "GOMBETH_AEAT_MODO no reconocido: " +
        $modoAeat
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
        "1.0.3.0",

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
        "-Dspring.flyway.clean-disabled=true"
    )


#
# En la distribucion comercial BLOQUEADA no se fijan
# verifactu.envio-habilitado, verifactu.consulta-habilitada
# ni verifactu.qr.entorno como propiedades JVM.
#
# De esta forma:
#
# - application.properties mantiene los defaults seguros;
# - la configuracion local puede activarlos posteriormente
#   mediante una accion explicita;
# - PRE y PRODUCCION construidos expresamente siguen pudiendo
#   fijar los valores en el launcher.
#
if ($modoAeat -ne "BLOQUEADO") {

    $jpackageArgs += @(
        "--java-options",
        "-Dverifactu.envio-habilitado=$envioAeat",

        "--java-options",
        "-Dverifactu.consulta-habilitada=$consultaAeat",

        "--java-options",
        "-Dverifactu.qr.entorno=$qrEntorno"
    )
}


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

$configurarBackupOrigen =
    Join-Path `
        $mysqlLocalOrigen `
        "configurar-backup-automatico.ps1"

$mysqlPayloadOrigen =
    Join-Path `
        $backend `
        "target\mysql-local\mysql-8.4.13-winx64.zip"

$vcPayloadOrigen =
    Join-Path `
        $backend `
        "target\mysql-local\vc_redist.x64.exe"

foreach ($archivo in @(
    $bootstrapMysqlOrigen,
    $instalarMysqlOrigen,
    $configurarBackupOrigen
)) {

    if (-not (Test-Path -LiteralPath $archivo)) {
        throw "Falta script MySQL para app-image: $archivo"
    }
}

$perfilesPartes =
    @(
        $springProfiles.Split(",") |
        ForEach-Object {
            $_.Trim()
        }
    )

$requierePayloadMysql =
    $perfilesPartes -contains "mysql-local"

if ($requierePayloadMysql) {

    foreach ($archivo in @(
        $mysqlPayloadOrigen,
        $vcPayloadOrigen
    )) {

        if (-not (Test-Path -LiteralPath $archivo)) {
            throw "Falta payload offline para app-image: $archivo"
        }
    }

    $mysqlSha =
        (
            Get-FileHash `
                -LiteralPath $mysqlPayloadOrigen `
                -Algorithm SHA256
        ).Hash.ToUpperInvariant()

    if (
        $mysqlSha -ne
        "E9CD98B1D23F122987B1AFCA26AD942EFEC5891481103D48AE3CDE237FA3EA54"
    ) {
        throw "SHA256 payload MySQL inesperado."
    }

    $vcSha =
        (
            Get-FileHash `
                -LiteralPath $vcPayloadOrigen `
                -Algorithm SHA256
        ).Hash.ToUpperInvariant()

    if (
        $vcSha -ne
        "9C02C9ED120F671B900E6B9471D890E3B2414117A7E53F4AE2E855466FA2B7C9"
    ) {
        throw "SHA256 payload VC++ inesperado."
    }

    $firmaVc =
        Get-AuthenticodeSignature `
            -FilePath $vcPayloadOrigen

    if ($firmaVc.Status -ne "Valid") {
        throw "Firma del payload VC++ no valida."
    }

    if (
        $null -eq $firmaVc.SignerCertificate -or
        $firmaVc.SignerCertificate.Subject -notmatch "Microsoft"
    ) {
        throw "Firmante del payload VC++ inesperado."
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

Copy-Item `
    -LiteralPath $configurarBackupOrigen `
    -Destination (
        Join-Path `
            $mysqlLocalDestino `
            "configurar-backup-automatico.ps1"
    ) `
    -Force

if ($requierePayloadMysql) {

    Copy-Item `
        -LiteralPath $mysqlPayloadOrigen `
        -Destination (
            Join-Path `
                $mysqlLocalDestino `
                "mysql-8.4.13-winx64.zip"
        ) `
        -Force

    Copy-Item `
        -LiteralPath $vcPayloadOrigen `
        -Destination (
            Join-Path `
                $mysqlLocalDestino `
                "vc_redist.x64.exe"
        ) `
        -Force

    Write-Host "Payload MySQL offline    : OK"
}
else {

    Write-Host "Payload MySQL offline    : NO REQUERIDO"
}

Write-Host "Scripts MySQL app-image : OK"

Write-Output $image
