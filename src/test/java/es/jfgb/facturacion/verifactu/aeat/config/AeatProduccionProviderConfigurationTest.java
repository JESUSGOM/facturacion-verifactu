package es.jfgb.facturacion.verifactu.aeat.config;

import es.jfgb.facturacion.verifactu.aeat.AeatEnvioAnulacionExecutor;
import es.jfgb.facturacion.verifactu.aeat.AeatRespuestaAltaValidator;
import es.jfgb.facturacion.verifactu.aeat.AeatRespuestaAltaXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatResultadoEnvioMapper;
import es.jfgb.facturacion.verifactu.aeat.AeatSolicitudAltaXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatSolicitudAnulacionXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatVerifactuProduccionProvider;
import es.jfgb.facturacion.verifactu.aeat.AeatXmlSchemaValidator;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;
import es.jfgb.facturacion.verifactu.provider.VerifactuProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;

class AeatProduccionProviderConfigurationTest {

    @Test
    void creaExecutorYProviderDeProduccion() {

        AeatProduccionSoapConfiguration configuration =
                new AeatProduccionSoapConfiguration();

        AeatSoapGateway gateway =
                mock(
                        AeatSoapGateway.class
                );

        AeatSolicitudAnulacionXmlBuilder anulacionBuilder =
                mock(
                        AeatSolicitudAnulacionXmlBuilder.class
                );

        AeatRespuestaAltaXmlBuilder respuestaBuilder =
                mock(
                        AeatRespuestaAltaXmlBuilder.class
                );

        AeatRespuestaAltaValidator respuestaValidator =
                mock(
                        AeatRespuestaAltaValidator.class
                );

        AeatResultadoEnvioMapper resultadoMapper =
                mock(
                        AeatResultadoEnvioMapper.class
                );

        AeatXmlSchemaValidator schemaValidator =
                mock(
                        AeatXmlSchemaValidator.class
                );

        AeatEnvioAnulacionExecutor executor =
                configuration
                        .aeatEnvioAnulacionExecutorProduccion(
                                anulacionBuilder,
                                gateway,
                                respuestaBuilder,
                                respuestaValidator,
                                resultadoMapper,
                                schemaValidator
                        );

        assertInstanceOf(
                AeatEnvioAnulacionExecutor.class,
                executor
        );

        VerifactuProvider provider =
                configuration
                        .aeatVerifactuProviderProduccion(
                                mock(
                                        AeatSolicitudAltaXmlBuilder.class
                                ),
                                gateway,
                                respuestaBuilder,
                                respuestaValidator,
                                resultadoMapper,
                                schemaValidator,
                                executor
                        );

        assertInstanceOf(
                AeatVerifactuProduccionProvider.class,
                provider
        );

        assertEquals(
                "AEAT-VERIFACTU-PRODUCCION",
                provider.getNombre()
        );
    }
}