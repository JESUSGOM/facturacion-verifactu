package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AgenteRegistrosFacturacionProxyControllerTest {

    private static final String UUID_LOCAL =
            "55555555-5555-5555-5555-555555555555";

    private static final String TOKEN_LOCAL =
            "token-local-registros";

    private final List<ClienteBackendCentral.Solicitud>
            solicitudes =
            new ArrayList<>();

    private MockMvc mockMvc;

    @BeforeEach
    void preparar() {

        solicitudes.clear();

        ClienteBackendCentral.Transporte transporte =
                solicitud -> {

                    solicitudes.add(
                            solicitud
                    );

                    String ruta =
                            solicitud.uri()
                                    .getPath();

                    if (
                            "/api/empresas/16/registros-facturacion"
                                    .equals(ruta)
                    ) {

                        return new ClienteBackendCentral.Respuesta(
                                200,
                                """
                                [
                                  {
                                    "id":91,
                                    "facturaId":88,
                                    "estadoEnvio":"ACEPTADO",
                                    "intentosEnvio":1
                                  }
                                ]
                                """
                        );
                    }

                    if (
                            "/api/empresas/16/registros-facturacion/91"
                                    .equals(ruta)
                    ) {

                        return new ClienteBackendCentral.Respuesta(
                                200,
                                """
                                {
                                  "id":91,
                                  "facturaId":88,
                                  "estadoEnvio":"ACEPTADO",
                                  "intentosEnvio":1
                                }
                                """
                        );
                    }

                    if (
                            "/api/empresas/16/registros-facturacion/91/intentos"
                                    .equals(ruta)
                    ) {

                        return new ClienteBackendCentral.Respuesta(
                                200,
                                """
                                [
                                  {
                                    "id":7,
                                    "estado":"ACEPTADO"
                                  }
                                ]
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
                        new AgenteRegistrosFacturacionProxyController(
                                fabrica
                        )
                ).build();
    }

    @Test
    void proxificaListadoConCredencialLocal()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/registros-facturacion"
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
                                [
                                  {
                                    "id":91,
                                    "facturaId":88,
                                    "estadoEnvio":"ACEPTADO",
                                    "intentosEnvio":1
                                  }
                                ]
                                """
                        )
                );

        ClienteBackendCentral.Solicitud solicitud =
                solicitudes.get(0);

        assertEquals(
                "GET",
                solicitud.metodo()
        );

        assertEquals(
                "https://central.example.test"
                        + "/api/empresas/16"
                        + "/registros-facturacion",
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
    void proxificaDetalleEIntentos()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/registros-facturacion/91"
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        content().json(
                                """
                                {
                                  "id":91,
                                  "facturaId":88,
                                  "estadoEnvio":"ACEPTADO",
                                  "intentosEnvio":1
                                }
                                """
                        )
                );

        mockMvc.perform(
                        get(
                                "/api/empresas/16"
                                        + "/registros-facturacion/91/intentos"
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        content().json(
                                """
                                [
                                  {
                                    "id":7,
                                    "estado":"ACEPTADO"
                                  }
                                ]
                                """
                        )
                );

        assertEquals(
                2,
                solicitudes.size()
        );

        assertEquals(
                "/api/empresas/16/registros-facturacion/91",
                solicitudes.get(0)
                        .uri()
                        .getPath()
        );

        assertEquals(
                "/api/empresas/16/registros-facturacion/91/intentos",
                solicitudes.get(1)
                        .uri()
                        .getPath()
        );

        assertEquals(
                "GET",
                solicitudes.get(0)
                        .metodo()
        );

        assertEquals(
                "GET",
                solicitudes.get(1)
                        .metodo()
        );
    }

    @Test
    void mantieneOperacionesMutantesFueraDelProxy()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/registros-facturacion/91/enviar"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        post(
                                "/api/empresas/16"
                                        + "/registros-facturacion/91/reconciliar"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        mockMvc.perform(
                        post(
                                "/api/verifactu"
                                        + "/recuperar-envios-antiguos"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        assertEquals(
                0,
                solicitudes.size()
        );
    }
}