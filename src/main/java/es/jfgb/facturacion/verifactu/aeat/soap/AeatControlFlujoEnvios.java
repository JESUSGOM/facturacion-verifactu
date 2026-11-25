package es.jfgb.facturacion.verifactu.aeat.soap;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

/**
 * Control de flujo para los envíos VERI*FACTU.
 *
 * El primer envío puede realizarse inmediatamente.
 *
 * Para los siguientes se utiliza inicialmente un tiempo
 * de espera de 60 segundos y posteriormente el valor
 * TiempoEsperaEnvio comunicado por AEAT.
 *
 * El bloqueo se mantiene desde antes de iniciar la llamada
 * SOAP hasta que su respuesta ha actualizado el parámetro,
 * evitando que dos envíos concurrentes ignoren el último
 * valor recibido.
 */
public class AeatControlFlujoEnvios {

    static final long ESPERA_INICIAL_SEGUNDOS =
            60L;

    private static final long MAX_ESPERA_SEGUNDOS =
            9999L;

    private final ReentrantLock bloqueo =
            new ReentrantLock(
                    true
            );

    private final LongSupplier relojMillis;
    private final LongConsumer dormirMillis;

    private long tiempoEsperaSegundos =
            ESPERA_INICIAL_SEGUNDOS;

    private Long ultimoEnvioMillis;

    public AeatControlFlujoEnvios() {

        this(
                System::currentTimeMillis,
                AeatControlFlujoEnvios::dormirReal
        );
    }

    AeatControlFlujoEnvios(
            LongSupplier relojMillis,
            LongConsumer dormirMillis) {

        if (relojMillis == null) {
            throw new IllegalArgumentException(
                    "El reloj del control de flujo no puede ser nulo"
            );
        }

        if (dormirMillis == null) {
            throw new IllegalArgumentException(
                    "El mecanismo de espera no puede ser nulo"
            );
        }

        this.relojMillis =
                relojMillis;

        this.dormirMillis =
                dormirMillis;
    }

    /**
     * Reserva de forma exclusiva el siguiente envío.
     *
     * El llamador debe finalizar posteriormente mediante
     * finalizarConRespuesta() o finalizarSinRespuesta().
     */
    public void antesDeEnviar() {

        bloqueo.lock();

        boolean preparado =
                false;

        try {

            long ahora =
                    relojMillis.getAsLong();

            if (ultimoEnvioMillis != null) {

                long siguientePermitido =
                        ultimoEnvioMillis
                                + (
                                    tiempoEsperaSegundos
                                            * 1000L
                                );

                long restante =
                        siguientePermitido
                                - ahora;

                if (restante > 0L) {

                    dormirMillis.accept(
                            restante
                    );
                }
            }

            ultimoEnvioMillis =
                    relojMillis.getAsLong();

            preparado =
                    true;

        } finally {

            if (!preparado) {

                bloqueo.unlock();
            }
        }
    }

    /**
     * Procesa TiempoEsperaEnvio y libera el turno.
     */
    public void finalizarConRespuesta(
            String tiempoEsperaEnvio) {

        comprobarTurno();

        try {

            tiempoEsperaSegundos =
                    convertirTiempoEspera(
                            tiempoEsperaEnvio
                    );

        } finally {

            bloqueo.unlock();
        }
    }

    /**
     * Si no existe una respuesta interpretable, conserva
     * el último tiempo conocido y libera el turno.
     */
    public void finalizarSinRespuesta() {

        if (
                bloqueo.isHeldByCurrentThread()
        ) {

            bloqueo.unlock();
        }
    }

    private long convertirTiempoEspera(
            String valor) {

        if (
                valor == null
                        || valor.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "AEAT no ha informado TiempoEsperaEnvio"
            );
        }

        final long segundos;

        try {

            segundos =
                    Long.parseLong(
                            valor.trim()
                    );

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "TiempoEsperaEnvio no es numerico: "
                            + valor,
                    e
            );
        }

        if (
                segundos < 0L
                        || segundos > MAX_ESPERA_SEGUNDOS
        ) {

            throw new IllegalArgumentException(
                    "TiempoEsperaEnvio fuera de rango: "
                            + segundos
            );
        }

        return segundos;
    }

    private void comprobarTurno() {

        if (
                !bloqueo.isHeldByCurrentThread()
        ) {

            throw new IllegalStateException(
                    "No existe un envio reservado "
                            + "para finalizar"
            );
        }
    }

    private static void dormirReal(
            long milisegundos) {

        try {

            Thread.sleep(
                    milisegundos
            );

        } catch (InterruptedException e) {

            Thread.currentThread()
                    .interrupt();

            throw new IllegalStateException(
                    "Interrumpida la espera del control "
                            + "de flujo VERI*FACTU",
                    e
            );
        }
    }
}