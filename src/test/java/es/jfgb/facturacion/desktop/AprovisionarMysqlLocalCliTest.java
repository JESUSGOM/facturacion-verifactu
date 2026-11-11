package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AprovisionarMysqlLocalCliTest {

    @Test
    void detectaArgumentoDeAprovisionamiento() {

        assertTrue(
                AprovisionarMysqlLocalCli.solicitado(
                        new String[] {
                                "--otro=valor",
                                AprovisionarMysqlLocalCli.ARGUMENTO
                        }
                )
        );
    }

    @Test
    void noSeActivaSinArgumentoExplicito() {

        assertFalse(
                AprovisionarMysqlLocalCli.solicitado(
                        null
                )
        );

        assertFalse(
                AprovisionarMysqlLocalCli.solicitado(
                        new String[0]
                )
        );

        assertFalse(
                AprovisionarMysqlLocalCli.solicitado(
                        new String[] {
                                "--gombeth.mysql-local",
                                "--spring.profiles.active=prod,desktop,mysql-local"
                        }
                )
        );
    }
}