package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Construye peticiones autenticadas del agente local hacia
 * el backend central.
 *
 * No contiene una implementacion de transporte HTTP.
 * El transporte se inyecta expresamente, lo que permite
 * probar todo el protocolo sin realizar conexiones de red.
 */
public final class ClienteBackendCentral {

    public static final String CABECERA_INSTALACION_ID =
            "X-Gombeth-Installation-Id";

    public static final String CABECERA_INSTALACION_TOKEN =
            "X-Gombeth-Installation-Token";

    private static final String CABECERA_ACCEPT =
            "Accept";

    private static final String APPLICATION_JSON =
            "application/json";

    private final ConfiguracionAgenteDesktop.Configuracion
            configuracion;

    private final Transporte transporte;

    public ClienteBackendCentral(
            ConfiguracionAgenteDesktop.Configuracion configuracion,
            Transporte transporte) {

        this.configuracion =
                Objects.requireNonNull(
                        configuracion,
                        "La configuracion del agente es obligatoria"
                );

        this.transporte =
                Objects.requireNonNull(
                        transporte,
                        "El transporte es obligatorio"
                );

        validarBaseCentral(
                configuracion.baseUrl()
        );
    }

    public Respuesta get(
            String rutaApi)
            throws IOException, InterruptedException {

        return transporte.ejecutar(
                crearSolicitudGet(
                        rutaApi
                )
        );
    }

    Solicitud crearSolicitudGet(
            String rutaApi) {

        URI uri =
                construirUri(
                        configuracion.baseUrl(),
                        rutaApi
                );

        IdentidadInstalacionDesktop.Credencial credencial =
                configuracion.credencial();

        Map<String, String> cabeceras =
                new LinkedHashMap<>();

        cabeceras.put(
                CABECERA_INSTALACION_ID,
                credencial.uuid()
        );

        cabeceras.put(
                CABECERA_INSTALACION_TOKEN,
                credencial.token()
        );

        cabeceras.put(
                CABECERA_ACCEPT,
                APPLICATION_JSON
        );

        return new Solicitud(
                "GET",
                uri,
                cabeceras
        );
    }

    static URI construirUri(
            URI baseUrl,
            String rutaApi) {

        validarBaseCentral(
                baseUrl
        );

        if (
                rutaApi == null
                        || rutaApi.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La ruta API es obligatoria"
            );
        }

        String valor =
                rutaApi.trim();

        URI relativa;

        try {

            relativa =
                    URI.create(
                            valor
                    );
        }
        catch (IllegalArgumentException e) {

            throw new IllegalArgumentException(
                    "La ruta API no es valida",
                    e
            );
        }

        if (
                relativa.isAbsolute()
                        || relativa.getRawAuthority() != null
                        || relativa.getQuery() != null
                        || relativa.getFragment() != null
        ) {

            throw new IllegalArgumentException(
                    "La ruta debe ser una ruta API local"
            );
        }

        String path =
                relativa.getPath();

        if (
                path == null
                        || !(
                                "/api".equals(path)
                                        || path.startsWith(
                                                "/api/"
                                        )
                        )
        ) {

            throw new IllegalArgumentException(
                    "Solo se permiten rutas /api/**"
            );
        }

        URI normalizada =
                relativa.normalize();

        if (
                !Objects.equals(
                        path,
                        normalizada.getPath()
                )
        ) {

            throw new IllegalArgumentException(
                    "La ruta API contiene segmentos no permitidos"
            );
        }

        return baseUrl.resolve(
                normalizada
        );
    }

    private static void validarBaseCentral(
            URI baseUrl) {

        if (baseUrl == null) {

            throw new IllegalArgumentException(
                    "La URL central es obligatoria"
            );
        }

        if (
                !"https".equalsIgnoreCase(
                        baseUrl.getScheme()
                )
        ) {

            throw new IllegalArgumentException(
                    "El backend central debe usar HTTPS"
            );
        }

        if (
                baseUrl.getHost() == null
                        || baseUrl.getHost().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La URL central debe contener host"
            );
        }

        if (
                baseUrl.getUserInfo() != null
                        || baseUrl.getQuery() != null
                        || baseUrl.getFragment() != null
        ) {

            throw new IllegalArgumentException(
                    "La URL central contiene elementos no permitidos"
            );
        }

        String path =
                baseUrl.getPath();

        if (
                path != null
                        && !path.isEmpty()
                        && !"/".equals(path)
        ) {

            throw new IllegalArgumentException(
                    "La URL base central no debe contener ruta"
            );
        }
    }

    @FunctionalInterface
    public interface Transporte {

        Respuesta ejecutar(
                Solicitud solicitud)
                throws IOException, InterruptedException;
    }

    public record Respuesta(
            int estado,
            String cuerpo) {

        public Respuesta {

            if (
                    estado < 100
                            || estado > 599
            ) {

                throw new IllegalArgumentException(
                        "Estado HTTP no valido"
                );
            }

            if (cuerpo == null) {
                cuerpo = "";
            }
        }
    }

    public record Solicitud(
            String metodo,
            URI uri,
            Map<String, String> cabeceras) {

        public Solicitud {

            if (
                    metodo == null
                            || metodo.isBlank()
            ) {

                throw new IllegalArgumentException(
                        "El metodo es obligatorio"
                );
            }

            Objects.requireNonNull(
                    uri,
                    "La URI es obligatoria"
            );

            Objects.requireNonNull(
                    cabeceras,
                    "Las cabeceras son obligatorias"
            );

            cabeceras =
                    Map.copyOf(
                            cabeceras
                    );
        }

        @Override
        public String toString() {

            return "Solicitud[metodo="
                    + metodo
                    + ", uri="
                    + uri
                    + ", cabeceras="
                    + cabeceras.keySet()
                    + "]";
        }
    }
}