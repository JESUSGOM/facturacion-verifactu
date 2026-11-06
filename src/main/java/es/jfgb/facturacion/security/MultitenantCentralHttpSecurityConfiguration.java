package es.jfgb.facturacion.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("prod & multitenant-central & !desktop & !aeat-pre")
public class MultitenantCentralHttpSecurityConfiguration {

    @Bean
    SecurityFilterChain multitenantCentralSecurityFilterChain(
            HttpSecurity http)
            throws Exception {

        return http
                .csrf(
                        AbstractHttpConfigurer::disable
                )
                .cors(
                        AbstractHttpConfigurer::disable
                )
                .sessionManagement(
                        session ->
                                session.sessionCreationPolicy(
                                        SessionCreationPolicy.STATELESS
                                )
                )
                .authorizeHttpRequests(
                        authorization ->
                                authorization
                                        .anyRequest()
                                        .permitAll()
                )
                .httpBasic(
                        AbstractHttpConfigurer::disable
                )
                .formLogin(
                        AbstractHttpConfigurer::disable
                )
                .logout(
                        AbstractHttpConfigurer::disable
                )
                .build();
    }
}