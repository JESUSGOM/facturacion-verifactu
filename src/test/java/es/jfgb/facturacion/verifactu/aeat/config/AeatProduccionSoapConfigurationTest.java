package es.jfgb.facturacion.verifactu.aeat.config;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfPortTypeVerifactu;
import es.jfgb.facturacion.verifactu.aeat.security.AeatEndpointProduccionValidator;
import es.jfgb.facturacion.verifactu.aeat.security.AeatSoapTlsConfigurer;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapProduccionGateway;
import jakarta.xml.ws.BindingProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AeatProduccionSoapConfigurationTest {

    private AeatProduccionSoapConfiguration configuration;

    @BeforeEach
    void setUp() {

        configuration =
                new AeatProduccionSoapConfiguration();
    }

    @Test
    void puertoSoapApuntaExactamenteAProduccion() {

        AeatSoapTlsConfigurer tlsConfigurer =
                mock(
                        AeatSoapTlsConfigurer.class
                );

        SfPortTypeVerifactu port =
                configuration
                        .aeatVerifactuProduccionPort(
                                tlsConfigurer
                        );

        BindingProvider bindingProvider =
                (BindingProvider) port;

        Object endpoint =
                bindingProvider
                        .getRequestContext()
                        .get(
                                BindingProvider
                                        .ENDPOINT_ADDRESS_PROPERTY
                        );

        assertEquals(
                AeatEndpointProduccionValidator
                        .ENDPOINT_PRODUCCION,
                endpoint
        );
    }

    @Test
    void configuraTlsEnPuertoSoapProduccion() {

        AeatSoapTlsConfigurer tlsConfigurer =
                mock(
                        AeatSoapTlsConfigurer.class
                );

        SfPortTypeVerifactu port =
                configuration
                        .aeatVerifactuProduccionPort(
                                tlsConfigurer
                        );

        verify(
                tlsConfigurer
        ).configurar(
                port
        );
    }

    @Test
    void creaGatewayDeProduccion() {

        AeatSoapTlsConfigurer tlsConfigurer =
                mock(
                        AeatSoapTlsConfigurer.class
                );

        SfPortTypeVerifactu port =
                configuration
                        .aeatVerifactuProduccionPort(
                                tlsConfigurer
                        );

        AeatSoapGateway gateway =
                configuration
                        .aeatSoapGatewayProduccion(
                                port
                        );

        assertInstanceOf(
                AeatSoapProduccionGateway.class,
                gateway
        );
    }

    @Test
    void configuracionSoloSeActivaEnAeatProd() {

        Profile profile =
                AeatProduccionSoapConfiguration.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertTrue(
                Arrays.asList(
                        profile.value()
                ).contains(
                        "aeat-prod & !aeat-pre & !dev"
                )
        );
    }
}