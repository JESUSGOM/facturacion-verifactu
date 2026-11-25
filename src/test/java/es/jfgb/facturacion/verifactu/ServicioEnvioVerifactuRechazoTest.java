package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.verifactu.provider.EnvioVerifactuRechazadoException;
import es.jfgb.facturacion.verifactu.provider.VerifactuProvider;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServicioEnvioVerifactuRechazoTest {

    @Test
    void rechazoExplicitoSeGuardaComoRechazadoNoComoIncierto() {

        EstadoEnvioVerifactuService estadoService =
                mock(
                        EstadoEnvioVerifactuService.class
                );

        VerifactuProvider provider =
                mock(
                        VerifactuProvider.class
                );

        RegistroFacturacion registro =
                new RegistroFacturacion();

        when(
                estadoService.iniciarEnvio(
                        1L,
                        10L
                )
        ).thenReturn(
                registro
        );

        when(
                provider.getNombre()
        ).thenReturn(
                "AEAT-VERIFACTU-PRUEBAS"
        );

        EnvioVerifactuRechazadoException rechazo =
                new EnvioVerifactuRechazadoException(
                        "AEAT rechazo la peticion: Codigo[4116]",
                        new IllegalStateException(
                                "SOAP Fault"
                        )
                );

        when(
                provider.enviarAlta(
                        any()
                )
        ).thenThrow(
                rechazo
        );

        ServicioEnvioVerifactu service =
                new ServicioEnvioVerifactu(
                        estadoService,
                        provider,
                        true
                );

        ResponseStatusException error =
                org.junit.jupiter.api.Assertions.assertThrows(
                        ResponseStatusException.class,
                        () -> service.enviarAlta(
                                1L,
                                10L
                        )
                );

        assertEquals(
                502,
                error.getStatusCode().value()
        );

        assertTrue(
                error.getReason().contains(
                        "4116"
                )
        );

        verify(
                estadoService
        ).registrarRechazo(
                eq(1L),
                eq(10L),
                eq("AEAT-VERIFACTU-PRUEBAS"),
                same(rechazo)
        );

        verify(
                estadoService,
                never()
        ).registrarIncierto(
                eq(1L),
                eq(10L),
                eq("AEAT-VERIFACTU-PRUEBAS"),
                any()
        );
    }
}