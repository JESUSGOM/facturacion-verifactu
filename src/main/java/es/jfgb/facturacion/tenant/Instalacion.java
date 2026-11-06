package es.jfgb.facturacion.tenant;

import es.jfgb.facturacion.empresa.Empresa;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "instalaciones_cliente")
public class Instalacion {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @Column(
            nullable = false,
            length = 36,
            unique = true
    )
    private String uuid;

    @Column(
            name = "token_hash",
            nullable = false,
            length = 64,
            unique = true
    )
    private String tokenHash;

    @ManyToOne(
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "empresa_id"
    )
    private Empresa empresa;

    @Column(nullable = false)
    private boolean activa = true;

    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private Instant fechaCreacion;

    @Column(
            name = "fecha_ultimo_acceso"
    )
    private Instant fechaUltimoAcceso;

    public Instalacion() {
    }

    @PrePersist
    void prePersist() {

        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getUuid() {
        return uuid;
    }

    public void setUuid(
            String uuid) {

        this.uuid = uuid;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(
            String tokenHash) {

        this.tokenHash = tokenHash;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(
            Empresa empresa) {

        this.empresa = empresa;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(
            boolean activa) {

        this.activa = activa;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaUltimoAcceso() {
        return fechaUltimoAcceso;
    }

    public void setFechaUltimoAcceso(
            Instant fechaUltimoAcceso) {

        this.fechaUltimoAcceso =
                fechaUltimoAcceso;
    }
}