package es.jfgb.facturacion.verifactu;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Lanza periódicamente el circuito de reintentos.
 *
 * La selección de candidatos garantiza que un ERROR no
 * vuelve a intentarse antes de transcurrir el intervalo
 * configurado, por defecto una hora.
 */
@Configuration
@Profile("!multitenant-agent")
@EnableScheduling
public class ReintentoEnviosVerifactuScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ReintentoEnviosVerifactuScheduler.class
            );

    private final ReintentoEnviosVerifactuService reintentoService;

    public ReintentoEnviosVerifactuScheduler(
            ReintentoEnviosVerifactuService reintentoService) {

        this.reintentoService =
                reintentoService;
    }

    @Scheduled(
            fixedDelayString =
                    "${verifactu.envios.reintento-scheduler-ms:60000}",
            initialDelayString =
                    "${verifactu.envios.reintento-initial-delay-ms:60000}"
    )
    public void ejecutarReintentos() {

        try {

            int intentados =
                    reintentoService
                            .reintentarPendientes();

            if (intentados > 0) {

                log.info(
                        "Reintento VERI*FACTU: {} registro(s) procesado(s)",
                        intentados
                );
            }

        } catch (Exception e) {

            /*
             * El scheduler debe continuar funcionando
             * aunque una ejecución falle.
             */
            log.error(
                    "Error en el proceso automático "
                            + "de reintento VERI*FACTU",
                    e
            );
        }
    }
}