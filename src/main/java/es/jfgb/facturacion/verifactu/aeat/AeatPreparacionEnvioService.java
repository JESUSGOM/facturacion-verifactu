package es.jfgb.facturacion.verifactu.aeat;

import org.springframework.stereotype.Service;

/**
 * Prepara localmente un registro VERI*FACTU para comprobar
 * exactamente el XML que se obtendria antes del transporte.
 *
 * Este servicio:
 *
 * - genera el XML a partir del registro persistido;
 * - valida el XML contra los XSD locales de AEAT;
 * - no modifica el estado del registro;
 * - no incrementa intentos;
 * - no realiza ninguna conexion con AEAT.
 */
@Service
public class AeatPreparacionEnvioService {

    private final AeatVistaPreviaService
            vistaPreviaService;

    private final AeatXmlSchemaValidator
            xmlSchemaValidator;

    public AeatPreparacionEnvioService(
            AeatVistaPreviaService vistaPreviaService,
            AeatXmlSchemaValidator xmlSchemaValidator) {

        this.vistaPreviaService =
                vistaPreviaService;

        this.xmlSchemaValidator =
                xmlSchemaValidator;
    }

    public String prepararXml(
            Long empresaId,
            Long registroId) {

        String xml =
                vistaPreviaService.generarXml(
                        empresaId,
                        registroId
                );

        /*
         * Ultimo paso exclusivamente local.
         *
         * Si el XML no cumple los esquemas oficiales
         * empaquetados en la aplicacion, la operacion
         * termina aqui.
         */
        xmlSchemaValidator.validar(
                xml
        );

        return xml;
    }
}