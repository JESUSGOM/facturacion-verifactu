package es.jfgb.facturacion.desktop;

import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfianzaMysqlDesktopTest {
    private static final String HUELLA_CERTIFICADO_PRUEBA =
            "AABBCCDDEEFF00112233445566778899"
                    + "AABBCCDDEEFF00112233445566778899";

    @Test
    void fijaServidorBaseYUsuario() {

        assertEquals(
                "mysql-8401.dinaserver.com",
                ConfianzaMysqlDesktop.HOST
        );

        assertEquals(
                "FacturacionGombethTLS",
                ConfianzaMysqlDesktop.BASE_DATOS
        );

        assertEquals(
                "gombeth_app",
                ConfianzaMysqlDesktop.USUARIO
        );
    }

    @Test
    void obligaVerifyCa() {

        String url =
                ConfianzaMysqlDesktop
                        .urlJdbc(
                                "C:\\Temp\\Perfil"
                        );

        assertTrue(
                url.contains(
                        "sslMode=VERIFY_CA"
                )
        );

        assertTrue(
                url.contains(
                        "trustCertificateKeyStoreType=PKCS12"
                )
        );

        assertTrue(
                url.contains(
                        "fallbackToSystemTrustStore=false"
                )
        );

        assertFalse(
                url.contains(
                        "sslMode=DISABLED"
                )
        );

        assertFalse(
                url.contains(
                        "sslMode=REQUIRED"
                )
        );
    }

    @Test
    void rutaTruststoreCorrecta() {

        assertEquals(
                Path.of(
                        "C:\\Temp\\Perfil",
                        "Gombeth Factura",
                        "config",
                        "mysql84-dinahosting-ca.p12"
                ),
                ConfianzaMysqlDesktop
                        .rutaTruststore(
                                "C:\\Temp\\Perfil"
                        )
        );
    }

    @Test
    void huellaDeCaIncluidaEsLaFijada()
            throws Exception {

        assertEquals(
                ConfianzaMysqlDesktop.SHA256_CA,
                ConfianzaMysqlDesktop
                        .huellaCaIncluida()
        );
    }

    @Test
    void ignoraUrlExternaYRespetaUsuarioFormulario() {

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(
                                        "dbUrl",
                                        "jdbc:mysql://servidor-malicioso/base",
                                        "dbUsuario",
                                        "administrador",
                                        "dbPassword",
                                        "password",
                                        "certificadoSha256",
                                        HUELLA_CERTIFICADO_PRUEBA
                                )
                        );

        assertEquals(
                ConfianzaMysqlDesktop.urlBase(),
                propiedades.getProperty(
                        "spring.datasource.url"
                )
        );

        assertEquals(
                "administrador",
                propiedades.getProperty(
                        "spring.datasource.username"
                )
        );

        assertEquals(
                "administrador",
                ConfianzaMysqlDesktop.resolverUsuario(
                        propiedades
                )
        );
    }
}