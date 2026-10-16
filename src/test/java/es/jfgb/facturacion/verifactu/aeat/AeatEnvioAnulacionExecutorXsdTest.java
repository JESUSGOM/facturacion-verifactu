package es.jfgb.facturacion.verifactu.aeat;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.CabeceraType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.RegistroFacturacionAnulacionType;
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

class AeatEnvioAnulacionExecutorXsdTest {

    private AeatSolicitudAnulacionXmlBuilder
            solicitudAnulacionXmlBuilder;

    private AeatSoapGateway
            soapGateway;

    private AeatXmlSchemaValidator
            xmlSchemaValidator;

    private AeatEnvioAnulacionExecutor
            executor;

    @BeforeEach
    void setUp() {

        solicitudAnulacionXmlBuilder =
                mock(
                        AeatSolicitudAnulacionXmlBuilder.class
                );

        soapGateway =
                mock(
                        AeatSoapGateway.class
                );

        xmlSchemaValidator =
                mock(
                        AeatXmlSchemaValidator.class
                );

        executor =
                new AeatEnvioAnulacionExecutor(
                        solicitudAnulacionXmlBuilder,
                        soapGateway,
                        mock(AeatRespuestaAltaXmlBuilder.class),
                        mock(AeatRespuestaAltaValidator.class),
                        mock(AeatResultadoEnvioMapper.class),
                        xmlSchemaValidator
                );
    }

    @Test
    void xmlAnulacionInvalidoNoLlegaAlGateway() {

        RegistroFacturacion registro =
                new RegistroFacturacion();

        CabeceraType cabecera =
                new CabeceraType();

        RegistroFacturaType registroFactura =
                crearRegistroAnulacion();

        prepararPeticion(
                registro,
                cabecera,
                registroFactura,
                "<anulacion-invalida/>"
        );

        doThrow(
                new IllegalStateException(
                        "XML no valido contra XSD"
                )
        ).when(
                xmlSchemaValidator
        ).validar(
                "<anulacion-invalida/>"
        );

        assertThrows(
                IllegalStateException.class,
                () ->
                        executor.enviar(
                                registro
                        )
        );

        verify(
                xmlSchemaValidator
        ).validar(
                "<anulacion-invalida/>"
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
    void validaXmlAnulacionAntesDeInvocarGateway() {

        RegistroFacturacion registro =
                new RegistroFacturacion();

        CabeceraType cabecera =
                new CabeceraType();

        RegistroFacturaType registroFactura =
                crearRegistroAnulacion();

        prepararPeticion(
                registro,
                cabecera,
                registroFactura,
                "<anulacion/>"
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
                () ->
                        executor.enviar(
                                registro
                        )
        );

        InOrder orden =
                inOrder(
                        xmlSchemaValidator,
                        soapGateway
                );

        orden.verify(
                xmlSchemaValidator
        ).validar(
                "<anulacion/>"
        );

        orden.verify(
                soapGateway
        ).enviarAlta(
                cabecera,
                registroFactura
        );
    }

    private RegistroFacturaType crearRegistroAnulacion() {

        RegistroFacturaType registroFactura =
                new RegistroFacturaType();

        registroFactura.setRegistroAnulacion(
                new RegistroFacturacionAnulacionType()
        );

        return registroFactura;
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
                solicitudAnulacionXmlBuilder.construir(
                        registro
                )
        ).thenReturn(
                peticion
        );

        when(
                solicitudAnulacionXmlBuilder.generarXml(
                        registro
                )
        ).thenReturn(
                xml
        );
    }
}
