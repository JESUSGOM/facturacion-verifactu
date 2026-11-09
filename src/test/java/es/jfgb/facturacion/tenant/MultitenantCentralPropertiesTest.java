package es.jfgb.facturacion.tenant;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class MultitenantCentralPropertiesTest {

    private static final String RECURSO =
            "application-multitenant-central.properties";

    @Test
    void centralMantieneFlywayYAeatBloqueados()
            throws IOException {

        Properties properties =
                cargar();

        assertEquals(
                "validate",
                properties.getProperty(
                        "spring.jpa.hibernate.ddl-auto"
                )
        );

        assertEquals(
                "false",
                properties.getProperty(
                        "spring.flyway.enabled"
                )
        );

        assertEquals(
                "true",
                properties.getProperty(
                        "spring.flyway.clean-disabled"
                )
        );

        assertEquals(
                "false",
                properties.getProperty(
                        "verifactu.envio-habilitado"
                )
        );

        assertEquals(
                "false",
                properties.getProperty(
                        "verifactu.consulta-habilitada"
                )
        );
    }

    @Test
    void centralNoIncluyeCredencialesNiDestinoBbdd()
            throws IOException {

        Properties properties =
                cargar();

        assertFalse(
                properties.containsKey(
                        "spring.datasource.url"
                )
        );

        assertFalse(
                properties.containsKey(
                        "spring.datasource.username"
                )
        );

        assertFalse(
                properties.containsKey(
                        "spring.datasource.password"
                )
        );

        assertFalse(
                properties.containsKey(
                        "DB_URL"
                )
        );

        assertFalse(
                properties.containsKey(
                        "DB_USERNAME"
                )
        );

        assertFalse(
                properties.containsKey(
                        "DB_PASSWORD"
                )
        );
    }

    private Properties cargar()
            throws IOException {

        Properties properties =
                new Properties();

        try (
                InputStream input =
                        getClass()
                                .getClassLoader()
                                .getResourceAsStream(
                                        RECURSO
                                )
        ) {

            assertNotNull(
                    input,
                    "No existe " + RECURSO
            );

            properties.load(
                    input
            );
        }

        return properties;
    }
}