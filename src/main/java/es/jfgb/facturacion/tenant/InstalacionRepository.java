package es.jfgb.facturacion.tenant;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InstalacionRepository
        extends JpaRepository<Instalacion, Long> {

    @EntityGraph(
            attributePaths = "empresa"
    )
    Optional<Instalacion>
    findByUuidAndTokenHashAndActivaTrue(
            String uuid,
            String tokenHash);

    boolean existsByUuid(
            String uuid);

    boolean existsByTokenHash(
            String tokenHash);

    List<Instalacion>
    findAllByEmpresa_IdAndActivaTrueOrderByIdAsc(
            Long empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(
            attributePaths = "empresa"
    )
    @Query("""
            SELECT i
            FROM Instalacion i
            WHERE i.uuid = :uuid
              AND i.activa = true
            """)
    Optional<Instalacion>
    findActivaConBloqueoPorUuid(
            @Param("uuid") String uuid);
}