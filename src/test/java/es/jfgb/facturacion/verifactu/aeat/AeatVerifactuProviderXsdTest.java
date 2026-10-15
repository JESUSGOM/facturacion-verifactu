package es.jfgb.facturacion.verifactu.aeat;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.CabeceraType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegFactuSistemaFacturacion;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegistroFacturaType;
import es.jfgb.facturacion.verifactu.RegistroFacturacion;
import es.jfgb.facturacion.verifactu.aeat.soap.AeatSoapGateway;
import es.jfgb.facturacion.verifactu.provider.EnvioVerifactuInciertoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AeatVerifactuProviderXsdTest {

    private AeatSolicitudAltaXmlBuilder solicitudAltaXmlBuilder;
    private AeatSoapGateway soapGateway;
    private AeatXmlSchemaValidator xmlSchemaValidator;
    private AeatVerifactuProvider provider;

    @BeforeEach
    void setUp() {

        solicitudAltaXmlBuilder =
                mock(AeatSolicitudAltaXmlBuilder.class);

        soapGateway =
                mock(AeatSoapGateway.class);

        xmlSchemaValidator =
                mock(AeatXmlSchemaValidator.class);

        provider =
                new AeatVerifactuProvider(
                        solicitudAltaXmlBuilder,
                        soapGateway,
                        mock(AeatRespuestaAltaXmlBuilder.class),
                        mock(AeatRespuestaAltaValidator.class),
                        mock(AeatResultadoEnvioMapper.class),
                        xmlSchemaValidator
                );
    }

    @Test
    void xmlInvalidoNoLlegaAlGateway() {

        RegistroFacturacion registro =
                new RegistroFacturacion();

        CabeceraType cabecera =
                new CabeceraType();

        RegistroFacturaType registroFactura =
                new RegistroFacturaType();

        prepararPeticion(
                registro,
                cabecera,
                registroFactura,
                "<peticion-invalida/>"
        );

        doThrow(
                new IllegalStateException(
                        "XML no valido contra XSD"
                )
        ).when(
                xmlSchemaValidator
        ).validar(
                "<peticion-invalida/>"
        );

        assertThrows(
                IllegalStateException.class,
                () -> provider.enviarAlta(registro)
        );

        verify(
                xmlSchemaValidator
        ).validar(
                "<peticion-invalida/>"
        );

        verify(
                soapGateway,
                never()
        ).enviarAlta(
                any(),
                any()
        );
    }

    @Test
    void validaXmlAntesDeInvocarElGateway() {

        RegistroFacturacion registro =
                new RegistroFacturacion();

        CabeceraType cabecera =
                new CabeceraType();

        RegistroFacturaType registroFactura =
                new RegistroFacturaType();

        prepararPeticion(
                registro,
                cabecera,
                registroFactura,
                "<peticion/>"
        );

        when(
                soapGateway.enviarAlta(
                        cabecera,
                        registroFactura
                )
        ).thenThrow(
                new IllegalStateException(
                        "SOAP simulado"
                )
        );

        assertThrows(
                EnvioVerifactuInciertoException.class,
                () -> provider.enviarAlta(registro)
        );

        InOrder orden =
                inOrder(
                        xmlSchemaValidator,
                        soapGateway
                );

        orden.verify(
                xmlSchemaValidator
        ).validar(
                "<peticion/>"
        );

        orden.verify(
                soapGateway
        ).enviarAlta(
                cabecera,
                registroFactura
        );
    }

    private void prepararPeticion(
            RegistroFacturacion registro,
            CabeceraType cabecera,
            RegistroFacturaType registroFactura,
            String xml) {

        RegFactuSistemaFacturacion peticion =
                new RegFactuSistemaFacturacion();

        peticion.setCabecera(
                cabecera
        );

        peticion
                .getRegistroFactura()
                .add(
                        registroFactura
                );

        when(
                solicitudAltaXmlBuilder.construir(
                        registro
                )
        ).thenReturn(
                peticion
        );

        when(
                solicitudAltaXmlBuilder.generarXml(
                        registro
                )
        ).thenReturn(
                xml
        );
    }
}
