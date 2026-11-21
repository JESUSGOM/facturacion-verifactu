package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.verifactu.RegistroFacturacionResponse;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import es.jfgb.facturacion.verifactu.ServicioEnvioVerifactu;
import es.jfgb.facturacion.verifactu.TipoRegistroFacturacion;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FacturaVerifactuOperacionService {

    private final FacturaService facturaService;

    private final RegistroFacturacionService registroFacturacionService;

    private final ServicioEnvioVerifactu servicioEnvioVerifactu;

    public FacturaVerifactuOperacionService(
            FacturaService facturaService,
            RegistroFacturacionService registroFacturacionService,
            ServicioEnvioVerifactu servicioEnvioVerifactu) {

        this.facturaService =
                facturaService;

        this.registroFacturacionService =
                registroFacturacionService;

        this.servicioEnvioVerifactu =
                servicioEnvioVerifactu;
    }

    /**
     * Emite una factura en modo exclusivamente VERI*FACTU.
     *
     * La disponibilidad del envio se comprueba antes de
     * consumir numeracion o convertir el borrador en factura
     * definitiva.
     *
     * Una vez confirmada la operacion local se intenta el
     * envio inmediatamente.
     */
    public FacturaResponse emitir(
            Long empresaId,
            Long facturaId) {

        boolean envioDisponible =
                true;

        try {

            servicioEnvioVerifactu
                    .comprobarDisponible();

        } catch (ResponseStatusException e) {

            boolean envioDeshabilitado =
                    e.getStatusCode().value()
                            == HttpStatus.SERVICE_UNAVAILABLE.value()
                            && (
                            "El envio VERI*FACTU esta deshabilitado "
                                    + "por configuracion"
                    ).equals(
                            e.getReason()
                    );

            if (!envioDeshabilitado) {
                throw e;
            }

            /*
             * Modo local seguro:
             *
             * - se permite emitir y generar el registro fiscal;
             * - no se crea intento de envio;
             * - no se llama al proveedor;
             * - no se contacta AEAT.
             */
            envioDisponible =
                    false;
        }

        FacturaResponse factura =
                facturaService.emitir(
                        empresaId,
                        facturaId
                );

        if (!envioDisponible) {
            return factura;
        }

        RegistroFacturacionResponse registro =
                registroFacturacionService
                        .obtenerPorFactura(
                                empresaId,
                                facturaId,
                                TipoRegistroFacturacion.ALTA
                        );

        servicioEnvioVerifactu.enviarAlta(
                empresaId,
                registro.id()
        );

        return factura;
    }
    /**
     * Genera la anulacion y remite inmediatamente el registro
     * VERI*FACTU correspondiente.
     */
    public FacturaResponse anular(
            Long empresaId,
            Long facturaId,
            AnulacionFacturaRequest request) {

        servicioEnvioVerifactu
                .comprobarDisponible();

        FacturaResponse factura =
                facturaService.anular(
                        empresaId,
                        facturaId,
                        request
                );

        RegistroFacturacionResponse registro =
                registroFacturacionService
                        .obtenerPorFactura(
                                empresaId,
                                facturaId,
                                TipoRegistroFacturacion.ANULACION
                        );

        servicioEnvioVerifactu.enviarAnulacion(
                empresaId,
                registro.id()
        );

        return factura;
    }
}