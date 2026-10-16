package es.jfgb.facturacion.cliente;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteDestinatarioExtranjeroTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    private ClienteService service;

    @BeforeEach
    void setUp() {

        service =
                new ClienteService(
                        clienteRepository,
                        empresaRepository
                );
    }

    @Test
    void creaClienteExtranjeroConIDOtro() {

        Empresa empresa =
                new Empresa();

        empresa.setActiva(
                true
        );

        when(
                empresaRepository.findById(
                        1L
                )
        ).thenReturn(
                Optional.of(
                        empresa
                )
        );

        when(
                clienteRepository.saveAndFlush(
                        any(
                                Cliente.class
                        )
                )
        ).thenAnswer(
                invocation ->
                        invocation.getArgument(
                                0
                        )
        );

        ClienteRequest request =
                new ClienteRequest();

        request.setNombre(
                "Cliente Portugal"
        );

        request.setCodigoPais(
                "pt"
        );

        request.setTipoIdentificacionFiscal(
                "02"
        );

        request.setIdOtro(
                "PT123456789"
        );

        ClienteResponse response =
                service.crear(
                        1L,
                        request
                );

        assertNull(
                response.nif()
        );

        assertEquals(
                "PT",
                response.codigoPais()
        );

        assertEquals(
                "02",
                response.tipoIdentificacionFiscal()
        );

        assertEquals(
                "PT123456789",
                response.idOtro()
        );
    }

    @Test
    void rechazaClienteExtranjeroSinIDOtro() {

        Empresa empresa =
                new Empresa();

        empresa.setActiva(
                true
        );

        when(
                empresaRepository.findById(
                        1L
                )
        ).thenReturn(
                Optional.of(
                        empresa
                )
        );

        ClienteRequest request =
                new ClienteRequest();

        request.setNombre(
                "Cliente extranjero"
        );

        request.setCodigoPais(
                "FR"
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.crear(
                                1L,
                                request
                        )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(
                clienteRepository,
                never()
        ).saveAndFlush(
                any()
        );
    }
}
