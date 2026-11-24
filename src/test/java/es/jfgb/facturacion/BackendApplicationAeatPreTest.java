package es.jfgb.facturacion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackendApplicationAeatPreTest {

    @Test
    void aeatPreNoEjecutaPreparacionDesktop() {

        assertFalse(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active=aeat-pre"
                                }
                        )
        );
    }

    @Test
    void aeatPreCombinadoNoEjecutaPreparacionDesktop() {

        assertFalse(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active=prod,desktop,aeat-pre"
                                }
                        )
        );
    }

    @Test
    void detectaPerfilAeatPreEntreVariosPerfiles() {

        assertTrue(
                BackendApplication
                        .perfilAeatPreActivo(
                                new String[]{
                                        "--spring.profiles.active=prod,aeat-pre"
                                }
                        )
        );
    }

    @Test
    void perfilDesktopNormalNoSeConfundeConAeatPre() {

        assertFalse(
                BackendApplication
                        .perfilAeatPreActivo(
                                new String[]{
                                        "--spring.profiles.active=prod,desktop"
                                }
                        )
        );
    }
}