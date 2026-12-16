package dz.estin.master.dossier;

import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.domain.BaseEntity;
import dz.estin.master.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "dossiers")
@Inheritance(strategy = InheritanceType.JOINED)
@SQLRestriction("deleted_at is null")
public abstract class Dossier extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, updatable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(name = "dossier_type", nullable = false, updatable = false, length = 20)
    private DossierType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DossierStatus status;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 600)
    private String fingerprint;

    @Column(name = "submission_count", nullable = false)
    private int submissionCount;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "last_decision_at")
    private Instant lastDecisionAt;

    @Column(name = "last_decision_reason", columnDefinition = "text")
    private String lastDecisionReason;

    @Column(name = "last_decided_by")
    private UUID lastDecidedBy;

    @Column(name = "reviewer_id")
    private UUID reviewerId;

    @Column(name = "suspected_duplicate", nullable = false)
    private boolean suspectedDuplicate;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected Dossier() {
    }

    protected Dossier(Student student, DossierType type, String title) {
        this.student = student;
        this.type = type;
        this.title = title;
        this.status = DossierStatus.DRAFT;
    }

    protected abstract String computeFingerprint();

    public abstract List<ErrorDetail> validateForSubmission(LocalDate today);

    public void refreshFingerprint() {
        fingerprint = computeFingerprint();
    }

    public void markSubmitted(Instant now, boolean suspected) {
        status = DossierStatus.SUBMITTED;
        submissionCount++;
        submittedAt = now;
        reviewerId = null;
        suspectedDuplicate = suspected;
    }

    public void withdrawToDraft() {
        status = DossierStatus.DRAFT;
    }

    public void startReview(UUID reviewer) {
        status = DossierStatus.IN_REVIEW;
        reviewerId = reviewer;
    }

    public void applyDecision(DossierStatus decision, String reason, UUID decidedBy, Instant now) {
        status = decision;
        lastDecisionReason = reason;
        lastDecidedBy = decidedBy;
        lastDecisionAt = now;
    }

    public void markDeleted(Instant now) {
        deletedAt = now;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Student getStudent() {
        return student;
    }

    public DossierType getType() {
        return type;
    }

    public DossierStatus getStatus() {
        return status;
    }

    public String getTitle() {
        return title;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public int getSubmissionCount() {
        return submissionCount;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getLastDecisionAt() {
        return lastDecisionAt;
    }

    public String getLastDecisionReason() {
        return lastDecisionReason;
    }

    public UUID getLastDecidedBy() {
        return lastDecidedBy;
    }

    public UUID getReviewerId() {
        return reviewerId;
    }

    public boolean isSuspectedDuplicate() {
        return suspectedDuplicate;
    }

    public Long getVersion() {
        return version;
    }
}
