package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.verifactu.provider.VerifactuProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ServicioEnvioVerifactuDisponibilidadTest {

    @Test
    void bloqueaSiEnvioEstaDeshabilitado() {

        EstadoEnvioVerifactuService estadoService =
                mock(
                        EstadoEnvioVerifactuService.class
                );

        VerifactuProvider provider =
                mock(
                        VerifactuProvider.class
                );

        ServicioEnvioVerifactu service =
                new ServicioEnvioVerifactu(
                        estadoService,
                        provider,
                        false
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        service::comprobarDisponible
                );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                error.getStatusCode()
        );

        verifyNoInteractions(
                estadoService,
                provider
        );
    }

    @Test
    void bloqueaSiProveedorNoEstaOperativo() {

        EstadoEnvioVerifactuService estadoService =
                mock(
                        EstadoEnvioVerifactuService.class
                );

        VerifactuProvider provider =
                mock(
                        VerifactuProvider.class
                );

        when(
                provider.bloqueaEnvio()
        ).thenReturn(
                true
        );

        ServicioEnvioVerifactu service =
                new ServicioEnvioVerifactu(
                        estadoService,
                        provider,
                        true
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        service::comprobarDisponible
                );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                error.getStatusCode()
        );

        verifyNoInteractions(
                estadoService
        );
    }

    @Test
    void permiteContinuarSiEnvioYProveedorEstanOperativos() {

        EstadoEnvioVerifactuService estadoService =
                mock(
                        EstadoEnvioVerifactuService.class
                );

        VerifactuProvider provider =
                mock(
                        VerifactuProvider.class
                );

        when(
                provider.bloqueaEnvio()
        ).thenReturn(
                false
        );

        ServicioEnvioVerifactu service =
                new ServicioEnvioVerifactu(
                        estadoService,
                        provider,
                        true
                );

        assertDoesNotThrow(
                service::comprobarDisponible
        );

        verifyNoInteractions(
                estadoService
        );
    }
}