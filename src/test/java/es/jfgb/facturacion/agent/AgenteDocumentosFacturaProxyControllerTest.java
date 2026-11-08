package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AgenteDocumentosFacturaProxyControllerTest {

    private static final String UUID_LOCAL =
            "33333333-3333-3333-3333-333333333333";

    private static final String TOKEN_LOCAL =
            "token-local-documentos";

    private static final byte[] PDF =
            new byte[] {
                    37,
                    80,
                    68,
                    70,
                    45,
                    49,
                    46,
                    55,
                    10,
                    1,
                    2,
                    3
            };

    private final AtomicReference<ClienteBackendCentral.Solicitud>
            solicitudCentral =
            new AtomicReference<>();

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {

        ClienteBackendCentral.Transporte transporte =
                new ClienteBackendCentral.Transporte() {

                    @Override
                    public ClienteBackendCentral.Respuesta ejecutar(
                            ClienteBackendCentral.Solicitud solicitud) {

                        throw new AssertionError(
                                "Los documentos no deben usar "
                                        + "el canal textual"
                        );
                    }

                    @Override
                    public ClienteBackendCentral.RespuestaBinaria
                    ejecutarBinario(
                            ClienteBackendCentral.Solicitud solicitud) {

                        solicitudCentral.set(
                                solicitud
                        );

                        String nombre =
                                solicitud.uri()
                                        .getPath()
                                        .endsWith(
                                                "/ticket"
                                        )
                                        ? "ticket-88.pdf"
                                        : "factura-88.pdf";

                        return new ClienteBackendCentral.RespuestaBinaria(
                                200,
                                PDF,
                                "application/pdf",
                                "inline; filename=\""
                                        + nombre
                                        + "\""
                        );
                    }
                };

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        transporte,
                        () ->
                                new ConfiguracionAgenteDesktop.Configuracion(
                                        URI.create(
                                                "https://central.example.test"
                                        ),
                                        new IdentidadInstalacionDesktop
                                                .Credencial(
                                                        UUID_LOCAL,
                                                        TOKEN_LOCAL
                                                )
                                )
                );

        mockMvc =
                standaloneSetup(
                        new AgenteDocumentosFacturaProxyController(
                                fabrica
                        )
                ).build();
    }

    @Test
    void proxificaPdfSinAlterarBytesNiCredencial()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/88/pdf"
                        )
                                .header(
                                        ClienteBackendCentral
                                                .CABECERA_INSTALACION_TOKEN,
                                        "token-navegador"
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        content().bytes(
                                PDF
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CONTENT_TYPE,
                                "application/pdf"
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CONTENT_DISPOSITION,
                                "inline; filename=\"factura-88.pdf\""
                        )
                )
                .andExpect(
                        header().longValue(
                                HttpHeaders.CONTENT_LENGTH,
                                PDF.length
                        )
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "GET",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/facturas/88/pdf",
                solicitud.uri()
                        .toString()
        );

        assertEquals(
                "application/pdf",
                solicitud.cabeceras()
                        .get(
                                "Accept"
                        )
        );

        assertEquals(
                TOKEN_LOCAL,
                solicitud.cabeceras()
                        .get(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_TOKEN
                        )
        );

        assertNotEquals(
                "token-navegador",
                solicitud.cabeceras()
                        .get(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_TOKEN
                        )
        );
    }

    @Test
    void proxificaTicketSinAlterarBytesNiCabeceras()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/88/ticket"
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        content().bytes(
                                PDF
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CONTENT_TYPE,
                                "application/pdf"
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CONTENT_DISPOSITION,
                                "inline; filename=\"ticket-88.pdf\""
                        )
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/facturas/88/ticket",
                solicitud.uri()
                        .toString()
        );
    }

    @Test
    void noExponeOperacionesFiscales()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/verifactu/capacidades"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/registros-facturacion"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );
    }
}