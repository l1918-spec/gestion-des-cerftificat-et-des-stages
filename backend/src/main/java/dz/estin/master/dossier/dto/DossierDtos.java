package dz.estin.master.dossier.dto;

import dz.estin.master.document.DocumentKind;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import io.swagger.v3.oas.annotations.media.Schema;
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
            @Schema(example = "Cisco Network Security") @NotBlank @Size(max = 200) String title,
            @Schema(example = "Cisco") @Size(max = 200) String issuer,
            @Schema(example = "Cybersécurité") @Size(max = 150) String domain,
            @Schema(example = "2026-10-12") @PastOrPresent LocalDate obtainedAt,
            @Schema(example = "75") @Positive @Max(5000) Integer durationHours,
            @Schema(example = "2029-10-12") LocalDate expiresAt,
            @Schema(example = "Sécurité des réseaux, pare-feu, VPN") @Size(max = 4000) String description) {
    }

    public record CertificationUpdateRequest(
            @Size(max = 200) String title,
            @Schema(example = "Cisco Networking Academy") @Size(max = 200) String issuer,
            @Size(max = 150) String domain,
            @PastOrPresent LocalDate obtainedAt,
            @Positive @Max(5000) Integer durationHours,
            LocalDate expiresAt,
            @Size(max = 4000) String description) {
    }

    public record InternshipCreateRequest(
            @Schema(example = "Stage en développement backend") @NotBlank @Size(max = 200) String title,
            @Schema(example = "Sonatrach") @Size(max = 200) String organization,
            @Schema(example = "DSI") @Size(max = 150) String department,
            @Schema(example = "2026-02-01") LocalDate startDate,
            @Schema(example = "2026-06-30") LocalDate endDate,
            @Schema(example = "Conception et développement d'une API REST") @Size(max = 4000) String missions,
            @Schema(example = "Spring Boot, PostgreSQL, Docker") @Size(max = 4000) String skills,
            @Schema(example = "M. Benali") @Size(max = 150) String supervisor) {
    }

    public record InternshipUpdateRequest(
            @Size(max = 200) String title,
            @Size(max = 200) String organization,
            @Schema(example = "Direction des systèmes d'information") @Size(max = 150) String department,
            LocalDate startDate,
            LocalDate endDate,
            @Size(max = 4000) String missions,
            @Size(max = 4000) String skills,
            @Size(max = 150) String supervisor) {
    }

    public record DuplicateCheckRequest(
            @Schema(example = "CERTIFICATION") @NotNull DossierType type,
            @Schema(example = "Cisco Network Security") @Size(max = 200) String title,
            @Schema(example = "Cisco") @Size(max = 200) String issuer,
            @Schema(example = "2026-10-12") LocalDate obtainedAt,
            @Size(max = 200) String organization,
            LocalDate startDate,
            LocalDate endDate) {
    }

    public record DecisionRequest(
            @Schema(example = "NEEDS_COMPLETION") @NotNull DossierStatus decision,
            @Schema(example = "Le rapport de stage est illisible.") @Size(max = 2000) String reason) {
    }

    public record ReviseDecisionRequest(
            @Schema(example = "REJECTED") @NotNull DossierStatus newStatus,
            @Schema(example = "Attestation non authentique après vérification.") @NotBlank @Size(max = 2000) String reason) {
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
