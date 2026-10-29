param(
    [ValidateSet("Dev", "Store")]
    [string]$Channel = "Dev",

    [string]$Version = "1.0.0.0",

    [string]$StorePackageName,

    [string]$StorePublisher,

    [string]$StorePublisherDisplayName,

    [switch]$SignDev
)

$ErrorActionPreference = "Stop"


$backend =
    Split-Path `
        -Parent `
        $PSScriptRoot


$appImage =
    Join-Path `
        $backend `
        "target\jpackage\output\Gombeth Factura"


$msixSource =
    Join-Path `
        $PSScriptRoot `
        "msix"


$manifestTemplate =
    Join-Path `
        $msixSource `
        "AppxManifest.template.xml"


$assetsSource =
    Join-Path `
        $msixSource `
        "Assets"


if ($Version -notmatch '^\d+\.\d+\.\d+\.\d+$') {

    throw (
        "Version MSIX no valida. " +
        "Formato esperado: 1.0.0.0"
    )
}


if (-not (Test-Path $appImage)) {

    throw (
        "No existe la app-image. " +
        "Ejecuta antes scripts\build-app-image.ps1"
    )
}


if (-not (Test-Path $manifestTemplate)) {
    throw "No existe AppxManifest.template.xml."
}


if (-not (Test-Path $assetsSource)) {
    throw "No existe scripts\msix\Assets."
}


if ($Channel -eq "Dev") {

    $packageName =
        "GombethFactura.Dev"

    $publisher =
        "CN=Gombeth Factura Development"

    $publisherDisplayName =
        "Gombeth Software Solutions"
}
else {

    if (
        [string]::IsNullOrWhiteSpace(
            $StorePackageName
        )
    ) {

        throw (
            "Para Channel=Store debes indicar " +
            "-StorePackageName con el valor exacto " +
            "de Partner Center."
        )
    }


    if (
        [string]::IsNullOrWhiteSpace(
            $StorePublisher
        )
    ) {

        throw (
            "Para Channel=Store debes indicar " +
            "-StorePublisher con el valor exacto " +
            "de Partner Center."
        )
    }


    if (
        [string]::IsNullOrWhiteSpace(
            $StorePublisherDisplayName
        )
    ) {

        throw (
            "Para Channel=Store debes indicar " +
            "-StorePublisherDisplayName con el valor " +
            "exacto de Partner Center."
        )
    }


    if ($SignDev) {

        throw (
            "-SignDev solamente puede utilizarse " +
            "con Channel=Dev."
        )
    }


    $packageName =
        $StorePackageName

    $publisher =
        $StorePublisher

    $publisherDisplayName =
        $StorePublisherDisplayName
}


$channelDirName =
    $Channel.ToLowerInvariant()


$outputDir =
    Join-Path `
        $backend `
        (
            "target\msix\" +
            $channelDirName
        )


$payload =
    Join-Path `
        $outputDir `
        "payload"


$msix =
    Join-Path `
        $outputDir `
        (
            "Gombeth-Factura-" +
            $Version +
            "-" +
            $channelDirName +
            ".msix"
        )


Write-Host "============================================================"
Write-Host " BUILD MSIX - GOMBETH FACTURA"
Write-Host "============================================================"
Write-Host " Channel:" $Channel
Write-Host " Version:" $Version
Write-Host " Package Name:" $packageName
Write-Host " Publisher:" $publisher
Write-Host " Publisher Display Name:" $publisherDisplayName
Write-Host " SignDev:" $SignDev
Write-Host "============================================================"
Write-Host ""


# ============================================================
# 1. WINDOWS SDK
# ============================================================

$sdkBin =
    "${env:ProgramFiles(x86)}\Windows Kits\10\bin"


$makeappx =
    Get-ChildItem `
        -LiteralPath $sdkBin `
        -Recurse `
        -Filter "makeappx.exe" `
        -File `
        -ErrorAction SilentlyContinue |
    Where-Object {
        $_.FullName -match "\\x64\\"
    } |
    Sort-Object `
        FullName `
        -Descending |
    Select-Object `
        -First 1


if ($null -eq $makeappx) {
    throw "No se encuentra MakeAppx."
}


Write-Host "MakeAppx:" $makeappx.FullName


$signtool =
    $null


if ($SignDev) {

    $signtool =
        Get-ChildItem `
            -LiteralPath $sdkBin `
            -Recurse `
            -Filter "signtool.exe" `
            -File `
            -ErrorAction SilentlyContinue |
        Where-Object {
            $_.FullName -match "\\x64\\"
        } |
        Sort-Object `
            FullName `
            -Descending |
        Select-Object `
            -First 1


    if ($null -eq $signtool) {
        throw "No se encuentra SignTool."
    }


    Write-Host "SignTool:" $signtool.FullName
}


# ============================================================
# 2. LIMPIAR DESTINO
# ============================================================

if (Test-Path $outputDir) {

    Remove-Item `
        -LiteralPath $outputDir `
        -Recurse `
        -Force
}


New-Item `
    -ItemType Directory `
    -Path $payload `
    -Force |
    Out-Null


# ============================================================
# 3. COPIAR APP-IMAGE
# ============================================================

Copy-Item `
    -Path (
        Join-Path `
            $appImage `
            "*"
    ) `
    -Destination $payload `
    -Recurse `
    -Force


$appExe =
    Join-Path `
        $payload `
        "Gombeth Factura.exe"


if (-not (Test-Path $appExe)) {
    throw "El payload no contiene Gombeth Factura.exe."
}


# ============================================================
# 4. COPIAR ASSETS
# ============================================================

$assetsDestino =
    Join-Path `
        $payload `
        "Assets"


New-Item `
    -ItemType Directory `
    -Path $assetsDestino `
    -Force |
    Out-Null


$assetsEsperados =
    @(
        "Square150x150Logo.png",
        "Square44x44Logo.png",
        "StoreLogo.png"
    )


foreach ($asset in $assetsEsperados) {

    $origen =
        Join-Path `
            $assetsSource `
            $asset


    if (-not (Test-Path $origen)) {

        throw (
            "No existe el asset MSIX: " +
            $asset
        )
    }


    Copy-Item `
        -LiteralPath $origen `
        -Destination (
            Join-Path `
                $assetsDestino `
                $asset
        ) `
        -Force
}


# ============================================================
# 5. GENERAR MANIFIESTO
# ============================================================

function ConvertTo-XmlValue {

    param(
        [Parameter(Mandatory = $true)]
        [string]$Value
    )


    return [System.Security.SecurityElement]::Escape(
        $Value
    )
}


$manifestContent =
    Get-Content `
        -LiteralPath $manifestTemplate `
        -Raw `
        -Encoding UTF8


$manifestContent =
    $manifestContent.Replace(
        "__PACKAGE_NAME__",
        (ConvertTo-XmlValue $packageName)
    )


$manifestContent =
    $manifestContent.Replace(
        "__PUBLISHER__",
        (ConvertTo-XmlValue $publisher)
    )


$manifestContent =
    $manifestContent.Replace(
        "__VERSION__",
        (ConvertTo-XmlValue $Version)
    )


$manifestContent =
    $manifestContent.Replace(
        "__PUBLISHER_DISPLAY_NAME__",
        (ConvertTo-XmlValue $publisherDisplayName)
    )


$manifestPath =
    Join-Path `
        $payload `
        "AppxManifest.xml"


$utf8 =
    New-Object `
        System.Text.UTF8Encoding(
            $false
        )


[System.IO.File]::WriteAllText(
    $manifestPath,
    $manifestContent,
    $utf8
)


[xml]$xml =
    $manifestContent


if (
    [string]$xml.Package.Identity.Name `
        -cne `
    $packageName
) {

    throw "Identity.Name generado incorrectamente."
}


if (
    [string]$xml.Package.Identity.Publisher `
        -cne `
    $publisher
) {

    throw "Identity.Publisher generado incorrectamente."
}


if (
    [string]$xml.Package.Identity.Version `
        -ne `
    $Version
) {

    throw "Identity.Version generado incorrectamente."
}


Write-Host ""
Write-Host "Manifest generado: OK"


# ============================================================
# 6. EMPAQUETAR
# ============================================================

Write-Host ""
Write-Host "Generando MSIX..."


& $makeappx.FullName `
    pack `
    /d $payload `
    /p $msix `
    /o


$codigoMakeAppx =
    $LASTEXITCODE


Write-Host "ExitCode MakeAppx:" $codigoMakeAppx


if ($codigoMakeAppx -ne 0) {
    throw "MakeAppx ha fallado."
}


if (-not (Test-Path $msix)) {
    throw "MakeAppx no ha generado el MSIX."
}


# ============================================================
# 7. FIRMA DEV OPCIONAL
# ============================================================

if ($SignDev) {

    Write-Host ""
    Write-Host "Firmando MSIX DEV..."


    $almacenes =
        @(
            [PSCustomObject]@{
                Scope = "CurrentUser"
                Path  = "Cert:\CurrentUser\My"
            },
            [PSCustomObject]@{
                Scope = "LocalMachine"
                Path  = "Cert:\LocalMachine\My"
            }
        )


    $certificados =
        @(
            foreach ($almacen in $almacenes) {

                Get-ChildItem `
                    -Path $almacen.Path `
                    -ErrorAction SilentlyContinue |
                Where-Object {

                    $_.Subject `
                        -ceq `
                        $publisher `
                    -and `
                    $_.HasPrivateKey `
                    -and `
                    $_.NotBefore `
                        -le `
                        (Get-Date) `
                    -and `
                    $_.NotAfter `
                        -gt `
                        (Get-Date)
                } |
                ForEach-Object {

                    [PSCustomObject]@{
                        Certificate = $_
                        Scope       = $almacen.Scope
                    }
                }
            }
        )


    if ($certificados.Count -eq 0) {

        throw (
            "No existe certificado DEV valido " +
            "con clave privada para " +
            $publisher
        )
    }


    $certificadoInfo =
        $certificados |
        Sort-Object `
            {
                $_.Certificate.NotAfter
            } `
            -Descending |
        Select-Object `
            -First 1


    $certificado =
        $certificadoInfo.Certificate


    Write-Host "Certificado:" $certificado.Subject
    Write-Host "Thumbprint:" $certificado.Thumbprint
    Write-Host "Store:" $certificadoInfo.Scope


    $argumentosFirma =
        @(
            "sign",
            "/fd",
            "SHA256",
            "/sha1",
            $certificado.Thumbprint,
            "/s",
            "My"
        )


    if (
        $certificadoInfo.Scope `
            -eq `
        "LocalMachine"
    ) {

        $argumentosFirma +=
            "/sm"
    }


    $argumentosFirma +=
        @(
            "/v",
            $msix
        )


    & $signtool.FullName `
        @argumentosFirma


    $codigoFirma =
        $LASTEXITCODE


    Write-Host "ExitCode SignTool:" $codigoFirma


    if ($codigoFirma -ne 0) {
        throw "SignTool no pudo firmar el MSIX DEV."
    }


    & $signtool.FullName `
        verify `
        /pa `
        /v `
        $msix


    $codigoVerify =
        $LASTEXITCODE


    Write-Host "ExitCode verify:" $codigoVerify


    if ($codigoVerify -ne 0) {
        throw "SignTool verify ha fallado."
    }
}


# ============================================================
# 8. RESULTADO
# ============================================================

Write-Host ""
Write-Host "============================================================"
Write-Host " BUILD MSIX COMPLETADO"
Write-Host "============================================================"
Write-Host " Channel:" $Channel
Write-Host " Version:" $Version
Write-Host " Package Name:" $packageName
Write-Host " Publisher:" $publisher
Write-Host " MSIX:" $msix
Write-Host " Firmado DEV:" $SignDev
Write-Host " Aplicacion arrancada: False"
Write-Host " BBDD contactada: False"
Write-Host " AEAT contactada: False"
Write-Host "============================================================"


Write-Output $msix
