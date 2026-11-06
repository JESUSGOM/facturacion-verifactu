package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PerfilMultitenantAgentTest {

    @Test
    void detectaPerfilAgenteEnArgumentos() {

        assertTrue(
                PerfilMultitenantAgent.activo(
                        new String[]{
                                "--spring.profiles.active="
                                        + "prod,desktop,"
                                        + "multitenant-agent"
                        }
                )
        );
    }

    @Test
    void detectaPerfilAgenteComoPropiedadSistema() {

        String anterior =
                System.getProperty(
                        "spring.profiles.active"
                );

        try {

            System.setProperty(
                    "spring.profiles.active",
                    "prod,multitenant-agent"
            );

            assertTrue(
                    PerfilMultitenantAgent.activo(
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
    void desktopActualNoEsAgente() {

        assertFalse(
                PerfilMultitenantAgent.contienePerfil(
                        "prod,desktop"
                )
        );
    }

    @Test
    void nombreParecidoNoActivaAgente() {

        assertFalse(
                PerfilMultitenantAgent.contienePerfil(
                        "prod,desktop,"
                                + "multitenant-agent-test"
                )
        );
    }

    @Test
    void deteccionEsInsensibleAMayusculas() {

        assertTrue(
                PerfilMultitenantAgent.contienePerfil(
                        "PROD, MULTITENANT-AGENT "
                )
        );
    }
}