param(
    [string] $Destino
)

$ErrorActionPreference = "Stop"

$Url =
    "https://cdn.mysql.com/Downloads/MySQL-8.4/mysql-8.4.13-winx64.msi"

$Archivo =
    "mysql-8.4.13-winx64.msi"

$TamanoEsperado =
    136192000

$Md5Esperado =
    "FF44ED8AF9F45ACA5ECE06BB0DB5E5DB"

$Sha256Esperado =
    "5D568C5D6525A0297C20EA3293EC221973413026ED763503237B953D5DE77C37"

if ([string]::IsNullOrWhiteSpace($Destino)) {

    $scripts =
        Split-Path `
            $PSScriptRoot `
            -Parent

    $repo =
        Split-Path `
            $scripts `
            -Parent

    $Destino =
        Join-Path `
            $repo `
            "target\mysql-local"
}

New-Item `
    -ItemType Directory `
    -Path $Destino `
    -Force |
    Out-Null

$Msi =
    Join-Path `
        $Destino `
        $Archivo

if (-not (Test-Path -LiteralPath $Msi)) {

    $Temporal =
        "$Msi.download"

    if (Test-Path -LiteralPath $Temporal) {

        Remove-Item `
            -LiteralPath $Temporal `
            -Force
    }

    & curl.exe `
        --location `
        --fail `
        --show-error `
        --output $Temporal `
        $Url

    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo descargar MySQL 8.4.13."
    }

    if (-not (Test-Path -LiteralPath $Temporal)) {
        throw "No existe el fichero descargado."
    }

    Move-Item `
        -LiteralPath $Temporal `
        -Destination $Msi `
        -Force
}

$Item =
    Get-Item `
        -LiteralPath $Msi

if ($Item.Length -ne $TamanoEsperado) {
    throw "Tamano MSI MySQL incorrecto."
}

$Md5 =
    (
        Get-FileHash `
            -LiteralPath $Msi `
            -Algorithm MD5
    ).Hash.ToUpperInvariant()

if ($Md5 -ne $Md5Esperado) {
    throw "MD5 MSI MySQL incorrecto."
}

$Sha256 =
    (
        Get-FileHash `
            -LiteralPath $Msi `
            -Algorithm SHA256
    ).Hash.ToUpperInvariant()

if ($Sha256 -ne $Sha256Esperado) {
    throw "SHA256 MSI MySQL incorrecto."
}

Write-Host "MySQL 8.4.13 MSI       : OK"
Write-Host "Archivo                :" $Msi
Write-Host "Tamano                 : OK"
Write-Host "MD5                    : OK"
Write-Host "SHA256                 : OK"
Write-Host "MySQL instalado        : NO"