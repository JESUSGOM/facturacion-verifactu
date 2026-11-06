package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class IdentidadInstalacionDesktopTest {

    @TempDir
    Path temporal;

    @Test
    void guardaYRecuperaIdentidadConTokenDpapi()
            throws Exception {

        requerirWindows();

        Path fichero =
                temporal.resolve(
                        "instalacion.properties"
                );

        String uuid =
                "11111111-1111-1111-1111-111111111111";

        String token =
                "token-prueba-super-secreto";

        IdentidadInstalacionDesktop.guardar(
                fichero,
                uuid,
                token
        );

        assertTrue(
                Files.isRegularFile(
                        fichero
                )
        );

        /*
         * El contenido fisico de un fichero Properties puede
         * escapar caracteres como ':'.
         *
         * Por tanto validamos el valor mediante Properties.load,
         * que es exactamente el mecanismo usado en produccion.
         */
        Properties persistidas =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                fichero,
                                StandardCharsets.UTF_8
                        )
        ) {

            persistidas.load(
                    reader
            );
        }

        assertEquals(
                uuid,
                persistidas.getProperty(
                        IdentidadInstalacionDesktop.CLAVE_ID
                )
        );

        String tokenProtegido =
                persistidas.getProperty(
                        IdentidadInstalacionDesktop.CLAVE_TOKEN
                );

        assertNotNull(
                tokenProtegido
        );

        assertTrue(
                ProteccionDpapiWindows.estaProtegido(
                        tokenProtegido
                )
        );

        String contenidoFisico =
                Files.readString(
                        fichero,
                        StandardCharsets.UTF_8
                );

        assertFalse(
                contenidoFisico.contains(
                        token
                )
        );

        IdentidadInstalacionDesktop.Credencial credencial =
                IdentidadInstalacionDesktop.cargar(
                        fichero
                );

        assertEquals(
                uuid,
                credencial.uuid()
        );

        assertEquals(
                token,
                credencial.token()
        );
    }

    @Test
    void normalizaUuid() {

        assertEquals(
                "11111111-1111-1111-1111-111111111111",
                IdentidadInstalacionDesktop.normalizarUuid(
                        " 11111111-1111-1111-1111-111111111111 "
                )
        );
    }

    @Test
    void noGeneraIdentidadSiFaltaFichero() {

        Path inexistente =
                temporal.resolve(
                        "no-existe.properties"
                );

        assertThrows(
                IllegalStateException.class,
                () ->
                        IdentidadInstalacionDesktop.cargar(
                                inexistente
                        )
        );

        assertFalse(
                Files.exists(
                        inexistente
                )
        );
    }

    @Test
    void rechazaTokenPersistidoEnClaro()
            throws Exception {

        requerirWindows();

        Path fichero =
                temporal.resolve(
                        "instalacion.properties"
                );

        Files.writeString(
                fichero,
                """
                installation.id=11111111-1111-1111-1111-111111111111
                installation.token=token-en-claro
                """,
                StandardCharsets.UTF_8
        );

        IllegalStateException error =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                IdentidadInstalacionDesktop.cargar(
                                        fichero
                                )
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "DPAPI"
                        )
        );
    }

    private static void requerirWindows() {

        assumeTrue(
                System.getProperty(
                                "os.name",
                                ""
                        )
                        .toLowerCase(
                                Locale.ROOT
                        )
                        .contains(
                                "windows"
                        )
        );
    }
}