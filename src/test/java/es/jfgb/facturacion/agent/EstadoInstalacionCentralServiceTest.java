package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class EstadoInstalacionCentralServiceTest {

    private static final String UUID_TEXTO =
            "11111111-1111-1111-1111-111111111111";

    private static final UUID UUID_INSTALACION =
            UUID.fromString(
                    UUID_TEXTO
            );

    private static final String TOKEN =
            "token-ficticio-estado";

    @Test
    void interpretaEstadoNoAsociado() throws Exception {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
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

        EstadoInstalacionCentralService.EstadoInstalacionCentral estado =
                servicio.consultar();

        assertEquals(
                UUID_INSTALACION,
                estado.uuid()
        );

        assertNull(
                estado.empresaId()
        );

        assertFalse(
                estado.asociada()
        );

        assertFalse(
                estado.toString()
                        .contains(
                                TOKEN
                        )
        );
    }

    @Test
    void interpretaEstadoAsociado() throws Exception {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
                        200,
                        """
                        {
                          "uuid":
                            "11111111-1111-1111-1111-111111111111",
                          "empresaId": 16,
                          "asociada": true
                        }
                        """
                );

        EstadoInstalacionCentralService.EstadoInstalacionCentral estado =
                servicio.consultar();

        assertEquals(
                UUID_INSTALACION,
                estado.uuid()
        );

        assertEquals(
                16L,
                estado.empresaId()
        );

        assertTrue(
                estado.asociada()
        );
    }

    @Test
    void rechazaRespuestaHttpNoCorrecta() {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
                        401,
                        """
                        {
                          "error": "no autorizado"
                        }
                        """
                );

        IOException error =
                assertThrows(
                        IOException.class,
                        servicio::consultar
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "HTTP 401"
                        )
        );

        assertFalse(
                error.getMessage()
                        .contains(
                                TOKEN
                        )
        );

        assertFalse(
                error.getMessage()
                        .contains(
                                "no autorizado"
                        )
        );
    }

    @Test
    void rechazaJsonNoValido() {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
                        200,
                        "{esto-no-es-json"
                );

        IOException error =
                assertThrows(
                        IOException.class,
                        servicio::consultar
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "JSON no valido"
                        )
        );
    }

    @Test
    void rechazaUuidNoValido() {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
                        200,
                        """
                        {
                          "uuid": "no-es-un-uuid",
                          "empresaId": null,
                          "asociada": false
                        }
                        """
                );

        assertThrows(
                IOException.class,
                servicio::consultar
        );
    }

    @Test
    void rechazaAsociadaSinEmpresa() {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
                        200,
                        """
                        {
                          "uuid":
                            "11111111-1111-1111-1111-111111111111",
                          "empresaId": null,
                          "asociada": true
                        }
                        """
                );

        IOException error =
                assertThrows(
                        IOException.class,
                        servicio::consultar
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "asociada sin empresa"
                        )
        );
    }

    @Test
    void rechazaNoAsociadaConEmpresa() {

        EstadoInstalacionCentralService servicio =
                servicioConRespuesta(
                        200,
                        """
                        {
                          "uuid":
                            "11111111-1111-1111-1111-111111111111",
                          "empresaId": 16,
                          "asociada": false
                        }
                        """
                );

        IOException error =
                assertThrows(
                        IOException.class,
                        servicio::consultar
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "no asociada con empresa"
                        )
        );
    }

    @Test
    void contextoAgenteUsaJsonMapperBootSinDataSource() {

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
                                    JsonMapper.class
                            ).length
                    );

                    assertEquals(
                            1,
                            context.getBeanNamesForType(
                                    EstadoInstalacionCentralService.class
                            ).length
                    );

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

    @Test
    void constructorNoEjecutaConsulta() {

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
                        EstadoInstalacionCentralServiceTest
                                ::configuracion
                );

        EstadoInstalacionCentralService servicio =
                new EstadoInstalacionCentralService(
                        fabrica,
                        JsonMapper.builder()
                                .build()
                );

        assertNotNull(
                servicio
        );

        assertEquals(
                0,
                transportes.get()
        );
    }

    private static EstadoInstalacionCentralService
    servicioConRespuesta(
            int estado,
            String cuerpo) {

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud ->
                                new ClienteBackendCentral.Respuesta(
                                        estado,
                                        cuerpo
                                ),
                        EstadoInstalacionCentralServiceTest
                                ::configuracion
                );

        return new EstadoInstalacionCentralService(
                fabrica,
                JsonMapper.builder()
                        .build()
        );
    }

    private static ConfiguracionAgenteDesktop.Configuracion
    configuracion() {

        return new ConfiguracionAgenteDesktop.Configuracion(
                URI.create(
                        "https://central.example.test"
                ),
                new IdentidadInstalacionDesktop.Credencial(
                        UUID_TEXTO,
                        TOKEN
                )
        );
    }
}