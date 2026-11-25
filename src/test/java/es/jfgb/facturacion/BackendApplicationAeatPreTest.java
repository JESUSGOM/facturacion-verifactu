package es.jfgb.facturacion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackendApplicationAeatPreTest {

    @Test
    void aeatPreSinDesktopNoEjecutaPreparacionDesktop() {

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
    void aeatPreDesktopMysqlLocalEjecutaPreparacionDesktop() {

        assertTrue(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop,mysql-local,aeat-pre"
                                }
                        )
        );
    }

    @Test
    void aeatProdDesktopMysqlLocalEjecutaPreparacionDesktop() {

        assertTrue(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,desktop,mysql-local,aeat-prod"
                                }
                        )
        );
    }

    @Test
    void perfilSinDesktopNoEjecutaPreparacionDesktop() {

        assertFalse(
                BackendApplication
                        .requierePreparacionDesktop(
                                new String[]{
                                        "--spring.profiles.active=prod"
                                }
                        )
        );
    }
}