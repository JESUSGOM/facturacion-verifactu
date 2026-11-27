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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActivacionAeatProduccionDesktopControllerTest {

    private static final String HUELLA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @TempDir
    Path temporal;

    @Test
    void prepararMantieneAeatBloqueada()
            throws Exception {

        Path configuracion =
                configuracionInicial();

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
                "perfil-extra,aeat-prod",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_PERFILES_INCLUIDOS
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
    }

    @Test
    void armarActivaProduccionSoloTrasPreparacion()
            throws Exception {

        Path configuracion =
                configuracionInicial();

        ActivacionAeatProduccionDesktopController
                .prepararConfiguracion(
                        configuracion,
                        HUELLA
                );

        ActivacionAeatProduccionDesktopController
                .armarConfiguracion(
                        configuracion,
                        HUELLA
                );

        Properties resultado =
                leer(
                        configuracion
                );

        assertEquals(
                "true",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_ENVIO
                )
        );

        assertEquals(
                "true",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_CONSULTA
                )
        );

        assertEquals(
                "PRODUCCION",
                resultado.getProperty(
                        ActivacionAeatProduccionDesktopController
                                .CLAVE_QR
                )
        );

        var estado =
                ActivacionAeatProduccionDesktopController
                        .estado(
                                resultado,
                                true
                        );

        assertTrue(
                estado.armado()
        );

        assertTrue(
                estado.requiereReinicio()
        );
    }

    @Test
    void noPermiteArmarSinPrepararPerfil()
            throws Exception {

        Path configuracion =
                configuracionInicial();

        assertThrows(
                IllegalStateException.class,
                () ->
                        ActivacionAeatProduccionDesktopController
                                .armarConfiguracion(
                                        configuracion,
                                        HUELLA
                                )
        );
    }

    @Test
    void desarmarRestauraCerrojos()
            throws Exception {

        Path configuracion =
                configuracionInicial();

        ActivacionAeatProduccionDesktopController
                .prepararConfiguracion(
                        configuracion,
                        HUELLA
                );

        ActivacionAeatProduccionDesktopController
                .armarConfiguracion(
                        configuracion,
                        HUELLA
                );

        ActivacionAeatProduccionDesktopController
                .desarmarConfiguracion(
                        configuracion
                );

        Properties resultado =
                leer(
                        configuracion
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

        assertTrue(
                ActivacionAeatProduccionDesktopController
                        .contienePerfil(
                                resultado.getProperty(
                                        ActivacionAeatProduccionDesktopController
                                                .CLAVE_PERFILES_INCLUIDOS
                                ),
                                "aeat-prod"
                        )
        );

        assertFalse(
                ActivacionAeatProduccionDesktopController
                        .estado(
                                resultado,
                                true
                        )
                        .armado()
        );
    }

    @Test
    void exigeConfirmacionExactaParaArmar() {

        ActivacionAeatProduccionDesktopController
                .validarConfirmacionArmado(
                        "ACTIVAR PRODUCCION AEAT"
                );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () ->
                        ActivacionAeatProduccionDesktopController
                                .validarConfirmacionArmado(
                                        "activar produccion aeat"
                                )
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () ->
                        ActivacionAeatProduccionDesktopController
                                .validarConfirmacionArmado(
                                        ""
                                )
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () ->
                        ActivacionAeatProduccionDesktopController
                                .validarConfirmacionArmado(
                                        null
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

    private Path configuracionInicial()
            throws Exception {

        Path configuracion =
                temporal.resolve(
                        "application.properties"
                );

        Properties propiedades =
                new Properties();

        propiedades.setProperty(
                "spring.profiles.active",
                "prod,desktop,mysql-local"
        );

        propiedades.setProperty(
                "spring.profiles.include",
                "perfil-extra"
        );

        propiedades.setProperty(
                "spring.datasource.username",
                "gombeth_app"
        );

        propiedades.setProperty(
                "propiedad.personalizada",
                "se-conserva"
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

        escribir(
                configuracion,
                propiedades
        );

        return configuracion;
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