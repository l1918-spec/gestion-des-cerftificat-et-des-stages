package dz.estin.master.history;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DossierEventRepository extends JpaRepository<DossierEvent, UUID> {

    List<DossierEvent> findByDossierIdOrderByCreatedAtAsc(UUID dossierId);

    @Query("""
            select e.action, count(e) from DossierEvent e
            where e.createdAt >= :from and e.createdAt < :to
            group by e.action
            """)
    List<Object[]> countActionsBetween(@Param("from") Instant from, @Param("to") Instant to);
}
