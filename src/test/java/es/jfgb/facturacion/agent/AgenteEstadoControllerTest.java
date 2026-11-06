package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class AgenteEstadoControllerTest {

    private static final String UUID_TEXTO =
            "11111111-1111-1111-1111-111111111111";

    private static final UUID UUID_INSTALACION =
            UUID.fromString(
                    UUID_TEXTO
            );

    private static final String TOKEN =
            "token-ficticio-no-exponer";

    @Test
    void endpointMantienePerfilYRutaLocal()
            throws Exception {

        Profile profile =
                AgenteEstadoController.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "multitenant-agent"
                },
                profile.value()
        );

        RequestMapping requestMapping =
                AgenteEstadoController.class
                        .getAnnotation(
                                RequestMapping.class
                        );

        assertNotNull(
                requestMapping
        );

        assertArrayEquals(
                new String[]{
                        "/api/agente"
                },
                requestMapping.value()
        );

        Method metodo =
                AgenteEstadoController.class
                        .getMethod(
                                "estado"
                        );

        GetMapping getMapping =
                metodo.getAnnotation(
                        GetMapping.class
                );

        assertNotNull(
                getMapping
        );

        assertArrayEquals(
                new String[]{
                        "/estado"
                },
                getMapping.value()
        );
    }

    @Test
    void devuelveEstadoCentralAsociadoSinExponerToken()
            throws Exception {

        AtomicInteger transportes =
                new AtomicInteger();

        AgenteEstadoController controller =
                controllerConRespuesta(
                        200,
                        """
                        {
                          "uuid":
                            "11111111-1111-1111-1111-111111111111",
                          "empresaId": 16,
                          "asociada": true
                        }
                        """,
                        transportes
                );

        AgenteEstadoController.EstadoAgenteResponse respuesta =
                controller.estado();

        assertEquals(
                1,
                transportes.get()
        );

        assertEquals(
                "multitenant-agent",
                respuesta.modo()
        );

        assertFalse(
                respuesta.accesoDirectoBaseDatos()
        );

        assertEquals(
                UUID_INSTALACION,
                respuesta.uuid()
        );

        assertEquals(
                16L,
                respuesta.empresaId()
        );

        assertTrue(
                respuesta.asociada()
        );

        String json =
                JsonMapper.builder()
                        .build()
                        .writeValueAsString(
                                respuesta
                        );

        assertTrue(
                json.contains(
                        "\"modo\":\"multitenant-agent\""
                )
        );

        assertTrue(
                json.contains(
                        "\"empresaId\":16"
                )
        );

        assertTrue(
                json.contains(
                        "\"asociada\":true"
                )
        );

        assertFalse(
                json.contains(
                        TOKEN
                )
        );

        assertFalse(
                json.toLowerCase()
                        .contains(
                                "token"
                        )
        );

        assertFalse(
                json.toLowerCase()
                        .contains(
                                "password"
                        )
        );
    }

    @Test
    void devuelveEstadoCentralNoAsociado()
            throws Exception {

        AtomicInteger transportes =
                new AtomicInteger();

        AgenteEstadoController controller =
                controllerConRespuesta(
                        200,
                        """
                        {
                          "uuid":
                            "11111111-1111-1111-1111-111111111111",
                          "empresaId": null,
                          "asociada": false
                        }
                        """,
                        transportes
                );

        AgenteEstadoController.EstadoAgenteResponse respuesta =
                controller.estado();

        assertEquals(
                1,
                transportes.get()
        );

        assertEquals(
                UUID_INSTALACION,
                respuesta.uuid()
        );

        assertNull(
                respuesta.empresaId()
        );

        assertFalse(
                respuesta.asociada()
        );
    }

    @Test
    void constructorNoConsultaCentral() {

        AtomicInteger transportes =
                new AtomicInteger();

        AgenteEstadoController controller =
                controllerConRespuesta(
                        200,
                        """
                        {
                          "uuid":
                            "11111111-1111-1111-1111-111111111111",
                          "empresaId": null,
                          "asociada": false
                        }
                        """,
                        transportes
                );

        assertNotNull(
                controller
        );

        assertEquals(
                0,
                transportes.get()
        );
    }

    @Test
    void errorCentralSePropagaSinConvertirseEnEstadoFalso() {

        AtomicInteger transportes =
                new AtomicInteger();

        AgenteEstadoController controller =
                controllerConRespuesta(
                        401,
                        """
                        {
                          "error": "no autorizado"
                        }
                        """,
                        transportes
                );

        IOException error =
                assertThrows(
                        IOException.class,
                        controller::estado
                );

        assertEquals(
                1,
                transportes.get()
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
    }

    @Test
    void contextoAgenteRegistraControllerSinClienteEagerNiDataSource() {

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
                                    AgenteEstadoController.class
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

    private static AgenteEstadoController
    controllerConRespuesta(
            int estadoHttp,
            String cuerpo,
            AtomicInteger transportes) {

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            transportes.incrementAndGet();

                            return new ClienteBackendCentral.Respuesta(
                                    estadoHttp,
                                    cuerpo
                            );
                        },
                        AgenteEstadoControllerTest
                                ::configuracion
                );

        EstadoInstalacionCentralService servicio =
                new EstadoInstalacionCentralService(
                        fabrica,
                        JsonMapper.builder()
                                .build()
                );

        return new AgenteEstadoController(
                servicio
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