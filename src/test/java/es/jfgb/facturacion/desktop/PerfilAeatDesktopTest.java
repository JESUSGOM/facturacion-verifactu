package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfilAeatDesktopTest {

    @Test
    void detectaPreproduccion() {

        assertTrue(
                PerfilAeatDesktop
                        .contienePerfilAeat(
                                "prod,desktop,mysql-local,aeat-pre"
                        )
        );
    }

    @Test
    void detectaProduccion() {

        assertTrue(
                PerfilAeatDesktop
                        .contienePerfilAeat(
                                "prod,desktop,mysql-local,aeat-prod"
                        )
        );
    }

    @Test
    void modoSeguroNoActivaAeat() {

        assertFalse(
                PerfilAeatDesktop
                        .contienePerfilAeat(
                                "prod,desktop,mysql-local"
                        )
        );
    }

    @Test
    void perfilParecidoNoActivaAeat() {

        assertFalse(
                PerfilAeatDesktop
                        .contienePerfilAeat(
                                "prod,desktop,aeat-prod-test"
                        )
        );
    }
}