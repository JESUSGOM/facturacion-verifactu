package es.jfgb.facturacion.producto;

import es.jfgb.facturacion.empresa.Empresa;
import es.jfgb.facturacion.empresa.TipoImpuesto;
import es.jfgb.facturacion.empresa.TratamientoFiscal;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "productos",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_productos_empresa_codigo",
                        columnNames = {"empresa_id", "codigo"}
                )
        }
)
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(length = 50)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoProducto tipo;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false, precision = 15, scale = 4)
    private BigDecimal precio;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_impuesto", nullable = false, length = 10)
    private TipoImpuesto tipoImpuesto;

    @Enumerated(EnumType.STRING)
    @Column(name = "tratamiento_fiscal", nullable = false, length = 2)
    private TratamientoFiscal tratamientoFiscal =
            TratamientoFiscal.S1;

    @Column(name = "clave_regimen", length = 2)
    private String claveRegimen;

    @Column(
            name = "porcentaje_recargo_equivalencia",
            precision = 5,
            scale = 2
    )
    private BigDecimal porcentajeRecargoEquivalencia;

    @Column(
            name = "porcentaje_impuesto",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal porcentajeImpuesto;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_modificacion")
    private Instant fechaModificacion;

    public Producto() {
    }

    @PrePersist
    public void prePersist() {
        fechaCreacion = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        fechaModificacion = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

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

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaModificacion() {
        return fechaModificacion;
    }
}