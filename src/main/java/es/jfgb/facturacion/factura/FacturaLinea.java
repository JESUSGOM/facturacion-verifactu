package es.jfgb.facturacion.factura;

import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import es.jfgb.facturacion.producto.Producto;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "factura_lineas")
public class FacturaLinea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "factura_id", nullable = false)
    private Factura factura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(nullable = false, precision = 15, scale = 4)
    private BigDecimal cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 15, scale = 4)
    private BigDecimal precioUnitario;
    /*
     *  1 = importe positivo
     * -1 = disminucion rectificativa
     *
     * La cantidad y el precio unitario permanecen positivos.
     */
    @Column(
            name = "signo",
            nullable = false
    )
    private Integer signo = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_impuesto", nullable = false, length = 10)
    private TipoImpuesto tipoImpuesto;

    @Enumerated(EnumType.STRING)
    @Column(name = "tratamiento_fiscal", nullable = false, length = 2)
    private TratamientoFiscal tratamientoFiscal =
            TratamientoFiscal.S1;

    @Column(name = "clave_regimen", length = 2)
    private String claveRegimen;

    @Column(name = "porcentaje_impuesto", nullable = false, precision = 5, scale = 2)
    private BigDecimal porcentajeImpuesto;

    @Column(name = "porcentaje_recargo_equivalencia", precision = 5, scale = 2)
    private BigDecimal porcentajeRecargoEquivalencia;

    @Column(name = "base_imponible", nullable = false, precision = 15, scale = 2)
    private BigDecimal baseImponible;

    @Column(name = "cuota_impuesto", nullable = false, precision = 15, scale = 2)
    private BigDecimal cuotaImpuesto;

    @Column(name = "cuota_recargo_equivalencia", precision = 15, scale = 2)
    private BigDecimal cuotaRecargoEquivalencia;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private Integer orden = 1;

    public FacturaLinea() {
    }

    public Long getId() {
        return id;
    }

    public Factura getFactura() {
        return factura;
    }

    public void setFactura(Factura factura) {
        this.factura = factura;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(BigDecimal precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public Integer getSigno() {
        return signo;
    }

    public void setSigno(
            Integer signo) {
        this.signo = signo;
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

    public BigDecimal getPorcentajeImpuesto() {
        return porcentajeImpuesto;
    }

    public void setPorcentajeImpuesto(BigDecimal porcentajeImpuesto) {
        this.porcentajeImpuesto = porcentajeImpuesto;
    }

    public BigDecimal getPorcentajeRecargoEquivalencia() {
        return porcentajeRecargoEquivalencia;
    }

    public void setPorcentajeRecargoEquivalencia(
            BigDecimal porcentajeRecargoEquivalencia) {
        this.porcentajeRecargoEquivalencia =
                porcentajeRecargoEquivalencia;
    }

    public BigDecimal getBaseImponible() {
        return baseImponible;
    }

    public void setBaseImponible(BigDecimal baseImponible) {
        this.baseImponible = baseImponible;
    }

    public BigDecimal getCuotaImpuesto() {
        return cuotaImpuesto;
    }

    public void setCuotaImpuesto(BigDecimal cuotaImpuesto) {
        this.cuotaImpuesto = cuotaImpuesto;
    }

    public BigDecimal getCuotaRecargoEquivalencia() {
        return cuotaRecargoEquivalencia;
    }

    public void setCuotaRecargoEquivalencia(
            BigDecimal cuotaRecargoEquivalencia) {
        this.cuotaRecargoEquivalencia =
                cuotaRecargoEquivalencia;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }
}