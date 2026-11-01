package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.cliente.Cliente;
import es.jfgb.facturacion.cliente.ClienteRepository;
import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.producto.ProductoRepository;
import es.jfgb.facturacion.serie.SerieFacturacion;
import es.jfgb.facturacion.serie.SerieFacturacionRepository;
import es.jfgb.facturacion.serie.TipoSerieFacturacion;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FacturaServiceF3SustitucionUnicaTest {

    @Test
    void rechazaEmitirF3SiLaF2YaFueSustituida() {

        FacturaRepository facturaRepository =
                mock(
                        FacturaRepository.class
                );

        EmpresaRepository empresaRepository =
                mock(
                        EmpresaRepository.class
                );

        ClienteRepository clienteRepository =
                mock(
                        ClienteRepository.class
                );

        SerieFacturacionRepository serieRepository =
                mock(
                        SerieFacturacionRepository.class
                );

        ProductoRepository productoRepository =
                mock(
                        ProductoRepository.class
                );

        RegistroFacturacionService registroFacturacionService =
                mock(
                        RegistroFacturacionService.class
                );

        Empresa empresa =
                new Empresa();

        asignarId(
                empresa,
                1L
        );

        empresa.setActiva(
                true
        );

        empresa.setCodigoPais(
                "ES"
        );

        empresa.setNif(
                "A12345674"
        );

        Cliente cliente =
                mock(
                        Cliente.class
                );

        /*
         * F3 requiere destinatario activo antes de alcanzar
         * la validacion de sustitucion unica que prueba este test.
         */
        when(
                cliente.isActivo()
        ).thenReturn(
                true
        );

        SerieFacturacion serie =
                new SerieFacturacion();

        asignarId(
                serie,
                3L
        );

        serie.setEmpresa(
                empresa
        );

        serie.setCodigo(
                "FAC"
        );

        serie.setTipoSerie(
                TipoSerieFacturacion.ORDINARIA
        );

        serie.setActiva(
                true
        );

        serie.setUltimoNumero(
                25L
        );

        Factura original =
                new Factura();

        asignarId(
                original,
                47L
        );

        original.setEmpresa(
                empresa
        );

        original.setTipoFactura(
                TipoFactura.F2
        );

        original.setEstado(
                EstadoFactura.EMITIDA
        );

        original.setNumero(
                4L
        );

        original.setFechaExpedicion(
                LocalDate.of(
                        2026,
                        10,
                        19
                )
        );

        Factura factura =
                new Factura();

        asignarId(
                factura,
                100L
        );

        factura.setEmpresa(
                empresa
        );

        factura.setCliente(
                cliente
        );

        factura.setSerie(
                serie
        );

        factura.setTipoFactura(
                TipoFactura.F3
        );

        factura.setEstado(
                EstadoFactura.BORRADOR
        );

        factura.setNumero(
                null
        );

        FacturaLinea linea =
                new FacturaLinea();

        factura.agregarLinea(
                linea
        );

        FacturaSustituida relacion =
                new FacturaSustituida();

        relacion.setFacturaSustituida(
                original
        );

        relacion.setOrden(
                1
        );

        factura.agregarFacturaSustituida(
                relacion
        );

        Factura f3YaEmitida =
                new Factura();

        f3YaEmitida.setTipoFactura(
                TipoFactura.F3
        );

        f3YaEmitida.setEstado(
                EstadoFactura.EMITIDA
        );

        when(
                facturaRepository.findConBloqueo(
                        1L,
                        100L
                )
        ).thenReturn(
                Optional.of(
                        factura
                )
        );

        when(
                serieRepository.findConBloqueo(
                        3L,
                        1L
                )
        ).thenReturn(
                Optional.of(
                        serie
                )
        );

        when(
                facturaRepository.findConBloqueo(
                        1L,
                        47L
                )
        ).thenReturn(
                Optional.of(
                        original
                )
        );

        when(
                facturaRepository
                        .findSustitutivasEnEstadoConBloqueo(
                                1L,
                                47L,
                                EstadoFactura.EMITIDA
                        )
        ).thenReturn(
                List.of(
                        f3YaEmitida
                )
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
                                        100L
                                )
                );

        assertEquals(
                409,
                error.getStatusCode().value()
        );

        assertEquals(
                "La factura F2 47 ya ha sido sustituida "
                        + "por una factura F3 emitida",
                error.getReason()
        );

        assertEquals(
                25L,
                serie.getUltimoNumero()
        );

        assertNull(
                factura.getNumero()
        );

        assertEquals(
                EstadoFactura.BORRADOR,
                factura.getEstado()
        );

        verify(
                facturaRepository
        ).findConBloqueo(
                1L,
                47L
        );

        verify(
                facturaRepository
        ).findSustitutivasEnEstadoConBloqueo(
                1L,
                47L,
                EstadoFactura.EMITIDA
        );

        verify(
                facturaRepository,
                never()
        ).saveAndFlush(
                any(
                        Factura.class
                )
        );

        verify(
                serieRepository,
                never()
        ).save(
                any(
                        SerieFacturacion.class
                )
        );

        verify(
                registroFacturacionService,
                never()
        ).crearAlta(
                any(
                        Factura.class
                )
        );
    }

    private static void asignarId(
            Object objeto,
            Long id) {

        try {

            Field campo =
                    objeto.getClass()
                            .getDeclaredField(
                                    "id"
                            );

            campo.setAccessible(
                    true
            );

            campo.set(
                    objeto,
                    id
            );

        } catch (ReflectiveOperationException ex) {

            throw new IllegalStateException(
                    "No se pudo asignar el ID de prueba",
                    ex
            );
        }
    }
}