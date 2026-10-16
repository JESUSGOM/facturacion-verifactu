package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.cliente.ClienteRepository;
import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import es.jfgb.facturacion.producto.Producto;
import es.jfgb.facturacion.producto.ProductoRepository;
import es.jfgb.facturacion.serie.SerieFacturacion;
import es.jfgb.facturacion.serie.SerieFacturacionRepository;
import es.jfgb.facturacion.serie.TipoSerieFacturacion;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaInversionSujetoPasivoTest {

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

    private FacturaService service;

    @BeforeEach
    void setUp() {

        service =
                new FacturaService(
                        facturaRepository,
                        empresaRepository,
                        clienteRepository,
                        serieRepository,
                        productoRepository,
                        registroFacturacionService
                );
    }

    @Test
    void facturaSimplificadaF2RechazaS2() {

        Empresa empresa =
                new Empresa();

        empresa.setActiva(true);

        SerieFacturacion serie =
                new SerieFacturacion();

        serie.setCodigo("SIM");
        serie.setActiva(true);
        serie.setTipoSerie(
                TipoSerieFacturacion.SIMPLIFICADA
        );

        Producto producto =
                new Producto();

        producto.setNombre(
                "Servicio con inversion"
        );

        producto.setPrecio(
                new BigDecimal("100.00")
        );

        producto.setTipoImpuesto(
                TipoImpuesto.IGIC
        );

        producto.setTratamientoFiscal(
                TratamientoFiscal.S2
        );

        producto.setPorcentajeImpuesto(
                new BigDecimal("0.00")
        );

        producto.setActivo(true);

        when(
                empresaRepository.findById(1L)
        ).thenReturn(
                Optional.of(empresa)
        );

        when(
                serieRepository.findByIdAndEmpresa_Id(
                        20L,
                        1L
                )
        ).thenReturn(
                Optional.of(serie)
        );

        when(
                productoRepository.findByIdAndEmpresa_Id(
                        30L,
                        1L
                )
        ).thenReturn(
                Optional.of(producto)
        );

        FacturaSimplificadaRequest request =
                new FacturaSimplificadaRequest(
                        20L,
                        null,
                        List.of(
                                new FacturaLineaRequest(
                                        30L,
                                        BigDecimal.ONE
                                )
                        )
                );

        ResponseStatusException ex =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.crearBorradorSimplificado(
                                1L,
                                request
                        )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                ex.getStatusCode()
        );

        assertTrue(
                ex.getReason().contains("S2")
        );

        verify(
                facturaRepository,
                never()
        ).saveAndFlush(
                any()
        );
    }
}
