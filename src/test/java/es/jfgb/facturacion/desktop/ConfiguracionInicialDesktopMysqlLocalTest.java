package es.jfgb.facturacion.desktop;

import java.lang.reflect.Method;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfiguracionInicialDesktopMysqlLocalTest {

    private static final String HUELLA =
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
                    + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

    @Test
    void mysqlLocalNoPersisteCredencialesDatasource() {

        Map<String, String> datos =
                new HashMap<>();

        datos.put(
                "certificadoSha256",
                HUELLA
        );

        Properties propiedades =
                ConfiguracionInicialDesktop
                        .crearPropiedades(
                                datos,
                                true
                        );

        assertEquals(
                "prod,desktop,mysql-local",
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

        assertEquals(
                "8081",
                propiedades.getProperty(
                        "server.port"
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

        assertEquals(
                "validate",
                propiedades.getProperty(
                        "spring.jpa.hibernate.ddl-auto"
                )
        );

        assertEquals(
                "false",
                propiedades.getProperty(
                        "spring.flyway.enabled"
                )
        );
    }

    @Test
    void mysqlLocalNoNecesitaUsuarioNiPasswordEnDatos() {

        Map<String, String> datos =
                Map.of(
                        "certificadoSha256",
                        HUELLA
                );

        assertDoesNotThrow(
                () ->
                        ConfiguracionInicialDesktop
                                .crearPropiedades(
                                        datos,
                                        true
                                )
        );
    }

    @Test
    void remotoConservaValidacionCredencialesMysql() {

        Map<String, String> datos =
                Map.of(
                        "certificadoSha256",
                        HUELLA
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
    void formularioMysqlLocalOcultaCamposTecnicos()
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

        /*
         * Verificamos que el formulario legado realmente contiene
         * estos controles. Así el test fallará si cambia su estructura
         * y tendremos que revisar conscientemente el adaptador.
         */
        assertTrue(
                html.contains(
                        "dbUsuario"
                )
        );

        assertTrue(
                html.contains(
                        "dbPassword"
                )
        );

        String local =
                ConfiguracionInicialDesktop
                        .adaptarHtmlMysqlLocal(
                                html,
                                true
                        );

        assertTrue(
                local.contains(
                        "gombeth-mysql-local"
                )
        );

        assertTrue(
                local.contains(
                        "div:has(input[name=\"dbUsuario\"])"
                )
        );

        assertTrue(
                local.contains(
                        "div:has(input[name=\"dbPassword\"])"
                )
        );

        assertTrue(
                local.contains(
                        "display: none !important"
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
}