package es.jfgb.facturacion.desktop;

import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ConfiguracionInicialDesktopTest {
    private static final String HUELLA_CERTIFICADO_PRUEBA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @Test
    void construyeRutaDentroDeLocalAppData() {

        Path ruta =
                ConfiguracionInicialDesktop
                        .rutaConfiguracion(
                                "C:\\Temp\\Perfil"
                        );

        assertEquals(
                Path.of(
                        "C:\\Temp\\Perfil",
                        "Gombeth Factura",
                        "config",
                        "application.properties"
                ),
                ruta
        );
    }

    @Test
    void puertoDeArgumentoTienePrioridad() {

        int puerto =
                ConfiguracionInicialDesktop
                        .resolverPuerto(
                                new String[]{
                                        "--server.port=8082"
                                },
                                "9090",
                                "7070"
                        );

        assertEquals(
                8082,
                puerto
        );
    }

    @Test
    void configuracionCreadaMantieneAeatBloqueada() {

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(
                                        "dbUrl",
                                        "valor-ignorado",
                                        "dbUsuario",
                                        "usuario",
                                        "dbPassword",
                                        "password",
                                        "certificadoSha256",
                                        HUELLA_CERTIFICADO_PRUEBA,
                                        "nombreRazon",
                                        "Gombeth Test",
                                        "nif",
                                        "B12345678",
                                        "idSistema",
                                        "GF",
                                        "version",
                                        "1.0.2.0"
                                )
                        );

        assertEquals(
                ConfianzaMysqlDesktop.urlBase(),
                propiedades.getProperty(
                        "spring.datasource.url"
                )
        );

        assertEquals(
                "usuario",
                propiedades.getProperty(
                        "spring.datasource.username"
                )
        );

        String passwordProtegido =
                propiedades.getProperty(
                        "spring.datasource.password"
                );

        assertFalse(
                "password".equals(
                        passwordProtegido
                )
        );

        assertEquals(
                "password",
                ProteccionDpapiWindows.desproteger(
                        passwordProtegido
                )
        );
        assertEquals(
                HUELLA_CERTIFICADO_PRUEBA,
                propiedades.getProperty(
                        "verifactu.aeat.certificado.sha256"
                )
        );


        assertEquals(
                "validate",
                propiedades.getProperty(
                        "spring.jpa.hibernate.ddl-auto"
                )
        );

        assertFalse(
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                "spring.flyway.enabled"
                        )
                )
        );

        assertFalse(
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                "verifactu.envio-habilitado"
                        )
                )
        );

        assertFalse(
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                "verifactu.consulta-habilitada"
                        )
                )
        );

        assertEquals(
                "S",
                propiedades.getProperty(
                        "verifactu.sistema.solo-verifactu"
                )
        );

        assertEquals(
                "S",
                propiedades.getProperty(
                        "verifactu.sistema.multi-ot"
                )
        );
        assertEquals(
                "PRUEBAS",
                propiedades.getProperty(
                        "verifactu.qr.entorno"
                )
        );
    }

    @Test
    void configuracionDesktopActivaProduccionYLoopback() {

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(
                                        "dbUrl",
                                        "valor-ignorado",
                                        "dbUsuario",
                                        "usuario",
                                        "dbPassword",
                                        "password",
                                        "certificadoSha256",
                                        HUELLA_CERTIFICADO_PRUEBA,
                                        "nombreRazon",
                                        "Gombeth Test",
                                        "nif",
                                        "B12345678",
                                        "idSistema",
                                        "GF",
                                        "version",
                                        "1.0.2.0"
                                )
                        );

        assertEquals(
                "prod,desktop",
                propiedades.getProperty(
                        "spring.profiles.active"
                )
        );

        assertEquals(
                "127.0.0.1",
                propiedades.getProperty(
                        "server.address"
                )
        );

        assertFalse(
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                "verifactu.envio-habilitado"
                        )
                )
        );

        assertFalse(
                Boolean.parseBoolean(
                        propiedades.getProperty(
                                "verifactu.consulta-habilitada"
                        )
                )
        );

        assertEquals(
                "PRUEBAS",
                propiedades.getProperty(
                        "verifactu.qr.entorno"
                )
        );
    }
}