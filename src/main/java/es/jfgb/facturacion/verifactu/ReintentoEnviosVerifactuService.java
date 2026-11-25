package es.jfgb.facturacion.verifactu;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Reintenta exclusivamente registros pendientes por
 * interrupción técnica.
 *
 * Nunca reenvía RECHAZADO ni INCIERTO.
 */
@Service
public class ReintentoEnviosVerifactuService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ReintentoEnviosVerifactuService.class
            );

    private final RegistroFacturacionRepository registroRepository;
    private final ServicioEnvioVerifactu servicioEnvio;

    private final boolean envioHabilitado;
    private final long minutosEntreReintentos;
    private final long segundosGraciaPendiente;

    public ReintentoEnviosVerifactuService(
            RegistroFacturacionRepository registroRepository,
            ServicioEnvioVerifactu servicioEnvio,
            @Value("${verifactu.envio-habilitado:false}")
            boolean envioHabilitado,
            @Value("${verifactu.envios.reintento-minutos:60}")
            long minutosEntreReintentos,
            @Value("${verifactu.envios.pendiente-gracia-segundos:60}")
            long segundosGraciaPendiente) {

        if (minutosEntreReintentos <= 0) {
            throw new IllegalArgumentException(
                    "El intervalo de reintento debe ser positivo"
            );
        }

        if (segundosGraciaPendiente < 0) {
            throw new IllegalArgumentException(
                    "La gracia de registros pendientes no puede ser negativa"
            );
        }

        this.registroRepository =
                registroRepository;

        this.servicioEnvio =
                servicioEnvio;

        this.envioHabilitado =
                envioHabilitado;

        this.minutosEntreReintentos =
                minutosEntreReintentos;

        this.segundosGraciaPendiente =
                segundosGraciaPendiente;
    }

    public int reintentarPendientes() {

        /*
         * Los builds BLOQUEADOS nunca consultan candidatos
         * ni intentan ninguna comunicación.
         */
        if (!envioHabilitado) {
            return 0;
        }

        Instant ahora =
                Instant.now();

        Instant limitePendiente =
                ahora.minus(
                        segundosGraciaPendiente,
                        ChronoUnit.SECONDS
                );

        Instant limiteError =
                ahora.minus(
                        minutosEntreReintentos,
                        ChronoUnit.MINUTES
                );

        List<CandidatoReintentoVerifactu> candidatos =
                registroRepository
                        .findCandidatosReintento(
                                EstadoEnvioRegistro.PENDIENTE,
                                EstadoEnvioRegistro.ERROR,
                                limitePendiente,
                                limiteError
                        );

        int intentados =
                0;

        for (
                CandidatoReintentoVerifactu candidato :
                candidatos
        ) {

            if (
                    candidato == null
                            || candidato.registroId() == null
                            || candidato.empresaId() == null
                            || candidato.tipoRegistro() == null
            ) {

                log.error(
                        "Candidato VERI*FACTU de reintento inválido: {}",
                        candidato
                );

                continue;
            }

            intentados++;

            try {

                switch (candidato.tipoRegistro()) {

                    case ALTA ->
                            servicioEnvio.enviarAlta(
                                    candidato.empresaId(),
                                    candidato.registroId()
                            );

                    case ANULACION ->
                            servicioEnvio.enviarAnulacion(
                                    candidato.empresaId(),
                                    candidato.registroId()
                            );
                }

            } catch (Exception e) {

                /*
                 * El error queda persistido por ServicioEnvioVerifactu.
                 *
                 * Un fallo de un registro no debe impedir que otros
                 * candidatos puedan ser procesados.
                 */
                log.warn(
                        "No se pudo completar el reintento VERI*FACTU "
                                + "del registro {}",
                        candidato.registroId(),
                        e
                );
            }
        }

        return intentados;
    }
}