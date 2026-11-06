package es.jfgb.facturacion.verifactu.aeat;

import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;

/**
 * Provider AEAT VERI*FACTU específico del entorno de producción.
 *
 * Reutiliza la lógica funcional común ya validada en
 * AeatVerifactuProvider, pero mantiene una identidad inequívoca
 * distinta del provider de preproducción.
 */
public final class AeatVerifactuProduccionProvider
        extends AeatVerifactuProvider {

    public AeatVerifactuProduccionProvider(
            AeatSolicitudAltaXmlBuilder solicitudAltaXmlBuilder,
            AeatSoapGateway soapGateway,
            AeatRespuestaAltaXmlBuilder respuestaAltaXmlBuilder,
            AeatRespuestaAltaValidator respuestaAltaValidator,
            AeatResultadoEnvioMapper resultadoEnvioMapper,
            AeatXmlSchemaValidator xmlSchemaValidator,
            AeatEnvioAnulacionExecutor envioAnulacionExecutor) {

        super(
                solicitudAltaXmlBuilder,
                soapGateway,
                respuestaAltaXmlBuilder,
                respuestaAltaValidator,
                resultadoEnvioMapper,
                xmlSchemaValidator,
                envioAnulacionExecutor
        );
    }

    @Override
    public String getNombre() {

        return "AEAT-VERIFACTU-PRODUCCION";
    }
}