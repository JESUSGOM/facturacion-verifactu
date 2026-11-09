package es.jfgb.facturacion;

import es.jfgb.facturacion.tenant.PerfilMultitenantCentral;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BackendApplicationMultitenantCentralTest {

    @Test
    void detectaPerfilCentralEnArgumentos() {

        assertTrue(
                PerfilMultitenantCentral
                        .activo(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,multitenant-central"
                                }
                        )
        );
    }

    @Test
    void nombreParecidoNoActivaPerfilCentral() {

        assertFalse(
                PerfilMultitenantCentral
                        .activo(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,"
                                                + "multitenant-central-test"
                                }
                        )
        );
    }

    @Test
    void desktopNoActivaPerfilCentral() {

        assertFalse(
                PerfilMultitenantCentral
                        .activo(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop"
                                }
                        )
        );
    }

    @Test
    void detectaPerfilCentralComoPropiedadSistema() {

        String anterior =
                System.getProperty(
                        "spring.profiles.active"
                );

        try {

            System.setProperty(
                    "spring.profiles.active",
                    "prod,multitenant-central"
            );

            assertTrue(
                    PerfilMultitenantCentral
                            .activo(
                                    new String[0]
                            )
            );
        }
        finally {

            if (anterior == null) {

                System.clearProperty(
                        "spring.profiles.active"
                );
            }
            else {

                System.setProperty(
                        "spring.profiles.active",
                        anterior
                );
            }
        }
    }

    @Test
    void centralNoPreparaMysqlDesktop() {

        assertFalse(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,multitenant-central"
                                }
                        )
        );
    }

    @Test
    void agenteTampocoPreparaMysqlDesktop() {

        assertFalse(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop,"
                                                + "multitenant-agent"
                                }
                        )
        );
    }

    @Test
    void desktopTradicionalConservaBootstrapMysql() {

        assertTrue(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop"
                                }
                        )
        );
    }
}