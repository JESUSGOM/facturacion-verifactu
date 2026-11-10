package es.jfgb.facturacion.desktop;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AprovisionamientoMysqlLocalDesktopTest {

    @TempDir
    Path temporal;

    @Test
    void generaPasswordFuerteConFormatoSeguroParaSql() {

        String password =
                AprovisionamientoMysqlLocalDesktop
                        .generarPasswordAplicacion();

        assertNotNull(
                password
        );

        assertEquals(
                43,
                password.length()
        );

        assertTrue(
                password.matches(
                        "[A-Za-z0-9_-]{43}"
                )
        );

        assertFalse(
                password.contains(
                        "'"
                )
        );

        assertFalse(
                password.contains(
                        "\\"
                )
        );
    }

    @Test
    void passwordsConsecutivasNoSeRepiten() {

        Set<String> generadas =
                new HashSet<>();

        for (int i = 0; i < 50; i++) {

            generadas.add(
                    AprovisionamientoMysqlLocalDesktop
                            .generarPasswordAplicacion()
            );
        }

        assertEquals(
                50,
                generadas.size()
        );
    }

    @Test
    void baseDatosEsExactamenteLocalComercial() {

        String sql =
                AprovisionamientoMysqlLocalDesktop
                        .sentenciaCrearBaseDatos();

        assertTrue(
                sql.contains(
                        "`GombethFactura`"
                )
        );

        assertTrue(
                sql.contains(
                        "utf8mb4"
                )
        );

        assertTrue(
                AprovisionamientoMysqlLocalDesktop
                        .URL_ADMIN
                        .startsWith(
                                "jdbc:mysql://127.0.0.1:3306/"
                        )
        );

        assertEquals(
                ConfiguracionMysqlLocalDesktop.URL_JDBC,
                AprovisionamientoMysqlLocalDesktop
                        .URL_BASE_DATOS
        );
    }

    @Test
    void usuarioRuntimeSoloSeCreaEnHostsLocales() {

        String password =
                AprovisionamientoMysqlLocalDesktop
                        .generarPasswordAplicacion();

        List<String> sql =
                AprovisionamientoMysqlLocalDesktop
                        .sentenciasUsuarioAplicacion(
                                password
                        );

        String conjunto =
                String.join(
                        "\n",
                        sql
                );

        assertTrue(
                conjunto.contains(
                        "'gombeth_app'@'127.0.0.1'"
                )
        );

        assertTrue(
                conjunto.contains(
                        "'gombeth_app'@'localhost'"
                )
        );

        assertFalse(
                conjunto.contains(
                        "'gombeth_app'@'%'"
                )
        );
    }

    @Test
    void usuarioRuntimeSoloRecibePermisosDml() {

        String password =
                AprovisionamientoMysqlLocalDesktop
                        .generarPasswordAplicacion();

        List<String> sql =
                AprovisionamientoMysqlLocalDesktop
                        .sentenciasUsuarioAplicacion(
                                password
                        );

        List<String> grants =
                sql.stream()
                        .filter(
                                sentencia ->
                                        sentencia.startsWith(
                                                "GRANT "
                                        )
                        )
                        .toList();

        assertEquals(
                2,
                grants.size()
        );

        for (String grant : grants) {

            assertTrue(
                    grant.startsWith(
                            "GRANT SELECT, INSERT, UPDATE, DELETE "
                    )
            );

            assertTrue(
                    grant.contains(
                            "ON `GombethFactura`.*"
                    )
            );

            assertFalse(
                    grant.contains(
                            " CREATE "
                    )
            );

            assertFalse(
                    grant.contains(
                            " ALTER "
                    )
            );

            assertFalse(
                    grant.contains(
                            " DROP "
                    )
            );

            assertFalse(
                    grant.contains(
                            " GRANT OPTION"
                    )
            );
        }
    }

    @Test
    void credencialDpapiSeGuardaSoloEnPasoSeparado()
            throws Exception {

        String password =
                AprovisionamientoMysqlLocalDesktop
                        .generarPasswordAplicacion();

        AprovisionamientoMysqlLocalDesktop.Resultado resultado =
                new AprovisionamientoMysqlLocalDesktop.Resultado(
                        "127.0.0.1",
                        3306,
                        "GombethFactura",
                        "gombeth_app",
                        password
                );

        Path fichero =
                temporal.resolve(
                        "mysql-local.properties"
                );

        AprovisionamientoMysqlLocalDesktop
                .guardarCredencialUsuario(
                        fichero,
                        resultado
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

        ConfiguracionMysqlLocalDesktop.Credencial cargada =
                ConfiguracionMysqlLocalDesktop
                        .cargar(
                                fichero
                        );

        assertEquals(
                "gombeth_app",
                cargada.usuario()
        );

        assertEquals(
                password,
                cargada.password()
        );
    }

    @Test
    void rechazaPasswordNoGeneradaEnSql() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        AprovisionamientoMysqlLocalDesktop
                                .sentenciasUsuarioAplicacion(
                                        "password' peligrosa"
                                )
        );
    }

    @Test
    void ubicacionFlywayEsLaDelProyecto() {

        assertEquals(
                "classpath:db/migration",
                AprovisionamientoMysqlLocalDesktop
                        .UBICACION_FLYWAY
        );
    }
}