package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void aceptaClientAuthenticationSinCodeSigning() {

        assertTrue(
                CertificadosAeatDesktop
                        .usosPermitidosParaAeat(
                                java.util.List.of(
                                        "1.3.6.1.5.5.7.3.2",
                                        "1.3.6.1.4.1.311.10.3.12"
                                )
                        )
        );
    }

    @Test
    void rechazaCertificadoDeFirmaDeCodigo() {

        assertFalse(
                CertificadosAeatDesktop
                        .usosPermitidosParaAeat(
                                java.util.List.of(
                                        "1.3.6.1.5.5.7.3.2",
                                        "1.3.6.1.5.5.7.3.3"
                                )
                        )
        );
    }

    @Test
    void rechazaCertificadoSinClientAuthentication() {

        assertFalse(
                CertificadosAeatDesktop
                        .usosPermitidosParaAeat(
                                java.util.List.of(
                                        "1.3.6.1.5.5.7.3.3"
                                )
                        )
        );
    }

    @Test
    void rechazaCertificadoSinEku() {

        assertFalse(
                CertificadosAeatDesktop
                        .usosPermitidosParaAeat(
                                null
                        )
        );
    }

    @Test
    void aceptaIdentidadConSerialNumber() {

        assertTrue(
                CertificadosAeatDesktop
                        .tieneIdentidadFiscal(
                                "CN=Persona Prueba,"
                                        + "2.5.4.5=IDCES-12345678Z,"
                                        + "C=ES"
                        )
        );
    }

    @Test
    void aceptaIdentidadConOrganizationIdentifier() {

        assertTrue(
                CertificadosAeatDesktop
                        .tieneIdentidadFiscal(
                                "CN=Empresa Prueba,"
                                        + "2.5.4.97=VATES-B12345678,"
                                        + "C=ES"
                        )
        );
    }

    @Test
    void rechazaCertificadoCorporativoSinIdentidadFiscal() {

        assertFalse(
                CertificadosAeatDesktop
                        .tieneIdentidadFiscal(
                                "CN=855627f1-786e-45d1-9101-74e1eec8a9c4"
                        )
        );
    }

}