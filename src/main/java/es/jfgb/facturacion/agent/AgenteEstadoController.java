package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Estado local del agente multitenant.
 *
 * El endpoint presenta al frontend exclusivamente informacion
 * no sensible sobre el agente y su vinculacion central.
 */
@RestController
@Profile("multitenant-agent")
@RequestMapping("/api/agente")
public class AgenteEstadoController {

    static final String MODO =
            "multitenant-agent";

    private final EstadoInstalacionCentralService estadoCentralService;

    public AgenteEstadoController(
            EstadoInstalacionCentralService estadoCentralService) {

        this.estadoCentralService =
                Objects.requireNonNull(
                        estadoCentralService,
                        "El servicio de estado central es obligatorio"
                );
    }

    @GetMapping("/estado")
    public EstadoAgenteResponse estado()
            throws IOException, InterruptedException {

        EstadoInstalacionCentralService.EstadoInstalacionCentral central =
                estadoCentralService.consultar();

        return new EstadoAgenteResponse(
                MODO,
                false,
                central.uuid(),
                central.empresaId(),
                central.asociada()
        );
    }

    public record EstadoAgenteResponse(
            String modo,
            boolean accesoDirectoBaseDatos,
            UUID uuid,
            Long empresaId,
            boolean asociada) {
    }
}