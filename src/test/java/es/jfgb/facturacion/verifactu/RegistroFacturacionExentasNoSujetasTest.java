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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistroFacturacionExentasNoSujetasTest {

    @Test
    void creaDesglosesExentoYNoSujetoYGeneraXmlValido() {

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        RegistroFacturacionRepository registroRepository =
                mock(RegistroFacturacionRepository.class);

        VerifactuSistemaProperties sistemaProperties =
                mock(VerifactuSistemaProperties.class);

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
                "Empresa de Prueba SL"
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
                "FAC"
        );

        Factura factura =
                new Factura();

        asignarId(
                factura,
                70L
        );

        factura.setEmpresa(
                empresa
        );

        factura.setSerie(
                serie
        );

        factura.setNumero(
                120L
        );

        factura.setFechaExpedicion(
                LocalDate.of(
                        2026,
                        10,
                        16
                )
        );

        factura.setTipoFactura(
                TipoFactura.F1
        );

        factura.setEstado(
                EstadoFactura.EMITIDA
        );

        factura.setClienteNombre(
                "Cliente Fiscal"
        );

        factura.setClienteNif(
                "11111111H"
        );

        factura.setClienteCodigoPais(
                "ES"
        );

        factura.agregarLinea(
                linea(
                        "Servicio exento",
                        "100.00",
                        TratamientoFiscal.E1
                )
        );

        factura.agregarLinea(
                linea(
                        "Servicio no sujeto localizacion",
                        "50.00",
                        TratamientoFiscal.N2
                )
        );

        factura.setBaseImponible(
                new BigDecimal("150.00")
        );

        factura.setCuotaImpuesto(
                new BigDecimal("0.00")
        );

        factura.setTotal(
                new BigDecimal("150.00")
        );

        when(
                empresaRepository.findConBloqueo(1L)
        ).thenReturn(
                Optional.of(empresa)
        );

        when(
                registroRepository.existsByFactura_IdAndTipoRegistro(
                        70L,
                        TipoRegistroFacturacion.ALTA
                )
        ).thenReturn(false);

        when(
                registroRepository.findTopByEmpresa_IdOrderByIdDesc(
                        1L
                )
        ).thenReturn(
                Optional.empty()
        );

        prepararSistema(
                empresaRepository,
                registroRepository,
                sistemaProperties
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

        List<RegistroFacturacionDesglose> desgloses =
                registro.getDesgloses();

        assertEquals(
                2,
                desgloses.size()
        );

        RegistroFacturacionDesglose exento =
                desgloses.get(0);

        assertNull(
                exento.getCalificacionOperacion()
        );

        assertEquals(
                "E1",
                exento.getOperacionExenta()
        );

        assertNull(
                exento.getTipoImpositivo()
        );

        assertNull(
                exento.getCuotaRepercutida()
        );

        RegistroFacturacionDesglose noSujeto =
                desgloses.get(1);

        assertEquals(
                "N2",
                noSujeto.getCalificacionOperacion()
        );

        assertNull(
                noSujeto.getOperacionExenta()
        );

        assertNull(
                noSujeto.getTipoImpositivo()
        );

        assertNull(
                noSujeto.getCuotaRepercutida()
        );

        asignarId(
                registro,
                71L
        );

        AeatRegistroAltaMapper mapper =
                new AeatRegistroAltaMapper();

        AeatSolicitudAltaXmlBuilder xmlBuilder =
                new AeatSolicitudAltaXmlBuilder(
                        mapper
                );

        String xml =
                xmlBuilder.generarXml(
                        registro
                );

        assertTrue(
                xml.contains("OperacionExenta"),
                xml
        );

        assertTrue(
                xml.contains(">E1<"),
                xml
        );

        assertTrue(
                xml.contains("CalificacionOperacion"),
                xml
        );

        assertTrue(
                xml.contains(">N2<"),
                xml
        );

        AeatXmlSchemaValidator validator =
                new AeatXmlSchemaValidator();

        assertDoesNotThrow(
                () -> validator.validar(xml)
        );
    }

    private FacturaLinea linea(
            String descripcion,
            String base,
            TratamientoFiscal tratamientoFiscal) {

        FacturaLinea linea =
                new FacturaLinea();

        linea.setDescripcion(
                descripcion
        );

        linea.setCantidad(
                BigDecimal.ONE
        );

        linea.setPrecioUnitario(
                new BigDecimal(base)
        );

        linea.setSigno(1);

        linea.setTipoImpuesto(
                TipoImpuesto.IGIC
        );

        linea.setTratamientoFiscal(
                tratamientoFiscal
        );

        linea.setPorcentajeImpuesto(
                new BigDecimal("0.00")
        );

        linea.setBaseImponible(
                new BigDecimal(base)
        );

        linea.setCuotaImpuesto(
                new BigDecimal("0.00")
        );

        linea.setTotal(
                new BigDecimal(base)
        );

        linea.setOrden(
                tratamientoFiscal == TratamientoFiscal.E1
                        ? 1
                        : 2
        );

        return linea;
    }

    private void prepararSistema(
            EmpresaRepository empresaRepository,
            RegistroFacturacionRepository registroRepository,
            VerifactuSistemaProperties sistemaProperties) {

        when(sistemaProperties.getNombreRazon())
                .thenReturn("Gombeth Software Solutions Test");

        when(sistemaProperties.getNif())
                .thenReturn("B12345678");

        when(sistemaProperties.getNombreSistema())
                .thenReturn("Gombeth Factura");

        when(sistemaProperties.getIdSistema())
                .thenReturn("GF");

        when(sistemaProperties.getVersion())
                .thenReturn("0.0.1-SNAPSHOT");

        when(sistemaProperties.getSoloVerifactu())
                .thenReturn("S");

        when(sistemaProperties.getMultiOt())
                .thenReturn("S");

        when(empresaRepository.count())
                .thenReturn(1L);

        when(
                registroRepository.saveAndFlush(
                        any(RegistroFacturacion.class)
                )
        ).thenAnswer(
                invocation -> invocation.getArgument(0)
        );
    }

    private static void asignarId(
            Object entidad,
            Long id) {

        try {
            Field field =
                    entidad.getClass()
                            .getDeclaredField("id");

            field.setAccessible(true);
            field.set(entidad, id);

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "No se pudo asignar id de prueba",
                    e
            );
        }
    }
}
