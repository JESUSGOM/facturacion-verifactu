package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ClienteBackendCentralTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-secreto-prueba";

    @Test
    void construyeGetAutenticadoYUsaTransporteInyectado()
            throws Exception {

        AtomicInteger llamadas =
                new AtomicInteger();

        AtomicReference<ClienteBackendCentral.Solicitud> capturada =
                new AtomicReference<>();

        ClienteBackendCentral.Transporte transporte =
                solicitud -> {

                    llamadas.incrementAndGet();

                    capturada.set(
                            solicitud
                    );

                    return new ClienteBackendCentral.Respuesta(
                            200,
                            """
                            {"envioHabilitado":false}
                            """
                    );
                };

        ClienteBackendCentral cliente =
                new ClienteBackendCentral(
                        configuracion(),
                        transporte
                );

        ClienteBackendCentral.Respuesta respuesta =
                cliente.get(
                        "/api/verifactu/capacidades"
                );

        assertEquals(
                1,
                llamadas.get()
        );

        assertEquals(
                200,
                respuesta.estado()
        );

        ClienteBackendCentral.Solicitud solicitud =
                capturada.get();

        assertNotNull(
                solicitud
        );

        assertEquals(
                "GET",
                solicitud.metodo()
        );

        assertEquals(
                URI.create(
                        "https://central.example.test"
                                + "/api/verifactu/capacidades"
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

        assertEquals(
                "application/json",
                solicitud.cabeceras()
                        .get(
                                "Accept"
                        )
        );
    }

    @Test
    void noExponeTokenEnToString() {

        ClienteBackendCentral cliente =
                new ClienteBackendCentral(
                        configuracion(),
                        solicitud ->
                                new ClienteBackendCentral.Respuesta(
                                        200,
                                        ""
                                )
                );

        ClienteBackendCentral.Solicitud solicitud =
                cliente.crearSolicitudGet(
                        "/api/empresas"
                );

        String texto =
                solicitud.toString();

        assertFalse(
                texto.contains(
                        TOKEN
                )
        );

        assertTrue(
                texto.contains(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_TOKEN
                )
        );
    }

    @Test
    void rechazaRutaFueraDeApi() {

        ClienteBackendCentral cliente =
                clienteSinRed();

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.crearSolicitudGet(
                                "/admin"
                        )
        );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.crearSolicitudGet(
                                "https://malicioso.example.test/api/empresas"
                        )
        );
    }

    @Test
    void rechazaTraversalYFragmentoPeroPermiteQuery() {

        ClienteBackendCentral cliente =
                clienteSinRed();

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.crearSolicitudGet(
                                "/api/../admin"
                        )
        );

        ClienteBackendCentral.Solicitud solicitud =
                cliente.crearSolicitudGet(
                        "/api/empresas?empresaId=1"
                );

        assertEquals(
                "empresaId=1",
                solicitud.uri().getQuery()
        );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.crearSolicitudGet(
                                "/api/empresas#detalle"
                        )
        );
    }
    @Test
    void rechazaBackendCentralNoHttps() {

        ConfiguracionAgenteDesktop.Configuracion configuracion =
                new ConfiguracionAgenteDesktop.Configuracion(
                        URI.create(
                                "http://central.example.test"
                        ),
                        credencial()
                );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ClienteBackendCentral(
                                configuracion,
                                solicitud ->
                                        new ClienteBackendCentral.Respuesta(
                                                200,
                                                ""
                                        )
                        )
        );
    }

    @Test
    void rechazaBaseCentralConRuta() {

        ConfiguracionAgenteDesktop.Configuracion configuracion =
                new ConfiguracionAgenteDesktop.Configuracion(
                        URI.create(
                                "https://central.example.test/aplicacion"
                        ),
                        credencial()
                );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ClienteBackendCentral(
                                configuracion,
                                solicitud ->
                                        new ClienteBackendCentral.Respuesta(
                                                200,
                                                ""
                                        )
                        )
        );
    }

    private static ClienteBackendCentral clienteSinRed() {

        return new ClienteBackendCentral(
                configuracion(),
                solicitud -> {

                    fail(
                            "El transporte no debe ejecutarse"
                    );

                    return new ClienteBackendCentral.Respuesta(
                            500,
                            ""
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
                credencial()
        );
    }

    private static IdentidadInstalacionDesktop.Credencial
            credencial() {

        return new IdentidadInstalacionDesktop.Credencial(
                UUID,
                TOKEN
        );
    }
}