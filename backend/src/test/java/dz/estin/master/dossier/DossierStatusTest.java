package dz.estin.master.dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class DossierStatusTest {

    @Test
    void draftsAndRejectionsDoNotOccupyQuota() {
        assertFalse(DossierStatus.DRAFT.occupiesQuota());
        assertFalse(DossierStatus.REJECTED.occupiesQuota());
        assertEquals(EnumSet.of(DossierStatus.SUBMITTED, DossierStatus.IN_REVIEW, DossierStatus.NEEDS_COMPLETION,
                DossierStatus.APPROVED), DossierStatus.OCCUPYING);
    }

    @Test
    void onlyDraftsAndCorrectionRequestsAreEditableByStudent() {
        assertTrue(DossierStatus.DRAFT.isEditableByStudent());
        assertTrue(DossierStatus.NEEDS_COMPLETION.isEditableByStudent());
        assertFalse(DossierStatus.SUBMITTED.isEditableByStudent());
        assertFalse(DossierStatus.IN_REVIEW.isEditableByStudent());
        assertFalse(DossierStatus.APPROVED.isEditableByStudent());
        assertFalse(DossierStatus.REJECTED.isEditableByStudent());
    }

    @Test
    void pendingStatusesAreOpenButNotValidated() {
        assertTrue(DossierStatus.SUBMITTED.isPending());
        assertTrue(DossierStatus.IN_REVIEW.isPending());
        assertTrue(DossierStatus.NEEDS_COMPLETION.isPending());
        assertFalse(DossierStatus.APPROVED.isPending());
    }

    @Test
    void decisionsAreTheThreeReviewOutcomes() {
        assertEquals(EnumSet.of(DossierStatus.APPROVED, DossierStatus.REJECTED, DossierStatus.NEEDS_COMPLETION),
                DossierStatus.DECISIONS);
    }
}
