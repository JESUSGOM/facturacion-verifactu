package es.jfgb.facturacion.desktop;

import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstanciaUnicaDesktopTest {

    @TempDir
    Path temporal;

    @AfterEach
    void liberar()
            throws Exception {

        InstanciaUnicaDesktop
                .liberarParaTest();
    }

    @Test
    void detectaPerfilDesktop() {

        assertTrue(
                InstanciaUnicaDesktop
                        .contieneDesktop(
                                "prod,desktop,mysql-local"
                        )
        );

        assertFalse(
                InstanciaUnicaDesktop
                        .contieneDesktop(
                                "prod,multitenant-agent"
                        )
        );
    }

    @Test
    void primerArranqueAdquiereYSegundoNo()
            throws Exception {

        Path lock =
                temporal.resolve(
                        "gombeth.lock"
                );

        assertTrue(
                InstanciaUnicaDesktop
                        .adquirir(
                                lock
                        )
        );

        assertFalse(
                InstanciaUnicaDesktop
                        .adquirir(
                                lock
                        )
        );
    }

    @Test
    void modoNoDesktopNoSeConsideraDesktop() {

        assertFalse(
                InstanciaUnicaDesktop
                        .esDesktop(
                                new String[]{
                                        "--spring.profiles.active=prod"
                                }
                        )
        );
    }
}