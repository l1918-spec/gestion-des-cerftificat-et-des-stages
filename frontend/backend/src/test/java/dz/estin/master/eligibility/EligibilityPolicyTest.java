package dz.estin.master.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dz.estin.master.eligibility.EligibilityPolicy.EligibilityResult;
import org.junit.jupiter.api.Test;

class EligibilityPolicyTest {

    private static final int THRESHOLD = 4;

    @Test
    void eligibleWhenValidatedItemsReachThreshold() {
        EligibilityResult result = EligibilityPolicy.evaluate(2, 2, 0, 0, THRESHOLD);
        assertEquals(EligibilityStatus.ELIGIBLE, result.status());
        assertEquals(4, result.validatedTotal());
        assertEquals(0, result.remaining());
    }

    @Test
    void certificationsAloneCanReachThresholdWithinQuota() {
        EligibilityResult result = EligibilityPolicy.evaluate(3, 1, 0, 0, THRESHOLD);
        assertEquals(EligibilityStatus.ELIGIBLE, result.status());
    }

    @Test
    void pendingWhenOpenDossiersCanStillReachThreshold() {
        EligibilityResult result = EligibilityPolicy.evaluate(2, 1, 1, 1, THRESHOLD);
        assertEquals(EligibilityStatus.PENDING_REVIEW, result.status());
        assertEquals(3, result.validatedTotal());
        assertEquals(2, result.pendingTotal());
        assertEquals(1, result.remaining());
    }

    @Test
    void demoScenarioMovesFromPendingToEligibleWhenInternshipIsValidated() {
        EligibilityResult before = EligibilityPolicy.evaluate(2, 1, 1, 1, THRESHOLD);
        EligibilityResult after = EligibilityPolicy.evaluate(2, 2, 1, 0, THRESHOLD);
        assertEquals(EligibilityStatus.PENDING_REVIEW, before.status());
        assertEquals(EligibilityStatus.ELIGIBLE, after.status());
        assertEquals(4, after.validatedTotal());
    }

    @Test
    void notEligibleWhenOpenDossiersCannotReachThreshold() {
        EligibilityResult result = EligibilityPolicy.evaluate(1, 1, 1, 0, THRESHOLD);
        assertEquals(EligibilityStatus.NOT_ELIGIBLE, result.status());
        assertEquals(2, result.remaining());
    }

    @Test
    void noDossierMeansNotEligible() {
        EligibilityResult result = EligibilityPolicy.evaluate(0, 0, 0, 0, THRESHOLD);
        assertEquals(EligibilityStatus.NOT_ELIGIBLE, result.status());
        assertEquals(THRESHOLD, result.remaining());
    }

    @Test
    void thresholdIsConfigurable() {
        assertEquals(EligibilityStatus.ELIGIBLE, EligibilityPolicy.evaluate(1, 2, 0, 0, 3).status());
        assertEquals(EligibilityStatus.PENDING_REVIEW, EligibilityPolicy.evaluate(3, 1, 1, 0, 5).status());
    }
}
