package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.factura.Factura;
import es.jfgb.facturacion.factura.TipoRectificativa;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistroFacturacionResponseRectificativaTest {

    @Test
    void obtenerExponeDatosRectificativosDelSnapshot() {

        EmpresaRepository empresaRepository =
                mock(EmpresaRepository.class);

        RegistroFacturacionRepository registroRepository =
                mock(RegistroFacturacionRepository.class);

        HuellaVerifactuService huellaVerifactuService =
                mock(HuellaVerifactuService.class);

        VerifactuSistemaProperties sistemaProperties =
                mock(VerifactuSistemaProperties.class);

        Empresa empresa =
                mock(Empresa.class);

        Factura factura =
                mock(Factura.class);

        RegistroFacturacion registro =
                mock(RegistroFacturacion.class);


        when(
                registroRepository.findByIdAndEmpresa_Id(
                        47L,
                        1L
                )
        ).thenReturn(
                Optional.of(registro)
        );

        when(registro.getId())
                .thenReturn(47L);

        when(registro.getEmpresa())
                .thenReturn(empresa);

        when(empresa.getId())
                .thenReturn(1L);

        when(registro.getFactura())
                .thenReturn(factura);

        when(factura.getId())
                .thenReturn(49L);

        when(registro.getTipoRegistro())
                .thenReturn(
                        TipoRegistroFacturacion.ALTA
                );

        when(registro.getTipoFactura())
                .thenReturn("R1");

        when(registro.getTipoRectificativa())
                .thenReturn(
                        TipoRectificativa.I
                );

        when(registro.getCuotaTotal())
                .thenReturn(
                        new BigDecimal("-0.88")
                );

        when(registro.getImporteTotal())
                .thenReturn(
                        new BigDecimal("-13.38")
                );


        RegistroFacturacionService service =
                new RegistroFacturacionService(
                        empresaRepository,
                        registroRepository,
                        huellaVerifactuService,
                        sistemaProperties
                );


        RegistroFacturacionResponse response =
                service.obtener(
                        1L,
                        47L
                );


        assertEquals(
                47L,
                response.id()
        );

        assertEquals(
                49L,
                response.facturaId()
        );

        assertEquals(
                "R1",
                response.tipoFactura()
        );

        assertEquals(
                TipoRectificativa.I,
                response.tipoRectificativa()
        );

        assertNull(
                response.baseRectificada()
        );

        assertNull(
                response.cuotaRectificada()
        );

        assertNull(
                response.cuotaRecargoRectificada()
        );

        assertEquals(
                new BigDecimal("-0.88"),
                response.cuotaTotal()
        );

        assertEquals(
                new BigDecimal("-13.38"),
                response.importeTotal()
        );
    }
}