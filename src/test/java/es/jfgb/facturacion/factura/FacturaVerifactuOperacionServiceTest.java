package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.verifactu.RegistroFacturacionResponse;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import es.jfgb.facturacion.verifactu.ServicioEnvioVerifactu;
import es.jfgb.facturacion.verifactu.TipoRegistroFacturacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class FacturaVerifactuOperacionServiceTest {

    private FacturaService facturaService;

    private RegistroFacturacionService registroFacturacionService;

    private ServicioEnvioVerifactu servicioEnvioVerifactu;

    private FacturaVerifactuOperacionService service;

    @BeforeEach
    void setUp() {

        facturaService =
                mock(
                        FacturaService.class
                );

        registroFacturacionService =
                mock(
                        RegistroFacturacionService.class
                );

        servicioEnvioVerifactu =
                mock(
                        ServicioEnvioVerifactu.class
                );

        service =
                new FacturaVerifactuOperacionService(
                        facturaService,
                        registroFacturacionService,
                        servicioEnvioVerifactu
                );
    }

    @Test
    void emitirCompruebaDisponibilidadAntesDeConfirmarYEnviar() {

        Long empresaId = 1L;
        Long facturaId = 20L;
        Long registroId = 30L;

        RegistroFacturacionResponse registro =
                mock(
                        RegistroFacturacionResponse.class
                );

        when(
                facturaService.emitir(
                        empresaId,
                        facturaId
                )
        ).thenReturn(
                null
        );

        when(
                registroFacturacionService
                        .obtenerPorFactura(
                                empresaId,
                                facturaId,
                                TipoRegistroFacturacion.ALTA
                        )
        ).thenReturn(
                registro
        );

        when(
                registro.id()
        ).thenReturn(
                registroId
        );

        FacturaResponse resultado =
                service.emitir(
                        empresaId,
                        facturaId
                );

        assertNull(
                resultado
        );

        InOrder orden =
                inOrder(
                        servicioEnvioVerifactu,
                        facturaService,
                        registroFacturacionService
                );

        orden.verify(
                servicioEnvioVerifactu
        ).comprobarDisponible();

        orden.verify(
                facturaService
        ).emitir(
                empresaId,
                facturaId
        );

        orden.verify(
                registroFacturacionService
        ).obtenerPorFactura(
                empresaId,
                facturaId,
                TipoRegistroFacturacion.ALTA
        );

        orden.verify(
                servicioEnvioVerifactu
        ).enviarAlta(
                empresaId,
                registroId
        );
    }

    @Test
    void emitirLocalmenteSiEnvioEstaDeshabilitadoPorConfiguracion() {

        Long empresaId =
                1L;

        Long facturaId =
                20L;

        FacturaResponse respuesta =
                mock(
                        FacturaResponse.class
                );

        ResponseStatusException envioDeshabilitado =
                new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "El envio VERI*FACTU esta deshabilitado "
                                + "por configuracion"
                );

        doThrow(
                envioDeshabilitado
        ).when(
                servicioEnvioVerifactu
        ).comprobarDisponible();

        when(
                facturaService.emitir(
                        empresaId,
                        facturaId
                )
        ).thenReturn(
                respuesta
        );

        FacturaResponse resultado =
                service.emitir(
                        empresaId,
                        facturaId
                );

        assertSame(
                respuesta,
                resultado
        );

        verify(
                servicioEnvioVerifactu
        ).comprobarDisponible();

        verify(
                facturaService
        ).emitir(
                empresaId,
                facturaId
        );

        verifyNoInteractions(
                registroFacturacionService
        );

        verifyNoMoreInteractions(
                servicioEnvioVerifactu
        );
    }

    @Test
    void emitirNoConfirmaFacturaSiVerifactuNoEstaDisponible() {

        ResponseStatusException error =
                new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "VERI*FACTU no disponible"
                );

        doThrow(
                error
        ).when(
                servicioEnvioVerifactu
        ).comprobarDisponible();

        ResponseStatusException recibida =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.emitir(
                                        1L,
                                        20L
                                )
                );

        assertSame(
                error,
                recibida
        );

        verify(
                servicioEnvioVerifactu
        ).comprobarDisponible();

        verifyNoMoreInteractions(
                servicioEnvioVerifactu
        );

        verifyNoInteractions(
                facturaService,
                registroFacturacionService
        );
    }

    @Test
    void anularCompruebaDisponibilidadYEnviaRegistroAnulacion() {

        Long empresaId = 1L;
        Long facturaId = 20L;
        Long registroId = 40L;

        AnulacionFacturaRequest request =
                mock(
                        AnulacionFacturaRequest.class
                );

        RegistroFacturacionResponse registro =
                mock(
                        RegistroFacturacionResponse.class
                );

        when(
                facturaService.anular(
                        empresaId,
                        facturaId,
                        request
                )
        ).thenReturn(
                null
        );

        when(
                registroFacturacionService
                        .obtenerPorFactura(
                                empresaId,
                                facturaId,
                                TipoRegistroFacturacion.ANULACION
                        )
        ).thenReturn(
                registro
        );

        when(
                registro.id()
        ).thenReturn(
                registroId
        );

        FacturaResponse resultado =
                service.anular(
                        empresaId,
                        facturaId,
                        request
                );

        assertNull(
                resultado
        );

        InOrder orden =
                inOrder(
                        servicioEnvioVerifactu,
                        facturaService,
                        registroFacturacionService
                );

        orden.verify(
                servicioEnvioVerifactu
        ).comprobarDisponible();

        orden.verify(
                facturaService
        ).anular(
                empresaId,
                facturaId,
                request
        );

        orden.verify(
                registroFacturacionService
        ).obtenerPorFactura(
                empresaId,
                facturaId,
                TipoRegistroFacturacion.ANULACION
        );

        orden.verify(
                servicioEnvioVerifactu
        ).enviarAnulacion(
                empresaId,
                registroId
        );
    }
}