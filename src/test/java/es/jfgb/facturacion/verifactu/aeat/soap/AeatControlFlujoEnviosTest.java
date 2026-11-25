package es.jfgb.facturacion.verifactu.aeat.soap;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.respuestasuministro.RespuestaRegFactuSistemaFacturacionType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfPortTypeVerifactu;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.CabeceraType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegFactuSistemaFacturacion;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegistroFacturaType;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AeatControlFlujoEnviosTest {

    @Test
    void primerEnvioNoEspera() {

        AtomicLong reloj =
                new AtomicLong(
                        1_000L
                );

        List<Long> esperas =
                new ArrayList<>();

        AeatControlFlujoEnvios control =
                new AeatControlFlujoEnvios(
                        reloj::get,
                        milisegundos -> {
                            esperas.add(
                                    milisegundos
                            );

                            reloj.addAndGet(
                                    milisegundos
                            );
                        }
                );

        control.antesDeEnviar();

        control.finalizarConRespuesta(
                "60"
        );

        assertEquals(
                List.of(),
                esperas
        );
    }

    @Test
    void siguienteEnvioRespetaTiempoDevueltoPorAeat() {

        AtomicLong reloj =
                new AtomicLong(
                        0L
                );

        List<Long> esperas =
                new ArrayList<>();

        AeatControlFlujoEnvios control =
                new AeatControlFlujoEnvios(
                        reloj::get,
                        milisegundos -> {
                            esperas.add(
                                    milisegundos
                            );

                            reloj.addAndGet(
                                    milisegundos
                            );
                        }
                );

        control.antesDeEnviar();

        control.finalizarConRespuesta(
                "15"
        );

        reloj.set(
                5_000L
        );

        control.antesDeEnviar();

        control.finalizarConRespuesta(
                "20"
        );

        assertEquals(
                List.of(
                        10_000L
                ),
                esperas
        );
    }

    @Test
    void sinRespuestaConservaElUltimoTiempoConocido() {

        AtomicLong reloj =
                new AtomicLong(
                        0L
                );

        List<Long> esperas =
                new ArrayList<>();

        AeatControlFlujoEnvios control =
                new AeatControlFlujoEnvios(
                        reloj::get,
                        milisegundos -> {
                            esperas.add(
                                    milisegundos
                            );

                            reloj.addAndGet(
                                    milisegundos
                            );
                        }
                );

        control.antesDeEnviar();

        control.finalizarSinRespuesta();

        reloj.set(
                10_000L
        );

        control.antesDeEnviar();

        control.finalizarConRespuesta(
                "60"
        );

        assertEquals(
                List.of(
                        50_000L
                ),
                esperas
        );
    }

    @Test
    void rechazaTiempoEsperaInvalidoYLiberarTurno() {

        AtomicLong reloj =
                new AtomicLong(
                        0L
                );

        AeatControlFlujoEnvios control =
                new AeatControlFlujoEnvios(
                        reloj::get,
                        reloj::addAndGet
                );

        control.antesDeEnviar();

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        control.finalizarConRespuesta(
                                "NO-NUMERICO"
                        )
        );

        /*
         * Si el turno no se hubiera liberado,
         * esta segunda reserva bloquearia el test.
         */
        reloj.set(
                60_000L
        );

        control.antesDeEnviar();

        control.finalizarConRespuesta(
                "60"
        );
    }

    @Test
    void gatewayPreAplicaControlAntesYDespuesDelSoap() {

        SfPortTypeVerifactu port =
                mock(
                        SfPortTypeVerifactu.class
                );

        AeatControlFlujoEnvios control =
                mock(
                        AeatControlFlujoEnvios.class
                );

        RespuestaRegFactuSistemaFacturacionType respuesta =
                new RespuestaRegFactuSistemaFacturacionType();

        respuesta.setTiempoEsperaEnvio(
                "17"
        );

        when(
                port.regFactuSistemaFacturacion(
                        any(
                                RegFactuSistemaFacturacion.class
                        )
                )
        ).thenReturn(
                respuesta
        );

        AeatSoapPruebasGateway gateway =
                new AeatSoapPruebasGateway(
                        port,
                        () -> {},
                        control
                );

        gateway.enviarAlta(
                new CabeceraType(),
                new RegistroFacturaType()
        );

        InOrder orden =
                inOrder(
                        control,
                        port
                );

        orden.verify(
                control
        ).antesDeEnviar();

        orden.verify(
                port
        ).regFactuSistemaFacturacion(
                any(
                        RegFactuSistemaFacturacion.class
                )
        );

        orden.verify(
                control
        ).finalizarConRespuesta(
                "17"
        );
    }

    @Test
    void gatewayProdAplicaControlAntesYDespuesDelSoap() {

        SfPortTypeVerifactu port =
                mock(
                        SfPortTypeVerifactu.class
                );

        AeatControlFlujoEnvios control =
                mock(
                        AeatControlFlujoEnvios.class
                );

        RespuestaRegFactuSistemaFacturacionType respuesta =
                new RespuestaRegFactuSistemaFacturacionType();

        respuesta.setTiempoEsperaEnvio(
                "23"
        );

        when(
                port.regFactuSistemaFacturacion(
                        any(
                                RegFactuSistemaFacturacion.class
                        )
                )
        ).thenReturn(
                respuesta
        );

        AeatSoapProduccionGateway gateway =
                new AeatSoapProduccionGateway(
                        port,
                        () -> {},
                        control
                );

        gateway.enviarAlta(
                new CabeceraType(),
                new RegistroFacturaType()
        );

        verify(
                control
        ).antesDeEnviar();

        verify(
                control
        ).finalizarConRespuesta(
                "23"
        );
    }
}