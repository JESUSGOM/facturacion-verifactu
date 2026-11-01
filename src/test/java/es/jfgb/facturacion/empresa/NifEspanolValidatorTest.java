package es.jfgb.facturacion.empresa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NifEspanolValidatorTest {

    @Test
    void aceptaCifCorrecto() {

        assertTrue(
                NifEspanolValidator.esValido(
                        "A28232692"
                )
        );
    }

    @Test
    void rechazaCifConDigitosIntercambiados() {

        assertFalse(
                NifEspanolValidator.esValido(
                        "A82232692"
                )
        );
    }

    @Test
    void rechazaFormatoInvalido() {

        assertFalse(
                NifEspanolValidator.esValido(
                        "ABC"
                )
        );
    }
}