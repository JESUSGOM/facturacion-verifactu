package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupMysqlLocalCliTest {

    @TempDir
    Path temporal;

    @Test
    void detectaSoloArgumentoExplicito() {

        assertTrue(
                BackupMysqlLocalCli.solicitado(
                        new String[] {
                                "--otro",
                                BackupMysqlLocalCli.ARGUMENTO
                        }
                )
        );

        assertFalse(
                BackupMysqlLocalCli.solicitado(
                        null
                )
        );

        assertFalse(
                BackupMysqlLocalCli.solicitado(
                        new String[0]
                )
        );

        assertFalse(
                BackupMysqlLocalCli.solicitado(
                        new String[] {
                                "--gombeth.mysql-local"
                        }
                )
        );
    }

    @Test
    void usaDirectorioPredeterminadoLocalAppData() {

        Path resultado =
                BackupMysqlLocalCli
                        .directorioBackup(
                                new String[] {
                                        BackupMysqlLocalCli.ARGUMENTO
                                },
                                temporal.toString()
                        );

        assertEquals(
                temporal
                        .resolve(
                                "Gombeth Factura"
                        )
                        .resolve(
                                "backups"
                        )
                        .toAbsolutePath()
                        .normalize(),
                resultado
        );
    }

    @Test
    void permiteDirectorioExplicito() {

        Path destino =
                temporal.resolve(
                        "copias externas"
                );

        Path resultado =
                BackupMysqlLocalCli
                        .directorioBackup(
                                new String[] {
                                        BackupMysqlLocalCli.ARGUMENTO,
                                        BackupMysqlLocalCli
                                                .ARGUMENTO_DIRECTORIO
                                                + destino
                                },
                                "ignorado"
                        );

        assertEquals(
                destino
                        .toAbsolutePath()
                        .normalize(),
                resultado
        );
    }

    @Test
    void rechazaDirectorioExplicitoVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        BackupMysqlLocalCli
                                .directorioBackup(
                                        new String[] {
                                                BackupMysqlLocalCli.ARGUMENTO,
                                                BackupMysqlLocalCli
                                                        .ARGUMENTO_DIRECTORIO
                                                        + "   "
                                        },
                                        temporal.toString()
                                )
        );
    }

    @Test
    void passwordNuncaVaEnLineaDeComandos() {

        String password =
                "Password-super-secreta-2026!";

        ConfiguracionMysqlLocalDesktop.Credencial
                credencial =
                new ConfiguracionMysqlLocalDesktop.Credencial(
                        ConfiguracionMysqlLocalDesktop.URL_JDBC,
                        ConfiguracionMysqlLocalDesktop.USUARIO,
                        password
                );

        List<String> argumentos =
                BackupMysqlLocalCli
                        .argumentosMysqldump(
                                Path.of(
                                        "C:\\MySQL\\mysqldump.exe"
                                ),
                                credencial
                        );

        String linea =
                String.join(
                        " ",
                        argumentos
                );

        assertFalse(
                linea.contains(
                        password
                )
        );

        assertTrue(
                argumentos.contains(
                        "--user=gombeth_app"
                )
        );

        assertTrue(
                argumentos.contains(
                        "--single-transaction"
                )
        );

        assertTrue(
                argumentos.contains(
                        "--skip-lock-tables"
                )
        );

        assertTrue(
                argumentos.contains(
                        "--no-tablespaces"
                )
        );

        assertEquals(
                ConfiguracionMysqlLocalDesktop.BASE_DATOS,
                argumentos.get(
                        argumentos.size() - 1
                )
        );
    }

    @Test
    void conservaSoloLasUltimasTreintaCopias()
            throws Exception {

        for (int i = 0; i < 32; i++) {

            String nombre =
                    String.format(
                            "GombethFactura-20261123-12%02d00-000.sql",
                            i
                    );

            Path sql =
                    temporal.resolve(
                            nombre
                    );

            Path sha =
                    temporal.resolve(
                            nombre + ".sha256"
                    );

            Files.writeString(
                    sql,
                    "backup-" + i,
                    StandardCharsets.UTF_8
            );

            Files.writeString(
                    sha,
                    "sha-" + i,
                    StandardCharsets.UTF_8
            );
        }

        int eliminados =
                BackupMysqlLocalCli
                        .aplicarRetencion(
                                temporal,
                                30
                        );

        assertEquals(
                2,
                eliminados
        );

        long restantes;

        try (
                var stream =
                        Files.list(
                                temporal
                        )
        ) {

            restantes =
                    stream
                            .filter(
                                    path ->
                                            path
                                                    .getFileName()
                                                    .toString()
                                                    .endsWith(
                                                            ".sql"
                                                    )
                            )
                            .count();
        }

        assertEquals(
                30,
                restantes
        );

        assertFalse(
                Files.exists(
                        temporal.resolve(
                                "GombethFactura-20261123-120000-000.sql"
                        )
                )
        );

        assertFalse(
                Files.exists(
                        temporal.resolve(
                                "GombethFactura-20261123-120100-000.sql"
                        )
                )
        );

        assertFalse(
                Files.exists(
                        temporal.resolve(
                                "GombethFactura-20261123-120000-000.sql.sha256"
                        )
                )
        );

        assertTrue(
                Files.exists(
                        temporal.resolve(
                                "GombethFactura-20261123-123100-000.sql"
                        )
                )
        );

        assertTrue(
                Files.exists(
                        temporal.resolve(
                                "GombethFactura-20261123-123100-000.sql.sha256"
                        )
                )
        );
    }
    @Test
    void calculaSha256DelBackup() throws Exception {

        Path fichero =
                temporal.resolve(
                        "backup.sql"
                );

        Files.writeString(
                fichero,
                "abc",
                StandardCharsets.UTF_8
        );

        assertEquals(
                "BA7816BF8F01CFEA414140DE5DAE2223"
                        + "B00361A396177A9CB410FF61F20015AD",
                BackupMysqlLocalCli.sha256(
                        fichero
                )
        );
    }
}