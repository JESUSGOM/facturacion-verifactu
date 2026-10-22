package es.jfgb.facturacion.verifactu.aeat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AeatXmlSchemaValidatorTest {

    @Test
    void cargaEsquemasExclusivamenteDesdeClasspath() {

        AeatXmlSchemaValidator validator =
                assertDoesNotThrow(
                        AeatXmlSchemaValidator::new
                );

        IllegalStateException excepcion =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                validator.validar(
                                        "<xml-invalido/>"
                                )
                );

        assertTrue(
                excepcion.getMessage()
                        .contains(
                                "no cumple los XSD"
                        )
        );
    }
}