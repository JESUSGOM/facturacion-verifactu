package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Consulta y valida el estado de la instalacion autenticada
 * devuelto por el backend central.
 *
 * El constructor no carga configuracion, no lee DPAPI
 * y no realiza conexiones.
 */
public final class EstadoInstalacionCentralService {

    static final String RUTA_ESTADO =
            "/api/instalacion/estado";

    static final int HTTP_OK =
            200;

    private final FabricaClienteBackendCentral fabrica;
    private final JsonMapper jsonMapper;

    public EstadoInstalacionCentralService(
            FabricaClienteBackendCentral fabrica,
            JsonMapper jsonMapper) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );

        this.jsonMapper =
                Objects.requireNonNull(
                        jsonMapper,
                        "El JsonMapper es obligatorio"
                );
    }

    public EstadoInstalacionCentral consultar()
            throws IOException, InterruptedException {

        ClienteBackendCentral cliente =
                fabrica.crear();

        ClienteBackendCentral.Respuesta respuesta =
                cliente.get(
                        RUTA_ESTADO
                );

        return interpretar(
                respuesta
        );
    }

    EstadoInstalacionCentral interpretar(
            ClienteBackendCentral.Respuesta respuesta)
            throws IOException {

        Objects.requireNonNull(
                respuesta,
                "La respuesta central es obligatoria"
        );

        if (
                respuesta.estado()
                        != HTTP_OK
        ) {

            throw new IOException(
                    "El backend central devolvio HTTP "
                            + respuesta.estado()
                            + " al consultar el estado "
                            + "de la instalacion"
            );
        }

        EstadoInstalacionCentral estado;

        try {

            estado =
                    jsonMapper.readValue(
                            respuesta.cuerpo(),
                            EstadoInstalacionCentral.class
                    );
        }
        catch (JacksonException e) {

            throw new IOException(
                    "El backend central devolvio un estado "
                            + "de instalacion con JSON no valido",
                    e
            );
        }

        if (estado == null) {

            throw new IOException(
                    "El backend central devolvio un estado vacio"
            );
        }

        if (estado.uuid() == null) {

            throw new IOException(
                    "El backend central devolvio el estado "
                            + "sin UUID de instalacion"
            );
        }

        if (
                estado.asociada()
                        && estado.empresaId() == null
        ) {

            throw new IOException(
                    "Estado central incoherente: instalacion "
                            + "asociada sin empresa"
            );
        }

        if (
                !estado.asociada()
                        && estado.empresaId() != null
        ) {

            throw new IOException(
                    "Estado central incoherente: instalacion "
                            + "no asociada con empresa"
            );
        }

        return estado;
    }

    @Override
    public String toString() {

        return "EstadoInstalacionCentralService";
    }

    /**
     * Estado que el agente puede utilizar internamente y,
     * en un bloque posterior, exponer al frontend.
     *
     * Nunca contiene el token de instalacion.
     */
    public record EstadoInstalacionCentral(
            UUID uuid,
            Long empresaId,
            boolean asociada) {
    }
}