package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.factura.Factura;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubsanacionVerifactuServiceTest {

    @Test
    void creaSubsanacionManteniendoOriginal() {

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        RegistroFacturacionRepository registroRepository =
                mock(RegistroFacturacionRepository.class);

        HuellaVerifactuService huellaService =
                mock(HuellaVerifactuService.class);

        Empresa empresa =
                new Empresa();

        Factura factura =
                mock(Factura.class);

        RegistroFacturacion origen =
                crearOrigen(
                        factura
                );

        RegistroFacturacion anterior =
                new RegistroFacturacion();

        anterior.setHuella(
                "HUELLA-ANTERIOR"
        );

        when(
                empresaRepository.findConBloqueo(
                        1L
                )
        ).thenReturn(
                Optional.of(
                        empresa
                )
        );

        when(
                registroRepository.findConBloqueo(
                        1L,
                        10L
                )
        ).thenReturn(
                Optional.of(
                        origen
                )
        );

        when(
                registroRepository
                        .existsByOrigenSubsanacion_Id(
                                10L
                        )
        ).thenReturn(
                false
        );

        when(
                registroRepository
                        .findTopByEmpresa_IdOrderByIdDesc(
                                1L
                        )
        ).thenReturn(
                Optional.of(
                        anterior
                )
        );

        when(
                huellaService.calcularAlta(
                        eq("B12345678"),
                        eq("A-100"),
                        eq(LocalDate.of(2026, 11, 26)),
                        eq("F1"),
                        eq(new BigDecimal("21.00")),
                        eq(new BigDecimal("121.00")),
                        eq("HUELLA-ANTERIOR"),
                        any(OffsetDateTime.class)
                )
        ).thenReturn(
                "NUEVA-HUELLA"
        );

        when(
                huellaService.formatearFechaHora(
                        any(OffsetDateTime.class)
                )
        ).thenReturn(
                "2026-11-26T10:00:00Z"
        );

        when(
                registroRepository.saveAndFlush(
                        any(RegistroFacturacion.class)
                )
        ).thenAnswer(
                llamada ->
                        llamada.getArgument(0)
        );

        SubsanacionVerifactuService service =
                new SubsanacionVerifactuService(
                        empresaRepository,
                        registroRepository,
                        huellaService
                );

        RegistroFacturacion resultado =
                service.crear(
                        1L,
                        10L
                );

        assertEquals(
                TipoRegistroFacturacion.ALTA,
                resultado.getTipoRegistro()
        );

        assertEquals(
                "S",
                resultado.getSubsanacion()
        );

        assertEquals(
                "X",
                resultado.getRechazoPrevio()
        );

        assertSame(
                origen,
                resultado.getOrigenSubsanacion()
        );

        assertSame(
                anterior,
                resultado.getRegistroAnterior()
        );

        assertEquals(
                "HUELLA-ANTERIOR",
                resultado.getHuellaAnterior()
        );

        assertEquals(
                "NUEVA-HUELLA",
                resultado.getHuella()
        );

        assertEquals(
                EstadoEnvioRegistro.PENDIENTE,
                resultado.getEstadoEnvio()
        );

        assertSame(
                factura,
                resultado.getFactura()
        );

        assertEquals(
                1,
                resultado.getDesgloses().size()
        );

        assertEquals(
                EstadoEnvioRegistro.RECHAZADO,
                origen.getEstadoEnvio()
        );
    }

    @Test
    void rechazaRegistroNoRechazado() {

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        RegistroFacturacionRepository registroRepository =
                mock(RegistroFacturacionRepository.class);

        HuellaVerifactuService huellaService =
                mock(HuellaVerifactuService.class);

        when(
                empresaRepository.findConBloqueo(
                        1L
                )
        ).thenReturn(
                Optional.of(
                        new Empresa()
                )
        );

        RegistroFacturacion origen =
                crearOrigen(
                        mock(Factura.class)
                );

        origen.setEstadoEnvio(
                EstadoEnvioRegistro.ERROR
        );

        when(
                registroRepository.findConBloqueo(
                        1L,
                        10L
                )
        ).thenReturn(
                Optional.of(
                        origen
                )
        );

        SubsanacionVerifactuService service =
                new SubsanacionVerifactuService(
                        empresaRepository,
                        registroRepository,
                        huellaService
                );

        ResponseStatusException ex =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.crear(
                                        1L,
                                        10L
                                )
                );

        assertEquals(
                409,
                ex.getStatusCode().value()
        );

        verify(
                registroRepository,
                never()
        ).saveAndFlush(
                any(RegistroFacturacion.class)
        );
    }

    @Test
    void impideSegundaSubsanacion() {

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        RegistroFacturacionRepository registroRepository =
                mock(RegistroFacturacionRepository.class);

        HuellaVerifactuService huellaService =
                mock(HuellaVerifactuService.class);

        when(
                empresaRepository.findConBloqueo(
                        1L
                )
        ).thenReturn(
                Optional.of(
                        new Empresa()
                )
        );

        RegistroFacturacion origen =
                crearOrigen(
                        mock(Factura.class)
                );

        when(
                registroRepository.findConBloqueo(
                        1L,
                        10L
                )
        ).thenReturn(
                Optional.of(
                        origen
                )
        );

        when(
                registroRepository
                        .existsByOrigenSubsanacion_Id(
                                10L
                        )
        ).thenReturn(
                true
        );

        SubsanacionVerifactuService service =
                new SubsanacionVerifactuService(
                        empresaRepository,
                        registroRepository,
                        huellaService
                );

        assertThrows(
                ResponseStatusException.class,
                () ->
                        service.crear(
                                1L,
                                10L
                        )
        );

        verify(
                registroRepository,
                never()
        ).saveAndFlush(
                any(RegistroFacturacion.class)
        );
    }

    private RegistroFacturacion crearOrigen(
            Factura factura) {

        RegistroFacturacion origen =
                new RegistroFacturacion();

        origen.setFactura(
                factura
        );

        origen.setTipoRegistro(
                TipoRegistroFacturacion.ALTA
        );

        origen.setEstadoEnvio(
                EstadoEnvioRegistro.RECHAZADO
        );

        origen.setNifEmisor(
                "B12345678"
        );

        origen.setSerie(
                "A"
        );

        origen.setNumero(
                100L
        );

        origen.setNumSerieFactura(
                "A-100"
        );

        origen.setFechaExpedicion(
                LocalDate.of(
                        2026,
                        11,
                        26
                )
        );

        origen.setTipoFactura(
                "F1"
        );

        origen.setCuotaTotal(
                new BigDecimal("21.00")
        );

        origen.setImporteTotal(
                new BigDecimal("121.00")
        );

        origen.setIdVersionAeat(
                "1.0"
        );

        origen.setNombreRazonEmisor(
                "Empresa prueba"
        );

        origen.setDescripcionOperacion(
                "Servicio prueba"
        );

        origen.setTipoHuella(
                "01"
        );

        origen.setSistemaNombreRazon(
                "Gombeth"
        );

        origen.setSistemaNif(
                "B12345678"
        );

        origen.setSistemaNombre(
                "Gombeth Factura"
        );

        origen.setSistemaId(
                "01"
        );

        origen.setSistemaVersion(
                "1.0.0"
        );

        origen.setSistemaNumeroInstalacion(
                "INST"
        );

        origen.setSistemaSoloVerifactu(
                "S"
        );

        origen.setSistemaMultiOt(
                "N"
        );

        origen.setSistemaMultiplesOt(
                "N"
        );

        RegistroFacturacionDesglose desglose =
                new RegistroFacturacionDesglose();

        desglose.setOrden(
                (short) 1
        );

        desglose.setImpuesto(
                "01"
        );

        desglose.setClaveRegimen(
                "01"
        );

        desglose.setCalificacionOperacion(
                "S1"
        );

        desglose.setTipoImpositivo(
                new BigDecimal("21.00")
        );

        desglose.setBaseImponibleOImporteNoSujeto(
                new BigDecimal("100.00")
        );

        desglose.setCuotaRepercutida(
                new BigDecimal("21.00")
        );

        origen.addDesglose(
                desglose
        );

        return origen;
    }
}