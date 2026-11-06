package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.util.Objects;

/**
 * Consulta desde el agente el estado de su instalacion
 * autenticada en el backend central.
 *
 * Construir este servicio no carga configuracion local,
 * no lee DPAPI y no realiza ninguna conexion.
 */
public final class EstadoInstalacionCentralService {

    static final String RUTA_ESTADO =
            "/api/instalacion/estado";

    private final FabricaClienteBackendCentral fabrica;

    public EstadoInstalacionCentralService(
            FabricaClienteBackendCentral fabrica) {

        this.fabrica =
                Objects.requireNonNull(
                        fabrica,
                        "La fabrica del cliente central es obligatoria"
                );
    }

    public ClienteBackendCentral.Respuesta consultar()
            throws IOException, InterruptedException {

        ClienteBackendCentral cliente =
                fabrica.crear();

        return cliente.get(
                RUTA_ESTADO
        );
    }

    @Override
    public String toString() {

        return "EstadoInstalacionCentralService";
    }
}