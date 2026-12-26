package dz.estin.master.eligibility;

public final class EligibilityPolicy {

    private EligibilityPolicy() {
    }

    public static EligibilityResult evaluate(int validatedCertifications, int validatedInternships,
                                             int pendingCertifications, int pendingInternships, int threshold) {
        int validated = validatedCertifications + validatedInternships;
        int pending = pendingCertifications + pendingInternships;
        EligibilityStatus status;
        if (validated >= threshold) {
            status = EligibilityStatus.ELIGIBLE;
        } else if (validated + pending >= threshold) {
            status = EligibilityStatus.PENDING_REVIEW;
        } else {
            status = EligibilityStatus.NOT_ELIGIBLE;
        }
        return new EligibilityResult(validatedCertifications, validatedInternships, validated,
                pendingCertifications, pendingInternships, pending, threshold,
                Math.max(0, threshold - validated), status);
    }

    public record EligibilityResult(
            int validatedCertifications,
            int validatedInternships,
            int validatedTotal,
            int pendingCertifications,
            int pendingInternships,
            int pendingTotal,
            int threshold,
            int remaining,
            EligibilityStatus status) {
    }
}
