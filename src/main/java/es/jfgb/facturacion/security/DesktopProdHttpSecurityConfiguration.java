package es.jfgb.facturacion.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad de la distribucion Windows de Gombeth Factura.
 *
 * La aplicacion Angular y el backend se ejecutan en el mismo
 * equipo y en el mismo origen HTTP.
 *
 * Esta configuracion solo es valida si Tomcat escucha
 * exclusivamente en loopback.
 */
@Configuration
@Profile("prod & desktop & !aeat-pre")
public class DesktopProdHttpSecurityConfiguration {

    private final String serverAddress;

    public DesktopProdHttpSecurityConfiguration(
            @Value("${server.address:}")
            String serverAddress) {

        validarDireccionLoopback(
                serverAddress
        );

        this.serverAddress =
                serverAddress;
    }

    static void validarDireccionLoopback(
            String serverAddress) {

        if (
                !"127.0.0.1".equals(
                        serverAddress
                )
                        && !"::1".equals(
                        serverAddress
                )
        ) {

            throw new IllegalStateException(
                    "El perfil desktop de produccion "
                            + "solo puede escuchar en loopback. "
                            + "server.address="
                            + serverAddress
            );
        }
    }

    @Bean
    SecurityFilterChain desktopProdSecurityFilterChain(
            HttpSecurity http)
            throws Exception {

        /*
         * CORS desactivado:
         * Angular y API se sirven desde el mismo origen.
         *
         * Sin cabeceras CORS, un navegador externo no puede
         * utilizar esta API desde otro origen.
         */
        return http
                .cors(
                        AbstractHttpConfigurer::disable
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
                                        .anyRequest()
                                        .permitAll()
                )
                .build();
    }

    /**
     * Evita que Spring Boot genere credenciales HTTP aleatorias.
     *
     * En modo desktop la barrera de red es el propio loopback.
     */
    @Bean
    UserDetailsService desktopProdUserDetailsService() {

        return username -> {

            throw new UsernameNotFoundException(
                    "Autenticacion HTTP no utilizada "
                            + "en modo desktop local"
            );
        };
    }

    String getServerAddress() {

        return serverAddress;
    }
}