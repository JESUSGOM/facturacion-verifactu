package es.jfgb.facturacion.verifactu.aeat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AeatPreparacionEnvioServiceTest {

    private AeatVistaPreviaService
            vistaPreviaService;

    private AeatXmlSchemaValidator
            xmlSchemaValidator;

    private AeatPreparacionEnvioService
            service;

    @BeforeEach
    void setUp() {

        vistaPreviaService =
                mock(
                        AeatVistaPreviaService.class
                );

        xmlSchemaValidator =
                mock(
                        AeatXmlSchemaValidator.class
                );

        service =
                new AeatPreparacionEnvioService(
                        vistaPreviaService,
                        xmlSchemaValidator
                );
    }

    @Test
    void generaValidaYDevuelveXml() {

        Long empresaId =
                1L;

        Long registroId =
                25L;

        String xml =
                "<xml-verifactu/>";

        when(
                vistaPreviaService.generarXml(
                        empresaId,
                        registroId
                )
        ).thenReturn(
                xml
        );

        String resultado =
                service.prepararXml(
                        empresaId,
                        registroId
                );

        assertEquals(
                xml,
                resultado
        );

        InOrder orden =
                inOrder(
                        vistaPreviaService,
                        xmlSchemaValidator
                );

        orden.verify(
                vistaPreviaService
        ).generarXml(
                empresaId,
                registroId
        );

        orden.verify(
                xmlSchemaValidator
        ).validar(
                xml
        );

        orden.verifyNoMoreInteractions();
    }

    @Test
    void xmlInvalidoDetieneLaPreparacion() {

        Long empresaId =
                1L;

        Long registroId =
                25L;

        String xml =
                "<xml-invalido/>";

        when(
                vistaPreviaService.generarXml(
                        empresaId,
                        registroId
                )
        ).thenReturn(
                xml
        );

        doThrow(
                new IllegalStateException(
                        "XML invalido"
                )
        ).when(
                xmlSchemaValidator
        ).validar(
                xml
        );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                service.prepararXml(
                                        empresaId,
                                        registroId
                                )
                );

        assertEquals(
                "XML invalido",
                exception.getMessage()
        );

        verify(
                xmlSchemaValidator
        ).validar(
                xml
        );
    }
}