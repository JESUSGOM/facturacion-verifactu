$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        -Parent $PSScriptRoot

$buildAppImage =
    Join-Path `
        $PSScriptRoot `
        "build-app-image.ps1"

$jpackage =
    Get-Command `
        jpackage.exe `
        -ErrorAction Stop

$appImage =
    Join-Path `
        $backend `
        "target\jpackage\output\Gombeth Factura"

$appExe =
    Join-Path `
        $appImage `
        "Gombeth Factura.exe"

$installerDir =
    Join-Path `
        $backend `
        "target\jpackage\installer"

# Este UUID debe permanecer fijo entre versiones.
# Permite que Windows trate futuras versiones como
# actualizaciones del mismo producto.

$upgradeUuid =
    "7F0A604B-E8DA-4D20-AD43-4D3C7DE58A11"


# ============================================================
# 1. LOCALIZAR WIX
# ============================================================

$wixBin =
    $null

$candle =
    Get-Command `
        candle.exe `
        -ErrorAction SilentlyContinue

$light =
    Get-Command `
        light.exe `
        -ErrorAction SilentlyContinue

if (
    ($null -ne $candle) -and
    ($null -ne $light)
) {

    $wixBin =
        Split-Path `
            -Parent $candle.Source
}
else {

    $candidatos =
        @(
            "${env:ProgramFiles(x86)}\WiX Toolset v3.14\bin",
            "${env:ProgramFiles(x86)}\WiX Toolset v3.11\bin",
            "$env:ProgramFiles\WiX Toolset v3.14\bin",
            "$env:ProgramFiles\WiX Toolset v3.11\bin"
        )

    foreach ($candidato in $candidatos) {

        $candleCandidato =
            Join-Path `
                $candidato `
                "candle.exe"

        $lightCandidato =
            Join-Path `
                $candidato `
                "light.exe"

        $candleExiste =
            Test-Path $candleCandidato

        $lightExiste =
            Test-Path $lightCandidato

        if ($candleExiste -and $lightExiste) {

            $wixBin =
                $candidato

            break
        }
    }
}

if ($null -eq $wixBin) {
    throw "No se encuentra WiX Toolset 3."
}


# ============================================================
# 2. RECONSTRUIR APP-IMAGE
# ============================================================

Write-Host "============================================================"
Write-Host " GENERANDO APP-IMAGE ACTUALIZADA"
Write-Host "============================================================"

& $buildAppImage

if ($LASTEXITCODE -ne 0) {
    throw "build-app-image.ps1 ha fallado."
}

if (-not (Test-Path $appExe)) {
    throw "No existe Gombeth Factura.exe en la app-image."
}


# ============================================================
# 3. DIRECTORIO DE INSTALADOR
# ============================================================

if (Test-Path $installerDir) {

    Remove-Item `
        $installerDir `
        -Recurse `
        -Force
}

New-Item `
    -ItemType Directory `
    -Path $installerDir `
    -Force |
    Out-Null


# ============================================================
# 4. AÑADIR WIX AL PATH SOLO DURANTE EL BUILD
# ============================================================

$pathAnterior =
    $env:PATH

try {

    $env:PATH =
        $wixBin +
        ";" +
        $pathAnterior

    Write-Host ""
    Write-Host "============================================================"
    Write-Host " GENERANDO INSTALADOR EXE"
    Write-Host "============================================================"
    Write-Host "WiX:" $wixBin
    Write-Host "jpackage:" $jpackage.Source
    Write-Host ""

    $argumentos =
        @(
            "--type",
            "exe",

            "--name",
            "Gombeth Factura",

            "--app-image",
            $appImage,

            "--dest",
            $installerDir,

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
        throw "jpackage no pudo generar el instalador EXE."
    }
}
finally {

    $env:PATH =
        $pathAnterior
}


# ============================================================
# 5. VALIDAR RESULTADO
# ============================================================

$instaladores =
    @(
        Get-ChildItem `
            $installerDir `
            -Filter "*.exe" `
            -File
    )

if ($instaladores.Count -ne 1) {

    Write-Host ""
    Get-ChildItem `
        $installerDir `
        -Force

    throw "Se esperaba exactamente un instalador EXE."
}

$installer =
    $instaladores[0]

$tamanoMb =
    [Math]::Round(
        $installer.Length / 1MB,
        2
    )

$hash =
    Get-FileHash `
        -Path $installer.FullName `
        -Algorithm SHA256

$firma =
    Get-AuthenticodeSignature `
        -FilePath $installer.FullName


Write-Host ""
Write-Host "============================================================"
Write-Host " INSTALADOR GENERADO"
Write-Host "============================================================"
Write-Host "Fichero:" $installer.FullName
Write-Host "Tamano MB:" $tamanoMb
Write-Host "SHA256:" $hash.Hash
Write-Host "Firma Authenticode:" $firma.Status
Write-Host "Acceso directo escritorio: SI"
Write-Host "Menu Inicio: SI"
Write-Host "Selector directorio: SI"
Write-Host "Instalacion ejecutada: NO"
Write-Host "AEAT contactada: NO"
Write-Host "============================================================"

Write-Output $installer.FullName