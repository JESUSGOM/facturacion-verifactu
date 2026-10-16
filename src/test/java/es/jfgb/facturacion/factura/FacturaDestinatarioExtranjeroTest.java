package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.cliente.Cliente;
import es.jfgb.facturacion.cliente.ClienteRepository;
import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.producto.Producto;
import es.jfgb.facturacion.producto.ProductoRepository;
import es.jfgb.facturacion.serie.SerieFacturacion;
import es.jfgb.facturacion.serie.SerieFacturacionRepository;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaDestinatarioExtranjeroTest {

    @Mock
    private FacturaRepository facturaRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private SerieFacturacionRepository serieRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private RegistroFacturacionService registroFacturacionService;

    @Test
    void copiaIDOtroDelClienteAlSnapshotDeFactura() {

        FacturaService service =
                new FacturaService(
                        facturaRepository,
                        empresaRepository,
                        clienteRepository,
                        serieRepository,
                        productoRepository,
                        registroFacturacionService
                );

        Empresa empresa =
                new Empresa();

        empresa.setActiva(
                true
        );

        Cliente cliente =
                new Cliente();

        cliente.setActivo(
                true
        );

        cliente.setNombre(
                "Cliente Portugal"
        );

        cliente.setNif(
                null
        );

        cliente.setCodigoPais(
                "PT"
        );

        cliente.setTipoIdentificacionFiscal(
                "02"
        );

        cliente.setIdOtro(
                "PT123456789"
        );

        SerieFacturacion serie =
                new SerieFacturacion();

        serie.setCodigo(
                "FAC"
        );

        serie.setDescripcion(
                "Facturas"
        );

        serie.setActiva(
                true
        );

        Producto producto =
                new Producto();

        producto.setNombre(
                "Servicio"
        );

        producto.setPrecio(
                new BigDecimal(
                        "100.00"
                )
        );

        producto.setTipoImpuesto(
                TipoImpuesto.IGIC
        );

        producto.setPorcentajeImpuesto(
                new BigDecimal(
                        "7.00"
                )
        );

        producto.setActivo(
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
                clienteRepository.findByIdAndEmpresa_Id(
                        10L,
                        1L
                )
        ).thenReturn(
                Optional.of(
                        cliente
                )
        );

        when(
                serieRepository.findByIdAndEmpresa_Id(
                        20L,
                        1L
                )
        ).thenReturn(
                Optional.of(
                        serie
                )
        );

        when(
                productoRepository.findByIdAndEmpresa_Id(
                        30L,
                        1L
                )
        ).thenReturn(
                Optional.of(
                        producto
                )
        );

        when(
                facturaRepository.saveAndFlush(
                        any(
                                Factura.class
                        )
                )
        ).thenAnswer(
                invocation ->
                        invocation.getArgument(
                                0
                        )
        );

        FacturaRequest request =
                new FacturaRequest(
                        10L,
                        20L,
                        null,
                        List.of(
                                new FacturaLineaRequest(
                                        30L,
                                        BigDecimal.ONE
                                )
                        )
                );

        service.crearBorrador(
                1L,
                request
        );

        ArgumentCaptor<Factura> captor =
                ArgumentCaptor.forClass(
                        Factura.class
                );

        org.mockito.Mockito.verify(
                facturaRepository
        ).saveAndFlush(
                captor.capture()
        );

        Factura factura =
                captor.getValue();

        assertNull(
                factura.getClienteNif()
        );

        assertEquals(
                "PT",
                factura.getClienteCodigoPais()
        );

        assertEquals(
                "02",
                factura.getClienteTipoIdentificacionFiscal()
        );

        assertEquals(
                "PT123456789",
                factura.getClienteIdOtro()
        );
    }
}
