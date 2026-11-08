package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;

import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proxy local de consultas de registros VERI*FACTU.
 *
 * Expone exclusivamente:
 *
 * - listado de registros
 * - detalle de registro
 * - intentos del registro
 *
 * No expone envio, reconciliacion ni recuperacion.
 */
@RestController
@Profile("multitenant-agent")
public class AgenteRegistrosFacturacionProxyController {

    private final FabricaClienteBackendCentral fabrica;

    public AgenteRegistrosFacturacionProxyController(
            FabricaClienteBackendCentral fabrica) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );
    }

    @GetMapping(
            "/api/empresas/{empresaId}/registros-facturacion"
    )
    public ResponseEntity<String> listar(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
                        + "/registros-facturacion"
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}"
                    + "/registros-facturacion/{registroId}"
    )
    public ResponseEntity<String> obtener(
            @PathVariable long empresaId,
            @PathVariable long registroId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
                        + "/registros-facturacion/"
                        + registroId
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}"
                    + "/registros-facturacion/{registroId}/intentos"
    )
    public ResponseEntity<String> listarIntentos(
            @PathVariable long empresaId,
            @PathVariable long registroId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
                        + "/registros-facturacion/"
                        + registroId
                        + "/intentos"
        );
    }

    private ResponseEntity<String> get(
            String ruta)
            throws IOException, InterruptedException {

        ClienteBackendCentral.Respuesta respuesta =
                fabrica.crear()
                        .get(
                                ruta
                        );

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