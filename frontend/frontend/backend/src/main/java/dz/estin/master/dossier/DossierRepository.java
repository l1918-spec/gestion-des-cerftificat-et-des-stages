package dz.estin.master.dossier;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DossierRepository extends JpaRepository<Dossier, UUID>, JpaSpecificationExecutor<Dossier> {

    @Override
    @EntityGraph(attributePaths = "student")
    Page<Dossier> findAll(Specification<Dossier> spec, Pageable pageable);

    @Query("select d from Dossier d where d.id = :id and d.student.id = :studentId")
    Optional<Dossier> findOwned(@Param("id") UUID id, @Param("studentId") UUID studentId);

    @Query("select d from Dossier d join fetch d.student where d.id = :id")
    Optional<Dossier> findWithStudent(@Param("id") UUID id);

    long countByStudent_IdAndTypeAndStatusIn(UUID studentId, DossierType type, Collection<DossierStatus> statuses);

    long countByStudent_IdAndTypeAndStatus(UUID studentId, DossierType type, DossierStatus status);

    List<Dossier> findByStudent_IdAndTypeAndIdNot(UUID studentId, DossierType type, UUID excludedId);

    List<Dossier> findByStudent_IdAndTypeAndStatusIn(UUID studentId, DossierType type,
                                                      Collection<DossierStatus> statuses);

    List<Dossier> findByStudent_IdAndStatusNotOrderByUpdatedAtDesc(UUID studentId, DossierStatus status);

    List<Dossier> findTop10ByStudent_IdAndLastDecisionReasonIsNotNullOrderByLastDecisionAtDesc(UUID studentId);

    @Query("select d.type, d.status, count(d) from Dossier d where d.student.id = :studentId group by d.type, d.status")
    List<Object[]> countByTypeAndStatus(@Param("studentId") UUID studentId);
}
