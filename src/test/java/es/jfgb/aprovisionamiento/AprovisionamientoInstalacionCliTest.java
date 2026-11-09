package es.jfgb.aprovisionamiento;

import es.jfgb.facturacion.tenant.InstalacionRepository;
import es.jfgb.facturacion.tenant.InstalacionService;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AprovisionamientoInstalacionCliTest {

    @Test
    void soloSeActivaConArgumentoExplicito() {

        assertTrue(
                AprovisionamientoInstalacionCli
                        .solicitado(
                                new String[]{
                                        "--server.port=8080",
                                        "--gombeth.provisionar-instalacion=true"
                                }
                        )
        );

        assertFalse(
                AprovisionamientoInstalacionCli
                        .solicitado(
                                new String[]{
                                        "--spring.profiles.active="
                                                + "prod,multitenant-central"
                                }
                        )
        );

        assertFalse(
                AprovisionamientoInstalacionCli
                        .solicitado(
                                null
                        )
        );
    }

    @Test
    void resideFueraDelComponentScanNormal() {

        assertEquals(
                "es.jfgb.aprovisionamiento",
                AprovisionamientoInstalacionCli
                        .class
                        .getPackageName()
        );

        assertFalse(
                AprovisionamientoInstalacionCli
                        .class
                        .getPackageName()
                        .startsWith(
                                "es.jfgb.facturacion"
                        )
        );
    }

    @Test
    void configuracionJPAEsExplicitaYAislada() {

        Class<?> configuracion =
                AprovisionamientoInstalacionCli
                        .Configuracion.class;

        assertNotNull(
                configuracion.getAnnotation(
                        EnableAutoConfiguration.class
                )
        );

        assertNull(
                configuracion.getAnnotation(
                        ComponentScan.class
                )
        );

        EntityScan entityScan =
                configuracion.getAnnotation(
                        EntityScan.class
                );

        assertNotNull(
                entityScan
        );

        assertArrayEquals(
                new String[]{
                        "es.jfgb.facturacion"
                },
                entityScan.basePackages()
        );

        EnableJpaRepositories repositorios =
                configuracion.getAnnotation(
                        EnableJpaRepositories.class
                );

        assertNotNull(
                repositorios
        );

        assertTrue(
                Arrays
                        .asList(
                                repositorios.basePackageClasses()
                        )
                        .contains(
                                InstalacionRepository.class
                        )
        );

        Import importacion =
                configuracion.getAnnotation(
                        Import.class
                );

        assertNotNull(
                importacion
        );

        assertTrue(
                Arrays
                        .asList(
                                importacion.value()
                        )
                        .contains(
                                InstalacionService.class
                        )
        );
    }

    @Test
    void propiedadesDeSeguridadSonConservadoras() {

        Map<String, Object> propiedades =
                AprovisionamientoInstalacionCli
                        .propiedadesSeguras();

        assertEquals(
                "false",
                propiedades.get(
                        "spring.flyway.enabled"
                )
        );

        assertEquals(
                "true",
                propiedades.get(
                        "spring.flyway.clean-disabled"
                )
        );

        assertEquals(
                "validate",
                propiedades.get(
                        "spring.jpa.hibernate.ddl-auto"
                )
        );

        assertEquals(
                "none",
                propiedades.get(
                        "spring.main.web-application-type"
                )
        );

        assertEquals(
                "false",
                propiedades.get(
                        "verifactu.envio-habilitado"
                )
        );

        assertEquals(
                "false",
                propiedades.get(
                        "verifactu.consulta-habilitada"
                )
        );
    }
}