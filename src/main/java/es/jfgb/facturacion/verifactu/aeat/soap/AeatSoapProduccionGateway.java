package es.jfgb.facturacion.verifactu.aeat.soap;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.consultalr.ConsultaFactuSistemaFacturacionType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.respuestaconsultalr.RespuestaConsultaFactuSistemaFacturacionType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.respuestasuministro.RespuestaRegFactuSistemaFacturacionType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.sistemafacturacion.SfPortTypeVerifactu;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.CabeceraType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegFactuSistemaFacturacion;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministrolr.RegistroFacturaType;
import es.jfgb.facturacion.verifactu.aeat.security.AeatEndpointProduccionValidator;
import jakarta.xml.ws.BindingProvider;

public class AeatSoapProduccionGateway
        implements AeatSoapGateway {

    private final SfPortTypeVerifactu port;
    private final Runnable validadorDestino;
    private final AeatControlFlujoEnvios controlFlujo;

    public AeatSoapProduccionGateway(
            SfPortTypeVerifactu port) {

        this(
                port,
                crearValidadorDestino(
                        port
                )
        );
    }

    /*
     * Constructor de apoyo exclusivamente para pruebas
     * unitarias. El constructor publico conserva siempre
     * la validacion real del endpoint de produccion.
     */
    AeatSoapProduccionGateway(
            SfPortTypeVerifactu port,
            Runnable validadorDestino) {

        this(
                port,
                validadorDestino,
                new AeatControlFlujoEnvios()
        );
    }

    AeatSoapProduccionGateway(
            SfPortTypeVerifactu port,
            Runnable validadorDestino,
            AeatControlFlujoEnvios controlFlujo) {

        if (port == null) {
            throw new IllegalArgumentException(
                    "El puerto SOAP de AEAT no puede ser nulo"
            );
        }

        if (validadorDestino == null) {
            throw new IllegalArgumentException(
                    "El validador del destino AEAT no puede ser nulo"
            );
        }

        if (controlFlujo == null) {
            throw new IllegalArgumentException(
                    "El control de flujo AEAT no puede ser nulo"
            );
        }

        this.port = port;
        this.validadorDestino = validadorDestino;
        this.controlFlujo = controlFlujo;

        validarDestino();
    }

    private static Runnable crearValidadorDestino(
            SfPortTypeVerifactu port) {

        if (port == null) {
            return () -> {};
        }

        if (!(port instanceof BindingProvider proveedor)) {
            throw new IllegalArgumentException(
                    "El puerto SOAP debe implementar BindingProvider"
            );
        }

        return () -> {

            Object endpoint =
                    proveedor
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
        };
    }

    private void validarDestino() {
        validadorDestino.run();
    }

    @Override
    public AeatSoapResultadoAlta enviarAlta(
            CabeceraType cabecera,
            RegistroFacturaType registroFactura) {

        if (cabecera == null) {
            throw new IllegalArgumentException(
                    "La cabecera AEAT no puede ser nula"
            );
        }

        if (registroFactura == null) {
            throw new IllegalArgumentException(
                    "El registro de factura AEAT no puede ser nulo"
            );
        }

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

        /*
         * Cerrojo de destino inmediatamente antes de
         * realizar cualquier operacion SOAP.
         */
        validarDestino();

        controlFlujo.antesDeEnviar();

        boolean flujoFinalizado =
                false;

        try {

            RespuestaRegFactuSistemaFacturacionType respuesta =
                    port.regFactuSistemaFacturacion(
                            peticion
                    );

            if (respuesta == null) {
                return null;
            }

            controlFlujo.finalizarConRespuesta(
                    respuesta.getTiempoEsperaEnvio()
            );

            flujoFinalizado =
                    true;

            return new AeatSoapResultadoAlta(
                    respuesta.getCSV(),
                    respuesta.getDatosPresentacion(),
                    respuesta.getCabecera(),
                    respuesta.getTiempoEsperaEnvio(),
                    respuesta.getEstadoEnvio(),
                    respuesta.getRespuestaLinea()
            );

        } finally {

            if (!flujoFinalizado) {

                controlFlujo
                        .finalizarSinRespuesta();
            }
        }
    }

    @Override
    public RespuestaConsultaFactuSistemaFacturacionType consultar(
            ConsultaFactuSistemaFacturacionType consulta) {

        if (consulta == null) {
            throw new IllegalArgumentException(
                    "La consulta AEAT no puede ser nula"
            );
        }

        validarDestino();

        return port.consultaFactuSistemaFacturacion(
                consulta
        );
    }
}