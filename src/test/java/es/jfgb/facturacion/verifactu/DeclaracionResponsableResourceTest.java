package es.jfgb.facturacion.verifactu;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeclaracionResponsableResourceTest {

    @Test
    void contieneDatosObligatoriosYOrdenCorrecto()
            throws Exception {

        try (
                InputStream input =
                        getClass()
                                .getResourceAsStream(
                                        "/static/declaracion-responsable.html"
                                )
        ) {

            assertNotNull(
                    input
            );

            String html =
                    new String(
                            input.readAllBytes(),
                            StandardCharsets.UTF_8
                    );

            List<String> apartados =
                    List.of(
                            "1.a)",
                            "1.b)",
                            "1.c)",
                            "1.d)",
                            "1.e)",
                            "1.f)",
                            "1.g)",
                            "1.h)",
                            "1.i)",
                            "1.j)",
                            "1.k)",
                            "1.l)"
                    );

            int posicionAnterior =
                    -1;

            for (String apartado : apartados) {

                int posicion =
                        html.indexOf(
                                apartado
                        );

                assertTrue(
                        posicion > posicionAnterior,
                        "Apartado ausente o fuera de orden: "
                                + apartado
                );

                posicionAnterior =
                        posicion;
            }

            assertTrue(
                    html.contains(
                            "Gombeth Factura"
                    )
            );

            assertTrue(
                    html.contains(
                            "GF"
                    )
            );

            assertTrue(
                    html.contains(
                            "1.0.4.0"
                    )
            );

            assertTrue(
                    html.contains(
                            "Jesús Francisco Gómez Bethencourt"
                    )
            );

            assertTrue(
                    html.contains(
                            "42086955Z"
                    )
            );

            assertTrue(
                    html.contains(
                            "Luis Diego Cuscoy"
                    )
            );

            assertTrue(
                    html.contains(
                            "Gombeth Software Solutions"
                    )
            );

            assertTrue(
                    html.contains(
                            "27 de noviembre de 2026"
                    )
            );

            assertTrue(
                    html.contains(
                            "El Sauzal, España"
                    )
            );

            assertTrue(
                    html.contains(
                            "Real Decreto 1007/2023"
                    )
            );

            assertTrue(
                    html.contains(
                            "HAC/1177/2024"
                    )
            );
        }
    }
}