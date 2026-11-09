package es.jfgb.facturacion;

import es.jfgb.facturacion.desktop.PerfilMysqlLocalDesktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackendApplicationMysqlLocalTest {

    @Test
    void detectaMysqlLocalEnArgumentos() {

        assertTrue(
                PerfilMysqlLocalDesktop
                        .activo(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop,mysql-local"
                                }
                        )
        );
    }

    @Test
    void mysqlLocalSigueSiendoDesktop() {

        String[] args =
                new String[]{
                        "--spring.profiles.active="
                                + "prod,desktop,mysql-local"
                };

        assertTrue(
                BackendApplication
                        .requierePreparacionDesktop(
                                args
                        )
        );
    }

    @Test
    void mysqlLocalNoPreparaConfianzaMysqlRemoto() {

        assertFalse(
                BackendApplication
                        .requiereConfianzaMysqlRemoto(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop,mysql-local"
                                }
                        )
        );
    }

    @Test
    void desktopTradicionalConservaConfianzaMysqlRemoto() {

        assertTrue(
                BackendApplication
                        .requiereConfianzaMysqlRemoto(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop"
                                }
                        )
        );
    }

    @Test
    void nombreParecidoNoActivaMysqlLocal() {

        assertFalse(
                PerfilMysqlLocalDesktop
                        .activo(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop,mysql-local-test"
                                }
                        )
        );
    }
}