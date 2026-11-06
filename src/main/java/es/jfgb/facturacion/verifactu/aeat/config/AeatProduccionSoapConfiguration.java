package es.jfgb.facturacion.verifactu.aeat.config;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfPortTypeVerifactu;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfVerifactu;
import es.jfgb.facturacion.verifactu.aeat.AeatEnvioAnulacionExecutor;
import es.jfgb.facturacion.verifactu.aeat.AeatRespuestaAltaValidator;
import es.jfgb.facturacion.verifactu.aeat.AeatRespuestaAltaXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatResultadoEnvioMapper;
import es.jfgb.facturacion.verifactu.aeat.AeatSolicitudAltaXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatSolicitudAnulacionXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatVerifactuProduccionProvider;
import es.jfgb.facturacion.verifactu.aeat.AeatXmlSchemaValidator;
import es.jfgb.facturacion.verifactu.aeat.security.AeatEndpointProduccionValidator;
import es.jfgb.facturacion.verifactu.aeat.security.AeatSoapTimeoutConfigurer;
import es.jfgb.facturacion.verifactu.aeat.security.AeatSoapTlsConfigurer;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapProduccionGateway;
import es.jfgb.facturacion.verifactu.provider.VerifactuProvider;
import jakarta.xml.ws.BindingProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("aeat-prod & !aeat-pre & !dev")
public class AeatProduccionSoapConfiguration {

    @Bean
    public SfPortTypeVerifactu aeatVerifactuProduccionPort(
            AeatSoapTlsConfigurer tlsConfigurer) {

        SfVerifactu servicio =
                new SfVerifactu();

        SfPortTypeVerifactu port =
                servicio.getSistemaVerifactu();

        BindingProvider bindingProvider =
                (BindingProvider) port;

        Object endpoint =
                bindingProvider
                        .getRequestContext()
                        .get(
                                BindingProvider
                                        .ENDPOINT_ADDRESS_PROPERTY
                        );

        AeatEndpointProduccionValidator.validar(
                endpoint instanceof String direccion
                        ? direccion
                        : null
        );

        tlsConfigurer.configurar(
                port
        );

        AeatSoapTimeoutConfigurer.configurar(
                port
        );

        return port;
    }

    @Bean
    public AeatSoapGateway aeatSoapGatewayProduccion(
            SfPortTypeVerifactu aeatVerifactuProduccionPort) {

        return new AeatSoapProduccionGateway(
                aeatVerifactuProduccionPort
        );
    }

    @Bean
    public AeatEnvioAnulacionExecutor
            aeatEnvioAnulacionExecutorProduccion(
                    AeatSolicitudAnulacionXmlBuilder
                            solicitudAnulacionXmlBuilder,
                    AeatSoapGateway aeatSoapGatewayProduccion,
                    AeatRespuestaAltaXmlBuilder
                            respuestaAltaXmlBuilder,
                    AeatRespuestaAltaValidator
                            respuestaAltaValidator,
                    AeatResultadoEnvioMapper
                            resultadoEnvioMapper,
                    AeatXmlSchemaValidator
                            xmlSchemaValidator) {

        return new AeatEnvioAnulacionExecutor(
                solicitudAnulacionXmlBuilder,
                aeatSoapGatewayProduccion,
                respuestaAltaXmlBuilder,
                respuestaAltaValidator,
                resultadoEnvioMapper,
                xmlSchemaValidator
        );
    }

    @Bean
    public VerifactuProvider aeatVerifactuProviderProduccion(
            AeatSolicitudAltaXmlBuilder solicitudAltaXmlBuilder,
            AeatSoapGateway aeatSoapGatewayProduccion,
            AeatRespuestaAltaXmlBuilder respuestaAltaXmlBuilder,
            AeatRespuestaAltaValidator respuestaAltaValidator,
            AeatResultadoEnvioMapper resultadoEnvioMapper,
            AeatXmlSchemaValidator xmlSchemaValidator,
            AeatEnvioAnulacionExecutor
                    aeatEnvioAnulacionExecutorProduccion) {

        return new AeatVerifactuProduccionProvider(
                solicitudAltaXmlBuilder,
                aeatSoapGatewayProduccion,
                respuestaAltaXmlBuilder,
                respuestaAltaValidator,
                resultadoEnvioMapper,
                xmlSchemaValidator,
                aeatEnvioAnulacionExecutorProduccion
        );
    }
}