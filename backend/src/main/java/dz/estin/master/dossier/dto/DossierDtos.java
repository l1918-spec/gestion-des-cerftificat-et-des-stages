package dz.estin.master.dossier.dto;

import dz.estin.master.document.DocumentKind;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DossierDtos {

    private DossierDtos() {
    }

    public record CertificationCreateRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 200) String issuer,
            @Size(max = 150) String domain,
            @PastOrPresent LocalDate obtainedAt,
            @Positive @Max(5000) Integer durationHours,
            LocalDate expiresAt,
            @Size(max = 4000) String description) {
    }

    public record CertificationUpdateRequest(
            @Size(max = 200) String title,
            @Size(max = 200) String issuer,
            @Size(max = 150) String domain,
            @PastOrPresent LocalDate obtainedAt,
            @Positive @Max(5000) Integer durationHours,
            LocalDate expiresAt,
            @Size(max = 4000) String description) {
    }

    public record InternshipCreateRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 200) String organization,
            @Size(max = 150) String department,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 4000) String missions,
            @Size(max = 4000) String skills,
            @Size(max = 150) String supervisor) {
    }

    public record InternshipUpdateRequest(
            @Size(max = 200) String title,
            @Size(max = 200) String organization,
            @Size(max = 150) String department,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 4000) String missions,
            @Size(max = 4000) String skills,
            @Size(max = 150) String supervisor) {
    }

    public record DuplicateCheckRequest(
            @NotNull DossierType type,
            @Size(max = 200) String title,
            @Size(max = 200) String issuer,
            LocalDate obtainedAt,
            @Size(max = 200) String organization,
            LocalDate startDate,
            LocalDate endDate) {
    }

    public record DecisionRequest(@NotNull DossierStatus decision, @Size(max = 2000) String reason) {
    }

    public record ReviseDecisionRequest(@NotNull DossierStatus newStatus, @NotBlank @Size(max = 2000) String reason) {
    }

    public record CertificationDetails(
            String issuer,
            String domain,
            LocalDate obtainedAt,
            Integer durationHours,
            LocalDate expiresAt,
            String description) {
    }

    public record InternshipDetails(
            String organization,
            String department,
            LocalDate startDate,
            LocalDate endDate,
            Long durationDays,
            String missions,
            String skills,
            String supervisor) {
    }

    public record DocumentResponse(
            UUID id,
            DocumentKind kind,
            String kindLabel,
            String originalFilename,
            long sizeBytes,
            String sha256,
            boolean active,
            Instant uploadedAt,
            Instant replacedAt,
            String downloadUrl) {
    }

    public record DossierResponse(
            UUID id,
            DossierType type,
            String typeLabel,
            DossierStatus status,
            String statusLabel,
            String title,
            UUID studentId,
            int submissionCount,
            Instant submittedAt,
            Instant lastDecisionAt,
            String lastDecisionReason,
            Boolean suspectedDuplicate,
            boolean editable,
            Instant createdAt,
            Instant updatedAt,
            CertificationDetails certification,
            InternshipDetails internship,
            List<DocumentResponse> documents,
            List<DocumentKind> missingDocuments) {
    }

    public record DossierSummary(
            UUID id,
            DossierType type,
            DossierStatus status,
            String statusLabel,
            String title,
            int submissionCount,
            Instant submittedAt,
            Instant lastDecisionAt,
            String lastDecisionReason,
            Instant updatedAt) {
    }

    public record StudentSummary(
            UUID id,
            String matricule,
            String fullName,
            String email,
            String program,
            String specialty,
            String academicYear) {
    }

    public record AdminDossierRow(
            UUID id,
            DossierType type,
            DossierStatus status,
            String statusLabel,
            String title,
            StudentSummary student,
            int submissionCount,
            Instant submittedAt,
            Instant lastDecisionAt,
            boolean suspectedDuplicate,
            UUID reviewerId) {
    }

    public record QuotaResponse(DossierType type, int max, long used, long remaining, long drafts) {
    }

    public record SuspectedDuplicate(UUID dossierId, UUID studentId, DossierStatus status, String reason) {
    }

    public record DuplicateCheckResponse(
            boolean exactDuplicate,
            List<UUID> matchingDossierIds,
            QuotaResponse quota) {
    }
}
