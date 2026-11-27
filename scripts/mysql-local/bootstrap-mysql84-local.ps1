param(
    [switch] $Ejecutar,

    [string] $AppExe,

    [string] $InstallerMysqlScript
)

$ErrorActionPreference = "Stop"

$Servicio =
    "GombethMySQL84"

$MysqlVersion =
    "8.4.13"

$MysqlArchivo =
    "mysql-8.4.13-winx64.zip"

$MysqlPayload =
    Join-Path `
        $PSScriptRoot `
        $MysqlArchivo

$MysqlSha256 =
    "E9CD98B1D23F122987B1AFCA26AD942EFEC5891481103D48AE3CDE237FA3EA54"

$MysqlBytes =
    281154912

$VcArchivo =
    "vc_redist.x64.exe"

$VcPayload =
    Join-Path `
        $PSScriptRoot `
        $VcArchivo

$VcSha256 =
    "9C02C9ED120F671B900E6B9471D890E3B2414117A7E53F4AE2E855466FA2B7C9"

$VcBytes =
    18863624

$ConfigDir =
    Join-Path `
        $env:LOCALAPPDATA `
        "Gombeth Factura\config"

$CredencialRuntime =
    Join-Path `
        $ConfigDir `
        "mysql-local.properties"

$BootstrapRoot =
    Join-Path `
        $ConfigDir `
        "mysql-root-bootstrap.dat"

$ConfigurarBackupScript =
    Join-Path `
        $PSScriptRoot `
        "configurar-backup-automatico.ps1"

$ServicioActual =
    Get-Service `
        -Name $Servicio `
        -ErrorAction SilentlyContinue

$TieneCredencial =
    Test-Path `
        -LiteralPath $CredencialRuntime

$TieneBootstrapRoot =
    Test-Path `
        -LiteralPath $BootstrapRoot

Write-Host "============================================================"
Write-Host " GOMBETH FACTURA - MYSQL LOCAL"
Write-Host "============================================================"
Write-Host ""
Write-Host "MySQL servicio         :" ($null -ne $ServicioActual)
Write-Host "Credencial runtime     :" $TieneCredencial
Write-Host "Modo ejecutar          :" $Ejecutar
Write-Host ""

# ============================================================
# YA ESTA COMPLETAMENTE APROVISIONADO
# ============================================================

if (
    $null -ne $ServicioActual `
        -and
    $TieneCredencial
) {

    Write-Host "MySQL local            : YA PREPARADO"

    if ($Ejecutar) {

        if ([string]::IsNullOrWhiteSpace($AppExe)) {
            throw "Falta AppExe para configurar backup."
        }

        if (-not (Test-Path -LiteralPath $AppExe)) {
            throw "No existe Gombeth Factura.exe: $AppExe"
        }

        if (-not (Test-Path -LiteralPath $ConfigurarBackupScript)) {
            throw "No existe configurar-backup-automatico.ps1."
        }

        & powershell.exe `
            -NoProfile `
            -ExecutionPolicy Bypass `
            -File $ConfigurarBackupScript `
            -AppExe $AppExe `
            -Ejecutar

        if ($LASTEXITCODE -ne 0) {
            throw (
                "Configuracion backup automatico fallo. ExitCode=" +
                $LASTEXITCODE
            )
        }

        Write-Host "Backup automatico      : OK"
    }

    exit 0
}

# ============================================================
# SIMULACION
# ============================================================

if (-not $Ejecutar) {

    Write-Host "============================================================"
    Write-Host " BOOTSTRAP MYSQL: SIMULACION OK"
    Write-Host "============================================================"
    Write-Host "Descarga MySQL         : NO"
    Write-Host "Instalacion MySQL      : NO"
    Write-Host "BBDD contactada        : NO"
    Write-Host "AEAT contactada        : NO"
    Write-Host "============================================================"

    exit 0
}

# ============================================================
# PARAMETROS REQUERIDOS
# ============================================================

if ([string]::IsNullOrWhiteSpace($AppExe)) {
    throw "Falta AppExe."
}

if (-not (Test-Path -LiteralPath $AppExe)) {
    throw "No existe Gombeth Factura.exe: $AppExe"
}

if ([string]::IsNullOrWhiteSpace($InstallerMysqlScript)) {
    throw "Falta InstallerMysqlScript."
}

if (-not (Test-Path -LiteralPath $InstallerMysqlScript)) {
    throw "No existe instalar-mysql84-local.ps1."
}

# ============================================================
# ESTADO INCONSISTENTE
# ============================================================

if (
    $null -eq $ServicioActual `
        -and
    $TieneCredencial
) {
    throw (
        "Existe mysql-local.properties pero no existe " +
        "el servicio GombethMySQL84."
    )
}

if (
    $null -ne $ServicioActual `
        -and
    -not $TieneCredencial `
        -and
    -not $TieneBootstrapRoot
) {
    throw (
        "Existe GombethMySQL84 pero no existe ni la " +
        "credencial runtime ni el bootstrap root."
    )
}

# ============================================================
# AUTOELEVACION
# ============================================================

$Principal =
    New-Object `
        Security.Principal.WindowsPrincipal(
            [Security.Principal.WindowsIdentity]::GetCurrent()
        )

$EsAdministrador =
    $Principal.IsInRole(
        [Security.Principal.WindowsBuiltInRole]::Administrator
    )

if (-not $EsAdministrador) {

    Write-Host "Privilegios            : SOLICITANDO UAC"

    $argumentos =
        @(
            "-NoProfile",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            "`"$PSCommandPath`"",
            "-Ejecutar",
            "-AppExe",
            "`"$AppExe`"",
            "-InstallerMysqlScript",
            "`"$InstallerMysqlScript`""
        )

    $elevado =
        Start-Process `
            -FilePath "powershell.exe" `
            -ArgumentList $argumentos `
            -Verb RunAs `
            -Wait `
            -PassThru

    if ($elevado.ExitCode -ne 0) {
        throw (
            "Bootstrap MySQL elevado fallo. ExitCode=" +
            $elevado.ExitCode
        )
    }

    exit 0
}

Write-Host "Privilegios            : ADMINISTRADOR"

# ============================================================
# TEMPORAL UNICO POR PROCESO
# Evita el problema detectado en Sandbox con dos procesos
# escribiendo el mismo MSI/ZIP.
# ============================================================

$TempRoot =
    Join-Path `
        $env:TEMP `
        ("GombethFactura-bootstrap-" + $PID)

$ZipPath =
    Join-Path `
        $TempRoot `
        $MysqlArchivo

$ZipDownload =
    "$ZipPath.download"

$VcExe =
    Join-Path `
        $TempRoot `
        "vc_redist.x64.exe"

New-Item `
    -ItemType Directory `
    -Path $TempRoot `
    -Force |
    Out-Null

try {

    # ========================================================
    # INSTALAR MYSQL SOLO SI AUN NO EXISTE EL SERVICIO
    # ========================================================

    $ServicioActual =
        Get-Service `
            -Name $Servicio `
            -ErrorAction SilentlyContinue

    if ($null -eq $ServicioActual) {

        # ====================================================
        # VC++ RUNTIME
        # ====================================================

        $VcInstalado =
            $false

        $RutasVc =
            @(
                "HKLM:\SOFTWARE\Microsoft\VisualStudio\14.0\VC\Runtimes\x64",
                "HKLM:\SOFTWARE\WOW6432Node\Microsoft\VisualStudio\14.0\VC\Runtimes\x64"
            )

        foreach ($RutaVc in $RutasVc) {

            if (Test-Path -LiteralPath $RutaVc) {

                $Vc =
                    Get-ItemProperty `
                        -LiteralPath $RutaVc `
                        -ErrorAction SilentlyContinue

                if ($Vc.Installed -eq 1) {

                    $VcInstalado =
                        $true

                    Write-Host "VC++ runtime           : YA INSTALADO"
                    Write-Host "VC++ version           :" $Vc.Version

                    break
                }
            }
        }

        if (-not $VcInstalado) {

            Write-Host "VC++ runtime           : PAYLOAD LOCAL"

            if (-not (Test-Path -LiteralPath $VcPayload)) {
                throw "No existe vc_redist.x64.exe empaquetado."
            }

            $VcPayloadItem =
                Get-Item `
                    -LiteralPath $VcPayload

            if ($VcPayloadItem.Length -ne $VcBytes) {
                throw "Tamano VC++ empaquetado inesperado."
            }

            $VcPayloadSha =
                (
                    Get-FileHash `
                        -LiteralPath $VcPayload `
                        -Algorithm SHA256
                ).Hash.ToUpperInvariant()

            if ($VcPayloadSha -ne $VcSha256) {
                throw "SHA256 VC++ empaquetado incorrecto."
            }

            Copy-Item `
                -LiteralPath $VcPayload `
                -Destination $VcExe `
                -Force

            if (-not (Test-Path -LiteralPath $VcExe)) {
                throw "No se pudo descargar VC++ Runtime."
            }

            $FirmaVc =
                Get-AuthenticodeSignature `
                    -FilePath $VcExe

            if ($FirmaVc.Status -ne "Valid") {
                throw (
                    "Firma VC++ Runtime no valida: " +
                    $FirmaVc.Status
                )
            }

            if (
                $null -eq $FirmaVc.SignerCertificate `
                    -or
                $FirmaVc.SignerCertificate.Subject -notmatch
                    "Microsoft"
            ) {
                throw "El VC++ Runtime no esta firmado por Microsoft."
            }

            Write-Host "VC++ firma             : MICROSOFT OK"
            Write-Host "VC++ runtime           : INSTALANDO"

            $VcProceso =
                Start-Process `
                    -FilePath $VcExe `
                    -ArgumentList @(
                        "/install",
                        "/quiet",
                        "/norestart"
                    ) `
                    -Wait `
                    -PassThru

            if (
                $VcProceso.ExitCode -notin @(
                    0,
                    1638,
                    3010
                )
            ) {
                throw (
                    "VC++ Runtime fallo. ExitCode=" +
                    $VcProceso.ExitCode
                )
            }

            $VcInstalado =
                $false

            foreach ($RutaVc in $RutasVc) {

                if (Test-Path -LiteralPath $RutaVc) {

                    $Vc =
                        Get-ItemProperty `
                            -LiteralPath $RutaVc `
                            -ErrorAction SilentlyContinue

                    if ($Vc.Installed -eq 1) {
                        $VcInstalado = $true
                        break
                    }
                }
            }

            if (-not $VcInstalado) {
                throw "VC++ Runtime no quedo instalado."
            }

            Write-Host "VC++ runtime           : OK"
        }

        # ====================================================
        # DESCARGAR ZIP MYSQL
        # ====================================================

        Remove-Item `
            -LiteralPath $ZipPath,$ZipDownload `
            -Force `
            -ErrorAction SilentlyContinue

        Write-Host "MySQL $MysqlVersion    : PAYLOAD LOCAL"

        if (-not (Test-Path -LiteralPath $MysqlPayload)) {
            throw "No existe ZIP MySQL empaquetado."
        }

        Copy-Item `
            -LiteralPath $MysqlPayload `
            -Destination $ZipDownload `
            -Force

        if (-not (Test-Path -LiteralPath $ZipDownload)) {
            throw "No se descargo el ZIP MySQL."
        }

        $ZipItem =
            Get-Item `
                -LiteralPath $ZipDownload

        if ($ZipItem.Length -ne $MysqlBytes) {
            throw (
                "Tamano ZIP MySQL inesperado. Esperado=" +
                $MysqlBytes +
                " Real=" +
                $ZipItem.Length
            )
        }

        $ZipSha =
            (
                Get-FileHash `
                    -LiteralPath $ZipDownload `
                    -Algorithm SHA256
            ).Hash.ToUpperInvariant()

        if ($ZipSha -ne $MysqlSha256) {
            throw "SHA256 ZIP MySQL incorrecto."
        }

        Move-Item `
            -LiteralPath $ZipDownload `
            -Destination $ZipPath `
            -Force

        Write-Host "ZIP MySQL              : VALIDADO"

        # ====================================================
        # INSTALAR MYSQL DESDE ZIP
        # ====================================================

        & powershell.exe `
            -NoProfile `
            -ExecutionPolicy Bypass `
            -File $InstallerMysqlScript `
            -Ejecutar `
            -ZipPath $ZipPath

        if ($LASTEXITCODE -ne 0) {
            throw (
                "Instalacion MySQL desde ZIP fallo. ExitCode=" +
                $LASTEXITCODE
            )
        }
    }
    else {

        Write-Host "Servicio MySQL         : YA EXISTE"
    }

    # ========================================================
    # SERVICIO DEBE ESTAR RUNNING
    # ========================================================

    $ServicioActual =
        Get-Service `
            -Name $Servicio `
            -ErrorAction Stop

    if ($ServicioActual.Status -ne "Running") {

        Start-Service `
            -Name $Servicio

        $ServicioActual =
            Get-Service `
                -Name $Servicio `
                -ErrorAction Stop
    }

    if ($ServicioActual.Status -ne "Running") {
        throw "GombethMySQL84 no esta Running."
    }

    Write-Host "Servicio MySQL         : RUNNING"

    # ========================================================
    # ROOT BOOTSTRAP DEBE EXISTIR
    # ========================================================

    if (-not (Test-Path -LiteralPath $BootstrapRoot)) {
        throw "No existe mysql-root-bootstrap.dat."
    }

    $RootProtegido =
        [System.IO.File]::ReadAllText(
            $BootstrapRoot
        ).Trim()

    if ([string]::IsNullOrWhiteSpace($RootProtegido)) {
        throw "mysql-root-bootstrap.dat esta vacio."
    }

    $SecureRoot =
        ConvertTo-SecureString `
            $RootProtegido

    $CredencialRoot =
        New-Object `
            System.Management.Automation.PSCredential(
                "root",
                $SecureRoot
            )

    $RootPassword =
        $CredencialRoot.
            GetNetworkCredential().
            Password

    if ([string]::IsNullOrWhiteSpace($RootPassword)) {
        throw "No se pudo recuperar el password root."
    }

    # ========================================================
    # APROVISIONAR GombethFactura + gombeth_app
    # ========================================================

    $env:GOMBETH_MYSQL_ROOT_PASSWORD =
        $RootPassword

    try {

        Write-Host "Aprovisionando GombethFactura..."

        $ProcesoAprovisionar =
            Start-Process `
                -FilePath $AppExe `
                -ArgumentList @(
                    "--gombeth.mysql-local.aprovisionar"
                ) `
                -Wait `
                -PassThru

        if ($ProcesoAprovisionar.ExitCode -ne 0) {
            throw (
                "Aprovisionamiento MySQL fallo. ExitCode=" +
                $ProcesoAprovisionar.ExitCode
            )
        }
    }
    finally {

        Remove-Item `
            Env:GOMBETH_MYSQL_ROOT_PASSWORD `
            -ErrorAction SilentlyContinue

        $RootPassword =
            $null
    }

    # ========================================================
    # VALIDACION FINAL
    # ========================================================

    if (-not (Test-Path -LiteralPath $CredencialRuntime)) {
        throw "No se genero mysql-local.properties."
    }

    Remove-Item `
        -LiteralPath $BootstrapRoot `
        -Force

    if (-not (Test-Path -LiteralPath $ConfigurarBackupScript)) {
        throw "No existe configurar-backup-automatico.ps1."
    }

    & powershell.exe `
        -NoProfile `
        -ExecutionPolicy Bypass `
        -File $ConfigurarBackupScript `
        -AppExe $AppExe `
        -Ejecutar

    if ($LASTEXITCODE -ne 0) {
        throw (
            "Configuracion backup automatico fallo. ExitCode=" +
            $LASTEXITCODE
        )
    }

    Write-Host "Backup automatico      : OK"

    Write-Host ""
    Write-Host "============================================================"
    Write-Host " MYSQL LOCAL: BOOTSTRAP OK"
    Write-Host "============================================================"
    Write-Host "MySQL                  : 8.4.13"
    Write-Host "Servicio               : GombethMySQL84 RUNNING"
    Write-Host "GombethFactura         : APROVISIONADA"
    Write-Host "gombeth_app            : APROVISIONADO"
    Write-Host "Credencial runtime     : DPAPI"
    Write-Host "Bootstrap root         : ELIMINADO"
    Write-Host "Backup automatico      : CONFIGURADO"
    Write-Host "AEAT                   : NO"
    Write-Host "============================================================"
}
finally {

    Remove-Item `
        -LiteralPath $TempRoot `
        -Recurse `
        -Force `
        -ErrorAction SilentlyContinue
}
