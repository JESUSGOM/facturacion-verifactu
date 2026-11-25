package es.jfgb.facturacion.verifactu;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReintentoEnviosVerifactuServiceTest {

    @Test
    void envioBloqueadoNoConsultaNiReintenta() {

        RegistroFacturacionRepository repository =
                mock(
                        RegistroFacturacionRepository.class
                );

        ServicioEnvioVerifactu envio =
                mock(
                        ServicioEnvioVerifactu.class
                );

        ReintentoEnviosVerifactuService service =
                new ReintentoEnviosVerifactuService(
                        repository,
                        envio,
                        false,
                        60,
                        60
                );

        assertEquals(
                0,
                service.reintentarPendientes()
        );

        verify(
                repository,
                never()
        ).findCandidatosReintento(
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void reintentaAltaYAnulacionEnOrden() {

        RegistroFacturacionRepository repository =
                mock(
                        RegistroFacturacionRepository.class
                );

        ServicioEnvioVerifactu envio =
                mock(
                        ServicioEnvioVerifactu.class
                );

        when(
                repository.findCandidatosReintento(
                        eq(EstadoEnvioRegistro.PENDIENTE),
                        eq(EstadoEnvioRegistro.ERROR),
                        any(Instant.class),
                        any(Instant.class)
                )
        ).thenReturn(
                List.of(
                        new CandidatoReintentoVerifactu(
                                10L,
                                1L,
                                TipoRegistroFacturacion.ALTA
                        ),
                        new CandidatoReintentoVerifactu(
                                11L,
                                1L,
                                TipoRegistroFacturacion.ANULACION
                        )
                )
        );

        ReintentoEnviosVerifactuService service =
                new ReintentoEnviosVerifactuService(
                        repository,
                        envio,
                        true,
                        60,
                        60
                );

        assertEquals(
                2,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).enviarAlta(
                1L,
                10L
        );

        verify(
                envio
        ).enviarAnulacion(
                1L,
                11L
        );
    }

    @Test
    void falloDeUnRegistroNoImpideProcesarElSiguiente() {

        RegistroFacturacionRepository repository =
                mock(
                        RegistroFacturacionRepository.class
                );

        ServicioEnvioVerifactu envio =
                mock(
                        ServicioEnvioVerifactu.class
                );

        when(
                repository.findCandidatosReintento(
                        eq(EstadoEnvioRegistro.PENDIENTE),
                        eq(EstadoEnvioRegistro.ERROR),
                        any(Instant.class),
                        any(Instant.class)
                )
        ).thenReturn(
                List.of(
                        new CandidatoReintentoVerifactu(
                                20L,
                                2L,
                                TipoRegistroFacturacion.ALTA
                        ),
                        new CandidatoReintentoVerifactu(
                                21L,
                                2L,
                                TipoRegistroFacturacion.ALTA
                        )
                )
        );

        doThrow(
                new RuntimeException(
                        "fallo simulado"
                )
        ).when(
                envio
        ).enviarAlta(
                2L,
                20L
        );

        ReintentoEnviosVerifactuService service =
                new ReintentoEnviosVerifactuService(
                        repository,
                        envio,
                        true,
                        60,
                        60
                );

        assertEquals(
                2,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).enviarAlta(
                2L,
                20L
        );

        verify(
                envio
        ).enviarAlta(
                2L,
                21L
        );
    }
}