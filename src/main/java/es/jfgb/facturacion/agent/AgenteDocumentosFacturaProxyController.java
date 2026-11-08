package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proxy local limitado a documentos de factura.
 *
 * Permite exclusivamente:
 *
 * - consultar el PDF definitivo de una factura
 * - consultar el ticket PDF de 80 mm
 *
 * Los documentos se transportan como byte[] sin conversion
 * intermedia a String.
 *
 * No permite:
 *
 * - emitir
 * - anular
 * - registros VERI*FACTU
 * - capacidades VERI*FACTU
 *
 * Las credenciales de instalacion se generan dentro del agente
 * mediante ClienteBackendCentral.
 */
@RestController
@Profile("multitenant-agent")
public class AgenteDocumentosFacturaProxyController {

    private final FabricaClienteBackendCentral fabrica;

    public AgenteDocumentosFacturaProxyController(
            FabricaClienteBackendCentral fabrica) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );
    }

    @GetMapping(
            "/api/empresas/{empresaId}"
                    + "/facturas/{facturaId}/pdf"
    )
    public ResponseEntity<byte[]> descargarPdf(
            @PathVariable long empresaId,
            @PathVariable long facturaId)
            throws IOException, InterruptedException {

        return obtenerDocumento(
                "/api/empresas/"
                        + empresaId
                        + "/facturas/"
                        + facturaId
                        + "/pdf"
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}"
                    + "/facturas/{facturaId}/ticket"
    )
    public ResponseEntity<byte[]> descargarTicket(
            @PathVariable long empresaId,
            @PathVariable long facturaId)
            throws IOException, InterruptedException {

        return obtenerDocumento(
                "/api/empresas/"
                        + empresaId
                        + "/facturas/"
                        + facturaId
                        + "/ticket"
        );
    }

    private ResponseEntity<byte[]> obtenerDocumento(
            String ruta)
            throws IOException, InterruptedException {

        ClienteBackendCentral.RespuestaBinaria respuesta =
                fabrica.crear()
                        .getBinario(
                                ruta
                        );

        byte[] cuerpo =
                respuesta.cuerpo();

        ResponseEntity.BodyBuilder builder =
                ResponseEntity.status(
                        respuesta.estado()
                );

        if (
                !respuesta.tipoContenido()
                        .isBlank()
        ) {

            builder.header(
                    HttpHeaders.CONTENT_TYPE,
                    respuesta.tipoContenido()
            );
        }

        if (
                !respuesta.disposicionContenido()
                        .isBlank()
        ) {

            builder.header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    respuesta.disposicionContenido()
            );
        }

        builder.contentLength(
                cuerpo.length
        );

        return builder.body(
                cuerpo
        );
    }
}