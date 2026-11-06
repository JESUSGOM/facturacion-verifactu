package es.jfgb.facturacion.tenant;

import es.jfgb.facturacion.verifactu.RecuperacionEnviosVerifactuController;
import es.jfgb.facturacion.verifactu.aeat.AeatVistaPreviaDevController;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import static org.junit.jupiter.api.Assertions.*;

class DevControllersMultitenantProfileTest {

    @Test
    void recuperacionDevNoPuedeExistirEnCentral() {

        assertPerfilDevNoCentral(
                RecuperacionEnviosVerifactuController.class
        );
    }

    @Test
    void vistaPreviaDevNoPuedeExistirEnCentral() {

        assertPerfilDevNoCentral(
                AeatVistaPreviaDevController.class
        );
    }

    private static void assertPerfilDevNoCentral(
            Class<?> tipo) {

        Profile profile =
                tipo.getAnnotation(
                        Profile.class
                );

        assertNotNull(
                profile,
                "El controlador debe declarar @Profile"
        );

        assertArrayEquals(
                new String[]{
                        "dev & !multitenant-central"
                },
                profile.value()
        );
    }
}