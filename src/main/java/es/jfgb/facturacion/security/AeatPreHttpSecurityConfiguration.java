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
 * Seguridad HTTP exclusiva de la preproduccion AEAT.
 *
 * Ninguna credencial queda almacenada en el repositorio.
 *
 * Las credenciales deben recibirse mediante:
 *
 * VERIFACTU_HTTP_USER
 * VERIFACTU_HTTP_PASSWORD
 */
@Configuration
@Profile("aeat-pre & !dev")
public class AeatPreHttpSecurityConfiguration {

    private final String httpUser;
    private final String httpPassword;

    public AeatPreHttpSecurityConfiguration(
            @Value("${VERIFACTU_HTTP_USER:}")
            String httpUser,
            @Value("${VERIFACTU_HTTP_PASSWORD:}")
            String httpPassword) {

        if (httpUser == null
                || httpUser.isBlank()) {

            throw new IllegalStateException(
                    "Falta VERIFACTU_HTTP_USER "
                            + "para el perfil aeat-pre"
            );
        }

        if (httpPassword == null
                || httpPassword.isBlank()) {

            throw new IllegalStateException(
                    "Falta VERIFACTU_HTTP_PASSWORD "
                            + "para el perfil aeat-pre"
            );
        }

        this.httpUser =
                httpUser.trim();

        /*
         * La contraseña NO se recorta deliberadamente:
         * los espacios pueden formar parte de ella.
         */
        this.httpPassword =
                httpPassword;
    }

    @Bean
    PasswordEncoder verifactuHttpPasswordEncoder() {

        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService verifactuHttpUserDetailsService(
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
                                "VERIFACTU"
                        )
                        .build()
        );
    }

    @Bean
    SecurityFilterChain aeatPreSecurityFilterChain(
            HttpSecurity http)
            throws Exception {

        return http
                /*
                 * API REST autenticada mediante HTTP Basic.
                 * No utilizamos sesiones ni formularios HTML
                 * para estas operaciones tecnicas.
                 */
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
                                                "VERIFACTU"
                                        )
                                        .anyRequest()
                                        .permitAll()
                )
                .httpBasic(
                        Customizer.withDefaults()
                )
                .build();
    }
}