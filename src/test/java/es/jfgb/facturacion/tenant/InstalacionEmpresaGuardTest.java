package es.jfgb.facturacion.tenant;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class InstalacionEmpresaGuardTest {

    private final InstalacionEmpresaGuard guard =
            new InstalacionEmpresaGuard();

    @Test
    void permiteEmpresaAutorizada() {

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        "instalacion",
                        16L
                );

        assertEquals(
                16L,
                guard.validarEmpresa(
                        identidad,
                        16L
                )
        );
    }

    @Test
    void ocultaEmpresaDeOtroCliente() {

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        "instalacion",
                        16L
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                guard.validarEmpresa(
                                        identidad,
                                        17L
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
    void instalacionSinEmpresaNoAccedeADatos() {

        InstalacionIdentidad identidad =
                new InstalacionIdentidad(
                        "instalacion",
                        null
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                guard.validarEmpresa(
                                        identidad,
                                        16L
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
    void sinIdentidadEsNoAutorizado() {

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                guard.validarEmpresa(
                                        null,
                                        16L
                                )
                );

        assertEquals(
                401,
                error
                        .getStatusCode()
                        .value()
        );
    }
}