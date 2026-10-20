package es.jfgb.facturacion.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Conserva durante el desarrollo local el comportamiento HTTP
 * existente antes de incorporar Spring Security.
 *
 * Esta configuracion NO debe utilizarse como configuracion
 * definitiva de produccion.
 */
@Configuration
@Profile({"dev", "!prod & !aeat-pre"})
public class LocalHttpSecurityConfiguration {

    @Bean
    SecurityFilterChain localSecurityFilterChain(
            HttpSecurity http)
            throws Exception {

        return http
                .csrf(
                        AbstractHttpConfigurer::disable
                )
                .authorizeHttpRequests(
                        autorizacion ->
                                autorizacion
                                        .anyRequest()
                                        .permitAll()
                )
                .build();
    }

    /**
     * Evita que Spring Boot genere un usuario y una contraseña
     * aleatorios durante el desarrollo local.
     *
     * La cadena local permite todas las peticiones, por lo que
     * este servicio no participa en el acceso HTTP normal.
     */
    @Bean
    UserDetailsService localUserDetailsService() {

        return username -> {

            throw new UsernameNotFoundException(
                    "Autenticacion local no configurada"
            );
        };
    }
}