package es.jfgb.facturacion.agent;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Estado local del agente multitenant.
 *
 * Este endpoint no accede al backend central, no abre conexiones
 * de base de datos y no expone credenciales de instalacion.
 */
@RestController
@Profile("multitenant-agent")
@RequestMapping("/api/agente")
public class AgenteEstadoController {

    static final String MODO =
            "multitenant-agent";

    @GetMapping("/estado")
    public EstadoAgenteResponse estado() {

        return new EstadoAgenteResponse(
                MODO,
                false
        );
    }

    public record EstadoAgenteResponse(
            String modo,
            boolean accesoDirectoBaseDatos) {
    }
}