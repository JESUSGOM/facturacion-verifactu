package es.jfgb.facturacion.verifactu;

/**
 * Capacidades VERI*FACTU efectivas de la instalacion.
 *
 * Este DTO no realiza ninguna operacion ni contacto externo.
 */
public record VerifactuCapacidadesResponse(
        boolean envioHabilitado
) {
}