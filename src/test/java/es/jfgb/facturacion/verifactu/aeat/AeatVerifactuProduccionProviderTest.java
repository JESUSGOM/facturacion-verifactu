package es.jfgb.facturacion.verifactu.aeat;

import es.jfgb.facturacion.verifactu.RegistroFacturacion;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;
import es.jfgb.facturacion.verifactu.provider.EstadoResultadoEnvioVerifactu;
import es.jfgb.facturacion.verifactu.provider.ResultadoEnvioVerifactu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AeatVerifactuProduccionProviderTest {

    @Test
    void identificaInequivocamenteElEntornoProduccion() {

        AeatVerifactuProduccionProvider provider =
                crearProvider(
                        mock(
                                AeatEnvioAnulacionExecutor.class
                        )
                );

        assertEquals(
                "AEAT-VERIFACTU-PRODUCCION",
                provider.getNombre()
        );
    }

    @Test
    void anulacionReutilizaExecutorAeatValidado() {

        AeatEnvioAnulacionExecutor executor =
                mock(
                        AeatEnvioAnulacionExecutor.class
                );

        RegistroFacturacion registro =
                mock(
                        RegistroFacturacion.class
                );

        ResultadoEnvioVerifactu esperado =
                new ResultadoEnvioVerifactu(
                        EstadoResultadoEnvioVerifactu.ACEPTADO,
                        "TEST",
                        "<peticion/>",
                        "<respuesta/>",
                        "Aceptado"
                );

        when(
                executor.enviar(
                        registro
                )
        ).thenReturn(
                esperado
        );

        AeatVerifactuProduccionProvider provider =
                crearProvider(
                        executor
                );

        ResultadoEnvioVerifactu resultado =
                provider.enviarAnulacion(
                        registro
                );

        assertSame(
                esperado,
                resultado
        );

        verify(
                executor
        ).enviar(
                registro
        );
    }

    private AeatVerifactuProduccionProvider crearProvider(
            AeatEnvioAnulacionExecutor executor) {

        return new AeatVerifactuProduccionProvider(
                mock(
                        AeatSolicitudAltaXmlBuilder.class
                ),
                mock(
                        AeatSoapGateway.class
                ),
                mock(
                        AeatRespuestaAltaXmlBuilder.class
                ),
                mock(
                        AeatRespuestaAltaValidator.class
                ),
                mock(
                        AeatResultadoEnvioMapper.class
                ),
                mock(
                        AeatXmlSchemaValidator.class
                ),
                executor
        );
    }
}