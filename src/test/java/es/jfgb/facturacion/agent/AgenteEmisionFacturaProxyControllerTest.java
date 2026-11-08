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
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AgenteEmisionFacturaProxyControllerTest {

    private static final String UUID_LOCAL =
            "44444444-4444-4444-4444-444444444444";

    private static final String TOKEN_LOCAL =
            "token-local-emision";

    private final AtomicReference<ClienteBackendCentral.Solicitud>
            solicitudCentral =
            new AtomicReference<>();

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {

        ClienteBackendCentral.Transporte transporte =
                solicitud -> {

                    solicitudCentral.set(
                            solicitud
                    );

                    if (
                            "/api/verifactu/capacidades"
                                    .equals(
                                            solicitud.uri()
                                                    .getPath()
                                    )
                    ) {

                        return new ClienteBackendCentral.Respuesta(
                                200,
                                """
                                {"envioHabilitado":true}
                                """
                        );
                    }

                    if (
                            "/api/empresas/16/facturas/88/emitir"
                                    .equals(
                                            solicitud.uri()
                                                    .getPath()
                                    )
                    ) {

                        return new ClienteBackendCentral.Respuesta(
                                200,
                                """
                                {
                                  "id":88,
                                  "estado":"EMITIDA",
                                  "numero":"FAC-88"
                                }
                                """
                        );
                    }

                    return new ClienteBackendCentral.Respuesta(
                            404,
                            """
                            {"error":"no encontrado"}
                            """
                    );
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
                        new AgenteEmisionFacturaProxyController(
                                fabrica
                        )
                ).build();
    }

    @Test
    void proxificaCapacidadesVerifactu()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/verifactu/capacidades"
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CONTENT_TYPE,
                                "application/json"
                        )
                )
                .andExpect(
                        content().json(
                                """
                                {"envioHabilitado":true}
                                """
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
                        + "/api/verifactu/capacidades",
                solicitud.uri()
                        .toString()
        );

        assertEquals(
                TOKEN_LOCAL,
                solicitud.cabeceras()
                        .get(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_TOKEN
                        )
        );
    }

    @Test
    void proxificaEmitirConCredencialLocal()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/88/emitir"
                        )
                                .header(
                                        ClienteBackendCentral
                                                .CABECERA_INSTALACION_TOKEN,
                                        "token-navegador-no-valido"
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CONTENT_TYPE,
                                "application/json"
                        )
                )
                .andExpect(
                        content().json(
                                """
                                {
                                  "id":88,
                                  "estado":"EMITIDA",
                                  "numero":"FAC-88"
                                }
                                """
                        )
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudCentral.get();

        assertEquals(
                "POST",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/facturas/88/emitir",
                solicitud.uri()
                        .toString()
        );

        assertTrue(
                solicitud.cuerpo()
                        .isEmpty()
        );

        assertEquals(
                "application/json",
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
                "token-navegador-no-valido",
                solicitud.cabeceras()
                        .get(
                                ClienteBackendCentral
                                        .CABECERA_INSTALACION_TOKEN
                        )
        );
    }

    @Test
    void mantieneAnulacionYRegistrosFueraDelProxy()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/facturas/88/anular"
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