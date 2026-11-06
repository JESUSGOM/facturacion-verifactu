package es.jfgb.facturacion.empresa;

import es.jfgb.facturacion.tenant.InstalacionAutenticacionFilter;
import es.jfgb.facturacion.tenant.InstalacionEmpresaGuard;
import es.jfgb.facturacion.tenant.InstalacionIdentidad;
import es.jfgb.facturacion.tenant.ProvisionamientoEmpresaService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmpresaMultitenantControllerTest {

    @Test
    void instalacionNuevaSoloVeListaVacia() {

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        InstalacionEmpresaGuard guard =
                mock(
                        InstalacionEmpresaGuard.class
                );

        ProvisionamientoEmpresaService provisionamiento =
                mock(
                        ProvisionamientoEmpresaService.class
                );

        EmpresaMultitenantController controller =
                new EmpresaMultitenantController(
                        empresaService,
                        guard,
                        provisionamiento
                );

        MockHttpServletRequest request =
                requestConIdentidad(
                        new InstalacionIdentidad(
                                "instalacion",
                                null
                        )
                );

        List<EmpresaResponse> resultado =
                controller.listar(
                        request
                );

        assertTrue(
                resultado.isEmpty()
        );

        verifyNoInteractions(
                empresaService
        );
    }

    @Test
    void listaSoloEmpresaAutorizada() {

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        InstalacionEmpresaGuard guard =
                mock(
                        InstalacionEmpresaGuard.class
                );

        ProvisionamientoEmpresaService provisionamiento =
                mock(
                        ProvisionamientoEmpresaService.class
                );

        EmpresaResponse empresa =
                respuestaEmpresa(
                        16L
                );

        when(
                empresaService.obtener(
                        16L
                )
        ).thenReturn(
                empresa
        );

        EmpresaMultitenantController controller =
                new EmpresaMultitenantController(
                        empresaService,
                        guard,
                        provisionamiento
                );

        MockHttpServletRequest request =
                requestConIdentidad(
                        new InstalacionIdentidad(
                                "instalacion",
                                16L
                        )
                );

        List<EmpresaResponse> resultado =
                controller.listar(
                        request
                );

        assertEquals(
                1,
                resultado.size()
        );

        assertSame(
                empresa,
                resultado.get(0)
        );

        verify(
                empresaService
        ).obtener(
                16L
        );
    }

    @Test
    void noPermiteObtenerEmpresaAjena() {

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        InstalacionEmpresaGuard guard =
                mock(
                        InstalacionEmpresaGuard.class
                );

        ProvisionamientoEmpresaService provisionamiento =
                mock(
                        ProvisionamientoEmpresaService.class
                );

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        "instalacion",
                        16L
                );

        doThrow(
                new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "Recurso no encontrado"
                )
        ).when(
                guard
        ).validarEmpresa(
                identidad,
                17L
        );

        EmpresaMultitenantController controller =
                new EmpresaMultitenantController(
                        empresaService,
                        guard,
                        provisionamiento
                );

        MockHttpServletRequest request =
                requestConIdentidad(
                        identidad
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                controller.obtener(
                                        request,
                                        17L
                                )
                );

        assertEquals(
                404,
                error
                        .getStatusCode()
                        .value()
        );

        verifyNoInteractions(
                empresaService
        );
    }

    @Test
    void creaPrimeraEmpresaMedianteProvisionamiento() {

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        InstalacionEmpresaGuard guard =
                mock(
                        InstalacionEmpresaGuard.class
                );

        ProvisionamientoEmpresaService provisionamiento =
                mock(
                        ProvisionamientoEmpresaService.class
                );

        EmpresaRequest empresaRequest =
                mock(
                        EmpresaRequest.class
                );

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        "instalacion",
                        null
                );

        EmpresaResponse empresa =
                respuestaEmpresa(
                        16L
                );

        when(
                provisionamiento
                        .crearYAsociar(
                                identidad,
                                empresaRequest
                        )
        ).thenReturn(
                empresa
        );

        EmpresaMultitenantController controller =
                new EmpresaMultitenantController(
                        empresaService,
                        guard,
                        provisionamiento
                );

        MockHttpServletRequest request =
                requestConIdentidad(
                        identidad
                );

        assertSame(
                empresa,
                controller.crear(
                        request,
                        empresaRequest
                )
        );

        verify(
                provisionamiento
        ).crearYAsociar(
                identidad,
                empresaRequest
        );
    }

    private static MockHttpServletRequest
    requestConIdentidad(
            InstalacionIdentidad identidad) {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setAttribute(
                InstalacionAutenticacionFilter
                        .ATRIBUTO_IDENTIDAD,
                identidad
        );

        return request;
    }

    private static EmpresaResponse respuestaEmpresa(
            Long id) {

        return new EmpresaResponse(
                id,
                "B12345678",
                "Empresa de prueba",
                null,
                null,
                null,
                null,
                null,
                "ES",
                null,
                null,
                null,
                true,
                null,
                null
        );
    }
}