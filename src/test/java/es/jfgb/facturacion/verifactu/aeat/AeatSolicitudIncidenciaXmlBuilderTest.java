package es.jfgb.facturacion.verifactu.aeat;

import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.IncidenciaType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.RegistroFacturacionAltaType;
import es.gob.agenciatributaria.www2.static_files.common.internet.dep.aplicaciones.es.aeat.tike.cont.ws.suministroinformacion.RegistroFacturacionAnulacionType;
import es.jfgb.facturacion.verifactu.RegistroFacturacion;
import es.jfgb.facturacion.verifactu.TipoRegistroFacturacion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AeatSolicitudIncidenciaXmlBuilderTest {

    @Test
    void altaNormalNoMarcaIncidencia() {

        AeatRegistroAltaMapper mapper =
                mock(AeatRegistroAltaMapper.class);

        RegistroFacturacion registro =
                registroBase();

        when(
                registro.isIncidenciaRemision()
        ).thenReturn(
                false
        );

        when(
                mapper.convertir(registro)
        ).thenReturn(
                new RegistroFacturacionAltaType()
        );

        AeatSolicitudAltaXmlBuilder builder =
                new AeatSolicitudAltaXmlBuilder(
                        mapper
                );

        assertNull(
                builder
                        .construir(registro)
                        .getCabecera()
                        .getRemisionVoluntaria()
        );
    }

    @Test
    void altaReintentadaMarcaIncidenciaS() {

        AeatRegistroAltaMapper mapper =
                mock(AeatRegistroAltaMapper.class);

        RegistroFacturacion registro =
                registroBase();

        when(
                registro.isIncidenciaRemision()
        ).thenReturn(
                true
        );

        when(
                mapper.convertir(registro)
        ).thenReturn(
                new RegistroFacturacionAltaType()
        );

        AeatSolicitudAltaXmlBuilder builder =
                new AeatSolicitudAltaXmlBuilder(
                        mapper
                );

        var remision =
                builder
                        .construir(registro)
                        .getCabecera()
                        .getRemisionVoluntaria();

        assertNotNull(
                remision
        );

        assertEquals(
                IncidenciaType.S,
                remision.getIncidencia()
        );
    }

    @Test
    void anulacionReintentadaMarcaIncidenciaS() {

        AeatRegistroAnulacionMapper mapper =
                mock(AeatRegistroAnulacionMapper.class);

        RegistroFacturacion registro =
                registroBase();

        when(
                registro.getTipoRegistro()
        ).thenReturn(
                TipoRegistroFacturacion.ANULACION
        );

        when(
                registro.isIncidenciaRemision()
        ).thenReturn(
                true
        );

        when(
                mapper.convertir(registro)
        ).thenReturn(
                new RegistroFacturacionAnulacionType()
        );

        AeatSolicitudAnulacionXmlBuilder builder =
                new AeatSolicitudAnulacionXmlBuilder(
                        mapper
                );

        var remision =
                builder
                        .construir(registro)
                        .getCabecera()
                        .getRemisionVoluntaria();

        assertNotNull(
                remision
        );

        assertEquals(
                IncidenciaType.S,
                remision.getIncidencia()
        );
    }

    private RegistroFacturacion registroBase() {

        RegistroFacturacion registro =
                mock(RegistroFacturacion.class);

        when(
                registro.getId()
        ).thenReturn(
                1L
        );

        when(
                registro.getNombreRazonEmisor()
        ).thenReturn(
                "Empresa Prueba"
        );

        when(
                registro.getNifEmisor()
        ).thenReturn(
                "B12345678"
        );

        return registro;
    }
}