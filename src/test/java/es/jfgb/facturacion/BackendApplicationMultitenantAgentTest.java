package es.jfgb.facturacion;

import es.jfgb.facturacion.agent.MultitenantAgentApplication;
import es.jfgb.facturacion.desktop.AperturaNavegadorInicio;
import es.jfgb.facturacion.factura.FacturaRepository;

import jakarta.persistence.EntityManagerFactory;

import org.flywaydb.core.Flyway;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.security.web.SecurityFilterChain;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class BackendApplicationMultitenantAgentTest {

    @Test
    void seleccionaContextoAgenteAntesDeSpring() {

        assertSame(
                MultitenantAgentApplication.class,
                BackendApplication.fuenteSpring(
                        new String[]{
                                "--spring.profiles.active="
                                        + "prod,desktop,multitenant-agent"
                        }
                )
        );
    }

    @Test
    void conservaContextoBackendParaDesktopActual() {

        assertSame(
                BackendApplication.class,
                BackendApplication.fuenteSpring(
                        new String[]{
                                "--spring.profiles.active=prod,desktop"
                        }
                )
        );
    }

    @Test
    void contextoAgenteArrancaSinPersistenciaCentral() {

        WebApplicationContextRunner runner =
                new WebApplicationContextRunner()
                        .withUserConfiguration(
                                MultitenantAgentApplication.class
                        )
                        .withPropertyValues(
                                "spring.profiles.active="
                                        + "prod,desktop,multitenant-agent",
                                "server.address=127.0.0.1",
                                "gombeth.desktop.abrir-navegador=false"
                        );

        runner.run(
                context -> {

                    assertNull(
                            context.getStartupFailure()
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    DataSource.class
                            ).length
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    EntityManagerFactory.class
                            ).length
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    Flyway.class
                            ).length
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    FacturaRepository.class
                            ).length
                    );

                    /*
                     * El contexto sigue siendo una aplicacion web
                     * local protegida por la configuracion desktop
                     * que obliga a escuchar exclusivamente en
                     * loopback.
                     */
                    assertEquals(
                            1,
                            context.getBeanNamesForType(
                                    SecurityFilterChain.class
                            ).length
                    );

                    assertEquals(
                            1,
                            context.getBeanNamesForType(
                                    AperturaNavegadorInicio.class
                            ).length
                    );
                }
        );
    }
}