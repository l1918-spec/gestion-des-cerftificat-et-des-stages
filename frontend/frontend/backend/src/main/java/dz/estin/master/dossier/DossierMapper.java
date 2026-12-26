package dz.estin.master.dossier;

import dz.estin.master.document.Document;
import dz.estin.master.document.DocumentKind;
import dz.estin.master.dossier.dto.DossierDtos.AdminDossierRow;
import dz.estin.master.dossier.dto.DossierDtos.CertificationDetails;
import dz.estin.master.dossier.dto.DossierDtos.DocumentResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.dto.DossierDtos.InternshipDetails;
import dz.estin.master.dossier.dto.DossierDtos.StudentSummary;
import dz.estin.master.student.Student;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class DossierMapper {

    public DossierResponse toResponse(Dossier dossier, List<Document> activeDocuments, boolean staffView) {
        Set<DocumentKind> present = activeDocuments.stream().map(Document::getKind).collect(Collectors.toSet());
        List<DocumentKind> missing = DocumentKind.requiredFor(dossier.getType()).stream()
                .filter(kind -> !present.contains(kind))
                .toList();
        CertificationDetails certification = dossier instanceof Certification c
                ? new CertificationDetails(c.getIssuer(), c.getDomain(), c.getObtainedAt(), c.getDurationHours(),
                c.getExpiresAt(), c.getDescription())
                : null;
        InternshipDetails internship = dossier instanceof Internship i
                ? new InternshipDetails(i.getOrganization(), i.getDepartment(), i.getStartDate(), i.getEndDate(),
                i.getDurationDays(), i.getMissions(), i.getSkills(), i.getSupervisor())
                : null;
        return new DossierResponse(
                dossier.getId(),
                dossier.getType(),
                dossier.getType().getLabel(),
                dossier.getStatus(),
                dossier.getStatus().getLabel(),
                dossier.getTitle(),
                dossier.getStudent().getId(),
                dossier.getSubmissionCount(),
                dossier.getSubmittedAt(),
                dossier.getLastDecisionAt(),
                dossier.getLastDecisionReason(),
                staffView ? dossier.isSuspectedDuplicate() : null,
                dossier.getStatus().isEditableByStudent(),
                dossier.getCreatedAt(),
                dossier.getUpdatedAt(),
                certification,
                internship,
                activeDocuments.stream().map(this::toDocument).toList(),
                missing);
    }

    public DossierSummary toSummary(Dossier dossier) {
        return new DossierSummary(
                dossier.getId(),
                dossier.getType(),
                dossier.getStatus(),
                dossier.getStatus().getLabel(),
                dossier.getTitle(),
                dossier.getSubmissionCount(),
                dossier.getSubmittedAt(),
                dossier.getLastDecisionAt(),
                dossier.getLastDecisionReason(),
                dossier.getUpdatedAt());
    }

    public AdminDossierRow toAdminRow(Dossier dossier) {
        return new AdminDossierRow(
                dossier.getId(),
                dossier.getType(),
                dossier.getStatus(),
                dossier.getStatus().getLabel(),
                dossier.getTitle(),
                toStudentSummary(dossier.getStudent()),
                dossier.getSubmissionCount(),
                dossier.getSubmittedAt(),
                dossier.getLastDecisionAt(),
                dossier.isSuspectedDuplicate(),
                dossier.getReviewerId());
    }

    public StudentSummary toStudentSummary(Student student) {
        return new StudentSummary(student.getId(), student.getMatricule(), student.getFullName(), student.getEmail(),
                student.getProgram(), student.getSpecialty(), student.getAcademicYear());
    }

    public DocumentResponse toDocument(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getKind(),
                document.getKind().getLabel(),
                document.getOriginalFilename(),
                document.getSizeBytes(),
                document.getSha256(),
                document.isActive(),
                document.getCreatedAt(),
                document.getReplacedAt(),
                "/api/v1/documents/" + document.getId() + "/content");
    }
}
