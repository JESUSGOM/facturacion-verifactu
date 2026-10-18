package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;

import java.math.BigDecimal;

public record FacturaLineaResponse(
        Long id,
        Long productoId,
        String descripcion,
        BigDecimal cantidad,
        BigDecimal precioUnitario,
        Integer signo,
        TipoImpuesto tipoImpuesto,
        TratamientoFiscal tratamientoFiscal,
        String claveRegimen,
        BigDecimal porcentajeImpuesto,
        BigDecimal baseImponible,
        BigDecimal cuotaImpuesto,
        BigDecimal porcentajeRecargoEquivalencia,
        BigDecimal cuotaRecargoEquivalencia,
        BigDecimal total,
        Integer orden
) {

    /**
     * Constructor de compatibilidad anterior al soporte
     * del recargo de equivalencia.
     */
    public FacturaLineaResponse(
            Long id,
            Long productoId,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitario,
            Integer signo,
            TipoImpuesto tipoImpuesto,
            TratamientoFiscal tratamientoFiscal,
            String claveRegimen,
            BigDecimal porcentajeImpuesto,
            BigDecimal baseImponible,
            BigDecimal cuotaImpuesto,
            BigDecimal total,
            Integer orden) {

        this(
                id, productoId, descripcion, cantidad, precioUnitario, signo,
                tipoImpuesto, tratamientoFiscal, claveRegimen,
                porcentajeImpuesto, baseImponible, cuotaImpuesto,
                null, null, total, orden
        );
    }
}
