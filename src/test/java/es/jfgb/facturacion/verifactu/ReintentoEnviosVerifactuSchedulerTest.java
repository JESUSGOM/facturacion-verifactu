package es.jfgb.facturacion.verifactu;

import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReintentoEnviosVerifactuSchedulerTest {

    @Test
    void ejecutaServicioDeReintentos() {

        ReintentoEnviosVerifactuService service =
                mock(
                        ReintentoEnviosVerifactuService.class
                );

        when(
                service.reintentarPendientes()
        ).thenReturn(
                2
        );

        ReintentoEnviosVerifactuScheduler scheduler =
                new ReintentoEnviosVerifactuScheduler(
                        service
                );

        scheduler.ejecutarReintentos();

        verify(
                service
        ).reintentarPendientes();
    }

    @Test
    void unaExcepcionNoSaleDelScheduler() {

        ReintentoEnviosVerifactuService service =
                mock(
                        ReintentoEnviosVerifactuService.class
                );

        when(
                service.reintentarPendientes()
        ).thenThrow(
                new RuntimeException(
                        "fallo simulado"
                )
        );

        ReintentoEnviosVerifactuScheduler scheduler =
                new ReintentoEnviosVerifactuScheduler(
                        service
                );

        scheduler.ejecutarReintentos();

        verify(
                service
        ).reintentarPendientes();
    }
}