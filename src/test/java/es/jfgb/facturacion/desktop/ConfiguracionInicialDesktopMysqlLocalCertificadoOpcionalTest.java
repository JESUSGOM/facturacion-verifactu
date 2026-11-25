package es.jfgb.facturacion.desktop;

import java.lang.reflect.Method;

import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfiguracionInicialDesktopMysqlLocalCertificadoOpcionalTest {

    @Test
    void mysqlLocalPermitePrimerArranqueSinCertificado() {

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(),
                                true
                        );

        assertEquals(
                "prod,desktop,mysql-local",
                propiedades.getProperty(
                        "spring.profiles.active"
                )
        );

        assertEquals(
                "",
                propiedades.getProperty(
                        "verifactu.aeat.certificado.sha256"
                )
        );

        assertEquals(
                "false",
                propiedades.getProperty(
                        "verifactu.envio-habilitado"
                )
        );

        assertEquals(
                "false",
                propiedades.getProperty(
                        "verifactu.consulta-habilitada"
                )
        );

        assertFalse(
                propiedades.containsKey(
                        "spring.datasource.url"
                )
        );

        assertFalse(
                propiedades.containsKey(
                        "spring.datasource.username"
                )
        );

        assertFalse(
                propiedades.containsKey(
                        "spring.datasource.password"
                )
        );
    }

    @Test
    void mysqlLocalConCertificadoLoConserva() {

        String huella =
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
                        + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(
                                        "certificadoSha256",
                                        huella
                                ),
                                true
                        );

        assertEquals(
                huella,
                propiedades.getProperty(
                        "verifactu.aeat.certificado.sha256"
                )
        );

        assertEquals(
                "false",
                propiedades.getProperty(
                        "verifactu.envio-habilitado"
                )
        );

        assertEquals(
                "false",
                propiedades.getProperty(
                        "verifactu.consulta-habilitada"
                )
        );
    }

    @Test
    void remotoSigueExigiendoCertificado() {

        Map<String, String> datos =
                Map.of(
                        "dbUsuario",
                        "usuario",
                        "dbPassword",
                        "password"
                );

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ConfiguracionInicialDesktop
                                .crearPropiedades(
                                        datos,
                                        false
                                )
        );
    }

    @Test
    void formularioMysqlLocalMuestraConfiguracionLocal()
            throws Exception {

        Method formulario =
                ConfiguracionInicialDesktop.class
                        .getDeclaredMethod(
                                "formulario",
                                String.class
                        );

        formulario.setAccessible(
                true
        );

        String html =
                (String) formulario.invoke(
                        null,
                        ""
                );

        String local =
                ConfiguracionInicialDesktop
                        .adaptarHtmlMysqlLocal(
                                html,
                                true
                        );

        assertTrue(
                local.contains(
                        "Servidor MySQL: 127.0.0.1"
                )
        );

        assertTrue(
                local.contains(
                        "Base de datos: GombethFactura"
                )
        );

        assertTrue(
                local.contains(
                        "Acceso: local, solo en este equipo"
                )
        );

        assertFalse(
                local.contains(
                        "Servidor MySQL: mysql-8401.dinaserver.com"
                )
        );

        assertFalse(
                local.matches(
                        "(?s).*<select name=\"certificadoSha256\"\\s+required.*"
                )
        );

        assertTrue(
                local.contains(
                        "<option value=\"\" selected>"
                )
        );

        assertFalse(
                local.contains(
                        "<option value=\"\" disabled selected>"
                )
        );

        assertTrue(
                local.contains(
                        "El certificado AEAT puede configurarse mas adelante"
                )
        );

        assertTrue(
                local.contains(
                        "label:has(+ input[name=\"dbUsuario\"])"
                )
        );
    }

    @Test
    void formularioRemotoPermaneceIntacto()
            throws Exception {

        Method formulario =
                ConfiguracionInicialDesktop.class
                        .getDeclaredMethod(
                                "formulario",
                                String.class
                        );

        formulario.setAccessible(
                true
        );

        String html =
                (String) formulario.invoke(
                        null,
                        ""
                );

        assertEquals(
                html,
                ConfiguracionInicialDesktop
                        .adaptarHtmlMysqlLocal(
                                html,
                                false
                        )
        );
    }

    @Test
    void formularioMysqlLocalNoBloqueaSubmitPorCredencialesOcultas()
            throws Exception {

        Method formulario =
                ConfiguracionInicialDesktop.class
                        .getDeclaredMethod(
                                "formulario",
                                String.class
                        );

        formulario.setAccessible(
                true
        );

        String html =
                (String) formulario.invoke(
                        null,
                        ""
                );

        String local =
                ConfiguracionInicialDesktop
                        .adaptarHtmlMysqlLocal(
                                html,
                                true
                        );

        assertFalse(
                local.matches(
                        "(?s).*<input name=\"dbUsuario\"[^>]*\\brequired\\b[^>]*>.*"
                )
        );

        assertFalse(
                local.matches(
                        "(?s).*<input name=\"dbPassword\"[^>]*\\brequired\\b[^>]*>.*"
                )
        );

        assertTrue(
                html.matches(
                        "(?s).*<input name=\"dbUsuario\"[^>]*\\brequired\\b[^>]*>.*"
                )
        );

        assertTrue(
                html.matches(
                        "(?s).*<input name=\"dbPassword\"[^>]*\\brequired\\b[^>]*>.*"
                )
        );
    }
    @Test
    void mysqlLocalAeatExigeCertificado() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        ConfiguracionInicialDesktop
                                .crearPropiedades(
                                        Map.of(),
                                        true,
                                        true
                                )
        );
    }

    @Test
    void mysqlLocalAeatAceptaCertificado() {

        String huella =
                "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"
                        + "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB";

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                Map.of(
                                        "certificadoSha256",
                                        huella
                                ),
                                true,
                                true
                        );

        assertEquals(
                huella,
                propiedades.getProperty(
                        "verifactu.aeat.certificado.sha256"
                )
        );
    }
}