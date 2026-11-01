package es.jfgb.facturacion.verifactu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerifactuCapacidadesControllerTest {

    @Test
    void informaEnvioBloqueado() {

        VerifactuCapacidadesController controller =
                new VerifactuCapacidadesController(
                        false
                );

        VerifactuCapacidadesResponse response =
                controller.obtener();

        assertFalse(
                response.envioHabilitado()
        );
    }

    @Test
    void informaEnvioHabilitado() {

        VerifactuCapacidadesController controller =
                new VerifactuCapacidadesController(
                        true
                );

        VerifactuCapacidadesResponse response =
                controller.obtener();

        assertTrue(
                response.envioHabilitado()
        );
    }
}