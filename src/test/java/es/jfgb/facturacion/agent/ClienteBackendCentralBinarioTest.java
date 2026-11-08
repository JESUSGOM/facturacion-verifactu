package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class ClienteBackendCentralBinarioTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-binario-prueba";

    @Test
    void getBinarioUsaAcceptPdfYCredencialLocal()
            throws Exception {

        AtomicReference<ClienteBackendCentral.Solicitud> capturada =
                new AtomicReference<>();

        byte[] pdf =
                new byte[] {
                        37,
                        80,
                        68,
                        70,
                        45,
                        49
                };

        ClienteBackendCentral.Transporte transporte =
                new ClienteBackendCentral.Transporte() {

                    @Override
                    public ClienteBackendCentral.Respuesta ejecutar(
                            ClienteBackendCentral.Solicitud solicitud) {

                        throw new AssertionError(
                                "No debe utilizarse el canal textual"
                        );
                    }

                    @Override
                    public ClienteBackendCentral.RespuestaBinaria
                    ejecutarBinario(
                            ClienteBackendCentral.Solicitud solicitud) {

                        capturada.set(
                                solicitud
                        );

                        return new ClienteBackendCentral.RespuestaBinaria(
                                200,
                                pdf,
                                "application/pdf",
                                "inline; filename=\"factura-100.pdf\""
                        );
                    }
                };

        ClienteBackendCentral cliente =
                new ClienteBackendCentral(
                        configuracion(),
                        transporte
                );

        ClienteBackendCentral.RespuestaBinaria respuesta =
                cliente.getBinario(
                        "/api/empresas/16/facturas/100/pdf"
                );

        assertEquals(
                200,
                respuesta.estado()
        );

        assertEquals(
                "application/pdf",
                respuesta.tipoContenido()
        );

        assertEquals(
                "inline; filename=\"factura-100.pdf\"",
                respuesta.disposicionContenido()
        );

        assertArrayEquals(
                pdf,
                respuesta.cuerpo()
        );

        assertNotSame(
                pdf,
                respuesta.cuerpo()
        );

        ClienteBackendCentral.Solicitud solicitud =
                capturada.get();

        assertEquals(
                "GET",
                solicitud.metodo()
        );

        assertEquals(
                URI.create(
                        "https://central.example.test"
                                + "/api/empresas/16/facturas/100/pdf"
                ),
                solicitud.uri()
        );

        assertEquals(
                UUID,
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_ID
                )
        );

        assertEquals(
                TOKEN,
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_TOKEN
                )
        );

        assertEquals(
                "application/pdf",
                solicitud.cabeceras().get(
                        "Accept"
                )
        );
    }

    @Test
    void respuestaBinariaEsDefensiva() {

        byte[] original =
                new byte[] {
                        1,
                        2,
                        3
                };

        ClienteBackendCentral.RespuestaBinaria respuesta =
                new ClienteBackendCentral.RespuestaBinaria(
                        200,
                        original,
                        "application/pdf",
                        ""
                );

        original[0] =
                99;

        byte[] primera =
                respuesta.cuerpo();

        assertArrayEquals(
                new byte[] {
                        1,
                        2,
                        3
                },
                primera
        );

        primera[1] =
                88;

        assertArrayEquals(
                new byte[] {
                        1,
                        2,
                        3
                },
                respuesta.cuerpo()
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