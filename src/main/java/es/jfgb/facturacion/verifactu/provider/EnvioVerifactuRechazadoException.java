package es.jfgb.facturacion.verifactu.provider;

/**
 * El proveedor ha respondido de forma explicita
 * y conocemos que la peticion fue rechazada.
 *
 * No debe clasificarse como resultado incierto.
 */
public class EnvioVerifactuRechazadoException
        extends RuntimeException {

    public EnvioVerifactuRechazadoException(
            String mensaje,
            Throwable causa) {

        super(
                mensaje,
                causa
        );
    }
}