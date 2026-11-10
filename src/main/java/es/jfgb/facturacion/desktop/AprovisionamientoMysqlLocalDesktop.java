package es.jfgb.facturacion.desktop;

import java.io.IOException;

import java.nio.file.Path;

import java.security.SecureRandom;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

import org.flywaydb.core.Flyway;

/**
 * Aprovisionamiento administrativo de MySQL 8.4 local.
 *
 * Este componente se ejecutara exclusivamente durante la
 * instalacion/configuracion inicial, nunca durante el uso normal
 * de Gombeth Factura.
 *
 * Responsabilidades:
 *
 *  - crear la BBDD GombethFactura;
 *  - ejecutar las migraciones Flyway empaquetadas;
 *  - crear el usuario runtime gombeth_app;
 *  - limitar ese usuario a SELECT/INSERT/UPDATE/DELETE;
 *  - limitarlo exclusivamente a conexiones locales.
 *
 * La persistencia DPAPI queda separada deliberadamente porque
 * debe ejecutarse bajo el usuario Windows que utilizara la
 * aplicacion, no necesariamente bajo la cuenta administrativa
 * que instala/configura MySQL.
 */
public final class AprovisionamientoMysqlLocalDesktop {

    static final String URL_ADMIN =
            "jdbc:mysql://127.0.0.1:3306/"
                    + "?sslMode=DISABLED"
                    + "&allowPublicKeyRetrieval=true"
                    + "&connectTimeout=5000"
                    + "&socketTimeout=5000";

    static final String URL_BASE_DATOS =
            ConfiguracionMysqlLocalDesktop.URL_JDBC;

    static final String UBICACION_FLYWAY =
            "classpath:db/migration";

    private static final SecureRandom ALEATORIO =
            new SecureRandom();

    private static final Pattern PASSWORD_GENERADA =
            Pattern.compile(
                    "^[A-Za-z0-9_-]{43}$"
            );

    private AprovisionamientoMysqlLocalDesktop() {
    }

    /**
     * Ejecuta el aprovisionamiento real.
     *
     * Este metodo SI contacta MySQL y por ello no se invoca
     * desde tests unitarios ni desde el arranque normal.
     */
    public static Resultado aprovisionarBaseDatos(
            String usuarioAdministrador,
            String passwordAdministrador)
            throws SQLException {

        validarAdministrador(
                usuarioAdministrador,
                passwordAdministrador
        );

        String passwordAplicacion =
                generarPasswordAplicacion();

        /*
         * Primero se crea exclusivamente la BBDD.
         */
        try (
                Connection conexion =
                        DriverManager.getConnection(
                                URL_ADMIN,
                                usuarioAdministrador,
                                passwordAdministrador
                        )
        ) {

            ejecutar(
                    conexion,
                    List.of(
                            sentenciaCrearBaseDatos()
                    )
            );
        }

        /*
         * Las migraciones se ejecutan con la cuenta administrativa.
         * El usuario runtime nunca recibe permisos DDL.
         */
        migrarEsquema(
                usuarioAdministrador,
                passwordAdministrador
        );

        /*
         * Solo despues de tener el esquema correctamente migrado
         * creamos/restringimos el usuario runtime.
         */
        try (
                Connection conexion =
                        DriverManager.getConnection(
                                URL_ADMIN,
                                usuarioAdministrador,
                                passwordAdministrador
                        )
        ) {

            ejecutar(
                    conexion,
                    sentenciasUsuarioAplicacion(
                            passwordAplicacion
                    )
            );
        }

        return new Resultado(
                ConfiguracionMysqlLocalDesktop.HOST,
                ConfiguracionMysqlLocalDesktop.PUERTO,
                ConfiguracionMysqlLocalDesktop.BASE_DATOS,
                ConfiguracionMysqlLocalDesktop.USUARIO,
                passwordAplicacion
        );
    }

    /**
     * Debe llamarse en el contexto del usuario Windows final.
     */
    public static void guardarCredencialUsuario(
            Path fichero,
            Resultado resultado)
            throws IOException {

        if (resultado == null) {

            throw new IllegalArgumentException(
                    "El resultado de aprovisionamiento no puede ser nulo."
            );
        }

        if (
                !ConfiguracionMysqlLocalDesktop.USUARIO.equals(
                        resultado.usuario()
                )
        ) {

            throw new IllegalArgumentException(
                    "El usuario MySQL no es el runtime esperado."
            );
        }

        ConfiguracionMysqlLocalDesktop.guardar(
                fichero,
                resultado.password()
        );
    }

    static String generarPasswordAplicacion() {

        byte[] bytes =
                new byte[32];

        ALEATORIO.nextBytes(
                bytes
        );

        String password =
                Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(
                                bytes
                        );

        if (
                !PASSWORD_GENERADA
                        .matcher(
                                password
                        )
                        .matches()
        ) {

            throw new IllegalStateException(
                    "La password generada no cumple el formato seguro."
            );
        }

        return password;
    }

    static String sentenciaCrearBaseDatos() {

        return """
                CREATE DATABASE IF NOT EXISTS `GombethFactura`
                CHARACTER SET utf8mb4
                COLLATE utf8mb4_0900_ai_ci
                """;
    }

    static List<String> sentenciasUsuarioAplicacion(
            String password) {

        validarPasswordGenerada(
                password
        );

        List<String> sentencias =
                new ArrayList<>();

        /*
         * Se crean ambos hosts locales para que la autenticacion
         * funcione de forma estable con y sin resolucion de nombres.
         *
         * Nunca se crea usuario '%'.
         */
        for (
                String host :
                List.of(
                        "127.0.0.1",
                        "localhost"
                )
        ) {

            String cuenta =
                    "'gombeth_app'@'"
                            + host
                            + "'";

            sentencias.add(
                    "CREATE USER IF NOT EXISTS "
                            + cuenta
                            + " IDENTIFIED BY '"
                            + password
                            + "'"
            );

            sentencias.add(
                    "ALTER USER "
                            + cuenta
                            + " IDENTIFIED BY '"
                            + password
                            + "'"
            );

            sentencias.add(
                    "REVOKE ALL PRIVILEGES, GRANT OPTION FROM "
                            + cuenta
            );

            sentencias.add(
                    "GRANT SELECT, INSERT, UPDATE, DELETE "
                            + "ON `GombethFactura`.* TO "
                            + cuenta
            );
        }

        return List.copyOf(
                sentencias
        );
    }

    private static void migrarEsquema(
            String usuarioAdministrador,
            String passwordAdministrador) {

        Flyway flyway =
                Flyway.configure()
                        .dataSource(
                                URL_BASE_DATOS,
                                usuarioAdministrador,
                                passwordAdministrador
                        )
                        .locations(
                                UBICACION_FLYWAY
                        )
                        .cleanDisabled(
                                true
                        )
                        .load();

        flyway.migrate();
    }

    private static void ejecutar(
            Connection conexion,
            List<String> sentencias)
            throws SQLException {

        if (conexion == null) {

            throw new IllegalArgumentException(
                    "La conexion MySQL no puede ser nula."
            );
        }

        try (
                Statement statement =
                        conexion.createStatement()
        ) {

            for (String sql : sentencias) {

                statement.execute(
                        sql
                );
            }
        }
    }

    private static void validarAdministrador(
            String usuario,
            String password) {

        if (
                usuario == null
                        || usuario.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El usuario administrador MySQL es obligatorio."
            );
        }

        if (
                password == null
                        || password.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La password administrativa MySQL es obligatoria."
            );
        }
    }

    private static void validarPasswordGenerada(
            String password) {

        if (
                password == null
                        || !PASSWORD_GENERADA
                        .matcher(
                                password
                        )
                        .matches()
        ) {

            throw new IllegalArgumentException(
                    "La password runtime no tiene el formato esperado."
            );
        }
    }

    public record Resultado(
            String host,
            int puerto,
            String baseDatos,
            String usuario,
            String password) {
    }
}