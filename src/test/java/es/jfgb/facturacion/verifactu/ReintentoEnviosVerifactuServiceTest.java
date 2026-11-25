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
    void pendienteAltaSeEnviaSinIncidencia() {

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
                        )
                )
        );

        when(
                repository
                        .existsByIdAndEmpresa_IdAndEstadoEnvio(
                                10L,
                                1L,
                                EstadoEnvioRegistro.ERROR
                        )
        ).thenReturn(
                false
        );

        ReintentoEnviosVerifactuService service =
                crear(
                        repository,
                        envio
                );

        assertEquals(
                1,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).enviarAlta(
                1L,
                10L
        );

        verify(
                envio,
                never()
        ).reenviarAltaIncidencia(
                1L,
                10L
        );
    }

    @Test
    void pendienteAnulacionSeEnviaSinIncidencia() {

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
                                11L,
                                1L,
                                TipoRegistroFacturacion.ANULACION
                        )
                )
        );

        when(
                repository
                        .existsByIdAndEmpresa_IdAndEstadoEnvio(
                                11L,
                                1L,
                                EstadoEnvioRegistro.ERROR
                        )
        ).thenReturn(
                false
        );

        ReintentoEnviosVerifactuService service =
                crear(
                        repository,
                        envio
                );

        assertEquals(
                1,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).enviarAnulacion(
                1L,
                11L
        );

        verify(
                envio,
                never()
        ).reenviarAnulacionIncidencia(
                1L,
                11L
        );
    }

    @Test
    void errorAltaSeReenviaComoIncidencia() {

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
                        )
                )
        );

        when(
                repository
                        .existsByIdAndEmpresa_IdAndEstadoEnvio(
                                20L,
                                2L,
                                EstadoEnvioRegistro.ERROR
                        )
        ).thenReturn(
                true
        );

        ReintentoEnviosVerifactuService service =
                crear(
                        repository,
                        envio
                );

        assertEquals(
                1,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).reenviarAltaIncidencia(
                2L,
                20L
        );

        verify(
                envio,
                never()
        ).enviarAlta(
                2L,
                20L
        );
    }

    @Test
    void errorAnulacionSeReenviaComoIncidencia() {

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
                                21L,
                                2L,
                                TipoRegistroFacturacion.ANULACION
                        )
                )
        );

        when(
                repository
                        .existsByIdAndEmpresa_IdAndEstadoEnvio(
                                21L,
                                2L,
                                EstadoEnvioRegistro.ERROR
                        )
        ).thenReturn(
                true
        );

        ReintentoEnviosVerifactuService service =
                crear(
                        repository,
                        envio
                );

        assertEquals(
                1,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).reenviarAnulacionIncidencia(
                2L,
                21L
        );

        verify(
                envio,
                never()
        ).enviarAnulacion(
                2L,
                21L
        );
    }

    @Test
    void falloDetieneLoteYConservaOrden() {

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
                                30L,
                                3L,
                                TipoRegistroFacturacion.ALTA
                        ),
                        new CandidatoReintentoVerifactu(
                                31L,
                                3L,
                                TipoRegistroFacturacion.ALTA
                        )
                )
        );

        when(
                repository
                        .existsByIdAndEmpresa_IdAndEstadoEnvio(
                                30L,
                                3L,
                                EstadoEnvioRegistro.ERROR
                        )
        ).thenReturn(
                false
        );

        doThrow(
                new RuntimeException(
                        "fallo simulado"
                )
        ).when(
                envio
        ).enviarAlta(
                3L,
                30L
        );

        ReintentoEnviosVerifactuService service =
                crear(
                        repository,
                        envio
                );

        assertEquals(
                1,
                service.reintentarPendientes()
        );

        verify(
                envio
        ).enviarAlta(
                3L,
                30L
        );

        verify(
                envio,
                never()
        ).enviarAlta(
                3L,
                31L
        );

        verify(
                repository,
                never()
        ).existsByIdAndEmpresa_IdAndEstadoEnvio(
                31L,
                3L,
                EstadoEnvioRegistro.ERROR
        );
    }

    private ReintentoEnviosVerifactuService crear(
            RegistroFacturacionRepository repository,
            ServicioEnvioVerifactu envio) {

        return new ReintentoEnviosVerifactuService(
                repository,
                envio,
                true,
                60,
                60
        );
    }
}