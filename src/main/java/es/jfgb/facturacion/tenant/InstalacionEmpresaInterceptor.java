package es.jfgb.facturacion.tenant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

/**
 * Frontera transversal de aislamiento por empresa.
 *
 * Se ejecuta despues de que Spring MVC haya resuelto
 * los PathVariable y antes de entrar en el controlador.
 *
 * Bajo multitenant-central, cualquier endpoint:
 *
 * /api/empresas/{empresaId}/...
 *
 * queda limitado a la empresa asociada a la instalacion
 * autenticada.
 */
@Component
@Profile("multitenant-central")
public class InstalacionEmpresaInterceptor
        implements HandlerInterceptor {

    private final InstalacionEmpresaGuard
            empresaGuard;

    public InstalacionEmpresaInterceptor(
            InstalacionEmpresaGuard empresaGuard) {

        this.empresaGuard =
                empresaGuard;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {

        Object atributo =
                request.getAttribute(
                        HandlerMapping
                                .URI_TEMPLATE_VARIABLES_ATTRIBUTE
                );

        if (!(atributo instanceof Map<?, ?> variables)) {

            /*
             * Una ruta sin variables de plantilla no pertenece
             * al conjunto /api/empresas/{empresaId}/...
             */
            return true;
        }

        Object empresaValor =
                variables.get(
                        "empresaId"
                );

        if (empresaValor == null) {

            /*
             * Ejemplo:
             *
             * /api/empresas
             * /api/empresas/{id}
             *
             * EmpresaMultitenantController aplica su propio
             * aislamiento.
             */
            return true;
        }

        Long empresaSolicitada;

        try {

            empresaSolicitada =
                    Long.valueOf(
                            empresaValor
                                    .toString()
                                    .trim()
                    );
        }
        catch (
                NumberFormatException
                        | NullPointerException e
        ) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Recurso no encontrado"
            );
        }

        InstalacionIdentidad identidad =
                InstalacionAutenticacionFilter
                        .identidad(
                                request
                        );

        empresaGuard.validarEmpresa(
                identidad,
                empresaSolicitada
        );

        return true;
    }
}