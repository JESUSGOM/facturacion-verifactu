package es.jfgb.facturacion.tenant;

import es.jfgb.facturacion.empresa.Empresa;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstalacionAutenticacionFilterTest {

    @Test
    void autenticaApiYNoExponeToken() throws Exception {

        InstalacionService service =
                mock(
                        InstalacionService.class
                );

        Empresa empresa =
                mock(
                        Empresa.class
                );

        when(
                empresa.getId()
        ).thenReturn(
                16L
        );

        String uuid =
                UUID.randomUUID()
                        .toString();

        String token =
                "secreto-cliente";

        Instalacion instalacion =
                new Instalacion();

        instalacion.setUuid(
                uuid
        );

        instalacion.setEmpresa(
                empresa
        );

        instalacion.setActiva(
                true
        );

        when(
                service.autenticar(
                        uuid,
                        token
                )
        ).thenReturn(
                instalacion
        );

        InstalacionAutenticacionFilter filtro =
                new InstalacionAutenticacionFilter(
                        service
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/empresas/16/facturas"
                );

        request.addHeader(
                InstalacionAutenticacionFilter.HEADER_UUID,
                uuid
        );

        request.addHeader(
                InstalacionAutenticacionFilter.HEADER_TOKEN,
                token
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        FilterChain chain =
                mock(
                        FilterChain.class
                );

        filtro.doFilter(
                request,
                response,
                chain
        );

        verify(
                chain
        ).doFilter(
                request,
                response
        );

        InstalacionIdentidad identidad =
                InstalacionAutenticacionFilter
                        .identidad(
                                request
                        );

        assertEquals(
                uuid,
                identidad.uuid()
        );

        assertEquals(
                16L,
                identidad.empresaId()
        );

        assertNotEquals(
                token,
                request.getAttribute(
                        InstalacionAutenticacionFilter
                                .ATRIBUTO_IDENTIDAD
                )
        );

        assertNull(
                request.getAttribute(
                        InstalacionAutenticacionFilter
                                .HEADER_TOKEN
                )
        );
    }

    @Test
    void rechazaApiSinCredenciales() throws Exception {

        InstalacionService service =
                mock(
                        InstalacionService.class
                );

        InstalacionAutenticacionFilter filtro =
                new InstalacionAutenticacionFilter(
                        service
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/empresas"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        FilterChain chain =
                mock(
                        FilterChain.class
                );

        filtro.doFilter(
                request,
                response,
                chain
        );

        assertEquals(
                401,
                response.getStatus()
        );

        verifyNoInteractions(
                service
        );

        verifyNoInteractions(
                chain
        );
    }

    @Test
    void rechazaCredencialesInvalidas() throws Exception {

        InstalacionService service =
                mock(
                        InstalacionService.class
                );

        String uuid =
                UUID.randomUUID()
                        .toString();

        when(
                service.autenticar(
                        uuid,
                        "incorrecto"
                )
        ).thenThrow(
                new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Instalacion no autorizada"
                )
        );

        InstalacionAutenticacionFilter filtro =
                new InstalacionAutenticacionFilter(
                        service
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/empresas"
                );

        request.addHeader(
                InstalacionAutenticacionFilter.HEADER_UUID,
                uuid
        );

        request.addHeader(
                InstalacionAutenticacionFilter.HEADER_TOKEN,
                "incorrecto"
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        FilterChain chain =
                mock(
                        FilterChain.class
                );

        filtro.doFilter(
                request,
                response,
                chain
        );

        assertEquals(
                401,
                response.getStatus()
        );

        verifyNoInteractions(
                chain
        );
    }

    @Test
    void noFiltraRecursosFueraDeApi() throws Exception {

        InstalacionService service =
                mock(
                        InstalacionService.class
                );

        InstalacionAutenticacionFilter filtro =
                new InstalacionAutenticacionFilter(
                        service
                );

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/actuator/health"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        FilterChain chain =
                mock(
                        FilterChain.class
                );

        filtro.doFilter(
                request,
                response,
                chain
        );

        verify(
                chain
        ).doFilter(
                request,
                response
        );

        verifyNoInteractions(
                service
        );
    }
}