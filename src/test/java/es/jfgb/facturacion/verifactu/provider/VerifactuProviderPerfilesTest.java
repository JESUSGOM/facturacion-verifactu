package es.jfgb.facturacion.verifactu.provider;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Profiles;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerifactuProviderPerfilesTest {

    @Test
    void providerDeshabilitadoSeActivaEnProdNormal() {

        MockEnvironment environment =
                new MockEnvironment();

        environment.setActiveProfiles(
                "prod",
                "desktop"
        );

        assertTrue(
                aceptaPerfil(
                        environment,
                        VerifactuProviderDeshabilitado.class
                )
        );
    }

    @Test
    void providerDeshabilitadoNoSeActivaEnAeatPre() {

        MockEnvironment environment =
                new MockEnvironment();

        environment.setActiveProfiles(
                "prod",
                "desktop",
                "aeat-pre"
        );

        assertFalse(
                aceptaPerfil(
                        environment,
                        VerifactuProviderDeshabilitado.class
                )
        );
    }

    @Test
    void providerDeshabilitadoNoSeActivaEnAeatProd() {

        MockEnvironment environment =
                new MockEnvironment();

        environment.setActiveProfiles(
                "prod",
                "desktop",
                "aeat-prod"
        );

        assertFalse(
                aceptaPerfil(
                        environment,
                        VerifactuProviderDeshabilitado.class
                )
        );
    }

    @Test
    void providerDeshabilitadoNoSeActivaEnDev() {

        MockEnvironment environment =
                new MockEnvironment();

        environment.setActiveProfiles(
                "dev"
        );

        assertFalse(
                aceptaPerfil(
                        environment,
                        VerifactuProviderDeshabilitado.class
                )
        );
    }

    private boolean aceptaPerfil(
            MockEnvironment environment,
            Class<?> tipo) {

        Profile profile =
                tipo.getAnnotation(
                        Profile.class
                );

        assertNotNull(
                profile
        );

        return environment.acceptsProfiles(
                Profiles.of(
                        profile.value()
                )
        );
    }
}