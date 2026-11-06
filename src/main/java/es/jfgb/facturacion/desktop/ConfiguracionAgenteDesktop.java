package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/**
 * Configuracion local del futuro agente multitenant.
 *
 * Contiene exclusivamente la direccion HTTPS del backend
 * central.
 *
 * La identidad y el token de instalacion permanecen separados
 * en instalacion.properties; el token sigue protegido con
 * DPAPI y no se duplica en este fichero.
 *
 * Esta clase no realiza conexiones de red.
 */
public final class ConfiguracionAgenteDesktop {

    static final String NOMBRE_FICHERO =
            "agente.properties";

    static final String CLAVE_URL_CENTRAL =
            "central.base-url";

    private ConfiguracionAgenteDesktop() {
    }

    public static Path rutaPorDefecto() {

        String localAppData =
                System.getenv(
                        "LOCALAPPDATA"
                );

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {

            throw new IllegalStateException(
                    "LOCALAPPDATA no esta disponible"
            );
        }

        return Path.of(
                localAppData,
                "Gombeth Factura",
                "config",
                NOMBRE_FICHERO
        );
    }

    public static void guardar(
            Path fichero,
            String urlCentral)
            throws IOException {

        if (fichero == null) {

            throw new IllegalArgumentException(
                    "El fichero de configuracion "
                            + "no puede ser nulo"
            );
        }

        URI central =
                validarUrlCentral(
                        urlCentral
                );

        Path directorio =
                fichero.toAbsolutePath()
                        .getParent();

        if (directorio == null) {

            throw new IllegalArgumentException(
                    "El fichero de configuracion "
                            + "debe tener directorio"
            );
        }

        Files.createDirectories(
                directorio
        );

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                CLAVE_URL_CENTRAL,
                central.toString()
        );

        Path temporal =
                Files.createTempFile(
                        directorio,
                        "agente-",
                        ".tmp"
                );

        boolean movido =
                false;

        try {

            try (
                    Writer writer =
                            Files.newBufferedWriter(
                                    temporal,
                                    StandardCharsets.UTF_8
                            )
            ) {

                propiedades.store(
                        writer,
                        "Gombeth Factura - agente multitenant"
                );
            }

            try {

                Files.move(
                        temporal,
                        fichero,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            }
            catch (
                    AtomicMoveNotSupportedException e
            ) {

                Files.move(
                        temporal,
                        fichero,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            movido =
                    true;
        }
        finally {

            if (!movido) {

                Files.deleteIfExists(
                        temporal
                );
            }
        }
    }

    public static Configuracion cargarPorDefecto()
            throws IOException {

        return cargar(
                rutaPorDefecto(),
                IdentidadInstalacionDesktop
                        .rutaPorDefecto()
        );
    }

    public static Configuracion cargar(
            Path ficheroConfiguracion,
            Path ficheroIdentidad)
            throws IOException {

        if (
                ficheroConfiguracion == null
                        || !Files.isRegularFile(
                                ficheroConfiguracion
                        )
        ) {

            throw new IllegalStateException(
                    "El agente no esta configurado"
            );
        }

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                ficheroConfiguracion,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(
                    reader
            );
        }

        URI central =
                validarUrlCentral(
                        propiedades.getProperty(
                                CLAVE_URL_CENTRAL
                        )
                );

        IdentidadInstalacionDesktop.Credencial credencial =
                IdentidadInstalacionDesktop.cargar(
                        ficheroIdentidad
                );

        return new Configuracion(
                central,
                credencial
        );
    }

    static URI validarUrlCentral(
            String valor) {

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La URL del backend central "
                            + "es obligatoria"
            );
        }

        URI uri;

        try {

            uri =
                    URI.create(
                            valor.trim()
                    )
                    .normalize();
        }
        catch (IllegalArgumentException e) {

            throw new IllegalArgumentException(
                    "La URL del backend central "
                            + "no es valida",
                    e
            );
        }

        if (
                uri.getScheme() == null
                        || !"https".equalsIgnoreCase(
                                uri.getScheme()
                        )
        ) {

            throw new IllegalArgumentException(
                    "El backend central debe usar HTTPS"
            );
        }

        if (
                uri.getHost() == null
                        || uri.getHost().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La URL del backend central "
                            + "debe contener host"
            );
        }

        if (uri.getUserInfo() != null) {

            throw new IllegalArgumentException(
                    "La URL central no puede contener "
                            + "credenciales"
            );
        }

        if (uri.getQuery() != null) {

            throw new IllegalArgumentException(
                    "La URL central no puede contener query"
            );
        }

        if (uri.getFragment() != null) {

            throw new IllegalArgumentException(
                    "La URL central no puede contener fragmento"
            );
        }

        return uri;
    }

    public record Configuracion(
            URI baseUrl,
            IdentidadInstalacionDesktop.Credencial
                    credencial) {

        public Configuracion {

            if (baseUrl == null) {

                throw new IllegalArgumentException(
                        "La URL central no puede ser nula"
                );
            }

            if (credencial == null) {

                throw new IllegalArgumentException(
                        "La identidad de instalacion "
                                + "no puede ser nula"
                );
            }
        }
    }
}