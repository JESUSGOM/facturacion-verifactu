package es.jfgb.facturacion.desktop;

import java.io.Reader;
import java.io.Writer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ConfiguracionMysqlLocalDesktopTest {

    @TempDir
    Path temporal;

    @Test
    void guardarYCargarProtegePasswordConDpapi()
            throws Exception {

        Path fichero =
                temporal.resolve(
                        "mysql-local.properties"
                );

        String password =
                "Password-local-test-2026!";

        ConfiguracionMysqlLocalDesktop.guardar(
                fichero,
                password
        );

        assertTrue(
                Files.isRegularFile(
                        fichero
                )
        );

        String contenido =
                Files.readString(
                        fichero,
                        StandardCharsets.UTF_8
                );

        assertFalse(
                contenido.contains(
                        password
                )
        );

        Properties propiedades =
                cargarPropiedades(
                        fichero
                );

        assertEquals(
                ConfiguracionMysqlLocalDesktop.URL_JDBC,
                propiedades.getProperty(
                        ConfiguracionMysqlLocalDesktop.CLAVE_URL
                )
        );

        assertEquals(
                ConfiguracionMysqlLocalDesktop.USUARIO,
                propiedades.getProperty(
                        ConfiguracionMysqlLocalDesktop.CLAVE_USUARIO
                )
        );

        assertTrue(
                ProteccionDpapiWindows
                        .estaProtegido(
                                propiedades.getProperty(
                                        ConfiguracionMysqlLocalDesktop
                                                .CLAVE_PASSWORD
                                )
                        )
        );

        ConfiguracionMysqlLocalDesktop.Credencial credencial =
                ConfiguracionMysqlLocalDesktop
                        .cargar(
                                fichero
                        );

        assertEquals(
                ConfiguracionMysqlLocalDesktop.URL_JDBC,
                credencial.url()
        );

        assertEquals(
                "gombeth_app",
                credencial.usuario()
        );

        assertEquals(
                password,
                credencial.password()
        );
    }

    @Test
    void prepararExponeCredencialSoloAlProceso()
            throws Exception {

        Path fichero =
                temporal.resolve(
                        "mysql-local.properties"
                );

        String password =
                "Password-proceso-test-2026!";

        ConfiguracionMysqlLocalDesktop.guardar(
                fichero,
                password
        );

        String urlAnterior =
                System.getProperty(
                        "spring.datasource.url"
                );

        String usuarioAnterior =
                System.getProperty(
                        "spring.datasource.username"
                );

        String passwordAnterior =
                System.getProperty(
                        "spring.datasource.password"
                );

        String ddlAnterior =
                System.getProperty(
                        "spring.jpa.hibernate.ddl-auto"
                );

        String flywayAnterior =
                System.getProperty(
                        "spring.flyway.enabled"
                );

        try {

            ConfiguracionMysqlLocalDesktop
                    .preparar(
                            fichero
                    );

            assertEquals(
                    ConfiguracionMysqlLocalDesktop.URL_JDBC,
                    System.getProperty(
                            "spring.datasource.url"
                    )
            );

            assertEquals(
                    ConfiguracionMysqlLocalDesktop.USUARIO,
                    System.getProperty(
                            "spring.datasource.username"
                    )
            );

            assertEquals(
                    password,
                    System.getProperty(
                            "spring.datasource.password"
                    )
            );

            assertEquals(
                    "validate",
                    System.getProperty(
                            "spring.jpa.hibernate.ddl-auto"
                    )
            );

            assertEquals(
                    "false",
                    System.getProperty(
                            "spring.flyway.enabled"
                    )
            );
        }
        finally {

            restaurar(
                    "spring.datasource.url",
                    urlAnterior
            );

            restaurar(
                    "spring.datasource.username",
                    usuarioAnterior
            );

            restaurar(
                    "spring.datasource.password",
                    passwordAnterior
            );

            restaurar(
                    "spring.jpa.hibernate.ddl-auto",
                    ddlAnterior
            );

            restaurar(
                    "spring.flyway.enabled",
                    flywayAnterior
            );
        }
    }

    @Test
    void rechazaUrlMysqlManipulada()
            throws Exception {

        Path fichero =
                temporal.resolve(
                        "mysql-local.properties"
                );

        ConfiguracionMysqlLocalDesktop.guardar(
                fichero,
                "Password-manipulado-test!"
        );

        Properties propiedades =
                cargarPropiedades(
                        fichero
                );

        propiedades.setProperty(
                ConfiguracionMysqlLocalDesktop.CLAVE_URL,
                "jdbc:mysql://servidor-remoto/GombethFactura"
        );

        guardarPropiedades(
                fichero,
                propiedades
        );

        IllegalStateException error =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                ConfiguracionMysqlLocalDesktop
                                        .cargar(
                                                fichero
                                        )
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "URL MySQL local"
                        )
        );
    }

    @Test
    void rechazaUsuarioMysqlManipulado()
            throws Exception {

        Path fichero =
                temporal.resolve(
                        "mysql-local.properties"
                );

        ConfiguracionMysqlLocalDesktop.guardar(
                fichero,
                "Password-usuario-test!"
        );

        Properties propiedades =
                cargarPropiedades(
                        fichero
                );

        propiedades.setProperty(
                ConfiguracionMysqlLocalDesktop.CLAVE_USUARIO,
                "usuario_incorrecto"
        );

        guardarPropiedades(
                fichero,
                propiedades
        );

        assertThrows(
                IllegalStateException.class,
                () ->
                        ConfiguracionMysqlLocalDesktop
                                .cargar(
                                        fichero
                                )
        );
    }

    @Test
    void rechazaPasswordVacia() {

        Path fichero =
                temporal.resolve(
                        "mysql-local.properties"
                );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ConfiguracionMysqlLocalDesktop
                                .guardar(
                                        fichero,
                                        " "
                                )
        );
    }

    private static Properties cargarPropiedades(
            Path fichero)
            throws Exception {

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                fichero,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(
                    reader
            );
        }

        return propiedades;
    }

    private static void guardarPropiedades(
            Path fichero,
            Properties propiedades)
            throws Exception {

        try (
                Writer writer =
                        Files.newBufferedWriter(
                                fichero,
                                StandardCharsets.UTF_8,
                                StandardOpenOption.TRUNCATE_EXISTING,
                                StandardOpenOption.WRITE
                        )
        ) {

            propiedades.store(
                    writer,
                    "test"
            );
        }
    }

    private static void restaurar(
            String clave,
            String valor) {

        if (valor == null) {

            System.clearProperty(
                    clave
            );
        }
        else {

            System.setProperty(
                    clave,
                    valor
            );
        }
    }
}