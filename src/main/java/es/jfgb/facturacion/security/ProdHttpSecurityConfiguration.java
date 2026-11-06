package es.jfgb.facturacion.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Seguridad HTTP del backend en produccion.
 *
 * Las credenciales no se almacenan en el repositorio.
 *
 * Deben recibirse mediante:
 *
 * GOMBETH_HTTP_USER
 * GOMBETH_HTTP_PASSWORD
 */
@Configuration
@Profile("prod & !desktop & !aeat-pre & !multitenant-central")
public class ProdHttpSecurityConfiguration {

    private final String httpUser;
    private final String httpPassword;

    public ProdHttpSecurityConfiguration(
            @Value("${GOMBETH_HTTP_USER:}")
            String httpUser,
            @Value("${GOMBETH_HTTP_PASSWORD:}")
            String httpPassword) {

        if (httpUser == null
                || httpUser.isBlank()) {

            throw new IllegalStateException(
                    "Falta GOMBETH_HTTP_USER "
                            + "para el perfil prod"
            );
        }

        if (httpPassword == null
                || httpPassword.isBlank()) {

            throw new IllegalStateException(
                    "Falta GOMBETH_HTTP_PASSWORD "
                            + "para el perfil prod"
            );
        }

        this.httpUser =
                httpUser.trim();

        /*
         * La contrasena no se recorta:
         * los espacios pueden formar parte de ella.
         */
        this.httpPassword =
                httpPassword;
    }

    @Bean
    PasswordEncoder gombethHttpPasswordEncoder() {

        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService gombethHttpUserDetailsService(
            PasswordEncoder passwordEncoder) {

        return new InMemoryUserDetailsManager(
                User.withUsername(
                                httpUser
                        )
                        .password(
                                passwordEncoder.encode(
                                        httpPassword
                                )
                        )
                        .roles(
                                "GOMBETH"
                        )
                        .build()
        );
    }

    @Bean
    CorsConfigurationSource prodCorsConfigurationSource(
            @Value("${gombeth.cors.allowed-origins:}")
            String allowedOriginsRaw) {

        CorsConfiguration configuration =
                new CorsConfiguration();

        List<String> allowedOrigins =
                Arrays.stream(
                                allowedOriginsRaw.split(",")
                        )
                        .map(String::trim)
                        .filter(
                                origin ->
                                        !origin.isBlank()
                        )
                        .toList();

        if (
                allowedOrigins.stream()
                        .anyMatch(
                                "*"
                                        ::equals
                        )
        ) {

            throw new IllegalStateException(
                    "GOMBETH_CORS_ALLOWED_ORIGINS "
                            + "no puede contener '*' "
                            + "en produccion"
            );
        }

        configuration.setAllowedOrigins(
                allowedOrigins
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept"
                )
        );

        configuration.setExposedHeaders(
                List.of(
                        "Content-Disposition"
                )
        );

        configuration.setAllowCredentials(
                true
        );

        configuration.setMaxAge(
                3600L
        );

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/api/**",
                configuration
        );

        return source;
    }
    @Bean
    SecurityFilterChain prodSecurityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource prodCorsConfigurationSource)
            throws Exception {

        return http
                .cors(
                        cors ->
                                cors.configurationSource(
                                        prodCorsConfigurationSource
                                )
                )
                .csrf(
                        AbstractHttpConfigurer::disable
                )
                .sessionManagement(
                        session ->
                                session.sessionCreationPolicy(
                                        SessionCreationPolicy.STATELESS
                                )
                )
                .authorizeHttpRequests(
                        autorizacion ->
                                autorizacion
                                        .requestMatchers(
                                                "/actuator/health",
                                                "/actuator/health/**"
                                        )
                                        .permitAll()
                                        /*
                                         * SPA Angular integrada en el
                                         * mismo JAR y mismo origen.
                                         *
                                         * Tambien exige HTTP Basic:
                                         * al cargar / el navegador
                                         * autentica antes de descargar
                                         * la aplicacion y reutiliza
                                         * las credenciales para /api.
                                         */
                                        .requestMatchers(
                                                "/",
                                                "/index.html",
                                                "/favicon.ico",
                                                "/assets/**",
                                                "/*.js",
                                                "/*.css",
                                                "/*.map",
                                                "/*.png",
                                                "/*.svg",
                                                "/*.woff",
                                                "/*.woff2"
                                        )
                                        .hasRole(
                                                "GOMBETH"
                                        )
                                        .requestMatchers(
                                                "/api/**"
                                        )
                                        .hasRole(
                                                "GOMBETH"
                                        )
                                        .anyRequest()
                                        .denyAll()
                )
                .httpBasic(
                        Customizer.withDefaults()
                )
                .build();
    }
}