package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;

import java.io.IOException;
import java.util.Objects;

/**
 * Construye el cliente autenticado del backend central.
 *
 * La configuracion local y la identidad DPAPI se cargan de forma
 * diferida: nunca durante la creacion del contexto Spring.
 *
 * Crear el cliente tampoco realiza ninguna peticion HTTP.
 */
public final class FabricaClienteBackendCentral {

    private final ClienteBackendCentral.Transporte transporte;
    private final CargadorConfiguracion cargadorConfiguracion;

    public FabricaClienteBackendCentral(
            ClienteBackendCentral.Transporte transporte) {

        this(
                transporte,
                ConfiguracionAgenteDesktop::cargarPorDefecto
        );
    }

    FabricaClienteBackendCentral(
            ClienteBackendCentral.Transporte transporte,
            CargadorConfiguracion cargadorConfiguracion) {

        this.transporte =
                Objects.requireNonNull(
                        transporte,
                        "El transporte central es obligatorio"
                );

        this.cargadorConfiguracion =
                Objects.requireNonNull(
                        cargadorConfiguracion,
                        "El cargador de configuracion es obligatorio"
                );
    }

    public ClienteBackendCentral crear()
            throws IOException {

        ConfiguracionAgenteDesktop.Configuracion configuracion =
                Objects.requireNonNull(
                        cargadorConfiguracion.cargar(),
                        "La configuracion del agente es obligatoria"
                );

        return new ClienteBackendCentral(
                configuracion,
                transporte
        );
    }

    @Override
    public String toString() {

        return "FabricaClienteBackendCentral";
    }

    @FunctionalInterface
    interface CargadorConfiguracion {

        ConfiguracionAgenteDesktop.Configuracion cargar()
                throws IOException;
    }
}