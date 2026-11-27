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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActivacionAeatProduccionDesktopControllerTest {

    private static final String HUELLA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @TempDir
    Path temporal;

    @Test
    void preparaPerfilProduccionSinHabilitarComunicacion()
            throws Exception {

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        Properties iniciales =
                new Properties();

        iniciales.setProperty(
                "spring.profiles.active",
                "prod,desktop,mysql-local"
        );

        iniciales.setProperty(
                "spring.profiles.include",
                "perfil-extra"
        );

        iniciales.setProperty(
                "spring.datasource.username",
                "gombeth_app"
        );

        iniciales.setProperty(
                "propiedad.personalizada",
                "se-conserva"
        );

        iniciales.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_CERTIFICADO,
                HUELLA
        );

        /*
         * Incluso si partimos de valores inseguros,
         * PREPARAR vuelve a imponer los cerrojos.
         */
        iniciales.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_ENVIO,
                "true"
        );

        iniciales.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_CONSULTA,
                "true"
        );

        iniciales.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_QR,
                "PRODUCCION"
        );

        escribir(
                configuracion,
                iniciales
        );

        ActivacionAeatProduccionDesktopController
                .prepararConfiguracion(
                        configuracion,
                        HUELLA
                );

        Properties resultado =
                leer(
                        configuracion
                );

        assertEquals(
                "prod,desktop,mysql-local",
                resultado.getProperty(
                        "spring.profiles.active"
                )
        );

        assertEquals(
                "perfil-extra,aeat-prod",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_PERFILES_INCLUIDOS
                )
        );

        assertEquals(
                HUELLA,
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_CERTIFICADO
                )
        );

        assertEquals(
                "false",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_ENVIO
                )
        );

        assertEquals(
                "false",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_CONSULTA
                )
        );

        assertEquals(
                "PRUEBAS",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_QR
                )
        );

        assertEquals(
                "gombeth_app",
                resultado.getProperty(
                        "spring.datasource.username"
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
    void incluirPerfilNoDuplicaAeatProd() {

        String resultado =
                ActivacionAeatProduccionDesktopController
                        .incluirPerfil(
                                "perfil-extra,aeat-prod",
                                "aeat-prod"
                        );

        assertEquals(
                "perfil-extra,aeat-prod",
                resultado
        );
    }

    @Test
    void estadoPreparadoMantieneTransporteBloqueado() {

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_PERFILES_INCLUIDOS,
                "aeat-prod"
        );

        propiedades.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_CERTIFICADO,
                HUELLA
        );

        propiedades.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_ENVIO,
                "false"
        );

        propiedades.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_CONSULTA,
                "false"
        );

        propiedades.setProperty(
                ActivacionAeatProduccionDesktopController
                        .CLAVE_QR,
                "PRUEBAS"
        );

        var estado =
                ActivacionAeatProduccionDesktopController
                        .estado(
                                propiedades,
                                true
                        );

        assertTrue(
                estado.perfilPreparado()
        );

        assertTrue(
                estado.certificadoConfigurado()
        );

        assertFalse(
                estado.envioHabilitado()
        );

        assertFalse(
                estado.consultaHabilitada()
        );

        assertEquals(
                "PRUEBAS",
                estado.qrEntorno()
        );

        assertTrue(
                estado.requiereReinicio()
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