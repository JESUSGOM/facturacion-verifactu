$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        -Parent $PSScriptRoot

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

$destino =
    Join-Path `
        $backend `
        "target\jpackage\installer"

$localBase =
    [Environment]::GetFolderPath(
        "LocalApplicationData"
    )

$trabajo =
    Join-Path `
        $localBase `
        "GombethFactura-installer-build"

$appImageLocal =
    Join-Path `
        $trabajo `
        "Gombeth Factura"

$msiOut =
    Join-Path `
        $trabajo `
        "msi"

$msiTemp =
    Join-Path `
        $trabajo `
        "temp-msi"

$burnDir =
    Join-Path `
        $trabajo `
        "burn"

$version =
    "1.0.0"

$upgradeUuidMsi =
    "7F0A604B-E8DA-4D20-AD43-4D3C7DE58A11"

$upgradeUuidBundle =
    "1B6C2802-B65F-4CC4-A0A4-8B5F2D33F20A"

$wixBin =
    "C:\Program Files (x86)\WiX Toolset v3.14\bin"

$jpackage =
    Get-Command `
        jpackage.exe `
        -ErrorAction Stop

$candle =
    Join-Path `
        $wixBin `
        "candle.exe"

$light =
    Join-Path `
        $wixBin `
        "light.exe"

$bal =
    Join-Path `
        $wixBin `
        "WixBalExtension.dll"

$utf8 =
    New-Object System.Text.UTF8Encoding($false)


Write-Host "============================================================"
Write-Host " BUILD INSTALADOR GOMBETH FACTURA"
Write-Host " MSI + WIX BURN"
Write-Host "============================================================"


# ============================================================
# 1. HERRAMIENTAS
# ============================================================

if (-not (Test-Path $candle)) {
    throw "No existe candle.exe."
}

if (-not (Test-Path $light)) {
    throw "No existe light.exe."
}

if (-not (Test-Path $bal)) {
    throw "No existe WixBalExtension.dll."
}


# ============================================================
# 2. RECONSTRUIR APP-IMAGE
# ============================================================

Write-Host ""
Write-Host "Generando app-image..."

& $buildAppImage

if ($LASTEXITCODE -ne 0) {
    throw "build-app-image.ps1 ha fallado."
}

if (-not (Test-Path $appExe)) {
    throw "No existe Gombeth Factura.exe en la app-image."
}

Write-Host "App-image: OK"


# ============================================================
# 3. PREPARAR BUILD LOCAL
# ============================================================

if (Test-Path $trabajo) {

    Remove-Item `
        $trabajo `
        -Recurse `
        -Force
}

New-Item `
    -ItemType Directory `
    -Path $trabajo `
    -Force |
    Out-Null

New-Item `
    -ItemType Directory `
    -Path $msiOut `
    -Force |
    Out-Null

New-Item `
    -ItemType Directory `
    -Path $burnDir `
    -Force |
    Out-Null


Copy-Item `
    -Path $appImage `
    -Destination $appImageLocal `
    -Recurse `
    -Force

$appExeLocal =
    Join-Path `
        $appImageLocal `
        "Gombeth Factura.exe"

if (-not (Test-Path $appExeLocal)) {
    throw "La copia local de la app-image ha fallado."
}

Write-Host "App-image local: OK"


# ============================================================
# 4. GENERAR MSI
# ============================================================

$pathAnterior =
    $env:PATH

$codigoMsi =
    $null

try {

    $env:PATH =
        $wixBin +
        ";" +
        $pathAnterior

    Write-Host ""
    Write-Host "Generando MSI..."

    $argumentos =
        @(
            "--type",
            "msi",

            "--name",
            "Gombeth Factura",

            "--app-version",
            $version,

            "--vendor",
            "Gombeth Software Solutions",

            "--app-image",
            $appImageLocal,

            "--dest",
            $msiOut,

            "--temp",
            $msiTemp,

            "--win-menu",

            "--win-menu-group",
            "Gombeth Factura",

            "--win-shortcut",

            "--win-dir-chooser",

            "--win-upgrade-uuid",
            $upgradeUuidMsi
        )

    & $jpackage.Source @argumentos

    $codigoMsi =
        $LASTEXITCODE
}
finally {

    $env:PATH =
        $pathAnterior
}

if ($codigoMsi -ne 0) {
    throw "La generacion del MSI ha fallado."
}


$msis =
    @(
        Get-ChildItem `
            $msiOut `
            -Filter "*.msi" `
            -File
    )

if ($msis.Count -ne 1) {
    throw "Se esperaba exactamente un MSI."
}

$msi =
    $msis[0]

if ($msi.Length -lt 20MB) {
    throw "El MSI generado parece incompleto."
}

Write-Host "MSI MB:" (
    [Math]::Round(
        $msi.Length / 1MB,
        2
    )
)


# ============================================================
# 5. CREAR BUNDLE WIX BURN
# ============================================================

$wxs =
    Join-Path `
        $burnDir `
        "GombethFacturaBundle.wxs"

$wixobj =
    Join-Path `
        $burnDir `
        "GombethFacturaBundle.wixobj"

$exeLocal =
    Join-Path `
        $burnDir `
        "Gombeth-Factura-Setup-$version.exe"

$msiXml =
    $msi.FullName.Replace(
        "&",
        "&amp;"
    )

$bundle = @"
<?xml version="1.0" encoding="UTF-8"?>
<Wix
    xmlns="http://schemas.microsoft.com/wix/2006/wi"
    xmlns:bal="http://schemas.microsoft.com/wix/BalExtension">

    <Bundle
        Name="Gombeth Factura"
        Version="$version.0"
        Manufacturer="Gombeth Software Solutions"
        UpgradeCode="{$upgradeUuidBundle}">

        <BootstrapperApplicationRef
            Id="WixStandardBootstrapperApplication.HyperlinkLicense">

            <bal:WixStandardBootstrapperApplication
                LicenseUrl="" />

        </BootstrapperApplicationRef>

        <Chain>
            <MsiPackage
                SourceFile="$msiXml"
                DisplayInternalUI="yes"
                Visible="yes" />
        </Chain>

    </Bundle>
</Wix>
"@

[System.IO.File]::WriteAllText(
    $wxs,
    $bundle,
    $utf8
)


# ============================================================
# 6. COMPILAR BURN
# ============================================================

Write-Host ""
Write-Host "Compilando bundle Burn..."

& $candle `
    -nologo `
    -ext WixBalExtension `
    -out $wixobj `
    $wxs

if ($LASTEXITCODE -ne 0) {
    throw "candle.exe ha fallado."
}


& $light `
    -nologo `
    -ext WixBalExtension `
    -out $exeLocal `
    $wixobj

if ($LASTEXITCODE -ne 0) {
    throw "light.exe ha fallado."
}

if (-not (Test-Path $exeLocal)) {
    throw "No se genero el instalador EXE."
}

$exeLocalItem =
    Get-Item $exeLocal

if ($exeLocalItem.Length -lt 20MB) {
    throw "El instalador EXE generado parece incompleto."
}

Write-Host "EXE MB:" (
    [Math]::Round(
        $exeLocalItem.Length / 1MB,
        2
    )
)


# ============================================================
# 7. COPIAR RESULTADOS A TARGET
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


$msiFinal =
    Join-Path `
        $destino `
        $msi.Name

$exeFinal =
    Join-Path `
        $destino `
        $exeLocalItem.Name


Copy-Item `
    -Path $msi.FullName `
    -Destination $msiFinal `
    -Force

Copy-Item `
    -Path $exeLocal `
    -Destination $exeFinal `
    -Force


$hashExeOrigen =
    (
        Get-FileHash `
            $exeLocal `
            -Algorithm SHA256
    ).Hash

$hashExeFinal =
    (
        Get-FileHash `
            $exeFinal `
            -Algorithm SHA256
    ).Hash

if ($hashExeOrigen -ne $hashExeFinal) {
    throw "La copia final del EXE no coincide."
}


$hashMsiOrigen =
    (
        Get-FileHash `
            $msi.FullName `
            -Algorithm SHA256
    ).Hash

$hashMsiFinal =
    (
        Get-FileHash `
            $msiFinal `
            -Algorithm SHA256
    ).Hash

if ($hashMsiOrigen -ne $hashMsiFinal) {
    throw "La copia final del MSI no coincide."
}


# ============================================================
# 8. RESULTADO
# ============================================================

$firma =
    Get-AuthenticodeSignature `
        -FilePath $exeFinal

Write-Host ""
Write-Host "============================================================"
Write-Host " INSTALADOR WINDOWS GENERADO"
Write-Host "============================================================"
Write-Host "EXE:" $exeFinal
Write-Host "EXE MB:" (
    [Math]::Round(
        (Get-Item $exeFinal).Length / 1MB,
        2
    )
)
Write-Host "EXE SHA256:" $hashExeFinal
Write-Host "Firma:" $firma.Status
Write-Host "MSI:" $msiFinal
Write-Host "MSI MB:" (
    [Math]::Round(
        (Get-Item $msiFinal).Length / 1MB,
        2
    )
)
Write-Host "MSI SHA256:" $hashMsiFinal
Write-Host "============================================================"


# ============================================================
# 9. LIMPIEZA
# ============================================================

Remove-Item `
    $trabajo `
    -Recurse `
    -Force `
    -ErrorAction SilentlyContinue