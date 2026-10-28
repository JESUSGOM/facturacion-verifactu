package es.jfgb.facturacion.desktop;

import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class IdentidadProductorDesktopTest {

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
                                        "jdbc:mysql://localhost:3306/prueba?sslMode=DISABLED",
                                        "dbUsuario",
                                        "usuario",
                                        "dbPassword",
                                        "password",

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
                "1.0.0",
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