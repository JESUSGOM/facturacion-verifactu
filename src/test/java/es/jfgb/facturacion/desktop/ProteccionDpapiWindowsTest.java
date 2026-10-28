package es.jfgb.facturacion.desktop;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ProteccionDpapiWindowsTest {

    @Test
    void protegeYRecuperaConUsuarioWindowsActual() {

        assumeTrue(
                System.getProperty(
                                "os.name",
                                ""
                        )
                        .toLowerCase(
                                Locale.ROOT
                        )
                        .contains(
                                "windows"
                        )
        );

        String original =
                "Clave MySQL prueba ñ-2026";

        String protegido =
                ProteccionDpapiWindows.proteger(
                        original
                );

        assertTrue(
                ProteccionDpapiWindows
                        .estaProtegido(
                                protegido
                        )
        );

        assertNotEquals(
                original,
                protegido
        );

        assertEquals(
                original,
                ProteccionDpapiWindows
                        .desproteger(
                                protegido
                        )
        );
    }
}