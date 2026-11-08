package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.net.http.HttpRequest;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JdkHttpTransporteBackendCentralBinarioTest {

    private static final String UUID =
            "22222222-2222-2222-2222-222222222222";

    private static final String TOKEN =
            "token-transporte-binario";

    @Test
    void transportaBytesSinConvertirlosAString()
            throws Exception {

        AtomicReference<HttpRequest> capturada =
                new AtomicReference<>();

        byte[] pdf =
                new byte[] {
                        37,
                        80,
                        68,
                        70,
                        45,
                        49,
                        46,
                        55
                };

        JdkHttpTransporteBackendCentral transporte =
                new JdkHttpTransporteBackendCentral(
                        peticion ->
                                new JdkHttpTransporteBackendCentral
                                        .ResultadoHttp(
                                                500,
                                                "canal-textual-no-usado"
                                        ),
                        peticion -> {

                            capturada.set(
                                    peticion
                            );

                            return new JdkHttpTransporteBackendCentral
                                    .ResultadoHttpBinario(
                                            200,
                                            pdf,
                                            "application/pdf",
                                            "inline; filename=\"ticket-100.pdf\""
                                    );
                        }
                );

        ClienteBackendCentral cliente =
                new ClienteBackendCentral(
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

        ClienteBackendCentral.RespuestaBinaria respuesta =
                cliente.getBinario(
                        "/api/empresas/16/facturas/100/ticket"
                );

        assertEquals(
                200,
                respuesta.estado()
        );

        assertArrayEquals(
                pdf,
                respuesta.cuerpo()
        );

        assertEquals(
                "application/pdf",
                respuesta.tipoContenido()
        );

        assertEquals(
                "inline; filename=\"ticket-100.pdf\"",
                respuesta.disposicionContenido()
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
                                + "/api/empresas/16/facturas/100/ticket"
                ),
                peticion.uri()
        );

        assertEquals(
                "application/pdf",
                peticion.headers()
                        .firstValue(
                                "Accept"
                        )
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
    }
}