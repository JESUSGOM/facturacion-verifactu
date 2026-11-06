package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.*;

class FabricaClienteBackendCentralTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-ficticio-prueba";

    @Test
    void constructorNoCargaConfiguracionNiEjecutaTransporte() {

        AtomicInteger cargas =
                new AtomicInteger();

        AtomicInteger transportes =
                new AtomicInteger();

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            transportes.incrementAndGet();

                            return new ClienteBackendCentral.Respuesta(
                                    200,
                                    "{}"
                            );
                        },
                        () -> {

                            cargas.incrementAndGet();

                            return configuracion();
                        }
                );

        assertEquals(
                0,
                cargas.get()
        );

        assertEquals(
                0,
                transportes.get()
        );

        assertEquals(
                "FabricaClienteBackendCentral",
                fabrica.toString()
        );

        assertFalse(
                fabrica.toString()
                        .contains(
                                TOKEN
                        )
        );
    }

    @Test
    void crearCargaIdentidadPeroNoRealizaPeticion() throws Exception {

        AtomicInteger cargas =
                new AtomicInteger();

        AtomicInteger transportes =
                new AtomicInteger();

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            transportes.incrementAndGet();

                            return new ClienteBackendCentral.Respuesta(
                                    200,
                                    "{}"
                            );
                        },
                        () -> {

                            cargas.incrementAndGet();

                            return configuracion();
                        }
                );

        ClienteBackendCentral cliente =
                fabrica.crear();

        assertNotNull(
                cliente
        );

        assertEquals(
                1,
                cargas.get()
        );

        /*
         * Crear el cliente no ejecuta HTTP.
         */
        assertEquals(
                0,
                transportes.get()
        );

        ClienteBackendCentral.Solicitud solicitud =
                cliente.crearSolicitudGet(
                        "/api/instalacion/estado"
                );

        /*
         * Construir la solicitud tampoco ejecuta HTTP.
         */
        assertEquals(
                0,
                transportes.get()
        );

        assertEquals(
                URI.create(
                        "https://central.example.test"
                                + "/api/instalacion/estado"
                ),
                solicitud.uri()
        );

        assertEquals(
                UUID,
                solicitud.cabeceras()
                        .get(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_ID
                        )
        );

        assertEquals(
                TOKEN,
                solicitud.cabeceras()
                        .get(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_TOKEN
                        )
        );

        /*
         * toString de Solicitud solo muestra nombres de cabeceras,
         * nunca sus valores.
         */
        assertFalse(
                solicitud.toString()
                        .contains(
                                TOKEN
                        )
        );
    }

    @Test
    void errorDeCargaSePropagaSinEjecutarTransporte() {

        AtomicInteger transportes =
                new AtomicInteger();

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            transportes.incrementAndGet();

                            return new ClienteBackendCentral.Respuesta(
                                    200,
                                    "{}"
                            );
                        },
                        () -> {

                            throw new java.io.IOException(
                                    "Configuracion simulada no disponible"
                            );
                        }
                );

        java.io.IOException error =
                assertThrows(
                        java.io.IOException.class,
                        fabrica::crear
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "Configuracion simulada"
                        )
        );

        assertEquals(
                0,
                transportes.get()
        );
    }

    @Test
    void contextoAgenteRegistraFabricaSinClienteEagerNiDataSource() {

        WebApplicationContextRunner runner =
                new WebApplicationContextRunner()
                        .withUserConfiguration(
                                MultitenantAgentApplication.class
                        )
                        .withPropertyValues(
                                "spring.profiles.active="
                                        + "prod,desktop,multitenant-agent",
                                "server.address=127.0.0.1",
                                "gombeth.desktop.abrir-navegador=false"
                        );

        runner.run(
                context -> {

                    assertNull(
                            context.getStartupFailure()
                    );

                    assertEquals(
                            1,
                            context.getBeanNamesForType(
                                    FabricaClienteBackendCentral.class
                            ).length
                    );

                    assertEquals(
                            1,
                            context.getBeanNamesForType(
                                    ClienteBackendCentral
                                            .Transporte.class
                            ).length
                    );

                    /*
                     * No se crea ClienteBackendCentral al arrancar.
                     * Eso impediria diferir la lectura DPAPI.
                     */
                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    ClienteBackendCentral.class
                            ).length
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    DataSource.class
                            ).length
                    );
                }
        );
    }

    private static ConfiguracionAgenteDesktop.Configuracion
    configuracion() {

        return new ConfiguracionAgenteDesktop.Configuracion(
                URI.create(
                        "https://central.example.test"
                ),
                new IdentidadInstalacionDesktop.Credencial(
                        UUID,
                        TOKEN
                )
        );
    }
}