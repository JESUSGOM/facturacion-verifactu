package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.cliente.Cliente;
import es.jfgb.facturacion.cliente.ClienteRepository;
import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.producto.ProductoRepository;
import es.jfgb.facturacion.serie.SerieFacturacion;
import es.jfgb.facturacion.serie.SerieFacturacionRepository;
import es.jfgb.facturacion.serie.TipoSerieFacturacion;
import es.jfgb.facturacion.verifactu.RegistroFacturacionService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FacturaServiceSnapshotClienteEmisionTest {

    @Test
    void emitirF1RefrescaSnapshotClienteAntesDeCrearRegistroVerifactu() {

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
                "42086955Z"
        );

        empresa.setRazonSocial(
                "JESUS FRANCISCO GOMEZ BETHENCOURT"
        );


        /*
         * Cliente actual.
         *
         * Representa el maestro ya corregido.
         */
        Cliente cliente =
                new Cliente();

        asignarId(
                cliente,
                8L
        );

        cliente.setActivo(
                true
        );

        cliente.setNif(
                "A28232692"
        );

        cliente.setNombre(
                "Cliente actualizado"
        );

        cliente.setDireccion(
                "Direccion nueva"
        );

        cliente.setCodigoPostal(
                "28040"
        );

        cliente.setMunicipio(
                "Madrid"
        );

        cliente.setProvincia(
                "Madrid"
        );

        cliente.setCodigoPais(
                "ES"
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

        serie.setDescripcion(
                "Facturas"
        );

        serie.setTipoSerie(
                TipoSerieFacturacion.ORDINARIA
        );

        serie.setActiva(
                true
        );

        serie.setUltimoNumero(
                7L
        );


        Factura factura =
                new Factura();

        asignarId(
                factura,
                50L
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
                TipoFactura.F1
        );

        factura.setEstado(
                EstadoFactura.BORRADOR
        );

        factura.setNumero(
                null
        );


        /*
         * Snapshot antiguo que reproduce exactamente
         * el problema detectado durante la prueba PRE.
         */
        factura.setClienteNif(
                "A28262692"
        );

        factura.setClienteNombre(
                "Cliente antiguo"
        );

        factura.setClienteDireccion(
                "Direccion antigua"
        );

        factura.setClienteCodigoPais(
                "ES"
        );


        factura.setBaseImponible(
                new BigDecimal("100.00")
        );

        factura.setCuotaImpuesto(
                new BigDecimal("7.00")
        );

        factura.setTotal(
                new BigDecimal("107.00")
        );


        FacturaLinea linea =
                new FacturaLinea();

        linea.setDescripcion(
                "Servicio de prueba"
        );

        linea.setCantidad(
                BigDecimal.ONE
        );

        linea.setPrecioUnitario(
                new BigDecimal("100.0000")
        );

        linea.setSigno(
                1
        );

        linea.setTipoImpuesto(
                TipoImpuesto.IGIC
        );

        linea.setPorcentajeImpuesto(
                new BigDecimal("7.00")
        );

        linea.setBaseImponible(
                new BigDecimal("100.00")
        );

        linea.setCuotaImpuesto(
                new BigDecimal("7.00")
        );

        linea.setTotal(
                new BigDecimal("107.00")
        );

        linea.setOrden(
                1
        );

        /*
         * Linea historica suficiente para este test.
         * El propio FacturaService admite producto nulo
         * en la validacion de emision.
         */
        linea.setProducto(
                null
        );

        factura.agregarLinea(
                linea
        );


        when(
                facturaRepository.findConBloqueo(
                        1L,
                        50L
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
                facturaRepository.saveAndFlush(
                        any(Factura.class)
                )
        ).thenAnswer(
                invocation ->
                        invocation.getArgument(0)
        );


        /*
         * La comprobacion se hace DENTRO de crearAlta().
         * Asi demostramos que VERI*FACTU ya recibe el
         * snapshot corregido, no solo que queda corregido
         * despues.
         */
        doAnswer(invocation -> {

            Factura enviada =
                    invocation.getArgument(0);

            assertEquals(
                    "A28232692",
                    enviada.getClienteNif()
            );

            assertEquals(
                    "Cliente actualizado",
                    enviada.getClienteNombre()
            );

            assertEquals(
                    "Direccion nueva",
                    enviada.getClienteDireccion()
            );

            assertEquals(
                    "28040",
                    enviada.getClienteCodigoPostal()
            );

            return null;

        }).when(
                registroFacturacionService
        ).crearAlta(
                any(Factura.class)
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


        service.emitir(
                1L,
                50L
        );


        assertEquals(
                EstadoFactura.EMITIDA,
                factura.getEstado()
        );

        assertEquals(
                8L,
                factura.getNumero()
        );

        assertEquals(
                8L,
                serie.getUltimoNumero()
        );

        assertEquals(
                "A28232692",
                factura.getClienteNif()
        );

        verify(
                registroFacturacionService
        ).crearAlta(
                factura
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