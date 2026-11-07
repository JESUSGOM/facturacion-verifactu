package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClienteBackendCentralMetodosTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-super-secreto";

    @Test
    void soportaQueryYMetodosJson()
            throws Exception {

        AtomicReference<ClienteBackendCentral.Solicitud> capturada =
                new AtomicReference<>();

        ClienteBackendCentral cliente =
                cliente(
                        solicitud -> {

                            capturada.set(
                                    solicitud
                            );

                            return new ClienteBackendCentral.Respuesta(
                                    200,
                                    "{}"
                            );
                        }
                );

        cliente.get(
                "/api/empresas/16/facturas/rectificables"
                        + "?tipoFactura=R1"
        );

        assertEquals(
                "tipoFactura=R1",
                capturada.get().uri().getQuery()
        );

        cliente.post(
                "/api/empresas",
                "{\"nif\":\"B12345678\"}"
        );

        assertEquals(
                "POST",
                capturada.get().metodo()
        );

        assertEquals(
                "application/json",
                capturada.get()
                        .cabeceras()
                        .get(
                                "Content-Type"
                        )
        );

        cliente.put(
                "/api/empresas/16",
                "{}"
        );

        assertEquals(
                "PUT",
                capturada.get().metodo()
        );

        cliente.patch(
                "/api/empresas/16/productos/7/activo?activo=false",
                ""
        );

        assertEquals(
                "PATCH",
                capturada.get().metodo()
        );

        cliente.delete(
                "/api/empresas/16/facturas/99"
        );

        assertEquals(
                "DELETE",
                capturada.get().metodo()
        );
    }

    @Test
    void mantieneProteccionesDeRutaYLogs() {

        ClienteBackendCentral cliente =
                cliente(
                        solicitud ->
                                new ClienteBackendCentral.Respuesta(
                                        200,
                                        "{}"
                                )
                );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.get(
                                "/api/../actuator/health"
                        )
        );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.get(
                                "/api/%2e%2e/actuator/health"
                        )
        );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.get(
                                "/api/empresas#fragmento"
                        )
        );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        cliente.crearSolicitud(
                                "TRACE",
                                "/api/empresas",
                                ""
                        )
        );

        ClienteBackendCentral.Solicitud solicitud =
                cliente.crearSolicitud(
                        "POST",
                        "/api/empresas",
                        "{\"dato\":\"muy-sensible\"}"
                );

        assertFalse(
                solicitud.toString().contains(
                        TOKEN
                )
        );

        assertFalse(
                solicitud.toString().contains(
                        "muy-sensible"
                )
        );
    }

    private ClienteBackendCentral cliente(
            ClienteBackendCentral.Transporte transporte) {

        return new ClienteBackendCentral(
                new ConfiguracionAgenteDesktop.Configuracion(
                        URI.create(
                                "https://central.example.test"
                        ),
                        new IdentidadInstalacionDesktop.Credencial(
                                UUID,
                                TOKEN
                        )
                ),
                transporte
        );
    }
}