package es.jfgb.facturacion.security;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class ProdHttpSecurityConfigurationTest {

    @Test
    void rechazaUsuarioVacio() {

        IllegalStateException excepcion =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                new ProdHttpSecurityConfiguration(
                                        " ",
                                        "PasswordDePrueba"
                                )
                );

        assertTrue(
                excepcion.getMessage()
                        .contains(
                                "GOMBETH_HTTP_USER"
                        )
        );
    }

    @Test
    void rechazaPasswordVacio() {

        IllegalStateException excepcion =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                new ProdHttpSecurityConfiguration(
                                        "operador",
                                        " "
                                )
                );

        assertTrue(
                excepcion.getMessage()
                        .contains(
                                "GOMBETH_HTTP_PASSWORD"
                        )
        );
    }

    @Test
    void creaUsuarioProduccionConPasswordCodificada() {

        ProdHttpSecurityConfiguration config =
                new ProdHttpSecurityConfiguration(
                        " operador ",
                        "PasswordDePrueba"
                );

        PasswordEncoder encoder =
                config.gombethHttpPasswordEncoder();

        UserDetailsService users =
                config.gombethHttpUserDetailsService(
                        encoder
                );

        UserDetails usuario =
                users.loadUserByUsername(
                        "operador"
                );

        assertEquals(
                "operador",
                usuario.getUsername()
        );

        assertNotEquals(
                "PasswordDePrueba",
                usuario.getPassword()
        );

        assertTrue(
                encoder.matches(
                        "PasswordDePrueba",
                        usuario.getPassword()
                )
        );

        assertTrue(
                usuario.getAuthorities()
                        .stream()
                        .anyMatch(
                                authority ->
                                        authority.getAuthority()
                                                .equals(
                                                        "ROLE_GOMBETH"
                                                )
                        )
        );
    }

    @Test
    void configuracionProdSoloExisteEnProdSinAeatPre() {

        Profile profile =
                ProdHttpSecurityConfiguration.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "prod & !desktop & !aeat-pre & !multitenant-central"
                },
                profile.value()
        );
    }
}