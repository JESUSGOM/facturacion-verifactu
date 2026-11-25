package es.jfgb.facturacion.verifactu;

/**
 * Snapshot mínimo para ejecutar un reintento automático.
 */
public record CandidatoReintentoVerifactu(

        Long registroId,
        Long empresaId,
        TipoRegistroFacturacion tipoRegistro

) {
}