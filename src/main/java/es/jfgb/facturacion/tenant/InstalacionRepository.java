package es.jfgb.facturacion.tenant;

import org.springframework.data.jpa.repository.EntityGraph;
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
}