package es.jfgb.facturacion.verifactu;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RegistroFacturacionRepository
        extends JpaRepository<RegistroFacturacion, Long> {

    List<RegistroFacturacion>
    findAllByEmpresa_IdOrderByIdAsc(
            Long empresaId
    );

    Optional<RegistroFacturacion>
    findByIdAndEmpresa_Id(
            Long id,
            Long empresaId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RegistroFacturacion>
    findTopByEmpresa_IdOrderByIdDesc(
            Long empresaId
    );

    boolean existsByFactura_IdAndTipoRegistro(
            Long facturaId,
            TipoRegistroFacturacion tipoRegistro
    );

    Optional<RegistroFacturacion>
    findTopByFactura_IdAndEmpresa_IdAndTipoRegistroOrderByIdDesc(
            Long facturaId,
            Long empresaId,
            TipoRegistroFacturacion tipoRegistro
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM RegistroFacturacion r
        WHERE r.id = :registroId
          AND r.empresa.id = :empresaId
        """)
    Optional<RegistroFacturacion> findConBloqueo(
            @Param("empresaId") Long empresaId,
            @Param("registroId") Long registroId
    );

    @Query("""
        SELECT r.id
        FROM RegistroFacturacion r
        WHERE r.estadoEnvio = :estado
          AND r.fechaUltimoIntento IS NOT NULL
          AND r.fechaUltimoIntento < :limite
        ORDER BY r.id
        """)
    List<Long> findIdsPorEstadoYFechaUltimoIntentoAnteriorA(
            @Param("estado") EstadoEnvioRegistro estado,
            @Param("limite") Instant limite
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM RegistroFacturacion r
        WHERE r.id = :registroId
        """)
    Optional<RegistroFacturacion> findConBloqueoPorId(
            @Param("registroId") Long registroId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM RegistroFacturacion r
        WHERE r.factura.id = :facturaId
          AND r.empresa.id = :empresaId
          AND r.tipoRegistro = :tipoRegistro
        """)
    Optional<RegistroFacturacion> findAltaOriginalConBloqueo(
            @Param("facturaId") Long facturaId,
            @Param("empresaId") Long empresaId,
            @Param("tipoRegistro") TipoRegistroFacturacion tipoRegistro
    );

    /**
     * Registros cuyo envío debe intentarse automáticamente.
     *
     * PENDIENTE:
     * registro que quedó sin iniciar envío.
     *
     * ERROR:
     * fallo técnico de un intento anterior.
     *
     * RECHAZADO e INCIERTO quedan deliberadamente fuera.
     */
    @Query("""
        SELECT new es.jfgb.facturacion.verifactu.CandidatoReintentoVerifactu(
            r.id,
            r.empresa.id,
            r.tipoRegistro
        )
        FROM RegistroFacturacion r
        WHERE (
                r.estadoEnvio = :estadoPendiente
                AND r.fechaCreacion IS NOT NULL
                AND r.fechaCreacion <= :limitePendiente
              )
           OR (
                r.estadoEnvio = :estadoError
                AND r.fechaUltimoIntento IS NOT NULL
                AND r.fechaUltimoIntento <= :limiteError
              )
        ORDER BY r.fechaCreacion ASC, r.id ASC
        """)
    List<CandidatoReintentoVerifactu> findCandidatosReintento(
            @Param("estadoPendiente")
            EstadoEnvioRegistro estadoPendiente,
            @Param("estadoError")
            EstadoEnvioRegistro estadoError,
            @Param("limitePendiente")
            Instant limitePendiente,
            @Param("limiteError")
            Instant limiteError
    );

    boolean existsByIdAndEmpresa_IdAndEstadoEnvio(
            Long id,
            Long empresaId,
            EstadoEnvioRegistro estadoEnvio
    );
    boolean existsByOrigenSubsanacion_Id(
            Long origenSubsanacionId
    );
}
