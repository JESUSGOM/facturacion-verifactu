package es.jfgb.facturacion.security;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.tenant.Instalacion;
import es.jfgb.facturacion.tenant.InstalacionAutenticacionFilter;
import es.jfgb.facturacion.tenant.InstalacionEmpresaGuard;
import es.jfgb.facturacion.tenant.InstalacionEmpresaInterceptor;
import es.jfgb.facturacion.tenant.InstalacionEstadoController;
import es.jfgb.facturacion.tenant.InstalacionService;
import es.jfgb.facturacion.tenant.MultitenantWebMvcConfiguration;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = {
                InstalacionEstadoController.class
        }
)
@Import({
        MultitenantCentralSecurityIntegrationTest
                .SecurityTestBootstrap.class,
        MultitenantCentralHttpSecurityConfiguration.class,
        InstalacionAutenticacionFilter.class,
        InstalacionEmpresaGuard.class,
        InstalacionEmpresaInterceptor.class,
        MultitenantWebMvcConfiguration.class
})
@ActiveProfiles({
        "prod",
        "multitenant-central"
})
class MultitenantCentralSecurityIntegrationTest {

    private static final String UUID =
            "11111111-1111-1111-1111-111111111111";

    private static final String TOKEN =
            "token-secreto-prueba";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InstalacionService instalacionService;

    @Test
    void apiSinCabecerasDevuelve401()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/instalacion/estado"
                        )
                )
                .andExpect(
                        status().isUnauthorized()
                );

        verifyNoInteractions(
                instalacionService
        );
    }

    @Test
    void credencialesInvalidasDevuelven401()
            throws Exception {

        when(
                instalacionService.autenticar(
                        UUID,
                        TOKEN
                )
        ).thenThrow(
                new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Instalacion no autorizada"
                )
        );

        mockMvc.perform(
                        get(
                                "/api/instalacion/estado"
                        )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_UUID,
                                        UUID
                                )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_TOKEN,
                                        TOKEN
                                )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }

    @Test
    void instalacionSinEmpresaConsultaEstado()
            throws Exception {

        Instalacion autenticada =
                instalacion(
                        null
                );

        when(
                instalacionService.autenticar(
                        UUID,
                        TOKEN
                )
        ).thenReturn(
                autenticada
        );

        mockMvc.perform(
                        get(
                                "/api/instalacion/estado"
                        )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_UUID,
                                        UUID
                                )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_TOKEN,
                                        TOKEN
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath(
                                "$.uuid"
                        ).value(
                                UUID
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.empresaId"
                        ).doesNotExist()
                )
                .andExpect(
                        jsonPath(
                                "$.asociada"
                        ).value(
                                false
                        )
                );
    }

    @Test
    void empresaPropiaPasaFiltroEInterceptor()
            throws Exception {

        Instalacion autenticada =
                instalacion(
                        16L
                );

        when(
                instalacionService.autenticar(
                        UUID,
                        TOKEN
                )
        ).thenReturn(
                autenticada
        );

        mockMvc.perform(
                        get(
                                "/api/empresas/16/probe"
                        )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_UUID,
                                        UUID
                                )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_TOKEN,
                                        TOKEN
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        content().string(
                                "OK"
                        )
                );
    }

    @Test
    void empresaAjenaDevuelve404()
            throws Exception {

        Instalacion autenticada =
                instalacion(
                        16L
                );

        when(
                instalacionService.autenticar(
                        UUID,
                        TOKEN
                )
        ).thenReturn(
                autenticada
        );

        mockMvc.perform(
                        get(
                                "/api/empresas/17/probe"
                        )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_UUID,
                                        UUID
                                )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_TOKEN,
                                        TOKEN
                                )
                )
                .andExpect(
                        status().isNotFound()
                );
    }

    @Test
    void instalacionSinEmpresaNoAccedeADatosEmpresa()
            throws Exception {

        Instalacion autenticada =
                instalacion(
                        null
                );

        when(
                instalacionService.autenticar(
                        UUID,
                        TOKEN
                )
        ).thenReturn(
                autenticada
        );

        mockMvc.perform(
                        get(
                                "/api/empresas/16/probe"
                        )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_UUID,
                                        UUID
                                )
                                .header(
                                        InstalacionAutenticacionFilter
                                                .HEADER_TOKEN,
                                        TOKEN
                                )
                )
                .andExpect(
                        status().isForbidden()
                );
    }

    @Test
    void rutaFueraDeApiNoExigeIdentidadInstalacion()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/ruta-inexistente"
                        )
                )
                .andExpect(
                        status().isNotFound()
                );

        verifyNoInteractions(
                instalacionService
        );
    }

    @Test
    void perfilesDeSeguridadNoColisionan() {

        Profile prod =
                ProdHttpSecurityConfiguration.class
                        .getAnnotation(
                                Profile.class
                        );

        Profile central =
                MultitenantCentralHttpSecurityConfiguration.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                prod
        );

        assertNotNull(
                central
        );

        assertArrayEquals(
                new String[]{
                        "prod & !desktop & !aeat-pre & !multitenant-central"
                },
                prod.value()
        );

        assertArrayEquals(
                new String[]{
                        "prod & multitenant-central & !desktop & !aeat-pre"
                },
                central.value()
        );
    }

    private static Instalacion instalacion(
            Long empresaId) {

        Instalacion instalacion =
                new Instalacion();

        instalacion.setUuid(
                UUID
        );

        if (empresaId != null) {

            Empresa empresa =
                    mock(
                            Empresa.class
                    );

            when(
                    empresa.getId()
            ).thenReturn(
                    empresaId
            );

            instalacion.setEmpresa(
                    empresa
            );
        }

        return instalacion;
    }

    @TestConfiguration(
            proxyBeanMethods = false
    )
    @EnableWebSecurity
    static class SecurityTestBootstrap {

        @Bean
        ProbeEmpresaController probeEmpresaController() {

            return new ProbeEmpresaController();
        }
    }

    @RestController
    @RequestMapping(
            "/api/empresas/{empresaId}/probe"
    )
    static class ProbeEmpresaController {

        @GetMapping
        String probe() {

            return "OK";
        }
    }
}