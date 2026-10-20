package es.jfgb.facturacion.security;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class AeatPreHttpSecurityConfigurationTest {

    @Test
    void rechazaUsuarioVacio() {

        IllegalStateException excepcion =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                new AeatPreHttpSecurityConfiguration(
                                        " ",
                                        "PasswordDePrueba"
                                )
                );

        assertTrue(
                excepcion.getMessage()
                        .contains(
                                "VERIFACTU_HTTP_USER"
                        )
        );
    }

    @Test
    void rechazaPasswordVacio() {

        IllegalStateException excepcion =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                new AeatPreHttpSecurityConfiguration(
                                        "operador",
                                        " "
                                )
                );

        assertTrue(
                excepcion.getMessage()
                        .contains(
                                "VERIFACTU_HTTP_PASSWORD"
                        )
        );
    }

    @Test
    void creaUsuarioVerifactuConPasswordCodificada() {

        AeatPreHttpSecurityConfiguration config =
                new AeatPreHttpSecurityConfiguration(
                        " operador ",
                        "PasswordDePrueba"
                );

        PasswordEncoder encoder =
                config.verifactuHttpPasswordEncoder();

        UserDetailsService users =
                config.verifactuHttpUserDetailsService(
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
                                                        "ROLE_VERIFACTU"
                                                )
                        )
        );
    }

    @Test
    void configuracionAeatSoloExisteEnAeatPreSinDev() {

        Profile profile =
                AeatPreHttpSecurityConfiguration.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "aeat-pre & !dev"
                },
                profile.value()
        );
    }

    @Test
    void configuracionLocalNoSustituyeAeatPreReal() {

        Profile profile =
                LocalHttpSecurityConfiguration.class
                        .getAnnotation(
                                Profile.class
                        );

        assertNotNull(
                profile
        );

        assertArrayEquals(
                new String[]{
                        "dev",
                        "!prod & !aeat-pre"
                },
                profile.value()
        );
    }
}