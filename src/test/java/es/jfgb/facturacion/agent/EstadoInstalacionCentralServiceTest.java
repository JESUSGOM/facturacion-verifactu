package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.*;

class EstadoInstalacionCentralServiceTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-ficticio-estado";

    @Test
    void rutaCentralEsLaEsperada() {

        assertEquals(
                "/api/instalacion/estado",
                EstadoInstalacionCentralService.RUTA_ESTADO
        );
    }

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

        EstadoInstalacionCentralService servicio =
                new EstadoInstalacionCentralService(
                        fabrica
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
                "EstadoInstalacionCentralService",
                servicio.toString()
        );

        assertFalse(
                servicio.toString()
                        .contains(
                                TOKEN
                        )
        );
    }

    @Test
    void consultaEstadoUsandoTransporteFicticio()
            throws Exception {

        AtomicInteger cargas =
                new AtomicInteger();

        AtomicInteger transportes =
                new AtomicInteger();

        AtomicReference<ClienteBackendCentral.Solicitud> capturada =
                new AtomicReference<>();

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            transportes.incrementAndGet();

                            capturada.set(
                                    solicitud
                            );

                            return new ClienteBackendCentral.Respuesta(
                                    200,
                                    """
                                    {
                                      "uuid":
                                        "11111111-1111-1111-1111-111111111111",
                                      "empresaId": null,
                                      "asociada": false
                                    }
                                    """
                            );
                        },
                        () -> {

                            cargas.incrementAndGet();

                            return configuracion();
                        }
                );

        EstadoInstalacionCentralService servicio =
                new EstadoInstalacionCentralService(
                        fabrica
                );

        ClienteBackendCentral.Respuesta respuesta =
                servicio.consultar();

        assertEquals(
                1,
                cargas.get()
        );

        assertEquals(
                1,
                transportes.get()
        );

        assertEquals(
                200,
                respuesta.estado()
        );

        assertTrue(
                respuesta.cuerpo()
                        .contains(
                                "\"asociada\": false"
                        )
        );

        ClienteBackendCentral.Solicitud solicitud =
                capturada.get();

        assertNotNull(
                solicitud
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
         * La representacion de la solicitud no puede revelar
         * el token.
         */
        assertFalse(
                solicitud.toString()
                        .contains(
                                TOKEN
                        )
        );
    }

    @Test
    void errorDeConfiguracionImpideEjecutarTransporte() {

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

                            throw new IOException(
                                    "Identidad simulada no disponible"
                            );
                        }
                );

        EstadoInstalacionCentralService servicio =
                new EstadoInstalacionCentralService(
                        fabrica
                );

        IOException error =
                assertThrows(
                        IOException.class,
                        servicio::consultar
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "Identidad simulada"
                        )
        );

        assertEquals(
                0,
                transportes.get()
        );
    }

    @Test
    void contextoAgenteRegistraServicioSinConsultaEagerNiDataSource() {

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
                                    EstadoInstalacionCentralService.class
                            ).length
                    );

                    assertEquals(
                            1,
                            context.getBeanNamesForType(
                                    FabricaClienteBackendCentral.class
                            ).length
                    );

                    /*
                     * El cliente sigue sin ser bean eager.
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