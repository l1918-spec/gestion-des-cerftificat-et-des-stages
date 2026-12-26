package dz.estin.master.eligibility;

import java.time.Instant;

public record EligibilityResponse(
        int validatedCertifications,
        int validatedInternships,
        int validatedTotal,
        int pendingTotal,
        int incompleteDossiers,
        int threshold,
        int remaining,
        EligibilityStatus status,
        String statusLabel,
        Instant computedAt) {

    public static EligibilityResponse from(StudentEligibility eligibility) {
        return new EligibilityResponse(
                eligibility.getValidatedCertifications(),
                eligibility.getValidatedInternships(),
                eligibility.getValidatedTotal(),
                eligibility.getPendingTotal(),
                eligibility.getIncompleteDossiers(),
                eligibility.getThreshold(),
                eligibility.getRemaining(),
                eligibility.getStatus(),
                eligibility.getStatus().getLabel(),
                eligibility.getComputedAt());
    }
}
