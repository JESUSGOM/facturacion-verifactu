package es.jfgb.facturacion.agent;

import java.lang.reflect.Method;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AgenteEstadoControllerTest {

    @Test
    void respuestaLocalNoExponeCredenciales() {

        AgenteEstadoController controller =
                new AgenteEstadoController();

        AgenteEstadoController.EstadoAgenteResponse respuesta =
                controller.estado();

        assertEquals(
                "multitenant-agent",
                respuesta.modo()
        );

        assertEquals(
                false,
                respuesta.accesoDirectoBaseDatos()
        );

        String texto =
                respuesta.toString()
                        .toLowerCase();

        assertEquals(
                false,
                texto.contains(
                        "token"
                )
        );

        assertEquals(
                false,
                texto.contains(
                        "password"
                )
        );
    }

    @Test
    void endpointTienePerfilYRutaEsperados()
            throws Exception {

        Profile profile =
                AgenteEstadoController.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "multitenant-agent"
                },
                profile.value()
        );

        RequestMapping requestMapping =
                AgenteEstadoController.class
                        .getAnnotation(
                                RequestMapping.class
                        );

        assertNotNull(
                requestMapping
        );

        assertArrayEquals(
                new String[]{
                        "/api/agente"
                },
                requestMapping.value()
        );

        Method metodo =
                AgenteEstadoController.class
                        .getMethod(
                                "estado"
                        );

        GetMapping getMapping =
                metodo.getAnnotation(
                        GetMapping.class
                );

        assertNotNull(
                getMapping
        );

        assertArrayEquals(
                new String[]{
                        "/estado"
                },
                getMapping.value()
        );
    }

    @Test
    void contextoAgenteRegistraApiSinDataSource() {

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
                            1,
                            context.getBeanNamesForType(
                                    AgenteEstadoController.class
                            ).length
                    );

                    assertEquals(
                            0,
                            context.getBeanNamesForType(
                                    DataSource.class
                            ).length
                    );

                    AgenteEstadoController controller =
                            context.getBean(
                                    AgenteEstadoController.class
                            );

                    assertEquals(
                            "multitenant-agent",
                            controller.estado().modo()
                    );

                    assertEquals(
                            false,
                            controller.estado()
                                    .accesoDirectoBaseDatos()
                    );
                }
        );
    }
}