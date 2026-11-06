package es.jfgb.facturacion.verifactu.aeat.config;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfPortTypeVerifactu;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfVerifactu;
import es.jfgb.facturacion.verifactu.aeat.security.AeatEndpointProduccionValidator;
import es.jfgb.facturacion.verifactu.aeat.security.AeatSoapTimeoutConfigurer;
import es.jfgb.facturacion.verifactu.aeat.security.AeatSoapTlsConfigurer;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapProduccionGateway;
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

        /*
         * Seleccion explicita del certificado cliente
         * configurado en Windows-MY.
         *
         * Esta operacion configura el puerto. No realiza
         * ninguna conexion con AEAT.
         */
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
}