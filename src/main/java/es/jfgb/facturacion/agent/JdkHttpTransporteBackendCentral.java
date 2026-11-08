package es.jfgb.facturacion.agent;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * Transporte HTTPS del agente hacia el backend central.
 *
 * La construccion del transporte no realiza conexiones.
 * La red solo se utiliza cuando se invoca ejecutar(...).
 *
 * Los tests pueden inyectar un Ejecutador y validar todo el
 * protocolo sin abrir sockets ni contactar sistemas externos.
 */
public final class JdkHttpTransporteBackendCentral
        implements ClienteBackendCentral.Transporte {

    static final Duration TIMEOUT_CONEXION =
            Duration.ofSeconds(
                    10
            );

    static final Duration TIMEOUT_PETICION =
            Duration.ofSeconds(
                    30
            );

    private final Ejecutador ejecutador;
    private final EjecutadorBinario ejecutadorBinario;

    public JdkHttpTransporteBackendCentral() {

        HttpClient cliente =
                crearClienteHttp();

        this.ejecutador =
                peticion -> {

                    HttpResponse<String> respuesta =
                            cliente.send(
                                    peticion,
                                    HttpResponse.BodyHandlers
                                            .ofString(
                                                StandardCharsets.UTF_8
                                            )
                            );

                    return new ResultadoHttp(
                            respuesta.statusCode(),
                            respuesta.body()
                    );
                };

        this.ejecutadorBinario =
                peticion -> {

                    HttpResponse<byte[]> respuesta =
                            cliente.send(
                                    peticion,
                                    HttpResponse.BodyHandlers
                                            .ofByteArray()
                            );

                    return new ResultadoHttpBinario(
                            respuesta.statusCode(),
                            respuesta.body(),
                            respuesta.headers()
                                    .firstValue(
                                            "Content-Type"
                                    )
                                    .orElse(
                                            ""
                                    ),
                            respuesta.headers()
                                    .firstValue(
                                            "Content-Disposition"
                                    )
                                    .orElse(
                                            ""
                                    )
                    );
                };
    }

    JdkHttpTransporteBackendCentral(
            Ejecutador ejecutador) {

        this(
                ejecutador,
                peticion -> {
                    throw new UnsupportedOperationException(
                            "Ejecutor binario no configurado"
                    );
                }
        );
    }

    JdkHttpTransporteBackendCentral(
            Ejecutador ejecutador,
            EjecutadorBinario ejecutadorBinario) {

        this.ejecutador =
                Objects.requireNonNull(
                        ejecutador,
                        "El ejecutador HTTP es obligatorio"
                );

        this.ejecutadorBinario =
                Objects.requireNonNull(
                        ejecutadorBinario,
                        "El ejecutador HTTP binario es obligatorio"
                );
    }

    static HttpClient crearClienteHttp() {

        return HttpClient.newBuilder()
                .connectTimeout(
                        TIMEOUT_CONEXION
                )
                .followRedirects(
                        HttpClient.Redirect.NEVER
                )
                .build();
    }

    @Override
    public ClienteBackendCentral.Respuesta ejecutar(
            ClienteBackendCentral.Solicitud solicitud)
            throws IOException, InterruptedException {

        HttpRequest peticion =
                crearPeticion(
                        solicitud
                );

        ResultadoHttp resultado =
                Objects.requireNonNull(
                        ejecutador.ejecutar(
                                peticion
                        ),
                        "El transporte HTTP no devolvio respuesta"
                );

        return new ClienteBackendCentral.Respuesta(
                resultado.estado(),
                resultado.cuerpo()
        );
    }

    @Override
    public ClienteBackendCentral.RespuestaBinaria ejecutarBinario(
            ClienteBackendCentral.Solicitud solicitud)
            throws IOException, InterruptedException {

        HttpRequest peticion =
                crearPeticion(
                        solicitud
                );

        ResultadoHttpBinario resultado =
                Objects.requireNonNull(
                        ejecutadorBinario.ejecutar(
                                peticion
                        ),
                        "El transporte HTTP binario no devolvio respuesta"
                );

        return new ClienteBackendCentral.RespuestaBinaria(
                resultado.estado(),
                resultado.cuerpo(),
                resultado.tipoContenido(),
                resultado.disposicionContenido()
        );
    }

    static HttpRequest crearPeticion(
            ClienteBackendCentral.Solicitud solicitud) {

        Objects.requireNonNull(
                solicitud,
                "La solicitud es obligatoria"
        );

        String metodo =
                solicitud.metodo();

        HttpRequest.BodyPublisher cuerpo =
                switch (metodo) {

                    case "GET",
                            "DELETE" ->
                            HttpRequest.BodyPublishers.noBody();

                    case "POST",
                            "PUT",
                            "PATCH" ->
                            HttpRequest.BodyPublishers.ofString(
                                    solicitud.cuerpo(),
                                    StandardCharsets.UTF_8
                            );

                    default ->
                            throw new IllegalArgumentException(
                                    "Metodo HTTP no permitido: "
                                            + metodo
                            );
                };

        URI uri =
                Objects.requireNonNull(
                        solicitud.uri(),
                        "La URI es obligatoria"
                );

        if (
                !"https".equalsIgnoreCase(
                        uri.getScheme()
                )
        ) {

            throw new IllegalArgumentException(
                    "El backend central debe utilizar HTTPS"
            );
        }

        if (
                uri.getHost() == null
                        || uri.getHost().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La URI central debe contener host"
            );
        }

        HttpRequest.Builder builder =
                HttpRequest.newBuilder()
                        .uri(
                                uri
                        )
                        .timeout(
                                TIMEOUT_PETICION
                        )
                        .method(
                                metodo,
                                cuerpo
                        );

        for (
                Map.Entry<String, String> cabecera :
                        solicitud.cabeceras().entrySet()
        ) {

            builder.header(
                    cabecera.getKey(),
                    cabecera.getValue()
            );
        }

        return builder.build();
    }
    @FunctionalInterface
    interface Ejecutador {

        ResultadoHttp ejecutar(
                HttpRequest peticion)
                throws IOException, InterruptedException;
    }

    @FunctionalInterface
    interface EjecutadorBinario {

        ResultadoHttpBinario ejecutar(
                HttpRequest peticion)
                throws IOException, InterruptedException;
    }

    record ResultadoHttpBinario(
            int estado,
            byte[] cuerpo,
            String tipoContenido,
            String disposicionContenido) {

        ResultadoHttpBinario {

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

    record ResultadoHttp(
            int estado,
            String cuerpo) {

        ResultadoHttp {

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
}