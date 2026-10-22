package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import es.jfgb.facturacion.factura.EstadoFactura;
import es.jfgb.facturacion.factura.Factura;
import es.jfgb.facturacion.factura.FacturaLinea;
import es.jfgb.facturacion.factura.TipoFactura;
import es.jfgb.facturacion.serie.SerieFacturacion;
import es.jfgb.facturacion.verifactu.aeat.AeatRegistroAltaMapper;
import es.jfgb.facturacion.verifactu.aeat.AeatSolicitudAltaXmlBuilder;
import es.jfgb.facturacion.verifactu.aeat.AeatXmlSchemaValidator;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistroFacturacionImpuestosAeatTest {

    @Test
    void ivaOrdinarioGeneraImpuesto01Clave01YXmlValido() {

        comprobarImpuesto(
                TipoImpuesto.IVA,
                "21.00",
                "21.00",
                "121.00",
                "01",
                "01"
        );
    }


    @Test
    void ipsiGeneraImpuesto02SinClaveRegimenYXmlValido() {

        comprobarImpuesto(
                TipoImpuesto.IPSI,
                "4.00",
                "4.00",
                "104.00",
                "02",
                null
        );
    }


    @Test
    void igicOrdinarioGeneraImpuesto03Clave01YXmlValido() {

        comprobarImpuesto(
                TipoImpuesto.IGIC,
                "7.00",
                "7.00",
                "107.00",
                "03",
                "01"
        );
    }


    private void comprobarImpuesto(
            TipoImpuesto tipoImpuesto,
            String porcentaje,
            String cuota,
            String total,
            String impuestoAeat,
            String claveRegimenEsperada) {

        EmpresaRepository empresaRepository =
                mock(
                        EmpresaRepository.class
                );

        RegistroFacturacionRepository registroRepository =
                mock(
                        RegistroFacturacionRepository.class
                );

        VerifactuSistemaProperties sistemaProperties =
                mock(
                        VerifactuSistemaProperties.class
                );


        Empresa empresa =
                new Empresa();

        asignarId(
                empresa,
                1L
        );

        empresa.setNif(
                "B12345678"
        );

        empresa.setRazonSocial(
                "Empresa Fiscal Test SL"
        );

        empresa.setTipoImpuesto(
                tipoImpuesto
        );

        empresa.setVerifactuNumeroInstalacion(
                "TEST-FISCAL-1"
        );


        SerieFacturacion serie =
                new SerieFacturacion();

        serie.setEmpresa(
                empresa
        );

        serie.setCodigo(
                "TAX"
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

        factura.setSerie(
                serie
        );

        factura.setNumero(
                1L
        );

        factura.setFechaExpedicion(
                LocalDate.of(
                        2026,
                        10,
                        22
                )
        );

        factura.setTipoFactura(
                TipoFactura.F2
        );

        factura.setEstado(
                EstadoFactura.EMITIDA
        );

        factura.setCliente(
                null
        );

        factura.setClienteNombre(
                null
        );

        factura.setClienteNif(
                null
        );

        factura.setClienteCodigoPais(
                null
        );

        factura.setBaseImponible(
                new BigDecimal("100.00")
        );

        factura.setCuotaImpuesto(
                new BigDecimal(cuota)
        );

        factura.setTotal(
                new BigDecimal(total)
        );


        FacturaLinea linea =
                new FacturaLinea();

        linea.setDescripcion(
                "Prueba fiscal "
                        + tipoImpuesto.name()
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
                tipoImpuesto
        );

        linea.setTratamientoFiscal(
                TratamientoFiscal.S1
        );

        linea.setClaveRegimen(
                claveRegimenEsperada
        );

        linea.setPorcentajeImpuesto(
                new BigDecimal(porcentaje)
        );

        linea.setBaseImponible(
                new BigDecimal("100.00")
        );

        linea.setCuotaImpuesto(
                new BigDecimal(cuota)
        );

        linea.setTotal(
                new BigDecimal(total)
        );

        linea.setOrden(
                1
        );


        factura.agregarLinea(
                linea
        );


        when(
                empresaRepository.findConBloqueo(
                        1L
                )
        ).thenReturn(
                Optional.of(
                        empresa
                )
        );


        when(
                registroRepository
                        .existsByFactura_IdAndTipoRegistro(
                                100L,
                                TipoRegistroFacturacion.ALTA
                        )
        ).thenReturn(
                false
        );


        when(
                registroRepository
                        .findTopByEmpresa_IdOrderByIdDesc(
                                1L
                        )
        ).thenReturn(
                Optional.empty()
        );


        when(
                sistemaProperties.getNombreRazon()
        ).thenReturn(
                "Gombeth Software Solutions Test"
        );

        when(
                sistemaProperties.getNif()
        ).thenReturn(
                "B12345678"
        );

        when(
                sistemaProperties.getNombreSistema()
        ).thenReturn(
                "Gombeth Factura"
        );

        when(
                sistemaProperties.getIdSistema()
        ).thenReturn(
                "GF"
        );

        when(
                sistemaProperties.getVersion()
        ).thenReturn(
                "0.0.1-SNAPSHOT"
        );

        when(
                sistemaProperties.getSoloVerifactu()
        ).thenReturn(
                "S"
        );

        when(
                sistemaProperties.getMultiOt()
        ).thenReturn(
                "S"
        );

        when(
                empresaRepository.count()
        ).thenReturn(
                1L
        );


        when(
                registroRepository.saveAndFlush(
                        any(
                                RegistroFacturacion.class
                        )
                )
        ).thenAnswer(
                invocation ->
                        invocation.getArgument(
                                0
                        )
        );


        RegistroFacturacionService service =
                new RegistroFacturacionService(
                        empresaRepository,
                        registroRepository,
                        new HuellaVerifactuService(),
                        sistemaProperties
                );


        RegistroFacturacion registro =
                service.crearAlta(
                        factura
                );


        assertNotNull(
                registro
        );

        assertEquals(
                1,
                registro.getDesgloses().size()
        );


        RegistroFacturacionDesglose desglose =
                registro.getDesgloses()
                        .getFirst();


        /*
         * =====================================================
         * REGISTRO VERI*FACTU
         * =====================================================
         */

        assertEquals(
                impuestoAeat,
                desglose.getImpuesto()
        );

        if (claveRegimenEsperada == null) {

            assertNull(
                    desglose.getClaveRegimen()
            );

        }
        else {

            assertEquals(
                    claveRegimenEsperada,
                    desglose.getClaveRegimen()
            );
        }


        assertEquals(
                "S1",
                desglose.getCalificacionOperacion()
        );

        assertEquals(
                new BigDecimal(porcentaje),
                desglose.getTipoImpositivo()
        );

        assertEquals(
                new BigDecimal("100.00"),
                desglose.getBaseImponibleOImporteNoSujeto()
        );

        assertEquals(
                new BigDecimal(cuota),
                desglose.getCuotaRepercutida()
        );


        /*
         * El mapper exige un registro persistido.
         */
        asignarId(
                registro,
                200L
        );


        /*
         * =====================================================
         * MAPPER AEAT
         * =====================================================
         */

        AeatRegistroAltaMapper mapper =
                new AeatRegistroAltaMapper();


        var alta =
                mapper.convertir(
                        registro
                );


        assertNotNull(
                alta.getDesglose()
        );

        assertEquals(
                1,
                alta.getDesglose()
                        .getDetalleDesglose()
                        .size()
        );


        var detalle =
                alta.getDesglose()
                        .getDetalleDesglose()
                        .getFirst();


        assertEquals(
                impuestoAeat,
                detalle.getImpuesto()
        );


        if (claveRegimenEsperada == null) {

            assertNull(
                    detalle.getClaveRegimen()
            );

        }
        else {

            assertEquals(
                    claveRegimenEsperada,
                    detalle.getClaveRegimen()
            );
        }


        assertEquals(
                "S1",
                detalle.getCalificacionOperacion()
                        .value()
        );


        /*
         * =====================================================
         * XML + XSD
         * =====================================================
         */

        AeatSolicitudAltaXmlBuilder xmlBuilder =
                new AeatSolicitudAltaXmlBuilder(
                        mapper
                );


        String xml =
                xmlBuilder.generarXml(
                        registro
                );


        assertNotNull(
                xml
        );


        AeatXmlSchemaValidator validator =
                new AeatXmlSchemaValidator();


        assertDoesNotThrow(
                () ->
                        validator.validar(
                                xml
                        )
        );


        System.out.println(
                "VERIFACTU_IMPUESTO_"
                        + tipoImpuesto.name()
                        + "_OK=true"
        );

        System.out.println(
                "VERIFACTU_IMPUESTO_"
                        + tipoImpuesto.name()
                        + "_AEAT="
                        + impuestoAeat
        );

        System.out.println(
                "VERIFACTU_IMPUESTO_"
                        + tipoImpuesto.name()
                        + "_CLAVE_REGIMEN="
                        + (
                            claveRegimenEsperada == null
                                    ? "NULL"
                                    : claveRegimenEsperada
                        )
        );

        System.out.println(
                "VERIFACTU_IMPUESTO_"
                        + tipoImpuesto.name()
                        + "_XSD=true"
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

        }
        catch (ReflectiveOperationException ex) {

            throw new IllegalStateException(
                    "No se pudo asignar ID de prueba",
                    ex
            );
        }
    }
}