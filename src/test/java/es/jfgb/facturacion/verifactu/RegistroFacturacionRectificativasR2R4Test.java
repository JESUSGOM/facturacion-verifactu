package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.factura.EstadoFactura;
import es.jfgb.facturacion.factura.Factura;
import es.jfgb.facturacion.factura.FacturaLinea;
import es.jfgb.facturacion.factura.FacturaRectificada;
import es.jfgb.facturacion.factura.TipoFactura;
import es.jfgb.facturacion.factura.TipoRectificativa;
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

class RegistroFacturacionRectificativasR2R4Test {

    @Test
    void generaR2Valida() {
        verificarRectificativa(
                TipoFactura.R2,
                52L,
                62L
        );
    }

    @Test
    void generaR3Valida() {
        verificarRectificativa(
                TipoFactura.R3,
                53L,
                63L
        );
    }

    @Test
    void generaR4Valida() {
        verificarRectificativa(
                TipoFactura.R4,
                54L,
                64L
        );
    }

    private void verificarRectificativa(
            TipoFactura tipoFactura,
            Long facturaId,
            Long registroId) {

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
                "TEST-R2R4-1"
        );


        SerieFacturacion serie =
                new SerieFacturacion();

        serie.setEmpresa(
                empresa
        );

        serie.setCodigo(
                "REC"
        );


        Factura original =
                new Factura();

        asignarId(
                original,
                facturaId + 100L
        );

        original.setEmpresa(
                empresa
        );

        original.setSerie(
                serie
        );

        original.setNumero(
                facturaId + 1000L
        );

        original.setFechaExpedicion(
                LocalDate.of(
                        2026,
                        10,
                        19
                )
        );

        original.setTipoFactura(
                TipoFactura.F1
        );

        original.setEstado(
                EstadoFactura.EMITIDA
        );

        /*
         * Una factura ya emitida conserva el snapshot fiscal
         * del emisor. RegistroFacturacionService utiliza ese
         * snapshot para identificar de forma inmutable la
         * factura rectificada en VERI*FACTU.
         */
        original.setEmpresaNif(
                "B12345678"
        );

        original.setEmpresaRazonSocial(
                "Empresa de Prueba SL"
        );

        original.setEmpresaCodigoPais(
                "ES"
        );


        Factura factura =
                new Factura();

        asignarId(
                factura,
                facturaId
        );

        factura.setEmpresa(
                empresa
        );

        factura.setSerie(
                serie
        );

        factura.setNumero(
                facturaId
        );

        factura.setFechaExpedicion(
                LocalDate.of(
                        2026,
                        10,
                        20
                )
        );

        factura.setTipoFactura(
                tipoFactura
        );

        factura.setTipoRectificativa(
                TipoRectificativa.I
        );

        factura.setMotivoRectificacion(
                "Rectificacion de prueba "
                        + tipoFactura.name()
        );

        factura.setEstado(
                EstadoFactura.EMITIDA
        );


        /*
         * R1-R4 identifican destinatario como una factura
         * completa ordinaria.
         */
        factura.setClienteNombre(
                "Cliente de Prueba"
        );

        factura.setClienteNif(
                "12345678Z"
        );

        factura.setClienteCodigoPais(
                "ES"
        );


        /*
         * Rectificativa incremental:
         *
         * no debe comunicar ImporteRectificacion.
         */
        factura.setBaseRectificada(
                null
        );

        factura.setCuotaRectificada(
                null
        );

        factura.setCuotaRecargoRectificada(
                null
        );


        factura.setBaseImponible(
                new BigDecimal(
                        "10.00"
                )
        );

        factura.setCuotaImpuesto(
                new BigDecimal(
                        "0.70"
                )
        );

        factura.setTotal(
                new BigDecimal(
                        "10.70"
                )
        );


        FacturaLinea linea =
                new FacturaLinea();

        linea.setDescripcion(
                "Linea rectificativa "
                        + tipoFactura.name()
        );

        linea.setCantidad(
                BigDecimal.ONE
        );

        linea.setPrecioUnitario(
                new BigDecimal(
                        "10.0000"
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
                        "10.00"
                )
        );

        linea.setCuotaImpuesto(
                new BigDecimal(
                        "0.70"
                )
        );

        linea.setTotal(
                new BigDecimal(
                        "10.70"
                )
        );

        linea.setOrden(
                1
        );

        factura.agregarLinea(
                linea
        );


        FacturaRectificada relacion =
                new FacturaRectificada();

        relacion.setFacturaRectificada(
                original
        );

        relacion.setOrden(
                1
        );

        factura.agregarFacturaRectificada(
                relacion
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
                        facturaId,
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


        assertEquals(
                tipoFactura.name(),
                registro.getTipoFactura()
        );

        assertEquals(
                TipoRectificativa.I,
                registro.getTipoRectificativa()
        );

        assertNull(
                registro.getBaseRectificada()
        );

        assertNull(
                registro.getCuotaRectificada()
        );

        assertNull(
                registro.getCuotaRecargoRectificada()
        );

        assertNotNull(
                registro.getFacturasRectificadas()
        );

        assertEquals(
                1,
                registro.getFacturasRectificadas()
                        .size()
        );


        asignarId(
                registro,
                registroId
        );


        AeatRegistroAltaMapper mapper =
                new AeatRegistroAltaMapper();

        var alta =
                mapper.convertir(
                        registro
                );


        assertEquals(
                tipoFactura.name(),
                alta.getTipoFactura().value()
        );

        assertNotNull(
                alta.getTipoRectificativa()
        );

        assertNotNull(
                alta.getFacturasRectificadas()
        );

        assertEquals(
                1,
                alta.getFacturasRectificadas()
                        .getIDFacturaRectificada()
                        .size()
        );

        /*
         * Para TipoRectificativa I,
         * ImporteRectificacion debe permanecer ausente.
         */
        assertNull(
                alta.getImporteRectificacion()
        );


        AeatSolicitudAltaXmlBuilder xmlBuilder =
                new AeatSolicitudAltaXmlBuilder(
                        mapper
                );

        String xml =
                xmlBuilder.generarXml(
                        registro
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