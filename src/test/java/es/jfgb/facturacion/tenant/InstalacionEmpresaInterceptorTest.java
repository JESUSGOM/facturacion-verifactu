package es.jfgb.facturacion.tenant;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InstalacionEmpresaInterceptorTest {

    private final InstalacionEmpresaGuard guard =
            new InstalacionEmpresaGuard();

    private final InstalacionEmpresaInterceptor interceptor =
            new InstalacionEmpresaInterceptor(
                    guard
            );

    @Test
    void permiteEmpresaDeLaInstalacion() {

        MockHttpServletRequest request =
                requestEmpresa(
                        "/api/empresas/16/clientes",
                        "16",
                        new InstalacionIdentidad(
                                "instalacion-a",
                                16L
                        )
                );

        assertTrue(
                interceptor.preHandle(
                        request,
                        new MockHttpServletResponse(),
                        new Object()
                )
        );
    }

    @Test
    void bloqueaEmpresaDeOtroCliente() {

        MockHttpServletRequest request =
                requestEmpresa(
                        "/api/empresas/17/facturas",
                        "17",
                        new InstalacionIdentidad(
                                "instalacion-a",
                                16L
                        )
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                interceptor.preHandle(
                                        request,
                                        new MockHttpServletResponse(),
                                        new Object()
                                )
                );

        assertEquals(
                404,
                error
                        .getStatusCode()
                        .value()
        );
    }

    @Test
    void instalacionSinEmpresaNoAccedeARecursos() {

        MockHttpServletRequest request =
                requestEmpresa(
                        "/api/empresas/16/productos",
                        "16",
                        new InstalacionIdentidad(
                                "instalacion-nueva",
                                null
                        )
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                interceptor.preHandle(
                                        request,
                                        new MockHttpServletResponse(),
                                        new Object()
                                )
                );

        assertEquals(
                403,
                error
                        .getStatusCode()
                        .value()
        );
    }

    @Test
    void peticionSinIdentidadEsNoAutorizada() {

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/empresas/16/series-facturacion"
                );

        Map<String, String> variables =
                new HashMap<>();

        variables.put(
                "empresaId",
                "16"
        );

        request.setAttribute(
                HandlerMapping
                        .URI_TEMPLATE_VARIABLES_ATTRIBUTE,
                variables
        );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                interceptor.preHandle(
                                        request,
                                        new MockHttpServletResponse(),
                                        new Object()
                                )
                );

        assertEquals(
                401,
                error
                        .getStatusCode()
                        .value()
        );
    }

    @Test
    void empresaIdManipuladoNoNumericoEs404() {

        MockHttpServletRequest request =
                requestEmpresa(
                        "/api/empresas/manipulada/registros-facturacion",
                        "manipulada",
                        new InstalacionIdentidad(
                                "instalacion-a",
                                16L
                        )
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                interceptor.preHandle(
                                        request,
                                        new MockHttpServletResponse(),
                                        new Object()
                                )
                );

        assertEquals(
                404,
                error
                        .getStatusCode()
                        .value()
        );
    }

    @Test
    void noInterfiereConListadoRaizDeEmpresas() {

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/empresas"
                );

        request.setAttribute(
                HandlerMapping
                        .URI_TEMPLATE_VARIABLES_ATTRIBUTE,
                Map.of()
        );

        assertTrue(
                interceptor.preHandle(
                        request,
                        new MockHttpServletResponse(),
                        new Object()
                )
        );
    }

    @Test
    void patronCentralCubreTodoElArbolDeEmpresas() {

        assertEquals(
                "/api/empresas/**",
                MultitenantWebMvcConfiguration
                        .PATRON_EMPRESAS
        );
    }

    private static MockHttpServletRequest
    requestEmpresa(
            String uri,
            String empresaId,
            InstalacionIdentidad identidad) {

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        uri
                );

        Map<String, String> variables =
                new HashMap<>();

        variables.put(
                "empresaId",
                empresaId
        );

        request.setAttribute(
                HandlerMapping
                        .URI_TEMPLATE_VARIABLES_ATTRIBUTE,
                variables
        );

        request.setAttribute(
                InstalacionAutenticacionFilter
                        .ATRIBUTO_IDENTIDAD,
                identidad
        );

        return request;
    }
}