package dz.estin.master.document;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findByDossierIdAndActiveTrueOrderByKindAsc(UUID dossierId);

    List<Document> findByDossierIdOrderByCreatedAtDesc(UUID dossierId);

    Optional<Document> findByDossierIdAndKindAndActiveTrue(UUID dossierId, DocumentKind kind);

    List<Document> findBySha256InAndActiveTrueAndDossierIdNot(Collection<String> hashes, UUID dossierId);
}
