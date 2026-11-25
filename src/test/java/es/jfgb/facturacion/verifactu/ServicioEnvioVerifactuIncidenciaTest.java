package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.verifactu.provider.ResultadoEnvioVerifactu;
import es.jfgb.facturacion.verifactu.provider.VerifactuProvider;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServicioEnvioVerifactuIncidenciaTest {

    @Test
    void reintentoAltaMarcaIncidenciaAntesDelProveedor() {

        EstadoEnvioVerifactuService estado =
                mock(EstadoEnvioVerifactuService.class);

        VerifactuProvider provider =
                mock(VerifactuProvider.class);

        RegistroFacturacion registro =
                new RegistroFacturacion();

        when(
                estado.iniciarEnvio(
                        1L,
                        10L
                )
        ).thenReturn(
                registro
        );

        when(
                provider.getNombre()
        ).thenReturn(
                "AEAT-TEST"
        );

        when(
                provider.enviarAlta(registro)
        ).thenReturn(
                new ResultadoEnvioVerifactu(
                        true,
                        "CSV",
                        "<peticion/>",
                        "<respuesta/>",
                        "OK"
                )
        );

        ServicioEnvioVerifactu servicio =
                new ServicioEnvioVerifactu(
                        estado,
                        provider,
                        true
                );

        servicio.reenviarAltaIncidencia(
                1L,
                10L
        );

        verify(provider)
                .enviarAlta(
                        argThat(
                                RegistroFacturacion
                                        ::isIncidenciaRemision
                        )
                );
    }

    @Test
    void envioNormalNoMarcaIncidencia() {

        EstadoEnvioVerifactuService estado =
                mock(EstadoEnvioVerifactuService.class);

        VerifactuProvider provider =
                mock(VerifactuProvider.class);

        RegistroFacturacion registro =
                new RegistroFacturacion();

        when(
                estado.iniciarEnvio(
                        1L,
                        10L
                )
        ).thenReturn(
                registro
        );

        when(
                provider.getNombre()
        ).thenReturn(
                "AEAT-TEST"
        );

        when(
                provider.enviarAlta(registro)
        ).thenReturn(
                new ResultadoEnvioVerifactu(
                        true,
                        "CSV",
                        "<peticion/>",
                        "<respuesta/>",
                        "OK"
                )
        );

        ServicioEnvioVerifactu servicio =
                new ServicioEnvioVerifactu(
                        estado,
                        provider,
                        true
                );

        servicio.enviarAlta(
                1L,
                10L
        );

        verify(provider)
                .enviarAlta(
                        argThat(
                                r ->
                                        !r.isIncidenciaRemision()
                        )
                );
    }
}