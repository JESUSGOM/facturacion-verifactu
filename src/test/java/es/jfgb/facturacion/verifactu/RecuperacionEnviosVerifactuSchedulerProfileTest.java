package es.jfgb.facturacion.verifactu;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Profiles;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RecuperacionEnviosVerifactuSchedulerProfileTest {

    @Test
    void declaraExclusionExplicitaDelAgente() {

        Profile profile =
                RecuperacionEnviosVerifactuScheduler.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "!multitenant-agent"
                },
                profile.value()
        );
    }

    @Test
    void permaneceActivoEnBackendCentral() {

        Profile profile =
                RecuperacionEnviosVerifactuScheduler.class
                        .getAnnotation(
                                Profile.class
                        );

        Profiles expresion =
                Profiles.of(
                        profile.value()
                );

        assertTrue(
                expresion.matches(
                        Set.of(
                                "multitenant-central"
                        )::contains
                )
        );
    }

    @Test
    void permaneceActivoEnModosActuales() {

        Profile profile =
                RecuperacionEnviosVerifactuScheduler.class
                        .getAnnotation(
                                Profile.class
                        );

        Profiles expresion =
                Profiles.of(
                        profile.value()
                );

        assertTrue(
                expresion.matches(
                        Set.of(
                                "prod",
                                "desktop"
                        )::contains
                )
        );
    }

    @Test
    void noExisteEnAgenteMultitenant() {

        Profile profile =
                RecuperacionEnviosVerifactuScheduler.class
                        .getAnnotation(
                                Profile.class
                        );

        Profiles expresion =
                Profiles.of(
                        profile.value()
                );

        assertFalse(
                expresion.matches(
                        Set.of(
                                "prod",
                                "desktop",
                                "multitenant-agent"
                        )::contains
                )
        );
    }
}