package es.jfgb.facturacion.tenant;

import es.jfgb.facturacion.empresa.Empresa;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

/**
 * Frontera de autenticacion del backend central multicliente.
 *
 * Solo se activa expresamente con el perfil:
 *
 * multitenant-central
 *
 * El token se utiliza exclusivamente para autenticar y nunca
 * se incorpora al contexto de la peticion.
 */
@Component
@Profile("multitenant-central")
public class InstalacionAutenticacionFilter
        extends OncePerRequestFilter {

    public static final String HEADER_UUID =
            "X-Gombeth-Installation-Id";

    public static final String HEADER_TOKEN =
            "X-Gombeth-Installation-Token";

    public static final String ATRIBUTO_IDENTIDAD =
            InstalacionAutenticacionFilter.class
                    .getName()
                    + ".identidad";

    private final InstalacionService
            instalacionService;

    public InstalacionAutenticacionFilter(
            InstalacionService instalacionService) {

        this.instalacionService =
                instalacionService;
    }

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        String uri =
                request.getRequestURI();

        return uri == null
                || !(
                        uri.equals("/api")
                                || uri.startsWith("/api/")
                );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String uuid =
                request.getHeader(
                        HEADER_UUID
                );

        String token =
                request.getHeader(
                        HEADER_TOKEN
                );

        if (
                uuid == null
                        || uuid.isBlank()
                        || token == null
                        || token.isBlank()
        ) {

            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Instalacion no autorizada"
            );

            return;
        }

        try {

            Instalacion instalacion =
                    instalacionService
                            .autenticar(
                                    uuid,
                                    token
                            );

            Empresa empresa =
                    instalacion.getEmpresa();

            Long empresaId =
                    empresa == null
                            ? null
                            : empresa.getId();

            /*
             * Importante:
             *
             * Guardamos unicamente identidad no secreta.
             * El token nunca queda como atributo de request.
             */
            request.setAttribute(
                    ATRIBUTO_IDENTIDAD,
                    new InstalacionIdentidad(
                            instalacion.getUuid(),
                            empresaId
                    )
            );

            filterChain.doFilter(
                    request,
                    response
            );
        }
        catch (ResponseStatusException e) {

            response.sendError(
                    e.getStatusCode().value(),
                    "Instalacion no autorizada"
            );
        }
    }

    public static InstalacionIdentidad identidad(
            HttpServletRequest request) {

        Object valor =
                request.getAttribute(
                        ATRIBUTO_IDENTIDAD
                );

        if (
                !(valor
                        instanceof InstalacionIdentidad identidad)
        ) {

            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Instalacion no autorizada"
            );
        }

        return identidad;
    }
}