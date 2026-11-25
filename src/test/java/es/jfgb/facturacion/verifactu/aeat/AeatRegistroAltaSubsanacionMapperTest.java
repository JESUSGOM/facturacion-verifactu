package es.jfgb.facturacion.verifactu.aeat;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.RechazoPrevioType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.SubsanacionType;
import es.jfgb.facturacion.verifactu.RegistroFacturacion;
import es.jfgb.facturacion.verifactu.RegistroFacturacionDesglose;
import es.jfgb.facturacion.verifactu.TipoRegistroFacturacion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AeatRegistroAltaSubsanacionMapperTest {

    @Test
    void altaOrdinariaNoInformaSubsanacionNiRechazoPrevio() {

        RegistroFacturacion registro =
                registroBase();

        AeatRegistroAltaMapper mapper =
                new AeatRegistroAltaMapper();

        var alta =
                mapper.convertir(
                        registro
                );

        assertNull(
                alta.getSubsanacion()
        );

        assertNull(
                alta.getRechazoPrevio()
        );
    }

    @Test
    void altaPorRechazoInformaSubsanacionSYRechazoPrevioX() {

        RegistroFacturacion registro =
                registroBase();

        when(
                registro.getSubsanacion()
        ).thenReturn(
                "S"
        );

        when(
                registro.getRechazoPrevio()
        ).thenReturn(
                "X"
        );

        AeatRegistroAltaMapper mapper =
                new AeatRegistroAltaMapper();

        var alta =
                mapper.convertir(
                        registro
                );

        assertEquals(
                SubsanacionType.S,
                alta.getSubsanacion()
        );

        assertEquals(
                RechazoPrevioType.X,
                alta.getRechazoPrevio()
        );
    }

    private RegistroFacturacion registroBase() {

        RegistroFacturacion registro =
                mock(
                        RegistroFacturacion.class
                );

        RegistroFacturacionDesglose desglose =
                mock(
                        RegistroFacturacionDesglose.class
                );

        when(
                registro.getId()
        ).thenReturn(
                1L
        );

        when(
                registro.getTipoRegistro()
        ).thenReturn(
                TipoRegistroFacturacion.ALTA
        );

        when(
                registro.getIdVersionAeat()
        ).thenReturn(
                "1.0"
        );

        when(
                registro.getNifEmisor()
        ).thenReturn(
                "B12345678"
        );

        when(
                registro.getNumSerieFactura()
        ).thenReturn(
                "SIM-1"
        );

        when(
                registro.getFechaExpedicion()
        ).thenReturn(
                LocalDate.of(
                        2026,
                        11,
                        25
                )
        );

        when(
                registro.getNombreRazonEmisor()
        ).thenReturn(
                "Empresa Prueba"
        );

        when(
                registro.getTipoFactura()
        ).thenReturn(
                "F2"
        );

        when(
                registro.getDescripcionOperacion()
        ).thenReturn(
                "Servicio de prueba"
        );

        when(
                desglose.getImpuesto()
        ).thenReturn(
                "01"
        );

        when(
                desglose.getClaveRegimen()
        ).thenReturn(
                "01"
        );

        when(
                desglose.getCalificacionOperacion()
        ).thenReturn(
                "S1"
        );

        when(
                desglose.getTipoImpositivo()
        ).thenReturn(
                new BigDecimal(
                        "21.00"
                )
        );

        when(
                desglose
                        .getBaseImponibleOImporteNoSujeto()
        ).thenReturn(
                new BigDecimal(
                        "10.00"
                )
        );

        when(
                desglose.getCuotaRepercutida()
        ).thenReturn(
                new BigDecimal(
                        "2.10"
                )
        );

        when(
                registro.getDesgloses()
        ).thenReturn(
                List.of(
                        desglose
                )
        );

        when(
                registro.getCuotaTotal()
        ).thenReturn(
                new BigDecimal(
                        "2.10"
                )
        );

        when(
                registro.getImporteTotal()
        ).thenReturn(
                new BigDecimal(
                        "12.10"
                )
        );

        when(
                registro.getSistemaNombreRazon()
        ).thenReturn(
                "Gombeth Software Solutions"
        );

        when(
                registro.getSistemaNif()
        ).thenReturn(
                "B12345678"
        );

        when(
                registro.getSistemaNombre()
        ).thenReturn(
                "Gombeth Factura"
        );

        when(
                registro.getSistemaId()
        ).thenReturn(
                "GF"
        );

        when(
                registro.getSistemaVersion()
        ).thenReturn(
                "1.0.0"
        );

        when(
                registro.getSistemaNumeroInstalacion()
        ).thenReturn(
                "INST-PRUEBA"
        );

        when(
                registro.getSistemaSoloVerifactu()
        ).thenReturn(
                "S"
        );

        when(
                registro.getSistemaMultiOt()
        ).thenReturn(
                "S"
        );

        when(
                registro.getSistemaMultiplesOt()
        ).thenReturn(
                "N"
        );

        when(
                registro.getFechaHoraGeneracion()
        ).thenReturn(
                "2026-11-25T11:00:00Z"
        );

        when(
                registro.getTipoHuella()
        ).thenReturn(
                "01"
        );

        when(
                registro.getHuella()
        ).thenReturn(
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
                        + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
        );

        return registro;
    }
}