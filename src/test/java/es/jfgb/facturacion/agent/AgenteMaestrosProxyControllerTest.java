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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AgenteMaestrosProxyControllerTest {

    private static final String UUID_LOCAL =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN_LOCAL =
            "token-local-seguro";

    private final AtomicReference<ClienteBackendCentral.Solicitud>
            solicitudCentral =
            new AtomicReference<>();

    private final AtomicReference<ClienteBackendCentral.Respuesta>
            respuestaCentral =
            new AtomicReference<>(
                    new ClienteBackendCentral.Respuesta(
                            200,
                            "{}"
                    )
            );

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {

        FabricaClienteBackendCentral fabrica =
                new FabricaClienteBackendCentral(
                        solicitud -> {

                            solicitudCentral.set(
                                    solicitud
                            );

                            return respuestaCentral.get();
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
                        new AgenteMaestrosProxyController(
                                fabrica
                        )
                ).build();
    }

    @Test
    void listaEmpresasYReemplazaCabecerasDelNavegador()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas"
                        )
                                .header(
                                        ClienteBackendCentral
                                                .CABECERA_INSTALACION_ID,
                                        "uuid-del-navegador"
                                )
                                .header(
                                        ClienteBackendCentral
                                                .CABECERA_INSTALACION_TOKEN,
                                        "token-del-navegador"
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "GET",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test/api/empresas",
                solicitud.uri().toString()
        );

        assertEquals(
                UUID_LOCAL,
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_ID
                )
        );

        assertEquals(
                TOKEN_LOCAL,
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_TOKEN
                )
        );

        assertNotEquals(
                "token-del-navegador",
                solicitud.cabeceras().get(
                        ClienteBackendCentral
                                .CABECERA_INSTALACION_TOKEN
                )
        );
    }

    @Test
    void creaEmpresaPropagandoJsonYEstadoCentral()
            throws Exception {

        respuestaCentral.set(
                new ClienteBackendCentral.Respuesta(
                        201,
                        """
                        {"id":16}
                        """
                )
        );

        mockMvc.perform(
                        post(
                                "/api/empresas"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {"nif":"B12345678"}
                                        """
                                )
                )
                .andExpect(
                        status().isCreated()
                )
                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "POST",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test/api/empresas",
                solicitud.uri().toString()
        );

        assertEquals(
                """
                {"nif":"B12345678"}
                """.trim(),
                solicitud.cuerpo().trim()
        );
    }

    @Test
    void modificaSeriePorPut()
            throws Exception {

        mockMvc.perform(
                        put(
                                "/api/empresas/16"
                                        + "/series-facturacion/7"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        """
                                        {"codigo":"FAC"}
                                        """
                                )
                )
                .andExpect(
                        status().isOk()
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "PUT",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/series-facturacion/7",
                solicitud.uri().toString()
        );
    }

    @Test
    void propagaQueryActivoDeProducto()
            throws Exception {

        mockMvc.perform(
                        patch(
                                "/api/empresas/16"
                                        + "/productos/7/activo"
                        )
                                .param(
                                        "activo",
                                        "false"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "PATCH",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/productos/7/activo"
                        + "?activo=false",
                solicitud.uri().toString()
        );
    }

    @Test
    void permiteCrudDeClientes()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16/clientes"
                        )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16/clientes",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );

        mockMvc.perform(
                        patch(
                                "/api/empresas/16"
                                        + "/clientes/9/activo"
                        )
                                .param(
                                        "activo",
                                        "true"
                                )
                )
                .andExpect(
                        status().isOk()
                );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/clientes/9/activo"
                        + "?activo=true",
                solicitudCentral.get()
                        .uri()
                        .toString()
        );
    }

    @Test
    void noExponeRutasDeFacturasNiVerifactu()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16/facturas"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/99/emitir"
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

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/facturas/99/pdf"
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