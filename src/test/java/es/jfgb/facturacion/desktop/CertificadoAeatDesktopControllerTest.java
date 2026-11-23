package es.jfgb.facturacion.desktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CertificadoAeatDesktopControllerTest {

    private static final String HUELLA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @TempDir
    Path temporal;

    @Test
    void guardaSoloHuellaYPreservaConfiguracion()
            throws Exception {

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        Properties iniciales =
                new Properties();

        iniciales.setProperty(
                "spring.datasource.username",
                "gombeth_app"
        );

        iniciales.setProperty(
                "spring.datasource.password",
                "DPAPI:valor-protegido"
        );

        iniciales.setProperty(
                "propiedad.personalizada",
                "se-conserva"
        );

        /*
         * Simulamos incluso una configuracion insegura
         * para comprobar que el mantenimiento vuelve
         * a imponer los cerrojos.
         */
        iniciales.setProperty(
                CertificadoAeatDesktopController.CLAVE_ENVIO,
                "true"
        );

        iniciales.setProperty(
                CertificadoAeatDesktopController.CLAVE_CONSULTA,
                "true"
        );

        iniciales.setProperty(
                CertificadoAeatDesktopController.CLAVE_QR_ENTORNO,
                "PRODUCCION"
        );

        escribir(
                configuracion,
                iniciales
        );

        CertificadoAeatDesktopController
                .guardarCertificado(
                        configuracion,
                        HUELLA
                );

        Properties resultado =
                leer(
                        configuracion
                );

        assertEquals(
                HUELLA,
                resultado.getProperty(
                        CertificadoAeatDesktopController
                                .CLAVE_CERTIFICADO
                )
        );

        assertEquals(
                "false",
                resultado.getProperty(
                        CertificadoAeatDesktopController
                                .CLAVE_ENVIO
                )
        );

        assertEquals(
                "false",
                resultado.getProperty(
                        CertificadoAeatDesktopController
                                .CLAVE_CONSULTA
                )
        );

        assertEquals(
                "PRUEBAS",
                resultado.getProperty(
                        CertificadoAeatDesktopController
                                .CLAVE_QR_ENTORNO
                )
        );

        assertEquals(
                "gombeth_app",
                resultado.getProperty(
                        "spring.datasource.username"
                )
        );

        assertEquals(
                "DPAPI:valor-protegido",
                resultado.getProperty(
                        "spring.datasource.password"
                )
        );

        assertEquals(
                "se-conserva",
                resultado.getProperty(
                        "propiedad.personalizada"
                )
        );
    }

    @Test
    void rechazaConfiguracionInexistente() {

        Path configuracion =
                temporal.resolve(
                        "no-existe.properties"
                );

        assertThrows(
                IllegalStateException.class,
                () ->
                        CertificadoAeatDesktopController
                                .cargarConfiguracion(
                                        configuracion
                                )
        );
    }

    private static void escribir(
            Path archivo,
            Properties propiedades)
            throws Exception {

        try (
                Writer writer =
                        Files.newBufferedWriter(
                                archivo,
                                StandardCharsets.UTF_8
                        )
        ) {

            propiedades.store(
                    writer,
                    null
            );
        }
    }

    private static Properties leer(
            Path archivo)
            throws Exception {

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
}