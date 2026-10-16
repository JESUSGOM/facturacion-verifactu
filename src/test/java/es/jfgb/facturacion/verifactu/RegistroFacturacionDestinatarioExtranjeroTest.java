package es.jfgb.facturacion.verifactu;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.PersonaFisicaJuridicaType;
import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TipoImpuesto;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistroFacturacionDestinatarioExtranjeroTest {

    @Test
    void creaSnapshotIDOtroYGeneraXmlValido() {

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
                "Empresa de Prueba SL"
        );

        empresa.setVerifactuNumeroInstalacion(
                "TEST-IDO-1"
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
                50L
        );

        factura.setEmpresa(
                empresa
        );

        factura.setSerie(
                serie
        );

        factura.setNumero(
                101L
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
                "Cliente Portugal"
        );

        factura.setClienteNif(
                null
        );

        factura.setClienteCodigoPais(
                "PT"
        );

        factura.setClienteTipoIdentificacionFiscal(
                "02"
        );

        factura.setClienteIdOtro(
                "PT123456789"
        );

        factura.setBaseImponible(
                new BigDecimal(
                        "100.00"
                )
        );

        factura.setCuotaImpuesto(
                new BigDecimal(
                        "7.00"
                )
        );

        factura.setTotal(
                new BigDecimal(
                        "107.00"
                )
        );

        FacturaLinea linea =
                new FacturaLinea();

        linea.setDescripcion(
                "Servicio a cliente extranjero"
        );

        linea.setCantidad(
                BigDecimal.ONE
        );

        linea.setPrecioUnitario(
                new BigDecimal(
                        "100.0000"
                )
        );

        linea.setSigno(
                1
        );

        linea.setTipoImpuesto(
                TipoImpuesto.IGIC
        );

        linea.setPorcentajeImpuesto(
                new BigDecimal(
                        "7.00"
                )
        );

        linea.setBaseImponible(
                new BigDecimal(
                        "100.00"
                )
        );

        linea.setCuotaImpuesto(
                new BigDecimal(
                        "7.00"
                )
        );

        linea.setTotal(
                new BigDecimal(
                        "107.00"
                )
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
                registroRepository.existsByFactura_IdAndTipoRegistro(
                        50L,
                        TipoRegistroFacturacion.ALTA
                )
        ).thenReturn(
                false
        );

        when(
                registroRepository.findTopByEmpresa_IdOrderByIdDesc(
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

        assertNull(
                registro.getDestinatarioNif()
        );

        assertEquals(
                "PT",
                registro.getDestinatarioCodigoPais()
        );

        assertEquals(
                "02",
                registro.getDestinatarioTipoIdentificacion()
        );

        assertEquals(
                "PT123456789",
                registro.getDestinatarioIdOtro()
        );

        asignarId(
                registro,
                60L
        );

        AeatRegistroAltaMapper mapper =
                new AeatRegistroAltaMapper();

        PersonaFisicaJuridicaType destinatario =
                mapper.convertir(
                                registro
                        )
                        .getDestinatarios()
                        .getIDDestinatario()
                        .getFirst();

        assertNull(
                destinatario.getNIF()
        );

        assertNotNull(
                destinatario.getIDOtro()
        );

        assertEquals(
                "PT",
                destinatario.getIDOtro()
                        .getCodigoPais()
                        .value()
        );

        assertEquals(
                "02",
                destinatario.getIDOtro()
                        .getIDType()
        );

        assertEquals(
                "PT123456789",
                destinatario.getIDOtro()
                        .getID()
        );

        AeatSolicitudAltaXmlBuilder xmlBuilder =
                new AeatSolicitudAltaXmlBuilder(
                        mapper
                );

        String xml =
                xmlBuilder.generarXml(
                        registro
                );

        assertTrue(
                xml.contains(
                        "IDOtro"
                ),
                xml
        );

        assertTrue(
                xml.contains(
                        "PT123456789"
                ),
                xml
        );

        AeatXmlSchemaValidator validator =
                new AeatXmlSchemaValidator();

        assertDoesNotThrow(
                () -> validator.validar(
                        xml
                )
        );
    }

    private static void asignarId(
            Object entidad,
            Long id) {

        try {

            Field field =
                    entidad.getClass()
                            .getDeclaredField(
                                    "id"
                            );

            field.setAccessible(
                    true
            );

            field.set(
                    entidad,
                    id
            );

        } catch (ReflectiveOperationException e) {

            throw new IllegalStateException(
                    "No se pudo asignar id de prueba",
                    e
            );
        }
    }
}
