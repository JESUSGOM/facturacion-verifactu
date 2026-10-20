package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.EmpresaRepository;
import es.jfgb.facturacion.factura.Factura;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistroFacturacionResponseDestinatarioTest {

    @Test
    void obtenerExponeDestinatarioExtranjeroDelSnapshot() {

        EmpresaRepository empresaRepository =
                mock(
                        EmpresaRepository.class
                );

        RegistroFacturacionRepository registroRepository =
                mock(
                        RegistroFacturacionRepository.class
                );

        HuellaVerifactuService huellaVerifactuService =
                mock(
                        HuellaVerifactuService.class
                );

        VerifactuSistemaProperties sistemaProperties =
                mock(
                        VerifactuSistemaProperties.class
                );

        Empresa empresa =
                mock(
                        Empresa.class
                );

        Factura factura =
                mock(
                        Factura.class
                );

        RegistroFacturacion registro =
                mock(
                        RegistroFacturacion.class
                );


        when(
                registroRepository.findByIdAndEmpresa_Id(
                        81L,
                        1L
                )
        ).thenReturn(
                Optional.of(
                        registro
                )
        );


        when(
                registro.getId()
        ).thenReturn(
                81L
        );

        when(
                registro.getEmpresa()
        ).thenReturn(
                empresa
        );

        when(
                empresa.getId()
        ).thenReturn(
                1L
        );

        when(
                registro.getFactura()
        ).thenReturn(
                factura
        );

        when(
                factura.getId()
        ).thenReturn(
                90L
        );

        when(
                registro.getTipoRegistro()
        ).thenReturn(
                TipoRegistroFacturacion.ALTA
        );

        when(
                registro.getTipoFactura()
        ).thenReturn(
                "F1"
        );


        when(
                registro.getDestinatarioNombre()
        ).thenReturn(
                "Cliente Integracion Portugal"
        );

        when(
                registro.getDestinatarioNif()
        ).thenReturn(
                null
        );

        when(
                registro.getDestinatarioCodigoPais()
        ).thenReturn(
                "PT"
        );

        when(
                registro.getDestinatarioTipoIdentificacion()
        ).thenReturn(
                "02"
        );

        when(
                registro.getDestinatarioIdOtro()
        ).thenReturn(
                "PT123456789"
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
                        81L
                );


        assertEquals(
                81L,
                response.id()
        );

        assertEquals(
                90L,
                response.facturaId()
        );

        assertEquals(
                "F1",
                response.tipoFactura()
        );

        assertEquals(
                "Cliente Integracion Portugal",
                response.destinatarioNombre()
        );

        assertNull(
                response.destinatarioNif()
        );

        assertEquals(
                "PT",
                response.destinatarioCodigoPais()
        );

        assertEquals(
                "02",
                response.destinatarioTipoIdentificacion()
        );

        assertEquals(
                "PT123456789",
                response.destinatarioIdOtro()
        );
    }
}