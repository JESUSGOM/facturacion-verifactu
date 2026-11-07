package es.jfgb.facturacion.agent;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JdkHttpTransporteBackendCentralMetodosTest {

    @Test
    void transportaPostJsonSinRed()
            throws Exception {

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
                                            201,
                                            "{\"ok\":true}"
                                    );
                        }
                );

        ClienteBackendCentral.Respuesta respuesta =
                transporte.ejecutar(
                        new ClienteBackendCentral.Solicitud(
                                "POST",
                                URI.create(
                                        "https://central.example.test/api/empresas"
                                ),
                                Map.of(
                                        "Content-Type",
                                        "application/json"
                                ),
                                "{\"nif\":\"B12345678\"}"
                        )
                );

        assertEquals(
                "POST",
                capturada.get().method()
        );

        assertTrue(
                capturada.get()
                        .bodyPublisher()
                        .orElseThrow()
                        .contentLength() > 0
        );

        assertEquals(
                201,
                respuesta.estado()
        );
    }

    @Test
    void transportaGetConQuerySinCuerpo()
            throws Exception {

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
                                            "[]"
                                    );
                        }
                );

        transporte.ejecutar(
                new ClienteBackendCentral.Solicitud(
                        "GET",
                        URI.create(
                                "https://central.example.test"
                                        + "/api/empresas/16/facturas"
                                        + "/rectificables?tipoFactura=R1"
                        ),
                        Map.of(
                                "Accept",
                                "application/json"
                        )
                )
        );

        assertEquals(
                "GET",
                capturada.get().method()
        );

        assertEquals(
                "tipoFactura=R1",
                capturada.get()
                        .uri()
                        .getQuery()
        );
    }
}