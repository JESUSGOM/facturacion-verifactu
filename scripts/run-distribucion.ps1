param(
    [ValidateRange(1024, 65535)]
    [int] $Port = 8081,

    [switch] $AbrirNavegador
)

$ErrorActionPreference = "Stop"

$backend =
    Split-Path `
        -Parent `
        $PSScriptRoot

$jar =
    Join-Path `
        $backend `
        "target\facturacion-1.0.0.jar"

$config =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\config\application.properties"

$stdout =
    Join-Path `
        $backend `
        "target\gombeth-distribucion-$Port.out.log"

$stderr =
    Join-Path `
        $backend `
        "target\gombeth-distribucion-$Port.err.log"


if (-not (Test-Path $jar)) {
    throw "No existe el JAR: $jar"
}


if (-not (Test-Path $config)) {

    throw (
        "No existe la configuracion externa: " +
        $config
    )
}


$ocupado =
    @(
        Get-NetTCPConnection `
            -LocalPort $Port `
            -State Listen `
            -ErrorAction SilentlyContinue
    ).Count -gt 0


if ($ocupado) {
    throw "El puerto $Port ya esta ocupado."
}


$configUri =
    ([System.Uri] $config).AbsoluteUri


Remove-Item `
    $stdout `
    -Force `
    -ErrorAction SilentlyContinue

Remove-Item `
    $stderr `
    -Force `
    -ErrorAction SilentlyContinue


$java =
    (Get-Command java.exe).Source


$argumentos =
    @(
        "-jar",
        "`"$jar`"",
                "--spring.config.additional-location=$configUri",
        "--spring.profiles.active=prod,desktop",
        "--server.address=127.0.0.1",
        "--server.port=$Port",
        "--spring.jpa.hibernate.ddl-auto=validate",
        "--spring.flyway.enabled=false",
        "--spring.flyway.clean-disabled=true",
        "--verifactu.envio-habilitado=false",
        "--verifactu.consulta-habilitada=false",
        "--verifactu.qr.entorno=PRUEBAS"
    ) -join " "


$proceso =
    Start-Process `
        -FilePath $java `
        -ArgumentList $argumentos `
        -WorkingDirectory $backend `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -WindowStyle Hidden `
        -PassThru


$arrancado =
    $false


for ($i = 1; $i -le 60; $i++) {

    Start-Sleep `
        -Seconds 1


    $vivo =
        Get-Process `
            -Id $proceso.Id `
            -ErrorAction SilentlyContinue


    if ($null -eq $vivo) {

        if (Test-Path $stdout) {

            Get-Content `
                $stdout `
                -Tail 80
        }


        if (Test-Path $stderr) {

            Get-Content `
                $stderr `
                -Tail 40
        }


        throw "Gombeth Factura termino durante el arranque."
    }


    $listener =
        @(
            Get-NetTCPConnection `
                -LocalPort $Port `
                -State Listen `
                -ErrorAction SilentlyContinue |
            Where-Object {
                $_.OwningProcess -eq
                $proceso.Id
            }
        )


    if ($listener.Count -gt 0) {

        $arrancado =
            $true

        break
    }
}


if (-not $arrancado) {

    Stop-Process `
        -Id $proceso.Id `
        -Force `
        -ErrorAction SilentlyContinue

    throw "Gombeth Factura no abrio el puerto $Port."
}


if ($AbrirNavegador) {

    Start-Process `
        "http://127.0.0.1:$Port/"
}


Write-Output $proceso.Id