package dz.estin.master.dossier.service;

import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.document.Document;
import dz.estin.master.document.DocumentRepository;
import dz.estin.master.dossier.Certification;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.Internship;
import dz.estin.master.dossier.dto.DossierDtos.DuplicateCheckRequest;
import dz.estin.master.dossier.dto.DossierDtos.SuspectedDuplicate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DuplicateService {

    private final DossierRepository dossiers;
    private final DocumentRepository documents;

    public DuplicateService(DossierRepository dossiers, DocumentRepository documents) {
        this.dossiers = dossiers;
        this.documents = documents;
    }

    public void assertNoExactDuplicate(Dossier dossier) {
        List<UUID> matches = exactMatches(dossier.getStudent().getId(), dossier.getType(), dossier.getFingerprint(),
                dossier.getId());
        if (!matches.isEmpty()) {
            throw ApiException.conflict("DUPLICATE_DOSSIER",
                    "Un dossier identique est déjà déposé ou validé pour vous.",
                    matches.stream().map(id -> new ErrorDetail("dossierId", id.toString())).toList());
        }
    }

    @Transactional(readOnly = true)
    public List<UUID> exactMatches(UUID studentId, DossierType type, String fingerprint, UUID excludedId) {
        if (fingerprint == null) {
            return List.of();
        }
        return dossiers.findByStudent_IdAndTypeAndStatusIn(studentId, type, DossierStatus.OCCUPYING).stream()
                .filter(other -> excludedId == null || !other.getId().equals(excludedId))
                .filter(other -> fingerprint.equals(other.getFingerprint()))
                .map(Dossier::getId)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UUID> exactMatches(UUID studentId, DuplicateCheckRequest request) {
        String fingerprint = request.type() == DossierType.CERTIFICATION
                ? Certification.fingerprintOf(request.title(), request.issuer(), request.obtainedAt())
                : Internship.fingerprintOf(request.organization(), request.startDate(), request.endDate());
        return exactMatches(studentId, request.type(), fingerprint, null);
    }

    @Transactional(readOnly = true)
    public List<SuspectedDuplicate> findSuspects(Dossier dossier) {
        Map<UUID, SuspectedDuplicate> suspects = new LinkedHashMap<>();
        UUID studentId = dossier.getStudent().getId();
        List<Dossier> siblings = dossiers.findByStudent_IdAndTypeAndIdNot(studentId, dossier.getType(), dossier.getId())
                .stream()
                .filter(other -> other.getStatus() != DossierStatus.DRAFT)
                .toList();
        for (Dossier other : siblings) {
            String reason = similarityReason(dossier, other);
            if (reason != null) {
                suspects.putIfAbsent(other.getId(),
                        new SuspectedDuplicate(other.getId(), studentId, other.getStatus(), reason));
            }
        }
        Set<String> hashes = documents.findByDossierIdAndActiveTrueOrderByKindAsc(dossier.getId()).stream()
                .map(Document::getSha256)
                .collect(Collectors.toSet());
        if (!hashes.isEmpty()) {
            List<Document> sameFiles = documents.findBySha256InAndActiveTrueAndDossierIdNot(hashes, dossier.getId());
            Set<UUID> dossierIds = sameFiles.stream().map(Document::getDossierId).collect(Collectors.toSet());
            for (Dossier other : dossiers.findAllById(dossierIds)) {
                if (other.getStatus() == DossierStatus.DRAFT && Objects.equals(other.getStudent().getId(), studentId)) {
                    continue;
                }
                suspects.putIfAbsent(other.getId(), new SuspectedDuplicate(other.getId(), other.getStudent().getId(),
                        other.getStatus(), "Fichier PDF identique déposé dans un autre dossier"));
            }
        }
        return new ArrayList<>(suspects.values());
    }

    private String similarityReason(Dossier dossier, Dossier other) {
        if (Objects.equals(dossier.getFingerprint(), other.getFingerprint())) {
            return other.getStatus() == DossierStatus.REJECTED
                    ? "Dossier identique déjà refusé"
                    : "Dossier identique déjà déposé";
        }
        if (dossier instanceof Certification current && other instanceof Certification previous
                && current.similarityKey().equals(previous.similarityKey())) {
            return "Même intitulé et même organisme avec une date différente";
        }
        if (dossier instanceof Internship current && other instanceof Internship previous
                && !current.organizationKey().isEmpty()
                && current.organizationKey().equals(previous.organizationKey())
                && current.overlaps(previous)) {
            return "Stage chez le même organisme sur une période qui se chevauche";
        }
        return null;
    }
}
