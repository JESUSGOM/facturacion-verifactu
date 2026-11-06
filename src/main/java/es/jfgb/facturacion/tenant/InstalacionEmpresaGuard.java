package es.jfgb.facturacion.tenant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

/**
 * Impide utilizar un empresaId distinto al asociado
 * a la instalacion autenticada.
 */
@Component
public class InstalacionEmpresaGuard {

    public Long validarEmpresa(
            InstalacionIdentidad identidad,
            Long empresaSolicitada) {

        if (identidad == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instalacion no autorizada"
            );
        }

        Long empresaAutorizada =
                identidad.empresaId();

        if (empresaAutorizada == null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La instalacion todavia no tiene "
                            + "una empresa asociada"
            );
        }

        if (
                empresaSolicitada == null
                        || !Objects.equals(
                                empresaAutorizada,
                                empresaSolicitada
                        )
        ) {

            /*
             * 404 deliberado para no revelar si existe
             * una empresa perteneciente a otro cliente.
             */
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Recurso no encontrado"
            );
        }

        return empresaAutorizada;
    }
}