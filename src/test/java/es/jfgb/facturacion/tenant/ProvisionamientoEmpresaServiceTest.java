package es.jfgb.facturacion.tenant;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.EmpresaRequest;
import es.jfgb.facturacion.empresa.EmpresaResponse;
import es.jfgb.facturacion.empresa.EmpresaService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProvisionamientoEmpresaServiceTest {

    @Test
    void creaPrimeraEmpresaYLaAsocia() {

        InstalacionRepository instalacionRepository =
                mock(
                        InstalacionRepository.class
                );

        EmpresaRepository empresaRepository =
                mock(
                        EmpresaRepository.class
                );

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        EmpresaRequest request =
                mock(
                        EmpresaRequest.class
                );

        Instalacion instalacion =
                new Instalacion();

        instalacion.setUuid(
                "11111111-1111-1111-1111-111111111111"
        );

        instalacion.setActiva(
                true
        );

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        instalacion.getUuid(),
                        null
                );

        when(
                instalacionRepository
                        .findActivaConBloqueoPorUuid(
                                instalacion.getUuid()
                        )
        ).thenReturn(
                Optional.of(
                        instalacion
                )
        );

        EmpresaResponse respuesta =
                respuestaEmpresa(
                        16L
                );

        when(
                empresaService.crear(
                        request
                )
        ).thenReturn(
                respuesta
        );

        Empresa empresa =
                new Empresa();

        when(
                empresaRepository.findById(
                        16L
                )
        ).thenReturn(
                Optional.of(
                        empresa
                )
        );

        ProvisionamientoEmpresaService service =
                new ProvisionamientoEmpresaService(
                        instalacionRepository,
                        empresaRepository,
                        empresaService
                );

        EmpresaResponse resultado =
                service.crearYAsociar(
                        identidad,
                        request
                );

        assertSame(
                respuesta,
                resultado
        );

        assertSame(
                empresa,
                instalacion.getEmpresa()
        );

        verify(
                instalacionRepository
        ).saveAndFlush(
                instalacion
        );
    }

    @Test
    void impideCrearSegundaEmpresa() {

        InstalacionRepository instalacionRepository =
                mock(
                        InstalacionRepository.class
                );

        EmpresaRepository empresaRepository =
                mock(
                        EmpresaRepository.class
                );

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        ProvisionamientoEmpresaService service =
                new ProvisionamientoEmpresaService(
                        instalacionRepository,
                        empresaRepository,
                        empresaService
                );

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        "11111111-1111-1111-1111-111111111111",
                        16L
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.crearYAsociar(
                                        identidad,
                                        mock(
                                                EmpresaRequest.class
                                        )
                                )
                );

        assertEquals(
                409,
                error
                        .getStatusCode()
                        .value()
        );

        verifyNoInteractions(
                instalacionRepository,
                empresaRepository,
                empresaService
        );
    }

    @Test
    void revalidaEmpresaTrasBloquearInstalacion() {

        InstalacionRepository instalacionRepository =
                mock(
                        InstalacionRepository.class
                );

        EmpresaRepository empresaRepository =
                mock(
                        EmpresaRepository.class
                );

        EmpresaService empresaService =
                mock(
                        EmpresaService.class
                );

        Instalacion instalacion =
                new Instalacion();

        instalacion.setUuid(
                "11111111-1111-1111-1111-111111111111"
        );

        instalacion.setEmpresa(
                new Empresa()
        );

        when(
                instalacionRepository
                        .findActivaConBloqueoPorUuid(
                                instalacion.getUuid()
                        )
        ).thenReturn(
                Optional.of(
                        instalacion
                )
        );

        ProvisionamientoEmpresaService service =
                new ProvisionamientoEmpresaService(
                        instalacionRepository,
                        empresaRepository,
                        empresaService
                );

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        instalacion.getUuid(),
                        null
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.crearYAsociar(
                                        identidad,
                                        mock(
                                                EmpresaRequest.class
                                        )
                                )
                );

        assertEquals(
                409,
                error
                        .getStatusCode()
                        .value()
        );

        verifyNoInteractions(
                empresaService
        );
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