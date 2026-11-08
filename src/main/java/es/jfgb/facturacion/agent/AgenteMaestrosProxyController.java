package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;

import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proxy local y deliberadamente limitado para los datos maestros
 * utilizados por el frontend.
 *
 * No es un proxy abierto de /api/**.
 *
 * Solo permite:
 *
 * - empresa
 * - series de facturacion
 * - productos
 * - clientes
 *
 * No permite:
 *
 * - /api/agente/**
 * - /api/dev/**
 * - /api/verifactu/**
 * - facturas
 * - registros de facturacion
 * - emitir
 * - PDF
 * - ticket
 *
 * Las cabeceras de instalacion nunca proceden del navegador.
 * ClienteBackendCentral las genera usando la identidad local.
 */
@RestController
@Profile("multitenant-agent")
@RequestMapping(
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class AgenteMaestrosProxyController {

    private final FabricaClienteBackendCentral fabrica;

    public AgenteMaestrosProxyController(
            FabricaClienteBackendCentral fabrica) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );
    }

    @GetMapping("/api/empresas")
    public ResponseEntity<String> listarEmpresas()
            throws IOException, InterruptedException {

        return get(
                "/api/empresas"
        );
    }

    @PostMapping(
            path = "/api/empresas",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearEmpresa(
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                "/api/empresas",
                cuerpo
        );
    }

    @GetMapping("/api/empresas/{empresaId}")
    public ResponseEntity<String> cargarEmpresa(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
        );
    }

    @PutMapping(
            path = "/api/empresas/{empresaId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarEmpresa(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                "/api/empresas/"
                        + empresaId,
                cuerpo
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}/series-facturacion"
    )
    public ResponseEntity<String> listarSeries(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
                        + "/series-facturacion"
        );
    }

    @PostMapping(
            path =
                    "/api/empresas/{empresaId}/series-facturacion",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearSerie(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                "/api/empresas/"
                        + empresaId
                        + "/series-facturacion",
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}"
                            + "/series-facturacion/{serieId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarSerie(
            @PathVariable long empresaId,
            @PathVariable long serieId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                "/api/empresas/"
                        + empresaId
                        + "/series-facturacion/"
                        + serieId,
                cuerpo
        );
    }

    @PatchMapping(
            "/api/empresas/{empresaId}"
                    + "/series-facturacion/{serieId}/activo"
    )
    public ResponseEntity<String> cambiarSerieActiva(
            @PathVariable long empresaId,
            @PathVariable long serieId,
            @RequestParam boolean activo)
            throws IOException, InterruptedException {

        return patch(
                "/api/empresas/"
                        + empresaId
                        + "/series-facturacion/"
                        + serieId
                        + "/activo?activo="
                        + activo
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}/productos"
    )
    public ResponseEntity<String> listarProductos(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
                        + "/productos"
        );
    }

    @PostMapping(
            path = "/api/empresas/{empresaId}/productos",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearProducto(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                "/api/empresas/"
                        + empresaId
                        + "/productos",
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}/productos/{productoId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarProducto(
            @PathVariable long empresaId,
            @PathVariable long productoId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                "/api/empresas/"
                        + empresaId
                        + "/productos/"
                        + productoId,
                cuerpo
        );
    }

    @PatchMapping(
            "/api/empresas/{empresaId}"
                    + "/productos/{productoId}/activo"
    )
    public ResponseEntity<String> cambiarProductoActivo(
            @PathVariable long empresaId,
            @PathVariable long productoId,
            @RequestParam boolean activo)
            throws IOException, InterruptedException {

        return patch(
                "/api/empresas/"
                        + empresaId
                        + "/productos/"
                        + productoId
                        + "/activo?activo="
                        + activo
        );
    }

    @GetMapping(
            "/api/empresas/{empresaId}/clientes"
    )
    public ResponseEntity<String> listarClientes(
            @PathVariable long empresaId)
            throws IOException, InterruptedException {

        return get(
                "/api/empresas/"
                        + empresaId
                        + "/clientes"
        );
    }

    @PostMapping(
            path = "/api/empresas/{empresaId}/clientes",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> crearCliente(
            @PathVariable long empresaId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return post(
                "/api/empresas/"
                        + empresaId
                        + "/clientes",
                cuerpo
        );
    }

    @PutMapping(
            path =
                    "/api/empresas/{empresaId}/clientes/{clienteId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<String> modificarCliente(
            @PathVariable long empresaId,
            @PathVariable long clienteId,
            @RequestBody String cuerpo)
            throws IOException, InterruptedException {

        return put(
                "/api/empresas/"
                        + empresaId
                        + "/clientes/"
                        + clienteId,
                cuerpo
        );
    }

    @PatchMapping(
            "/api/empresas/{empresaId}"
                    + "/clientes/{clienteId}/activo"
    )
    public ResponseEntity<String> cambiarClienteActivo(
            @PathVariable long empresaId,
            @PathVariable long clienteId,
            @RequestParam boolean activo)
            throws IOException, InterruptedException {

        return patch(
                "/api/empresas/"
                        + empresaId
                        + "/clientes/"
                        + clienteId
                        + "/activo?activo="
                        + activo
        );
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

    private ResponseEntity<String> patch(
            String ruta)
            throws IOException, InterruptedException {

        return respuesta(
                fabrica.crear()
                        .patch(
                                ruta,
                                ""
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