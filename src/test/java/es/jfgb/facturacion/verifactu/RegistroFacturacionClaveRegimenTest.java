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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistroFacturacionClaveRegimenTest {

    @Test
    void conservaClaveRegimen17YGeneraXmlValido() {

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        RegistroFacturacionRepository registroRepository =
                mock(RegistroFacturacionRepository.class);

        VerifactuSistemaProperties sistemaProperties =
                mock(VerifactuSistemaProperties.class);

        Empresa empresa = new Empresa();
        asignarId(empresa, 1L);
        empresa.setNif("B12345678");
        empresa.setRazonSocial("Empresa de Prueba SL");
        empresa.setVerifactuNumeroInstalacion("TEST-REGIMEN-1");

        SerieFacturacion serie = new SerieFacturacion();
        serie.setEmpresa(empresa);
        serie.setCodigo("FAC");

        Factura factura = new Factura();
        asignarId(factura, 90L);
        factura.setEmpresa(empresa);
        factura.setSerie(serie);
        factura.setNumero(150L);
        factura.setFechaExpedicion(LocalDate.of(2026, 10, 16));
        factura.setTipoFactura(TipoFactura.F1);
        factura.setEstado(EstadoFactura.EMITIDA);
        factura.setClienteNombre("Cliente Regimen");
        factura.setClienteNif("11111111H");
        factura.setClienteCodigoPais("ES");

        FacturaLinea linea = new FacturaLinea();
        linea.setDescripcion("Operacion regimen especial");
        linea.setCantidad(BigDecimal.ONE);
        linea.setPrecioUnitario(new BigDecimal("100.0000"));
        linea.setSigno(1);
        linea.setTipoImpuesto(TipoImpuesto.IGIC);
        linea.setTratamientoFiscal(TratamientoFiscal.S1);
        linea.setClaveRegimen("17");
        linea.setPorcentajeImpuesto(new BigDecimal("7.00"));
        linea.setBaseImponible(new BigDecimal("100.00"));
        linea.setCuotaImpuesto(new BigDecimal("7.00"));
        linea.setTotal(new BigDecimal("107.00"));
        linea.setOrden(1);
        factura.agregarLinea(linea);

        factura.setBaseImponible(new BigDecimal("100.00"));
        factura.setCuotaImpuesto(new BigDecimal("7.00"));
        factura.setTotal(new BigDecimal("107.00"));

        when(empresaRepository.findConBloqueo(1L))
                .thenReturn(Optional.of(empresa));
        when(registroRepository.existsByFactura_IdAndTipoRegistro(
                90L, TipoRegistroFacturacion.ALTA))
                .thenReturn(false);
        when(registroRepository.findTopByEmpresa_IdOrderByIdDesc(1L))
                .thenReturn(Optional.empty());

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

        RegistroFacturacion registro = service.crearAlta(factura);

        assertEquals(1, registro.getDesgloses().size());
        assertEquals(
                "17",
                registro.getDesgloses().get(0).getClaveRegimen()
        );

        asignarId(registro, 91L);

        String xml =
                new AeatSolicitudAltaXmlBuilder(
                        new AeatRegistroAltaMapper()
                ).generarXml(registro);

        assertTrue(
                xml.contains("ClaveRegimen>17</"),
                xml
        );

        assertDoesNotThrow(
                () -> new AeatXmlSchemaValidator().validar(xml)
        );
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
        when(empresaRepository.count()).thenReturn(1L);
        when(registroRepository.saveAndFlush(any(RegistroFacturacion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static void asignarId(Object entidad, Long id) {
        try {
            Field field = entidad.getClass().getDeclaredField("id");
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
