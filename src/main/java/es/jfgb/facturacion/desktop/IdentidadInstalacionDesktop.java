package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.UUID;

/**
 * Credenciales locales que identifican una instalacion cliente
 * frente al futuro backend central multitenant.
 *
 * El UUID no es secreto.
 *
 * El token nunca se persiste en claro. Se protege mediante
 * DPAPI de Windows y queda ligado al usuario Windows que
 * ejecuta Gombeth Factura.
 *
 * Esta clase no realiza ninguna conexion de red.
 */
public final class IdentidadInstalacionDesktop {

    static final String NOMBRE_FICHERO =
            "instalacion.properties";

    static final String CLAVE_ID =
            "installation.id";

    static final String CLAVE_TOKEN =
            "installation.token";

    private IdentidadInstalacionDesktop() {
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

    /*
     * Guarda exclusivamente credenciales recibidas del
     * aprovisionamiento central.
     *
     * Esta clase no genera UUID ni token.
     */
    public static void guardar(
            Path fichero,
            String uuid,
            String token)
            throws IOException {

        if (fichero == null) {

            throw new IllegalArgumentException(
                    "El fichero de identidad no puede ser nulo"
            );
        }

        String uuidNormalizado =
                normalizarUuid(
                        uuid
                );

        if (
                token == null
                        || token.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El token de instalacion es obligatorio"
            );
        }

        Path directorio =
                fichero.toAbsolutePath()
                        .getParent();

        if (directorio == null) {

            throw new IllegalArgumentException(
                    "El fichero de identidad debe tener directorio"
            );
        }

        Files.createDirectories(
                directorio
        );

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                CLAVE_ID,
                uuidNormalizado
        );

        propiedades.setProperty(
                CLAVE_TOKEN,
                ProteccionDpapiWindows.proteger(
                        token
                )
        );

        Path temporal =
                Files.createTempFile(
                        directorio,
                        "instalacion-",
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
                        "Gombeth Factura - identidad de instalacion"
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

    public static Credencial cargarPorDefecto()
            throws IOException {

        return cargar(
                rutaPorDefecto()
        );
    }

    public static Credencial cargar(
            Path fichero)
            throws IOException {

        if (
                fichero == null
                        || !Files.isRegularFile(
                                fichero
                        )
        ) {

            throw new IllegalStateException(
                    "La instalacion no esta aprovisionada"
            );
        }

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                fichero,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(
                    reader
            );
        }

        String uuid =
                normalizarUuid(
                        propiedades.getProperty(
                                CLAVE_ID
                        )
                );

        String tokenProtegido =
                propiedades.getProperty(
                        CLAVE_TOKEN
                );

        if (
                !ProteccionDpapiWindows
                        .estaProtegido(
                                tokenProtegido
                        )
        ) {

            throw new IllegalStateException(
                    "El token de instalacion no esta "
                            + "protegido mediante DPAPI"
            );
        }

        String token =
                ProteccionDpapiWindows
                        .desproteger(
                                tokenProtegido
                        );

        if (
                token == null
                        || token.isBlank()
        ) {

            throw new IllegalStateException(
                    "El token de instalacion esta vacio"
            );
        }

        return new Credencial(
                uuid,
                token
        );
    }

    static String normalizarUuid(
            String valor) {

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El UUID de instalacion es obligatorio"
            );
        }

        return UUID.fromString(
                        valor.trim()
                )
                .toString();
    }

    public record Credencial(
            String uuid,
            String token) {

        public Credencial {

            if (
                    uuid == null
                            || uuid.isBlank()
            ) {

                throw new IllegalArgumentException(
                        "El UUID no puede estar vacio"
                );
            }

            if (
                    token == null
                            || token.isBlank()
            ) {

                throw new IllegalArgumentException(
                        "El token no puede estar vacio"
                );
            }
        }
    }
}