package es.jfgb.facturacion.tenant;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Estado no sensible de la instalacion autenticada.
 *
 * El token nunca forma parte de la respuesta.
 *
 * La autenticacion se realiza previamente mediante
 * InstalacionAutenticacionFilter.
 */
@RestController
@Profile("multitenant-central")
@RequestMapping("/api/instalacion")
public class InstalacionEstadoController {

    @GetMapping("/estado")
    public EstadoInstalacionResponse estado(
            HttpServletRequest request) {

        InstalacionIdentidad identidad =
                InstalacionAutenticacionFilter
                        .identidad(
                                request
                        );

        Long empresaId =
                identidad.empresaId();

        return new EstadoInstalacionResponse(
                identidad.uuid(),
                empresaId,
                empresaId != null
        );
    }

    public record EstadoInstalacionResponse(
            String uuid,
            Long empresaId,
            boolean asociada) {
    }
}