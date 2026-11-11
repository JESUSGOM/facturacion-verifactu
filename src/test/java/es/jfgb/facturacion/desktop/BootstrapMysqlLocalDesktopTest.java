package es.jfgb.facturacion.desktop;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BootstrapMysqlLocalDesktopTest {

    @Test
    void resuelveRutasDesdeAppDir() {

        Path appDir =
                Path.of(
                        "target",
                        "gombeth-prueba",
                        "app"
                )
                        .toAbsolutePath()
                        .normalize();

        BootstrapMysqlLocalDesktop.Rutas rutas =
                BootstrapMysqlLocalDesktop
                        .rutasDesde(
                                appDir
                        );

        assertEquals(
                appDir
                        .resolve("mysql-local")
                        .resolve("bootstrap-mysql84-local.ps1"),
                rutas.bootstrap()
        );

        assertEquals(
                appDir
                        .resolve("mysql-local")
                        .resolve("instalar-mysql84-local.ps1"),
                rutas.instaladorMysql()
        );

        assertEquals(
                appDir
                        .getParent()
                        .resolve("Gombeth Factura.exe"),
                rutas.appExe()
        );
    }
}