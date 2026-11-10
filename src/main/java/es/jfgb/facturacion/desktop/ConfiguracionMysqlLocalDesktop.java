package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;

import java.nio.charset.StandardCharsets;

import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

import java.util.Properties;

/**
 * Credencial del MySQL 8.4 local de Gombeth Factura.
 *
 * El servidor MySQL comercial escucha exclusivamente en
 * 127.0.0.1 y no expone el puerto 3306 a la red.
 *
 * La password nunca se persiste en claro. Se protege mediante
 * Windows DPAPI y solo se entrega a Spring como propiedad de
 * sistema durante el arranque del proceso.
 */
public final class ConfiguracionMysqlLocalDesktop {

    public static final String HOST =
            "127.0.0.1";

    public static final int PUERTO =
            3306;

    public static final String BASE_DATOS =
            "GombethFactura";

    public static final String USUARIO =
            "gombeth_app";

    public static final String URL_JDBC =
            "jdbc:mysql://127.0.0.1:3306/GombethFactura"
                    + "?sslMode=DISABLED"
                    + "&allowPublicKeyRetrieval=true"
                    + "&connectTimeout=5000"
                    + "&socketTimeout=5000";

    static final String CLAVE_URL =
            "spring.datasource.url";

    static final String CLAVE_USUARIO =
            "spring.datasource.username";

    static final String CLAVE_PASSWORD =
            "spring.datasource.password";

    private static final String NOMBRE_FICHERO =
            "mysql-local.properties";

    private ConfiguracionMysqlLocalDesktop() {
    }

    public static void prepararSiNecesario(
            String[] args)
            throws IOException {

        if (
                !PerfilMysqlLocalDesktop
                        .activo(
                                args
                        )
        ) {
            return;
        }

        preparar(
                rutaPredeterminada()
        );
    }

    static void preparar(
            Path fichero)
            throws IOException {

        Credencial credencial =
                cargar(
                        fichero
                );

        System.setProperty(
                CLAVE_URL,
                credencial.url()
        );

        System.setProperty(
                CLAVE_USUARIO,
                credencial.usuario()
        );

        System.setProperty(
                CLAVE_PASSWORD,
                credencial.password()
        );

        /*
         * El esquema se aprovisiona antes del primer arranque
         * comercial. La aplicacion normal nunca modifica DDL.
         */
        System.setProperty(
                "spring.jpa.hibernate.ddl-auto",
                "validate"
        );

        System.setProperty(
                "spring.flyway.enabled",
                "false"
        );

        System.setProperty(
                "spring.flyway.clean-disabled",
                "true"
        );
    }

    public static Path rutaPredeterminada() {

        String localAppData =
                System.getenv(
                        "LOCALAPPDATA"
                );

        if (
                localAppData == null
                        || localAppData.isBlank()
        ) {

            throw new IllegalStateException(
                    "LOCALAPPDATA no esta disponible."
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
            String password)
            throws IOException {

        if (fichero == null) {

            throw new IllegalArgumentException(
                    "El fichero de credenciales no puede ser nulo."
            );
        }

        if (
                password == null
                        || password.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La password MySQL local no puede estar vacia."
            );
        }

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                CLAVE_URL,
                URL_JDBC
        );

        propiedades.setProperty(
                CLAVE_USUARIO,
                USUARIO
        );

        propiedades.setProperty(
                CLAVE_PASSWORD,
                ProteccionDpapiWindows
                        .proteger(
                                password
                        )
        );

        Path directorio =
                fichero.getParent();

        if (directorio == null) {

            throw new IllegalArgumentException(
                    "El fichero debe tener directorio padre."
            );
        }

        Files.createDirectories(
                directorio
        );

        Path temporal =
                fichero.resolveSibling(
                        fichero.getFileName()
                                + ".tmp"
                );

        try (
                Writer writer =
                        Files.newBufferedWriter(
                                temporal,
                                StandardCharsets.UTF_8,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.TRUNCATE_EXISTING,
                                StandardOpenOption.WRITE
                        )
        ) {

            propiedades.store(
                    writer,
                    "Gombeth Factura - credencial MySQL local"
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
        catch (AtomicMoveNotSupportedException e) {

            Files.move(
                    temporal,
                    fichero,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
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
                    "No existe la credencial MySQL local."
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

        String url =
                propiedades.getProperty(
                        CLAVE_URL
                );

        String usuario =
                propiedades.getProperty(
                        CLAVE_USUARIO
                );

        String passwordProtegido =
                propiedades.getProperty(
                        CLAVE_PASSWORD
                );

        if (!URL_JDBC.equals(url)) {

            throw new IllegalStateException(
                    "La URL MySQL local no es la esperada."
            );
        }

        if (!USUARIO.equals(usuario)) {

            throw new IllegalStateException(
                    "El usuario MySQL local no es el esperado."
            );
        }

        if (
                !ProteccionDpapiWindows
                        .estaProtegido(
                                passwordProtegido
                        )
        ) {

            throw new IllegalStateException(
                    "La password MySQL local no esta protegida con DPAPI."
            );
        }

        String password =
                ProteccionDpapiWindows
                        .desproteger(
                                passwordProtegido
                        );

        if (
                password == null
                        || password.isBlank()
        ) {

            throw new IllegalStateException(
                    "La password MySQL local recuperada esta vacia."
            );
        }

        return new Credencial(
                url,
                usuario,
                password
        );
    }

    public record Credencial(
            String url,
            String usuario,
            String password) {
    }
}