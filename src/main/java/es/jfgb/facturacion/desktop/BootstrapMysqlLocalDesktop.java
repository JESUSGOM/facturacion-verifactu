package es.jfgb.facturacion.desktop;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Prepara MySQL local antes de arrancar Spring.
 *
 * Solo actua en el perfil mysql-local y exclusivamente cuando
 * todavia no existe la credencial runtime de Gombeth Factura.
 */
public final class BootstrapMysqlLocalDesktop {

    static final String PROPIEDAD_APP_DIR =
            "gombeth.app.dir";

    private static final String NOMBRE_LAUNCHER =
            "Gombeth Factura.exe";

    private BootstrapMysqlLocalDesktop() {
    }

    public static void prepararSiNecesario(
            String[] args)
            throws Exception {

        if (
                !PerfilMysqlLocalDesktop
                        .activo(
                                args
                        )
        ) {
            return;
        }

        Path credencial =
                ConfiguracionMysqlLocalDesktop
                        .rutaPredeterminada();

        if (Files.exists(credencial)) {
            return;
        }

        Rutas rutas =
                rutasDesdePropiedad();

        ejecutarBootstrap(
                rutas
        );

        if (!Files.exists(credencial)) {

            throw new IllegalStateException(
                    "MySQL local no ha creado la credencial runtime."
            );
        }
    }

    static Rutas rutasDesdePropiedad() {

        String appDir =
                System.getProperty(
                        PROPIEDAD_APP_DIR
                );

        if (
                appDir == null
                        || appDir.isBlank()
        ) {

            throw new IllegalStateException(
                    "No esta definida la ruta app de Gombeth Factura."
            );
        }

        return rutasDesde(
                Path.of(
                        appDir
                )
        );
    }

    static Rutas rutasDesde(
            Path appDir) {

        if (appDir == null) {

            throw new IllegalArgumentException(
                    "appDir no puede ser nulo."
            );
        }

        Path normalizada =
                appDir
                        .toAbsolutePath()
                        .normalize();

        Path raiz =
                normalizada.getParent();

        if (raiz == null) {

            throw new IllegalStateException(
                    "No se puede obtener la raiz de Gombeth Factura."
            );
        }

        Path mysqlLocal =
                normalizada.resolve(
                        "mysql-local"
                );

        return new Rutas(
                mysqlLocal.resolve(
                        "bootstrap-mysql84-local.ps1"
                ),
                mysqlLocal.resolve(
                        "instalar-mysql84-local.ps1"
                ),
                raiz.resolve(
                        NOMBRE_LAUNCHER
                )
        );
    }

    private static void ejecutarBootstrap(
            Rutas rutas)
            throws Exception {

        if (!Files.isRegularFile(rutas.bootstrap())) {

            throw new IllegalStateException(
                    "No existe bootstrap MySQL: "
                            + rutas.bootstrap()
            );
        }

        if (!Files.isRegularFile(rutas.instaladorMysql())) {

            throw new IllegalStateException(
                    "No existe instalador MySQL local: "
                            + rutas.instaladorMysql()
            );
        }

        if (!Files.isRegularFile(rutas.appExe())) {

            throw new IllegalStateException(
                    "No existe Gombeth Factura.exe: "
                            + rutas.appExe()
            );
        }

        Process proceso =
                new ProcessBuilder(
                        "powershell.exe",
                        "-NoProfile",
                        "-ExecutionPolicy",
                        "Bypass",
                        "-File",
                        rutas.bootstrap().toString(),
                        "-Ejecutar",
                        "-AppExe",
                        rutas.appExe().toString(),
                        "-InstallerMysqlScript",
                        rutas.instaladorMysql().toString()
                )
                        .inheritIO()
                        .start();

        int codigo =
                proceso.waitFor();

        if (codigo != 0) {

            throw new IllegalStateException(
                    "El bootstrap MySQL ha fallado. ExitCode="
                            + codigo
            );
        }
    }

    record Rutas(
            Path bootstrap,
            Path instaladorMysql,
            Path appExe) {
    }
}