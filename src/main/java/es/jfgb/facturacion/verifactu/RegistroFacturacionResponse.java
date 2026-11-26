package es.jfgb.facturacion.verifactu;

import es.jfgb.facturacion.factura.TipoRectificativa;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record RegistroFacturacionResponse(

        Long id,
        Long empresaId,
        Long facturaId,

        TipoRegistroFacturacion tipoRegistro,

        String subsanacion,
        String rechazoPrevio,
        Long origenSubsanacionId,

        String nifEmisor,

        String serie,
        Long numero,
        String numSerieFactura,

        LocalDate fechaExpedicion,
        String tipoFactura,

        String destinatarioNombre,
        String destinatarioNif,
        String destinatarioCodigoPais,
        String destinatarioTipoIdentificacion,
        String destinatarioIdOtro,

        TipoRectificativa tipoRectificativa,
        BigDecimal baseRectificada,
        BigDecimal cuotaRectificada,
        BigDecimal cuotaRecargoRectificada,

        BigDecimal cuotaTotal,
        BigDecimal importeTotal,

        Long registroAnteriorId,
        String huellaAnterior,

        String fechaHoraGeneracion,
        String huella,

        EstadoEnvioRegistro estadoEnvio,

        String proveedor,
        String identificadorExterno,
        Integer intentosEnvio,
        Instant fechaUltimoIntento,
        Instant fechaEnvio,
        Instant fechaCreacion

) {
}