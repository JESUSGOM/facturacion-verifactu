package es.jfgb.facturacion.verifactu.aeat.security;

import com.sun.xml.ws.developer.JAXWSProperties;
import jakarta.xml.ws.BindingProvider;

import java.util.Map;

/**
 * Configura limites temporales del transporte SOAP hacia AEAT.
 *
 * CONNECT_TIMEOUT limita el establecimiento de la conexion.
 * REQUEST_TIMEOUT es consumido por Metro como read timeout.
 */
public final class AeatSoapTimeoutConfigurer {

    static final int CONNECT_TIMEOUT_MS =
            10_000;

    static final int REQUEST_TIMEOUT_MS =
            60_000;

    private AeatSoapTimeoutConfigurer() {
    }

    public static void configurar(
            Object puertoSoap) {

        configurar(
                puertoSoap,
                CONNECT_TIMEOUT_MS,
                REQUEST_TIMEOUT_MS
        );
    }

    static void configurar(
            Object puertoSoap,
            int connectTimeoutMs,
            int requestTimeoutMs) {

        if (puertoSoap == null) {

            throw new IllegalArgumentException(
                    "El puerto SOAP de AEAT no puede ser nulo"
            );
        }

        if (!(puertoSoap instanceof BindingProvider bindingProvider)) {

            throw new IllegalArgumentException(
                    "El puerto SOAP de AEAT no implementa BindingProvider"
            );
        }

        if (connectTimeoutMs <= 0) {

            throw new IllegalArgumentException(
                    "El timeout de conexion AEAT debe ser positivo"
            );
        }

        if (requestTimeoutMs <= 0) {

            throw new IllegalArgumentException(
                    "El timeout de respuesta AEAT debe ser positivo"
            );
        }

        Map<String, Object> requestContext =
                bindingProvider.getRequestContext();

        if (requestContext == null) {

            throw new IllegalStateException(
                    "El RequestContext SOAP de AEAT no puede ser nulo"
            );
        }

        requestContext.put(
                JAXWSProperties.CONNECT_TIMEOUT,
                connectTimeoutMs
        );

        requestContext.put(
                JAXWSProperties.REQUEST_TIMEOUT,
                requestTimeoutMs
        );
    }
}