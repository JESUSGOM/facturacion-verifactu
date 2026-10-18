package es.jfgb.facturacion.producto;

import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductoResponse(
        Long id,
        Long empresaId,
        String codigo,
        TipoProducto tipo,
        String nombre,
        String descripcion,
        BigDecimal precio,
        TipoImpuesto tipoImpuesto,
        TratamientoFiscal tratamientoFiscal,
        String claveRegimen,
        BigDecimal porcentajeRecargoEquivalencia,
        BigDecimal porcentajeImpuesto,
        boolean activo,
        Instant fechaCreacion,
        Instant fechaModificacion
) {
}