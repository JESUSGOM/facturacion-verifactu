package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.cliente.ClienteRepository;
import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.producto.ProductoRepository;
import es.jfgb.facturacion.serie.SerieFacturacionRepository;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FacturaServiceNifEmisorTest {

    @Test
    void rechazaNifEmisorInvalidoAntesDeConsumirNumeracion() {

        FacturaRepository facturaRepository =
                mock(FacturaRepository.class);

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        ClienteRepository clienteRepository =
                mock(ClienteRepository.class);

        SerieFacturacionRepository serieRepository =
                mock(SerieFacturacionRepository.class);

        ProductoRepository productoRepository =
                mock(ProductoRepository.class);

        RegistroFacturacionService registroFacturacionService =
                mock(RegistroFacturacionService.class);

        Empresa empresa =
                new Empresa();

        empresa.setActiva(true);
        empresa.setCodigoPais("ES");

        /*
         * CIF erroneo que genero el fault 4116
         * durante la prueba PRE.
         */
        empresa.setNif(
                "A82232692"
        );

        Factura factura =
                new Factura();

        factura.setEmpresa(
                empresa
        );

        factura.setEstado(
                EstadoFactura.BORRADOR
        );

        factura.setNumero(
                null
        );

        when(
                facturaRepository.findConBloqueo(
                        1L,
                        50L
                )
        ).thenReturn(
                Optional.of(factura)
        );

        FacturaService service =
                new FacturaService(
                        facturaRepository,
                        empresaRepository,
                        clienteRepository,
                        serieRepository,
                        productoRepository,
                        registroFacturacionService
                );

        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.emitir(
                                        1L,
                                        50L
                                )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                error.getStatusCode()
        );

        assertEquals(
                "El NIF/CIF espanol de la empresa emisora no es valido",
                error.getReason()
        );

        assertNull(
                factura.getNumero()
        );

        /*
         * Si estas dos verificaciones pasan, el rechazo
         * ha ocurrido antes de acceder a la serie y antes
         * de crear el registro VERI*FACTU.
         */
        verifyNoInteractions(
                serieRepository
        );

        verifyNoInteractions(
                registroFacturacionService
        );
    }
}