package es.jfgb.facturacion.factura;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FacturaRepository
        extends JpaRepository<Factura, Long> {

    List<Factura> findAllByEmpresa_IdOrderByIdDesc(
            Long empresaId
    );

    List<Factura> findAllByEmpresa_IdAndEstadoAndTipoFacturaOrderByIdDesc(
            Long empresaId,
            EstadoFactura estado,
            TipoFactura tipoFactura
    );

    @Query("""
            SELECT f
            FROM Factura f
            WHERE f.empresa.id = :empresaId
              AND f.estado = :estadoFactura
              AND f.tipoFactura = :tipoFactura
              AND NOT EXISTS (
                    SELECT fs.id
                    FROM FacturaSustituida fs
                    WHERE fs.facturaSustituida = f
                      AND fs.facturaSustitutiva.estado = :estadoSustitutiva
              )
            ORDER BY f.id DESC
            """)
    List<Factura> findSustituiblesSinSustitucionEmitida(
            @Param("empresaId") Long empresaId,
            @Param("estadoFactura") EstadoFactura estadoFactura,
            @Param("tipoFactura") TipoFactura tipoFactura,
            @Param("estadoSustitutiva") EstadoFactura estadoSustitutiva
    );

    /*
     * Se usa un bloqueo de lectura junto con el bloqueo
     * pesimista de la F2 original durante la emision.
     *
     * De esta forma dos F3 concurrentes no pueden terminar
     * sustituyendo fiscalmente la misma F2.
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("""
            SELECT fs.facturaSustitutiva
            FROM FacturaSustituida fs
            WHERE fs.facturaSustituida.id = :facturaSustituidaId
              AND fs.facturaSustitutiva.empresa.id = :empresaId
              AND fs.facturaSustitutiva.estado = :estadoSustitutiva
            """)
    List<Factura> findSustitutivasEnEstadoConBloqueo(
            @Param("empresaId") Long empresaId,
            @Param("facturaSustituidaId") Long facturaSustituidaId,
            @Param("estadoSustitutiva") EstadoFactura estadoSustitutiva
    );
    Optional<Factura> findByIdAndEmpresa_Id(
            Long id,
            Long empresaId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT f
            FROM Factura f
            WHERE f.id = :facturaId
              AND f.empresa.id = :empresaId
            """)
    Optional<Factura> findConBloqueo(
            @Param("empresaId") Long empresaId,
            @Param("facturaId") Long facturaId
    );
}