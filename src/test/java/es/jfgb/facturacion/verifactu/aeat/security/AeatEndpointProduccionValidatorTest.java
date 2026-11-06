package es.jfgb.facturacion.verifactu.aeat.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AeatEndpointProduccionValidatorTest {

    @Test
    void aceptaEndpointExactoDeProduccion() {

        assertDoesNotThrow(
                () -> AeatEndpointProduccionValidator.validar(
                        AeatEndpointProduccionValidator
                                .ENDPOINT_PRODUCCION
                )
        );
    }

    @Test
    void rechazaEndpointDePreproduccion() {

        assertThrows(
                IllegalStateException.class,
                () -> AeatEndpointProduccionValidator.validar(
                        "https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/"
                                + "SistemaFacturacion/VerifactuSOAP"
                )
        );
    }

    @Test
    void rechazaEndpointDeSello() {

        assertThrows(
                IllegalStateException.class,
                () -> AeatEndpointProduccionValidator.validar(
                        "https://www10.agenciatributaria.gob.es/wlpl/"
                                + "TIKE-CONT/ws/SistemaFacturacion/"
                                + "VerifactuSOAP"
                )
        );
    }
}