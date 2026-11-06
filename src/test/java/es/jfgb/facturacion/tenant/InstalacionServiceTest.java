package es.jfgb.facturacion.tenant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InstalacionServiceTest {

    @Mock
    private InstalacionRepository
            instalacionRepository;

    @Test
    void provisionaTokenYGuardaSoloSuHash() {

        when(
                instalacionRepository
                        .saveAndFlush(
                                any(Instalacion.class)
                        )
        ).thenAnswer(
                invocation ->
                        invocation.getArgument(0)
        );

        InstalacionService service =
                new InstalacionService(
                        instalacionRepository
                );

        InstalacionService
                .CredencialesInstalacion credenciales =
                service.provisionar();

        assertNotNull(
                UUID.fromString(
                        credenciales.uuid()
                )
        );

        assertNotNull(
                credenciales.token()
        );

        assertFalse(
                credenciales.token()
                        .isBlank()
        );

        ArgumentCaptor<Instalacion> captor =
                ArgumentCaptor.forClass(
                        Instalacion.class
                );

        verify(
                instalacionRepository
        ).saveAndFlush(
                captor.capture()
        );

        Instalacion guardada =
                captor.getValue();

        assertEquals(
                credenciales.uuid(),
                guardada.getUuid()
        );

        assertNotEquals(
                credenciales.token(),
                guardada.getTokenHash()
        );

        assertEquals(
                64,
                guardada
                        .getTokenHash()
                        .length()
        );

        assertEquals(
                InstalacionService
                        .calcularHashToken(
                                credenciales.token()
                        ),
                guardada.getTokenHash()
        );

        assertNull(
                guardada.getEmpresa()
        );

        assertTrue(
                guardada.isActiva()
        );
    }

    @Test
    void autenticaInstalacionActiva() {

        String uuid =
                UUID.randomUUID()
                        .toString();

        String token =
                "token-prueba-seguro";

        String hash =
                InstalacionService
                        .calcularHashToken(
                                token
                        );

        Instalacion instalacion =
                new Instalacion();

        instalacion.setUuid(
                uuid
        );

        instalacion.setTokenHash(
                hash
        );

        instalacion.setActiva(
                true
        );

        when(
                instalacionRepository
                        .findByUuidAndTokenHashAndActivaTrue(
                                eq(uuid),
                                eq(hash)
                        )
        ).thenReturn(
                Optional.of(
                        instalacion
                )
        );

        InstalacionService service =
                new InstalacionService(
                        instalacionRepository
                );

        assertSame(
                instalacion,
                service.autenticar(
                        uuid,
                        token
                )
        );
    }

    @Test
    void rechazaCredencialesIncorrectas() {

        String uuid =
                UUID.randomUUID()
                        .toString();

        String token =
                "token-no-valido";

        when(
                instalacionRepository
                        .findByUuidAndTokenHashAndActivaTrue(
                                eq(uuid),
                                anyString()
                        )
        ).thenReturn(
                Optional.empty()
        );

        InstalacionService service =
                new InstalacionService(
                        instalacionRepository
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.autenticar(
                                        uuid,
                                        token
                                )
                );

        assertEquals(
                401,
                error
                        .getStatusCode()
                        .value()
        );
    }

    @Test
    void rechazaUuidManipulado() {

        InstalacionService service =
                new InstalacionService(
                        instalacionRepository
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.autenticar(
                                        "empresa-17",
                                        "token"
                                )
                );

        assertEquals(
                401,
                error
                        .getStatusCode()
                        .value()
        );

        verifyNoInteractions(
                instalacionRepository
        );
    }
}