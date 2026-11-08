package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;

import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proxy local limitado al inicio de la emision VERI*FACTU.
 *
 * Expone exclusivamente:
 *
 * - capacidades efectivas VERI*FACTU
 * - emision de una factura ya preparada como borrador
 *
 * La operacion real se ejecuta exclusivamente en el backend
 * central. El agente no contiene servicios fiscales, acceso
 * a base de datos ni implementacion AEAT.
 *
 * El backend central conserva sus propios cerrojos:
 *
 * - verifactu.envio-habilitado
 * - proveedor VERI*FACTU efectivo
 *
 * Este controlador no expone anulacion ni envio directo de
 * registros de facturacion.
 */
@RestController
@Profile("multitenant-agent")
public class AgenteEmisionFacturaProxyController {

    private final FabricaClienteBackendCentral fabrica;

    public AgenteEmisionFacturaProxyController(
            FabricaClienteBackendCentral fabrica) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );
    }

    @GetMapping(
            "/api/verifactu/capacidades"
    )
    public ResponseEntity<String> capacidades()
            throws IOException, InterruptedException {

        ClienteBackendCentral.Respuesta respuesta =
                fabrica.crear()
                        .get(
                                "/api/verifactu/capacidades"
                        );

        return respuestaJson(
                respuesta
        );
    }

    @PostMapping(
            "/api/empresas/{empresaId}"
                    + "/facturas/{facturaId}/emitir"
    )
    public ResponseEntity<String> emitir(
            @PathVariable long empresaId,
            @PathVariable long facturaId)
            throws IOException, InterruptedException {

        ClienteBackendCentral.Respuesta respuesta =
                fabrica.crear()
                        .post(
                                "/api/empresas/"
                                        + empresaId
                                        + "/facturas/"
                                        + facturaId
                                        + "/emitir",
                                ""
                        );

        return respuestaJson(
                respuesta
        );
    }

    private ResponseEntity<String> respuestaJson(
            ClienteBackendCentral.Respuesta respuesta) {

        return ResponseEntity
                .status(
                        respuesta.estado()
                )
                .contentType(
                        MediaType.APPLICATION_JSON
                )
                .body(
                        respuesta.cuerpo()
                );
    }
}