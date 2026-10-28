package es.jfgb.facturacion.desktop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class CredencialesDesktopTest {

    @TempDir
    Path temporal;

    @AfterEach
    void limpiar() {

        System.clearProperty(
                CredencialesDesktop.CLAVE_PASSWORD
        );
    }

    @Test
    void descifraDpapiSoloEnMemoria()
            throws Exception {

        requerirWindows();

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        String protegido =
                ProteccionDpapiWindows.proteger(
                        "clave-prueba"
                );

        Properties propiedades =
                propiedadesDesktop(
                        protegido
                );

        guardar(
                configuracion,
                propiedades
        );

        CredencialesDesktop.preparar(
                configuracion,
                new String[0]
        );

        assertEquals(
                "clave-prueba",
                System.getProperty(
                        CredencialesDesktop
                                .CLAVE_PASSWORD
                )
        );

        Properties resultado =
                cargar(
                        configuracion
                );

        assertEquals(
                protegido,
                resultado.getProperty(
                        CredencialesDesktop
                                .CLAVE_PASSWORD
                )
        );
    }

    @Test
    void migraPasswordPlanoADpapi()
            throws Exception {

        requerirWindows();

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        Properties propiedades =
                propiedadesDesktop(
                        "clave-antigua"
                );

        guardar(
                configuracion,
                propiedades
        );

        CredencialesDesktop.preparar(
                configuracion,
                new String[0]
        );

        assertEquals(
                "clave-antigua",
                System.getProperty(
                        CredencialesDesktop
                                .CLAVE_PASSWORD
                )
        );

        Properties resultado =
                cargar(
                        configuracion
                );

        String almacenado =
                resultado.getProperty(
                        CredencialesDesktop
                                .CLAVE_PASSWORD
                );

        assertNotEquals(
                "clave-antigua",
                almacenado
        );

        assertTrue(
                ProteccionDpapiWindows
                        .estaProtegido(
                                almacenado
                        )
        );

        assertEquals(
                "clave-antigua",
                ProteccionDpapiWindows
                        .desproteger(
                                almacenado
                        )
        );
    }

    @Test
    void noInterfiereFueraDelPerfilDesktop()
            throws Exception {

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                CredencialesDesktop.CLAVE_PASSWORD,
                "clave-desarrollo"
        );

        guardar(
                configuracion,
                propiedades
        );

        CredencialesDesktop.preparar(
                configuracion,
                new String[0]
        );

        assertNull(
                System.getProperty(
                        CredencialesDesktop
                                .CLAVE_PASSWORD
                )
        );

        assertEquals(
                "clave-desarrollo",
                cargar(
                        configuracion
                ).getProperty(
                        CredencialesDesktop
                                .CLAVE_PASSWORD
                )
        );
    }

    @Test
    void corrigeIdentidadProductorManipulada()
            throws Exception {

        requerirWindows();

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        Properties propiedades =
                propiedadesDesktop(
                        ProteccionDpapiWindows.proteger(
                                "clave-prueba"
                        )
                );

        propiedades.setProperty(
                "verifactu.sistema.nombre-razon",
                "PRODUCTOR MANIPULADO"
        );

        propiedades.setProperty(
                "verifactu.sistema.nif",
                "X0000000X"
        );

        propiedades.setProperty(
                "verifactu.sistema.nombre-sistema",
                "OTRO PROGRAMA"
        );

        propiedades.setProperty(
                "verifactu.sistema.id-sistema",
                "XX"
        );

        propiedades.setProperty(
                "verifactu.sistema.version",
                "999.999"
        );

        propiedades.setProperty(
                "verifactu.sistema.solo-verifactu",
                "N"
        );

        propiedades.setProperty(
                "verifactu.sistema.multi-ot",
                "N"
        );

        guardar(
                configuracion,
                propiedades
        );

        CredencialesDesktop.preparar(
                configuracion,
                new String[0]
        );

        Properties resultado =
                cargar(
                        configuracion
                );

        assertEquals(
                IdentidadProductorSif.NOMBRE_RAZON,
                resultado.getProperty(
                        "verifactu.sistema.nombre-razon"
                )
        );

        assertEquals(
                IdentidadProductorSif.NIF,
                resultado.getProperty(
                        "verifactu.sistema.nif"
                )
        );

        assertEquals(
                IdentidadProductorSif.NOMBRE_SISTEMA,
                resultado.getProperty(
                        "verifactu.sistema.nombre-sistema"
                )
        );

        assertEquals(
                IdentidadProductorSif.ID_SISTEMA,
                resultado.getProperty(
                        "verifactu.sistema.id-sistema"
                )
        );

        assertEquals(
                IdentidadProductorSif.VERSION,
                resultado.getProperty(
                        "verifactu.sistema.version"
                )
        );

        assertEquals(
                "S",
                resultado.getProperty(
                        "verifactu.sistema.solo-verifactu"
                )
        );

        assertEquals(
                "S",
                resultado.getProperty(
                        "verifactu.sistema.multi-ot"
                )
        );
    }
    private static Properties propiedadesDesktop(
            String password) {

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                "spring.profiles.active",
                "prod,desktop"
        );

        propiedades.setProperty(
                CredencialesDesktop.CLAVE_PASSWORD,
                password
        );

        return propiedades;
    }

    private static void guardar(
            Path archivo,
            Properties propiedades)
            throws IOException {

        try (
                Writer writer =
                        Files.newBufferedWriter(
                                archivo,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.store(
                    writer,
                    "test"
            );
        }
    }

    private static Properties cargar(
            Path archivo)
            throws IOException {

        Properties propiedades =
                new Properties();

        try (
                Reader reader =
                        Files.newBufferedReader(
                                archivo,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.load(
                    reader
            );
        }

        return propiedades;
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