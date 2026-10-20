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
@Profile("prod & !aeat-pre")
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
    SecurityFilterChain prodSecurityFilterChain(
            HttpSecurity http)
            throws Exception {

        return http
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