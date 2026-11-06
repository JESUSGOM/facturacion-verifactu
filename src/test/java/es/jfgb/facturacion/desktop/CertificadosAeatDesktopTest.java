package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CertificadosAeatDesktopTest {

    private static final String HUELLA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @Test
    void normalizaHuellaSha256() {

        String resultado =
                CertificadosAeatDesktop
                        .normalizarHuella(
                                "aa:bb:cc:dd:ee:ff:00:11:"
                                        + "22:33:44:55:66:77:88:99:"
                                        + "aa:bb:cc:dd:ee:ff:00:11:"
                                        + "22:33:44:55:66:77:88:99"
                        );

        assertEquals(
                HUELLA,
                resultado
        );
    }

    @Test
    void rechazaHuellaVacia() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        CertificadosAeatDesktop
                                .normalizarHuella(
                                        ""
                                )
        );
    }

    @Test
    void rechazaHuellaInvalida() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        CertificadosAeatDesktop
                                .normalizarHuella(
                                        "NO-ES-UNA-HUELLA"
                                )
        );
    }
}