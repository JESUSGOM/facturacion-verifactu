package es.jfgb.facturacion.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ActiveProfiles("prod")
@TestPropertySource(
        properties = {
                "GOMBETH_HTTP_USER=operador",
                "GOMBETH_HTTP_PASSWORD=PasswordDePrueba",
                "gombeth.cors.allowed-origins=https://factura.example"
        }
)
@ContextConfiguration(
        classes = {
                ProdHttpSecurityConfiguration.class,
                ProdHttpSecurityConfigurationHttpTest.WebTestConfiguration.class
        }
)
class ProdHttpSecurityConfigurationHttpTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private FilterChainProxy springSecurityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void prepararMockMvc() {

        mockMvc =
                MockMvcBuilders
                        .webAppContextSetup(
                                context
                        )
                        .addFilters(
                                springSecurityFilterChain
                        )
                        .build();
    }

    @Test
    void apiSinCredencialesDevuelve401()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/prueba"
                        )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }

    @Test
    void apiConCredencialesCorrectasDevuelve200()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/prueba"
                        )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        basic(
                                                "operador",
                                                "PasswordDePrueba"
                                        )
                                )
                )
                .andExpect(
                        status().isOk()
                );
    }

    @Test
    void apiConPasswordIncorrectoDevuelve401()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/prueba"
                        )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        basic(
                                                "operador",
                                                "PasswordIncorrecto"
                                        )
                                )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }

    @Test
    void healthEsPublico()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/actuator/health"
                        )
                )
                .andExpect(
                        status().isOk()
                );
    }

    @Test
    void spaSinCredencialesDevuelve401()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/"
                        )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }

    @Test
    void spaConCredencialesCorrectasDevuelve200()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/"
                        )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        basic(
                                                "operador",
                                                "PasswordDePrueba"
                                        )
                                )
                )
                .andExpect(
                        status().isOk()
                );
    }

    @Test
    void assetAngularConCredencialesCorrectasDevuelve200()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/main-test.js"
                        )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        basic(
                                                "operador",
                                                "PasswordDePrueba"
                                        )
                                )
                )
                .andExpect(
                        status().isOk()
                );
    }

    @Test
    void rutaFueraDeApiQuedaCerrada()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/fuera-api"
                        )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        basic(
                                                "operador",
                                                "PasswordDePrueba"
                                        )
                                )
                )
                .andExpect(
                        status().isForbidden()
                );
    }

    @Test
    void preflightCorsDesdeOrigenPermitidoDevuelve200()
            throws Exception {

        mockMvc.perform(
                        options(
                                "/api/prueba"
                        )
                                .header(
                                        HttpHeaders.ORIGIN,
                                        "https://factura.example"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                        "GET"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                        "Authorization"
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        header().string(
                                HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                                "https://factura.example"
                        )
                );
    }
    private static String basic(
            String usuario,
            String password) {

        String credenciales =
                usuario
                        + ":"
                        + password;

        String base64 =
                Base64.getEncoder()
                        .encodeToString(
                                credenciales.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        );

        return "Basic " + base64;
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class WebTestConfiguration {

        @Bean
        TestController testController() {

            return new TestController();
        }
    }

    @RestController
    static class TestController {

        @GetMapping("/api/prueba")
        String api() {

            return "OK";
        }

        @GetMapping("/actuator/health")
        String health() {

            return "UP";
        }

        @GetMapping("/")
        String index() {

            return "INDEX";
        }

        @GetMapping("/main-test.js")
        String javascript() {

            return "console.log('ok');";
        }
        @GetMapping("/fuera-api")
        String fueraApi() {

            return "NO";
        }
    }
}