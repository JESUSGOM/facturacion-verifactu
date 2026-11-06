package es.jfgb.facturacion.verifactu.aeat.soap;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.consultalr.ConsultaFactuSistemaFacturacionType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.respuestaconsultalr.RespuestaConsultaFactuSistemaFacturacionType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfPortTypeVerifactu;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfVerifactu;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.CabeceraType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegFactuSistemaFacturacion;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegistroFacturaType;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AeatSoapProduccionGatewayTest {

    @Test
    void constructorPublicoAceptaPuertoRealDeProduccion() {

        SfPortTypeVerifactu port =
                new SfVerifactu()
                        .getSistemaVerifactu();

        assertDoesNotThrow(
                () -> new AeatSoapProduccionGateway(
                        port
                )
        );
    }

    @Test
    void constructorPublicoRechazaPuertoDePreproduccion() {

        SfPortTypeVerifactu port =
                new SfVerifactu()
                        .getSistemaVerifactuPruebas();

        assertThrows(
                IllegalStateException.class,
                () -> new AeatSoapProduccionGateway(
                        port
                )
        );
    }

    @Test
    void validaDestinoEnConstruccionYAntesDelAlta() {

        SfPortTypeVerifactu port =
                mock(
                        SfPortTypeVerifactu.class
                );

        AtomicInteger validaciones =
                new AtomicInteger();

        when(
                port.regFactuSistemaFacturacion(
                        any(
                                RegFactuSistemaFacturacion.class
                        )
                )
        ).thenReturn(
                null
        );

        AeatSoapProduccionGateway gateway =
                new AeatSoapProduccionGateway(
                        port,
                        validaciones::incrementAndGet
                );

        assertEquals(
                1,
                validaciones.get()
        );

        gateway.enviarAlta(
                new CabeceraType(),
                new RegistroFacturaType()
        );

        assertEquals(
                2,
                validaciones.get()
        );

        verify(
                port
        ).regFactuSistemaFacturacion(
                any(
                        RegFactuSistemaFacturacion.class
                )
        );
    }

    @Test
    void validaDestinoAntesDeConsultar() {

        SfPortTypeVerifactu port =
                mock(
                        SfPortTypeVerifactu.class
                );

        AtomicInteger validaciones =
                new AtomicInteger();

        ConsultaFactuSistemaFacturacionType consulta =
                new ConsultaFactuSistemaFacturacionType();

        RespuestaConsultaFactuSistemaFacturacionType respuesta =
                new RespuestaConsultaFactuSistemaFacturacionType();

        when(
                port.consultaFactuSistemaFacturacion(
                        consulta
                )
        ).thenReturn(
                respuesta
        );

        AeatSoapProduccionGateway gateway =
                new AeatSoapProduccionGateway(
                        port,
                        validaciones::incrementAndGet
                );

        RespuestaConsultaFactuSistemaFacturacionType resultado =
                gateway.consultar(
                        consulta
                );

        assertSame(
                respuesta,
                resultado
        );

        assertEquals(
                2,
                validaciones.get()
        );
    }

    @Test
    void rechazaPuertoNulo() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new AeatSoapProduccionGateway(
                        null
                )
        );
    }
}