package es.jfgb.facturacion.desktop;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AperturaNavegadorInicioTest {

    @Test
    void deshabilitadoNoAbreNavegador() {

        AperturaNavegadorInicio servicio =
                new AperturaNavegadorInicio(
                        false,
                        8081
                );

        AtomicReference<String> url =
                new AtomicReference<>();

        servicio.establecerLanzadorParaTest(
                url::set
        );

        servicio.abrirAlEstarLista();

        assertNull(
                url.get()
        );
    }

    @Test
    void habilitadoAbreElPuertoConfigurado() {

        AperturaNavegadorInicio servicio =
                new AperturaNavegadorInicio(
                        true,
                        8082
                );

        AtomicReference<String> url =
                new AtomicReference<>();

        servicio.establecerLanzadorParaTest(
                url::set
        );

        servicio.abrirAlEstarLista();

        assertEquals(
                "http://127.1.0.0:8082/",
                url.get()
        );
    }

    @Test
    void primeraConfiguracionNoAbreSegundaPestana() {

        String nombrePropiedad =
                ConfiguracionInicialDesktop
                        .PROPIEDAD_NAVEGADOR_YA_ABIERTO;

        String anterior =
                System.getProperty(
                        nombrePropiedad
                );

        try {

            System.setProperty(
                    nombrePropiedad,
                    "true"
            );

            AperturaNavegadorInicio servicio =
                    new AperturaNavegadorInicio(
                            true,
                            8082
                    );

            AtomicReference<String> url =
                    new AtomicReference<>();

            servicio.establecerLanzadorParaTest(
                    url::set
            );

            servicio.abrirAlEstarLista();

            assertNull(
                    url.get()
            );
        }
        finally {

            if (anterior == null) {

                System.clearProperty(
                        nombrePropiedad
                );
            }
            else {

                System.setProperty(
                        nombrePropiedad,
                        anterior
                );
            }
        }
    }

    @Test
    void errorAlAbrirNavegadorNoDetieneLaAplicacion() {

        AperturaNavegadorInicio servicio =
                new AperturaNavegadorInicio(
                        true,
                        8081
                );

        servicio.establecerLanzadorParaTest(
                url -> {
                    throw new java.io.IOException(
                            "Fallo simulado"
                    );
                }
        );

        assertDoesNotThrow(
                servicio::abrirAlEstarLista
        );
    }
}