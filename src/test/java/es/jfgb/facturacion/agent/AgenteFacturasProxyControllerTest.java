package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AgenteFacturasProxyControllerTest {

    private static final String UUID_LOCAL =
            "22222222-2222-2222-2222-222222222222";

    private static final String TOKEN_LOCAL =
            "token-local-facturas";

    private final AtomicReference<ClienteBackendCentral.Solicitud>
            solicitudCentral =
            new AtomicReference<>();

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            solicitudCentral.set(
                                    solicitud
                            );

                            return new ClienteBackendCentral.Respuesta(
                                    200,
                                    "{}"
                            );
                        },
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
                        new AgenteFacturasProxyController(
                                fabrica
                        )
                ).build();
    }

    @Test
    void creaBorradorOrdinarioConCredencialLocal()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/empresas/16/facturas"
                        )
                                .header(
                                        ClienteBackendCentral
                                                .CABECERA_INSTALACION_TOKEN,
                                        "token-navegador"
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {"serieId":7}
                                        """
                                )
                )
                .andExpect(
                        status().isOk()
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "POST",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16/facturas",
                solicitud.uri().toString()
        );

        assertEquals(
                TOKEN_LOCAL,
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_TOKEN
                )
        );

        assertNotEquals(
                "token-navegador",
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_TOKEN
                )
        );
    }

    @Test
    void soportaBorradorSimplificado()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/simplificadas"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/facturas/simplificadas",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );

        mockMvc.perform(
                        put(
                                "/api/empresas/16"
                                        + "/facturas/simplificadas/33"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "PUT",
                solicitudCentral.get()
                        .metodo()
        );
    }

    @Test
    void soportaSustitutivas()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/sustituibles"
                        )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "GET",
                solicitudCentral.get()
                        .metodo()
        );

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/sustitutivas"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "POST",
                solicitudCentral.get()
                        .metodo()
        );

        mockMvc.perform(
                        put(
                                "/api/empresas/16"
                                        + "/facturas/sustitutivas/44"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/facturas/sustitutivas/44",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );
    }

    @Test
    void soportaRectificativasConQuery()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/rectificables"
                        )
                                .param(
                                        "tipoFactura",
                                        "R1"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/facturas/rectificables"
                        + "?tipoFactura=R1",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/rectificativas"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "POST",
                solicitudCentral.get()
                        .metodo()
        );

        mockMvc.perform(
                        put(
                                "/api/empresas/16"
                                        + "/facturas/rectificativas/55"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "PUT",
                solicitudCentral.get()
                        .metodo()
        );
    }

    @Test
    void listaYObtieneFacturas()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16/facturas"
                        )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16/facturas",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );

        mockMvc.perform(
                        get(
                                "/api/empresas/16/facturas/88"
                        )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16/facturas/88",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );
    }

    @Test
    void noExponeOperacionesFiscalesNiBinarias()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/88/emitir"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/88/anular"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        "{}"
                                )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/88/pdf"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/88/ticket"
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

        mockMvc.perform(
                        get(
                                "/api/verifactu/capacidades"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );
    }
}