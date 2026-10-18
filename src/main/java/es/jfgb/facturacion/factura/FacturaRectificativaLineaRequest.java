package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record FacturaRectificativaLineaRequest(

        Long productoId,

        @NotBlank
        @Size(max = 500)
        String descripcion,

        @NotNull
        @DecimalMin(value = "0.0001")
        @Digits(integer = 11, fraction = 4)
        BigDecimal cantidad,

        @NotNull
        @DecimalMin(value = "0.0000")
        @Digits(integer = 11, fraction = 4)
        BigDecimal precioUnitario,

        @NotNull
        TipoImpuesto tipoImpuesto,

        TratamientoFiscal tratamientoFiscal,

        @Size(max = 2)
        String claveRegimen,

        @NotNull
        @DecimalMin(value = "0.00")
        @DecimalMax(value = "100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal porcentajeImpuesto,

        @DecimalMin(value = "0.00")
        @DecimalMax(value = "100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal porcentajeRecargoEquivalencia,

        @NotNull
        Integer signo
) {

    public FacturaRectificativaLineaRequest(
            Long productoId,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitario,
            TipoImpuesto tipoImpuesto,
            BigDecimal porcentajeImpuesto,
            Integer signo) {

        this(
                productoId,
                descripcion,
                cantidad,
                precioUnitario,
                tipoImpuesto,
                TratamientoFiscal.S1,
                null,
                porcentajeImpuesto,
                null,
                signo
        );
    }

    public FacturaRectificativaLineaRequest(
            Long productoId,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitario,
            TipoImpuesto tipoImpuesto,
            TratamientoFiscal tratamientoFiscal,
            BigDecimal porcentajeImpuesto,
            Integer signo) {

        this(
                productoId,
                descripcion,
                cantidad,
                precioUnitario,
                tipoImpuesto,
                tratamientoFiscal,
                null,
                porcentajeImpuesto,
                null,
                signo
        );
    }

    public FacturaRectificativaLineaRequest(
            Long productoId,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitario,
            TipoImpuesto tipoImpuesto,
            TratamientoFiscal tratamientoFiscal,
            String claveRegimen,
            BigDecimal porcentajeImpuesto,
            Integer signo) {

        this(
                productoId,
                descripcion,
                cantidad,
                precioUnitario,
                tipoImpuesto,
                tratamientoFiscal,
                claveRegimen,
                porcentajeImpuesto,
                null,
                signo
        );
    }
}
