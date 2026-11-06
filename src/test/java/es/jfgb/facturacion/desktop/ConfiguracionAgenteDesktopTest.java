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

class ConfiguracionAgenteDesktopTest {

    @TempDir
    Path temporal;

    @Test
    void guardaUrlHttpsSinDuplicarToken()
            throws Exception {

        Path configuracion =
                temporal.resolve(
                        "agente.properties"
                );

        ConfiguracionAgenteDesktop.guardar(
                configuracion,
                "https://central.example.test"
        );

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                configuracion,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(
                    reader
            );
        }

        assertEquals(
                "https://central.example.test",
                propiedades.getProperty(
                        ConfiguracionAgenteDesktop
                                .CLAVE_URL_CENTRAL
                )
        );

        assertNull(
                propiedades.getProperty(
                        "installation.token"
                )
        );

        assertNull(
                propiedades.getProperty(
                        "installation.id"
                )
        );
    }

    @Test
    void cargaUrlEIdentidadSeparadas()
            throws Exception {

        requerirWindows();

        Path configuracion =
                temporal.resolve(
                        "agente.properties"
                );

        Path identidad =
                temporal.resolve(
                        "instalacion.properties"
                );

        String uuid =
                "11111111-1111-1111-1111-111111111111";

        String token =
                "token-secreto-prueba";

        ConfiguracionAgenteDesktop.guardar(
                configuracion,
                "https://central.example.test"
        );

        IdentidadInstalacionDesktop.guardar(
                identidad,
                uuid,
                token
        );

        ConfiguracionAgenteDesktop.Configuracion resultado =
                ConfiguracionAgenteDesktop.cargar(
                        configuracion,
                        identidad
                );

        assertEquals(
                "https://central.example.test",
                resultado.baseUrl()
                        .toString()
        );

        assertEquals(
                uuid,
                resultado.credencial()
                        .uuid()
        );

        assertEquals(
                token,
                resultado.credencial()
                        .token()
        );

        String ficheroAgente =
                Files.readString(
                        configuracion,
                        StandardCharsets.UTF_8
                );

        assertFalse(
                ficheroAgente.contains(
                        token
                )
        );
    }

    @Test
    void rechazaHttp() {

        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                ConfiguracionAgenteDesktop
                                        .validarUrlCentral(
                                                "http://central.example.test"
                                        )
                );

        assertTrue(
                error.getMessage()
                        .contains(
                                "HTTPS"
                        )
        );
    }

    @Test
    void rechazaCredencialesEnUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ConfiguracionAgenteDesktop
                                .validarUrlCentral(
                                        "https://usuario:clave@central.example.test"
                                )
        );
    }

    @Test
    void rechazaQueryYFragmento() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ConfiguracionAgenteDesktop
                                .validarUrlCentral(
                                        "https://central.example.test?x=1"
                                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ConfiguracionAgenteDesktop
                                .validarUrlCentral(
                                        "https://central.example.test#seccion"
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