package es.jfgb.facturacion.verifactu.aeat.security;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AeatSeguridadPerfilProduccionTest {

    @Test
    void componentesTlsEstanDisponiblesEnPreYProduccion() {

        for (Class<?> tipo : List.of(
                AeatCertificadoWindowsSelector.class,
                AeatSslContextFactory.class,
                AeatSoapTlsConfigurer.class
        )) {

            Profile profile =
                    tipo.getAnnotation(
                            Profile.class
                    );

            assertNotNull(
                    profile,
                    tipo.getSimpleName()
                            + " debe declarar @Profile"
            );

            List<String> valores =
                    Arrays.asList(
                            profile.value()
                    );

            assertTrue(
                    valores.contains(
                            "aeat-pre & !dev"
                    ),
                    tipo.getSimpleName()
                            + " debe estar disponible en aeat-pre"
            );

            assertTrue(
                    valores.contains(
                            "aeat-prod & !dev"
                    ),
                    tipo.getSimpleName()
                            + " debe estar disponible en aeat-prod"
            );
        }
    }
}