package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proxy local limitado al circuito no fiscal de facturas.
 *
 * Permite exclusivamente:
 *
 * - crear y modificar borradores ordinarios
 * - crear y modificar borradores simplificados
 * - crear y modificar borradores sustitutivos
 * - crear y modificar borradores rectificativos
 * - listar facturas
 * - consultar una factura
 * - listar facturas sustituibles
 * - listar facturas rectificables
 *
 * No permite:
 *
 * - emitir
 * - anular
 * - enviar registros VERI*FACTU
 * - consultar /api/verifactu/**
 * - PDF
 * - ticket
 *
 * Las credenciales de instalacion se generan dentro del agente
 * mediante ClienteBackendCentral.
 */
@RestController
@Profile("multitenant-agent")
@RequestMapping(
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class AgenteFacturasProxyController {

    private final FabricaClienteBackendCentral fabrica;

    public AgenteFacturasProxyController(
            FabricaClienteBackendCentral fabrica) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );
    }

    @PostMapping(
            path = "/api/empresas/{empresaId}/facturas",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearBorradorOrdinario(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                baseFacturas(
                        empresaId
                ),
                cuerpo
        );
    }

    @PostMapping(
            path =
                    "/api/empresas/{empresaId}/facturas/simplificadas",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearBorradorSimplificado(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                baseFacturas(
                        empresaId
                ) + "/simplificadas",
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}/facturas/{facturaId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarBorradorOrdinario(
            @PathVariable long empresaId,
            @PathVariable long facturaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                baseFacturas(
                        empresaId
                ) + "/" + facturaId,
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}"
                            + "/facturas/simplificadas/{facturaId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarBorradorSimplificado(
            @PathVariable long empresaId,
            @PathVariable long facturaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                baseFacturas(
                        empresaId
                )
                        + "/simplificadas/"
                        + facturaId,
                cuerpo
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}/facturas"
    )
    public ResponseEntity<String> listarFacturas(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                baseFacturas(
                        empresaId
                )
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}/facturas/{facturaId}"
    )
    public ResponseEntity<String> obtenerFactura(
            @PathVariable long empresaId,
            @PathVariable long facturaId)
            throws IOException, InterruptedException {

        return get(
                baseFacturas(
                        empresaId
                )
                        + "/"
                        + facturaId
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}"
                    + "/facturas/sustituibles"
    )
    public ResponseEntity<String> listarSustituibles(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                baseFacturas(
                        empresaId
                )
                        + "/sustituibles"
        );
    }

    @PostMapping(
            path =
                    "/api/empresas/{empresaId}"
                            + "/facturas/sustitutivas",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearBorradorSustitutivo(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                baseFacturas(
                        empresaId
                )
                        + "/sustitutivas",
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}"
                            + "/facturas/sustitutivas/{facturaId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarBorradorSustitutivo(
            @PathVariable long empresaId,
            @PathVariable long facturaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                baseFacturas(
                        empresaId
                )
                        + "/sustitutivas/"
                        + facturaId,
                cuerpo
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}"
                    + "/facturas/rectificables"
    )
    public ResponseEntity<String> listarRectificables(
            @PathVariable long empresaId,
            @RequestParam String tipoFactura)
            throws IOException, InterruptedException {

        String tipoCodificado =
                URLEncoder.encode(
                        tipoFactura,
                        StandardCharsets.UTF_8
                );

        return get(
                baseFacturas(
                        empresaId
                )
                        + "/rectificables"
                        + "?tipoFactura="
                        + tipoCodificado
        );
    }

    @PostMapping(
            path =
                    "/api/empresas/{empresaId}"
                            + "/facturas/rectificativas",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearBorradorRectificativo(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                baseFacturas(
                        empresaId
                )
                        + "/rectificativas",
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}"
                            + "/facturas/rectificativas/{facturaId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarBorradorRectificativo(
            @PathVariable long empresaId,
            @PathVariable long facturaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                baseFacturas(
                        empresaId
                )
                        + "/rectificativas/"
                        + facturaId,
                cuerpo
        );
    }

    private static String baseFacturas(
            long empresaId) {

        return "/api/empresas/"
                + empresaId
                + "/facturas";
    }

    private ResponseEntity<String> get(
            String ruta)
            throws IOException, InterruptedException {

        return respuesta(
                fabrica.crear()
                        .get(
                                ruta
                        )
        );
    }

    private ResponseEntity<String> post(
            String ruta,
            String cuerpo)
            throws IOException, InterruptedException {

        return respuesta(
                fabrica.crear()
                        .post(
                                ruta,
                                cuerpo
                        )
        );
    }

    private ResponseEntity<String> put(
            String ruta,
            String cuerpo)
            throws IOException, InterruptedException {

        return respuesta(
                fabrica.crear()
                        .put(
                                ruta,
                                cuerpo
                        )
        );
    }

    private static ResponseEntity<String> respuesta(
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