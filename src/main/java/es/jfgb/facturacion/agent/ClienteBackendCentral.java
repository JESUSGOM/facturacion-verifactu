package es.jfgb.facturacion.agent;

import es.jfgb.facturacion.desktop.ConfiguracionAgenteDesktop;
import es.jfgb.facturacion.desktop.IdentidadInstalacionDesktop;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Locale;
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

    private static final String CABECERA_CONTENT_TYPE =
            "Content-Type";

    private static final String APPLICATION_JSON =
            "application/json";

    private static final String APPLICATION_PDF =
            "application/pdf";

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

        return ejecutar(
                crearSolicitud(
                        "GET",
                        rutaApi,
                        ""
                )
        );
    }

    public RespuestaBinaria getBinario(
            String rutaApi)
            throws IOException, InterruptedException {

        Solicitud solicitudJson =
                crearSolicitudGet(
                        rutaApi
                );

        Map<String, String> cabeceras =
                new LinkedHashMap<>(
                        solicitudJson.cabeceras()
                );

        cabeceras.put(
                CABECERA_ACCEPT,
                APPLICATION_PDF
        );

        Solicitud solicitudBinaria =
                new Solicitud(
                        solicitudJson.metodo(),
                        solicitudJson.uri(),
                        cabeceras,
                        solicitudJson.cuerpo()
                );

        return transporte.ejecutarBinario(
                solicitudBinaria
        );
    }

    public Respuesta post(
            String rutaApi,
            String cuerpoJson)
            throws IOException, InterruptedException {

        return ejecutar(
                crearSolicitud(
                        "POST",
                        rutaApi,
                        cuerpoJson
                )
        );
    }

    public Respuesta put(
            String rutaApi,
            String cuerpoJson)
            throws IOException, InterruptedException {

        return ejecutar(
                crearSolicitud(
                        "PUT",
                        rutaApi,
                        cuerpoJson
                )
        );
    }

    public Respuesta patch(
            String rutaApi,
            String cuerpoJson)
            throws IOException, InterruptedException {

        return ejecutar(
                crearSolicitud(
                        "PATCH",
                        rutaApi,
                        cuerpoJson
                )
        );
    }

    public Respuesta delete(
            String rutaApi)
            throws IOException, InterruptedException {

        return ejecutar(
                crearSolicitud(
                        "DELETE",
                        rutaApi,
                        ""
                )
        );
    }

    private Respuesta ejecutar(
            Solicitud solicitud)
            throws IOException, InterruptedException {

        return transporte.ejecutar(
                solicitud
        );
    }
    Solicitud crearSolicitudGet(
            String rutaApi) {

        return crearSolicitud(
                "GET",
                rutaApi,
                ""
        );
    }

    Solicitud crearSolicitud(
            String metodo,
            String rutaApi,
            String cuerpo) {

        String metodoNormalizado =
                validarMetodo(
                        metodo
                );

        String cuerpoNormalizado =
                cuerpo == null
                        ? ""
                        : cuerpo;

        if (
                (
                        "GET".equals(metodoNormalizado)
                                || "DELETE".equals(metodoNormalizado)
                )
                        && !cuerpoNormalizado.isEmpty()
        ) {

            throw new IllegalArgumentException(
                    "GET y DELETE no admiten cuerpo"
            );
        }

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

        if (
                "POST".equals(metodoNormalizado)
                        || "PUT".equals(metodoNormalizado)
                        || "PATCH".equals(metodoNormalizado)
        ) {

            cabeceras.put(
                    CABECERA_CONTENT_TYPE,
                    APPLICATION_JSON
            );
        }

        return new Solicitud(
                metodoNormalizado,
                uri,
                cabeceras,
                cuerpoNormalizado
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

        URI relativa;

        try {

            relativa =
                    URI.create(
                            rutaApi.trim()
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
                        || relativa.getFragment() != null
        ) {

            throw new IllegalArgumentException(
                    "La ruta debe ser una ruta API local"
            );
        }

        String path =
                relativa.getPath();

        String rawPath =
                relativa.getRawPath();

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

        if (
                rawPath == null
                        || rawPath.contains("\\")
        ) {

            throw new IllegalArgumentException(
                    "La ruta API contiene separadores no permitidos"
            );
        }

        String rawPathMinusculas =
                rawPath.toLowerCase(
                        Locale.ROOT
                );

        if (
                rawPathMinusculas.contains("%2e")
                        || rawPathMinusculas.contains("%2f")
                        || rawPathMinusculas.contains("%5c")
        ) {

            throw new IllegalArgumentException(
                    "La ruta API contiene segmentos codificados no permitidos"
            );
        }

        URI normalizada =
                relativa.normalize();

        if (
                !Objects.equals(
                        rawPath,
                        normalizada.getRawPath()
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

    private static String validarMetodo(
            String metodo) {

        if (
                metodo == null
                        || metodo.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El metodo es obligatorio"
            );
        }

        String normalizado =
                metodo.trim()
                        .toUpperCase(
                                Locale.ROOT
                        );

        return switch (normalizado) {

            case "GET",
                    "POST",
                    "PUT",
                    "PATCH",
                    "DELETE" ->
                    normalizado;

            default ->
                    throw new IllegalArgumentException(
                            "Metodo HTTP no permitido: "
                                    + normalizado
                    );
        };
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

        default RespuestaBinaria ejecutarBinario(
                Solicitud solicitud)
                throws IOException, InterruptedException {

            throw new UnsupportedOperationException(
                    "El transporte no soporta respuestas binarias"
            );
        }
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

    public record RespuestaBinaria(
            int estado,
            byte[] cuerpo,
            String tipoContenido,
            String disposicionContenido) {

        public RespuestaBinaria {

            if (
                    estado < 100
                            || estado > 599
            ) {

                throw new IllegalArgumentException(
                        "Estado HTTP no valido"
                );
            }

            cuerpo =
                    cuerpo == null
                            ? new byte[0]
                            : cuerpo.clone();

            if (tipoContenido == null) {
                tipoContenido = "";
            }

            if (disposicionContenido == null) {
                disposicionContenido = "";
            }
        }

        @Override
        public byte[] cuerpo() {

            return cuerpo.clone();
        }
    }

    public record Solicitud(
            String metodo,
            URI uri,
            Map<String, String> cabeceras,
            String cuerpo) {

        public Solicitud(
                String metodo,
                URI uri,
                Map<String, String> cabeceras) {

            this(
                    metodo,
                    uri,
                    cabeceras,
                    ""
            );
        }

        public Solicitud {

            metodo =
                    validarMetodo(
                            metodo
                    );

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

            if (cuerpo == null) {
                cuerpo = "";
            }

            if (
                    (
                            "GET".equals(metodo)
                                    || "DELETE".equals(metodo)
                    )
                            && !cuerpo.isEmpty()
            ) {

                throw new IllegalArgumentException(
                        "GET y DELETE no admiten cuerpo"
                );
            }
        }

        @Override
        public String toString() {

            return "Solicitud[metodo="
                    + metodo
                    + ", uri="
                    + uri
                    + ", cabeceras="
                    + cabeceras.keySet()
                    + ", cuerpoPresente="
                    + !cuerpo.isEmpty()
                    + "]";
        }
    }
}