package es.jfgb.facturacion.verifactu.aeat.security;

import java.net.URI;

public final class AeatEndpointProduccionValidator {

    public static final String ENDPOINT_PRODUCCION =
            "https://www1.agenciatributaria.gob.es/wlpl/TIKE-CONT/ws/"
                    + "SistemaFacturacion/VerifactuSOAP";

    private AeatEndpointProduccionValidator() {
    }

    public static void validar(String endpoint) {

        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalStateException(
                    "Endpoint AEAT de produccion no informado"
            );
        }

        final URI uri;

        try {
            uri = URI.create(endpoint);
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Endpoint AEAT de produccion no valido",
                    ex
            );
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !"www1.agenciatributaria.gob.es"
                        .equalsIgnoreCase(uri.getHost())
                || !ENDPOINT_PRODUCCION.equals(endpoint)) {

            throw new IllegalStateException(
                    "Endpoint AEAT no autorizado para produccion"
            );
        }
    }
}