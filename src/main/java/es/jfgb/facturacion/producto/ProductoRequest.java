package es.jfgb.facturacion.producto;

import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class ProductoRequest {

    @Size(max = 50)
    private String codigo;

    @NotNull
    private TipoProducto tipo;

    @NotBlank
    @Size(max = 150)
    private String nombre;

    @Size(max = 500)
    private String descripcion;

    @NotNull
    @DecimalMin(value = "0.0000")
    @Digits(integer = 11, fraction = 4)
    private BigDecimal precio;

    @NotNull
    private TipoImpuesto tipoImpuesto;

    private TratamientoFiscal tratamientoFiscal;

    @Size(max = 2)
    private String claveRegimen;

    @DecimalMin(value = "0.00")
    @DecimalMax(value = "100.00")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal porcentajeRecargoEquivalencia;

    @NotNull
    @DecimalMin(value = "0.00")
    @DecimalMax(value = "100.00")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal porcentajeImpuesto;

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public TipoProducto getTipo() {
        return tipo;
    }

    public void setTipo(TipoProducto tipo) {
        this.tipo = tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public TipoImpuesto getTipoImpuesto() {
        return tipoImpuesto;
    }

    public void setTipoImpuesto(TipoImpuesto tipoImpuesto) {
        this.tipoImpuesto = tipoImpuesto;
    }

    public TratamientoFiscal getTratamientoFiscal() {
        return tratamientoFiscal;
    }

    public void setTratamientoFiscal(
            TratamientoFiscal tratamientoFiscal) {
        this.tratamientoFiscal = tratamientoFiscal;
    }

    public String getClaveRegimen() {
        return claveRegimen;
    }

    public void setClaveRegimen(String claveRegimen) {
        this.claveRegimen = claveRegimen;
    }

    public BigDecimal getPorcentajeRecargoEquivalencia() {
        return porcentajeRecargoEquivalencia;
    }

    public void setPorcentajeRecargoEquivalencia(
            BigDecimal porcentajeRecargoEquivalencia) {
        this.porcentajeRecargoEquivalencia =
                porcentajeRecargoEquivalencia;
    }

    public BigDecimal getPorcentajeImpuesto() {
        return porcentajeImpuesto;
    }

    public void setPorcentajeImpuesto(BigDecimal porcentajeImpuesto) {
        this.porcentajeImpuesto = porcentajeImpuesto;
    }
}