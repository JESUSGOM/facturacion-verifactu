package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.InputStream;

import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

/**
 * Copia logica de seguridad de la BBDD MySQL local.
 *
 * Se ejecuta exclusivamente mediante un argumento administrativo
 * explicito. No arranca Spring ni realiza ninguna operacion AEAT.
 *
 * La password se recupera desde mysql-local.properties mediante
 * Windows DPAPI. Nunca se incluye en la linea de comandos ni se
 * imprime. Se entrega unicamente al proceso hijo mysqldump mediante
 * su entorno temporal.
 */
public final class BackupMysqlLocalCli {

    public static final String ARGUMENTO =
            "--gombeth.mysql-local.backup";

    public static final String ARGUMENTO_DIRECTORIO =
            "--gombeth.mysql-local.backup-dir=";

    static final String NOMBRE_BASE =
            ConfiguracionMysqlLocalDesktop.BASE_DATOS;

    static final int MAX_BACKUPS =
            30;

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern(
                    "yyyyMMdd-HHmmss-SSS"
            );

    private BackupMysqlLocalCli() {
    }

    public static boolean solicitado(
            String[] args) {

        if (args == null) {
            return false;
        }

        for (String argumento : args) {

            if (ARGUMENTO.equals(argumento)) {
                return true;
            }
        }

        return false;
    }

    public static void ejecutar(
            String[] args)
            throws Exception {

        Path directorio =
                directorioBackup(
                        args,
                        System.getenv(
                                "LOCALAPPDATA"
                        )
                );

        Files.createDirectories(
                directorio
        );

        Path mysqldump =
                localizarMysqldump(
                        System.getenv(
                                "ProgramFiles"
                        )
                );

        ConfiguracionMysqlLocalDesktop.Credencial
                credencial =
                ConfiguracionMysqlLocalDesktop
                        .cargar(
                                ConfiguracionMysqlLocalDesktop
                                        .rutaPredeterminada()
                        );

        String marcaTemporal =
                LocalDateTime.now()
                        .format(
                                FORMATO_FECHA
                        );

        String nombre =
                "GombethFactura-"
                        + marcaTemporal
                        + ".sql";

        Path destino =
                directorio.resolve(
                        nombre
                );

        Path temporal =
                directorio.resolve(
                        nombre + ".part"
                );

        Path errorTemporal =
                directorio.resolve(
                        nombre + ".err"
                );

        Path shaFile =
                directorio.resolve(
                        nombre + ".sha256"
                );

        Files.deleteIfExists(
                temporal
        );

        Files.deleteIfExists(
                errorTemporal
        );

        ProcessBuilder proceso =
                new ProcessBuilder(
                        argumentosMysqldump(
                                mysqldump,
                                credencial
                        )
                );

        /*
         * MYSQL_PWD solo existe en el entorno del proceso hijo.
         * No se añade a la linea de comandos y no se persiste
         * en application.properties ni en el backup.
         */
        proceso.environment()
                .put(
                        "MYSQL_PWD",
                        credencial.password()
                );

        proceso.redirectOutput(
                temporal.toFile()
        );

        proceso.redirectError(
                errorTemporal.toFile()
        );

        boolean completado =
                false;

        try {

            Process hijo =
                    proceso.start();

            int codigo =
                    hijo.waitFor();

            if (codigo != 0) {

                String error =
                        leerErrorSeguro(
                                errorTemporal
                        );

                throw new IllegalStateException(
                        "mysqldump fallo. ExitCode="
                                + codigo
                                + (
                                    error.isBlank()
                                        ? ""
                                        : ". " + error
                                )
                );
            }

            if (
                    !Files.isRegularFile(
                            temporal
                    )
                            || Files.size(
                                    temporal
                            ) < 100
            ) {

                throw new IllegalStateException(
                        "mysqldump no genero un backup valido."
                );
            }

            moverAtomico(
                    temporal,
                    destino
            );

            String sha256 =
                    sha256(
                            destino
                    );

            Files.writeString(
                    shaFile,
                    sha256
                            + "  "
                            + destino.getFileName()
                            + System.lineSeparator(),
                    StandardCharsets.US_ASCII
            );

            completado =
                    true;

            int eliminados =
                    0;

            try {

                eliminados =
                        aplicarRetencion(
                                directorio,
                                MAX_BACKUPS
                        );
            }
            catch (IOException e) {

                System.err.println(
                        "ADVERTENCIA RETENCION BACKUP: "
                                + e.getMessage()
                );
            }

            System.out.println(
                    "BACKUP MYSQL LOCAL: OK"
            );

            System.out.println(
                    "BBDD: "
                            + NOMBRE_BASE
            );

            System.out.println(
                    "ARCHIVO: "
                            + destino
            );

            System.out.println(
                    "BYTES: "
                            + Files.size(
                                    destino
                            )
            );

            System.out.println(
                    "SHA256: "
                            + sha256
            );

            System.out.println(
                    "RETENCION: "
                            + MAX_BACKUPS
            );

            System.out.println(
                    "BACKUPS ELIMINADOS: "
                            + eliminados
            );
        }
        finally {

            /*
             * Nunca conservar una copia parcial.
             */
            if (!completado) {

                Files.deleteIfExists(
                        temporal
                );

                Files.deleteIfExists(
                        shaFile
                );
            }

            Files.deleteIfExists(
                    errorTemporal
            );
        }
    }

    static Path directorioBackup(
            String[] args,
            String localAppData) {

        if (args != null) {

            for (String argumento : args) {

                if (
                        argumento != null
                                && argumento.startsWith(
                                        ARGUMENTO_DIRECTORIO
                                )
                ) {

                    String valor =
                            argumento.substring(
                                    ARGUMENTO_DIRECTORIO
                                            .length()
                            )
                                    .trim();

                    if (valor.isBlank()) {

                        throw new IllegalArgumentException(
                                "El directorio de backup esta vacio."
                        );
                    }

                    return Path.of(
                            valor
                    )
                            .toAbsolutePath()
                            .normalize();
                }
            }
        }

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
                "backups"
        )
                .toAbsolutePath()
                .normalize();
    }

    static Path localizarMysqldump(
            String programFiles) {

        if (
                programFiles == null
                        || programFiles.isBlank()
        ) {

            throw new IllegalStateException(
                    "ProgramFiles no esta disponible."
            );
        }

        Path ejecutable =
                Path.of(
                        programFiles,
                        "MySQL",
                        "MySQL Server 8.4",
                        "bin",
                        "mysqldump.exe"
                );

        if (
                !Files.isRegularFile(
                        ejecutable
                )
        ) {

            throw new IllegalStateException(
                    "No existe mysqldump.exe: "
                            + ejecutable
            );
        }

        return ejecutable;
    }

    static List<String> argumentosMysqldump(
            Path ejecutable,
            ConfiguracionMysqlLocalDesktop.Credencial
                    credencial) {

        if (ejecutable == null) {
            throw new IllegalArgumentException(
                    "mysqldump es obligatorio."
            );
        }

        if (credencial == null) {
            throw new IllegalArgumentException(
                    "La credencial MySQL es obligatoria."
            );
        }

        List<String> argumentos =
                new ArrayList<>();

        argumentos.add(
                ejecutable.toString()
        );

        argumentos.add(
                "--host=127.0.0.1"
        );

        argumentos.add(
                "--port=3306"
        );

        argumentos.add(
                "--protocol=tcp"
        );

        argumentos.add(
                "--user="
                        + credencial.usuario()
        );

        /*
         * El usuario runtime tiene privilegios DML.
         * Estas opciones permiten una copia consistente de las
         * tablas InnoDB sin requerir LOCK TABLES, PROCESS,
         * TRIGGER, EVENT ni privilegios administrativos.
         */
        argumentos.add(
                "--single-transaction"
        );

        argumentos.add(
                "--quick"
        );

        argumentos.add(
                "--skip-lock-tables"
        );

        argumentos.add(
                "--skip-add-locks"
        );

        argumentos.add(
                "--no-tablespaces"
        );

        argumentos.add(
                "--skip-triggers"
        );

        argumentos.add(
                "--skip-events"
        );

        argumentos.add(
                "--skip-routines"
        );

        argumentos.add(
                "--set-gtid-purged=OFF"
        );

        argumentos.add(
                "--default-character-set=utf8mb4"
        );

        argumentos.add(
                "--hex-blob"
        );

        argumentos.add(
                "--ssl-mode=DISABLED"
        );

        argumentos.add(
                NOMBRE_BASE
        );

        return List.copyOf(
                argumentos
        );
    }

    static int aplicarRetencion(
            Path directorio,
            int maxBackups)
            throws IOException {

        if (
                directorio == null
                        || !Files.isDirectory(
                                directorio
                        )
        ) {

            throw new IllegalArgumentException(
                    "El directorio de backups no es valido."
            );
        }

        if (maxBackups < 1) {

            throw new IllegalArgumentException(
                    "La retencion debe ser al menos 1."
            );
        }

        List<Path> backups;

        try (
                Stream<Path> stream =
                        Files.list(
                                directorio
                        )
        ) {

            backups =
                    stream
                            .filter(
                                    Files::isRegularFile
                            )
                            .filter(
                                    path ->
                                            path
                                                    .getFileName()
                                                    .toString()
                                                    .matches(
                                                            "GombethFactura-"
                                                                    + "\\d{8}-"
                                                                    + "\\d{6}-"
                                                                    + "\\d{3}"
                                                                    + "\\.sql"
                                                    )
                            )
                            .sorted(
                                    Comparator
                                            .comparing(
                                                    (Path path) ->
                                                            path
                                                                    .getFileName()
                                                                    .toString()
                                            )
                                            .reversed()
                            )
                            .toList();
        }

        int eliminados =
                0;

        for (
                int i = maxBackups;
                i < backups.size();
                i++
        ) {

            Path sql =
                    backups.get(
                            i
                    );

            Path sha =
                    sql.resolveSibling(
                            sql.getFileName()
                                    + ".sha256"
                    );

            Files.deleteIfExists(
                    sql
            );

            Files.deleteIfExists(
                    sha
            );

            eliminados++;
        }

        return eliminados;
    }
    static String sha256(
            Path fichero)
            throws IOException,
            NoSuchAlgorithmException {

        MessageDigest digest =
                MessageDigest.getInstance(
                        "SHA-256"
                );

        try (
                InputStream input =
                        Files.newInputStream(
                                fichero
                        )
        ) {

            byte[] buffer =
                    new byte[8192];

            int leidos;

            while (
                    (
                        leidos =
                            input.read(
                                    buffer
                            )
                    ) >= 0
            ) {

                if (leidos > 0) {

                    digest.update(
                            buffer,
                            0,
                            leidos
                    );
                }
            }
        }

        return HexFormat.of()
                .withUpperCase()
                .formatHex(
                        digest.digest()
                );
    }

    private static String leerErrorSeguro(
            Path error)
            throws IOException {

        if (
                !Files.isRegularFile(
                        error
                )
        ) {
            return "";
        }

        String texto =
                Files.readString(
                        error,
                        StandardCharsets.UTF_8
                )
                        .replace(
                                '\r',
                                ' '
                        )
                        .replace(
                                '\n',
                                ' '
                        )
                        .trim();

        if (texto.length() > 1000) {

            return texto.substring(
                    0,
                    1000
            );
        }

        return texto;
    }

    private static void moverAtomico(
            Path origen,
            Path destino)
            throws IOException {

        try {

            Files.move(
                    origen,
                    destino,
                    StandardCopyOption.ATOMIC_MOVE
            );
        }
        catch (
                AtomicMoveNotSupportedException e
        ) {

            Files.move(
                    origen,
                    destino
            );
        }
    }
}