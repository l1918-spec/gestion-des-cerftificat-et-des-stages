package dz.estin.master.eligibility;

import dz.estin.master.eligibility.EligibilityPolicy.EligibilityResult;
import dz.estin.master.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_eligibility")
public class StudentEligibility {

    @Id
    @Column(name = "student_id")
    private UUID studentId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @Column(name = "validated_certifications", nullable = false)
    private int validatedCertifications;

    @Column(name = "validated_internships", nullable = false)
    private int validatedInternships;

    @Column(name = "validated_total", nullable = false)
    private int validatedTotal;

    @Column(name = "pending_certifications", nullable = false)
    private int pendingCertifications;

    @Column(name = "pending_internships", nullable = false)
    private int pendingInternships;

    @Column(name = "pending_total", nullable = false)
    private int pendingTotal;

    @Column(name = "incomplete_dossiers", nullable = false)
    private int incompleteDossiers;

    @Column(nullable = false)
    private int threshold;

    @Column(name = "remaining", nullable = false)
    private int remaining;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EligibilityStatus status;

    @Column(name = "computed_at", nullable = false)
    private Instant computedAt;

    protected StudentEligibility() {
    }

    public StudentEligibility(Student student, int threshold, Instant now) {
        this.student = student;
        this.threshold = threshold;
        this.remaining = threshold;
        this.status = EligibilityStatus.NOT_ELIGIBLE;
        this.computedAt = now;
    }

    public void apply(EligibilityResult result, int incomplete, Instant now) {
        validatedCertifications = result.validatedCertifications();
        validatedInternships = result.validatedInternships();
        validatedTotal = result.validatedTotal();
        pendingCertifications = result.pendingCertifications();
        pendingInternships = result.pendingInternships();
        pendingTotal = result.pendingTotal();
        threshold = result.threshold();
        remaining = result.remaining();
        status = result.status();
        incompleteDossiers = incomplete;
        computedAt = now;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public Student getStudent() {
        return student;
    }

    public int getValidatedCertifications() {
        return validatedCertifications;
    }

    public int getValidatedInternships() {
        return validatedInternships;
    }

    public int getValidatedTotal() {
        return validatedTotal;
    }

    public int getPendingCertifications() {
        return pendingCertifications;
    }

    public int getPendingInternships() {
        return pendingInternships;
    }

    public int getPendingTotal() {
        return pendingTotal;
    }

    public int getIncompleteDossiers() {
        return incompleteDossiers;
    }

    public int getThreshold() {
        return threshold;
    }

    public int getRemaining() {
        return remaining;
    }

    public EligibilityStatus getStatus() {
        return status;
    }

    public Instant getComputedAt() {
        return computedAt;
    }
}
