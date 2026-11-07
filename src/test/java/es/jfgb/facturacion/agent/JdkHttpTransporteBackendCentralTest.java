package es.jfgb.facturacion.agent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.*;

class JdkHttpTransporteBackendCentralTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-prueba-no-real";

    @Test
    void clienteJdkNoSigueRedirecciones() {

        HttpClient cliente =
                JdkHttpTransporteBackendCentral
                        .crearClienteHttp();

        assertEquals(
                HttpClient.Redirect.NEVER,
                cliente.followRedirects()
        );

        assertEquals(
                Duration.ofSeconds(
                        10
                ),
                cliente.connectTimeout()
                        .orElseThrow()
        );
    }

    @Test
    void transformaSolicitudSinRealizarRed() throws Exception {

        AtomicReference<HttpRequest> capturada =
                new AtomicReference<>();

        JdkHttpTransporteBackendCentral transporte =
                new JdkHttpTransporteBackendCentral(
                        peticion -> {

                            capturada.set(
                                    peticion
                            );

                            return new JdkHttpTransporteBackendCentral
                                    .ResultadoHttp(
                                            200,
                                            "{\"ok\":true}"
                                    );
                        }
                );

        ClienteBackendCentral cliente =
                new ClienteBackendCentral(
                        new es.jfgb.facturacion.desktop
                                .ConfiguracionAgenteDesktop
                                .Configuracion(
                                        URI.create(
                                                "https://central.example.test"
                                        ),
                                        new es.jfgb.facturacion.desktop
                                                .IdentidadInstalacionDesktop
                                                .Credencial(
                                                        UUID,
                                                        TOKEN
                                                )
                                ),
                        transporte
                );

        ClienteBackendCentral.Respuesta respuesta =
                cliente.get(
                        "/api/instalacion/estado"
                );

        assertEquals(
                200,
                respuesta.estado()
        );

        assertEquals(
                "{\"ok\":true}",
                respuesta.cuerpo()
        );

        HttpRequest peticion =
                capturada.get();

        assertNotNull(
                peticion
        );

        assertEquals(
                "GET",
                peticion.method()
        );

        assertEquals(
                URI.create(
                        "https://central.example.test"
                                + "/api/instalacion/estado"
                ),
                peticion.uri()
        );

        assertEquals(
                Duration.ofSeconds(
                        30
                ),
                peticion.timeout()
                        .orElseThrow()
        );

        assertEquals(
                UUID,
                peticion.headers()
                        .firstValue(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_ID
                        )
                        .orElseThrow()
        );

        assertEquals(
                TOKEN,
                peticion.headers()
                        .firstValue(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_TOKEN
                        )
                        .orElseThrow()
        );

        assertEquals(
                "application/json",
                peticion.headers()
                        .firstValue(
                                "Accept"
                        )
                        .orElseThrow()
        );
    }

    @Test
    void rechazaHttpAunqueLaSolicitudSeaConstruidaManualmente() {

        ClienteBackendCentral.Solicitud solicitud =
                new ClienteBackendCentral.Solicitud(
                        "GET",
                        URI.create(
                                "http://central.example.test/api/test"
                        ),
                        Map.of(
                                "Accept",
                                "application/json"
                        )
                );

        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                JdkHttpTransporteBackendCentral
                                        .crearPeticion(
                                                solicitud
                                        )
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "HTTPS"
                        )
        );
    }

    @Test
    void aceptaPostHabilitado() {

        ClienteBackendCentral.Solicitud solicitud =
                new ClienteBackendCentral.Solicitud(
                        "POST",
                        URI.create(
                                "https://central.example.test/api/test"
                        ),
                        Map.of(
                                "Content-Type",
                                "application/json"
                        ),
                        "{\"ok\":true}"
                );

        HttpRequest peticion =
                JdkHttpTransporteBackendCentral
                        .crearPeticion(
                                solicitud
                        );

        assertEquals(
                "POST",
                peticion.method()
        );

        assertTrue(
                peticion.bodyPublisher()
                        .orElseThrow()
                        .contentLength() > 0
        );
    }
    @Test
    void contextoAgenteRegistraTransporteSinDataSource() {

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
                                    ClienteBackendCentral
                                            .Transporte.class
                            ).length
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    javax.sql.DataSource.class
                            ).length
                    );
                }
        );
    }
}