package es.jfgb.facturacion.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DesktopProdHttpSecurityConfigurationTest {

    @Test
    void aceptaLoopbackIpv4() {

        DesktopProdHttpSecurityConfiguration configuracion =
                assertDoesNotThrow(
                        () ->
                                new DesktopProdHttpSecurityConfiguration(
                                        "127.0.0.1"
                                )
                );

        assertEquals(
                "127.0.0.1",
                configuracion.getServerAddress()
        );
    }

    @Test
    void aceptaLoopbackIpv6() {

        assertDoesNotThrow(
                () ->
                        new DesktopProdHttpSecurityConfiguration(
                                "::1"
                        )
        );
    }

    @Test
    void rechazaEscuchaEnTodasLasInterfaces() {

        assertThrows(
                IllegalStateException.class,
                () ->
                        new DesktopProdHttpSecurityConfiguration(
                                "0.0.0.0"
                        )
        );
    }

    @Test
    void rechazaIpDeRed() {

        assertThrows(
                IllegalStateException.class,
                () ->
                        new DesktopProdHttpSecurityConfiguration(
                                "192.168.1.20"
                        )
        );
    }

    @Test
    void rechazaDireccionVacia() {

        assertThrows(
                IllegalStateException.class,
                () ->
                        new DesktopProdHttpSecurityConfiguration(
                                ""
                        )
        );
    }
}