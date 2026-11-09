package es.jfgb.facturacion.agent;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MultitenantAgentApplicationProfileTest {

    @Test
    void configuracionSoloExisteConPerfilMultitenantAgent() {

        Profile profile =
                MultitenantAgentApplication
                        .class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "multitenant-agent"
                },
                profile.value()
        );
    }
}