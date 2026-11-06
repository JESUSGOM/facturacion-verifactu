package es.jfgb.facturacion.desktop;

import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class IdentidadProductorDesktopTest {
    private static final String HUELLA_CERTIFICADO_PRUEBA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @Test
    void identidadDelProductorNoDependeDelUsuario() {

        assumeTrue(
                System.getProperty(
                                "os.name",
                                ""
                        )
                        .toLowerCase(
                                Locale.ROOT
                        )
                        .contains(
                                "windows"
                        )
        );

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(
                                        "dbUrl",
                                        "valor-ignorado",
                                        "dbUsuario",
                                        "usuario",
                                        "dbPassword",
                                        "password",
                                        "certificadoSha256",
                                        HUELLA_CERTIFICADO_PRUEBA,

                                        // Valores manipulados que deben ignorarse.
                                        "nombreRazon",
                                        "OTRO PRODUCTOR",
                                        "nif",
                                        "X0000000X",
                                        "idSistema",
                                        "XX",
                                        "version",
                                        "999.999"
                                )
                        );

        assertEquals(
                "Jesús Francisco Gómez Bethencourt",
                propiedades.getProperty(
                        "verifactu.sistema.nombre-razon"
                )
        );

        assertEquals(
                "42086955Z",
                propiedades.getProperty(
                        "verifactu.sistema.nif"
                )
        );

        assertEquals(
                "Gombeth Factura",
                propiedades.getProperty(
                        "verifactu.sistema.nombre-sistema"
                )
        );

        assertEquals(
                "GF",
                propiedades.getProperty(
                        "verifactu.sistema.id-sistema"
                )
        );

        assertEquals(
                "1.0.2.0",
                propiedades.getProperty(
                        "verifactu.sistema.version"
                )
        );

        assertEquals(
                "S",
                propiedades.getProperty(
                        "verifactu.sistema.solo-verifactu"
                )
        );

        assertEquals(
                "S",
                propiedades.getProperty(
                        "verifactu.sistema.multi-ot"
                )
        );
    }
}