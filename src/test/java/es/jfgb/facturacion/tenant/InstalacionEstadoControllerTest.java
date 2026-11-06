package es.jfgb.facturacion.tenant;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class InstalacionEstadoControllerTest {

    private final InstalacionEstadoController controller =
            new InstalacionEstadoController();

    @Test
    void devuelveInstalacionSinEmpresa() {

        MockHttpServletRequest request =
                requestConIdentidad(
                        new InstalacionIdentidad(
                                "11111111-1111-1111-1111-111111111111",
                                null
                        )
                );

        InstalacionEstadoController
                .EstadoInstalacionResponse respuesta =
                controller.estado(
                        request
                );

        assertEquals(
                "11111111-1111-1111-1111-111111111111",
                respuesta.uuid()
        );

        assertNull(
                respuesta.empresaId()
        );

        assertFalse(
                respuesta.asociada()
        );
    }

    @Test
    void devuelveSoloEmpresaAsociada() {

        MockHttpServletRequest request =
                requestConIdentidad(
                        new InstalacionIdentidad(
                                "11111111-1111-1111-1111-111111111111",
                                16L
                        )
                );

        InstalacionEstadoController
                .EstadoInstalacionResponse respuesta =
                controller.estado(
                        request
                );

        assertEquals(
                16L,
                respuesta.empresaId()
        );

        assertTrue(
                respuesta.asociada()
        );
    }

    @Test
    void sinIdentidadDevuelve401() {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                controller.estado(
                                        request
                                )
                );

        assertEquals(
                401,
                error.getStatusCode()
                        .value()
        );
    }

    @Test
    void soloExisteEnPerfilCentral() {

        Profile profile =
                InstalacionEstadoController.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "multitenant-central"
                },
                profile.value()
        );
    }

    @Test
    void respuestaNoContieneToken() {

        InstalacionEstadoController
                .EstadoInstalacionResponse respuesta =
                new InstalacionEstadoController
                        .EstadoInstalacionResponse(
                                "11111111-1111-1111-1111-111111111111",
                                16L,
                                true
                        );

        String texto =
                respuesta.toString()
                        .toLowerCase();

        assertFalse(
                texto.contains(
                        "token"
                )
        );

        assertFalse(
                texto.contains(
                        "secret"
                )
        );
    }

    private static MockHttpServletRequest requestConIdentidad(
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
}