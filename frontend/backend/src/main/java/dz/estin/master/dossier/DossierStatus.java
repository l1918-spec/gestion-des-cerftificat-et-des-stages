package dz.estin.master.dossier;

import java.util.EnumSet;
import java.util.Set;

public enum DossierStatus {
    DRAFT("Brouillon"),
    SUBMITTED("Soumis pour validation"),
    IN_REVIEW("En cours de vérification"),
    NEEDS_COMPLETION("À compléter"),
    APPROVED("Validé"),
    REJECTED("Refusé");

    public static final Set<DossierStatus> OCCUPYING = EnumSet.of(SUBMITTED, IN_REVIEW, NEEDS_COMPLETION, APPROVED);
    public static final Set<DossierStatus> PENDING = EnumSet.of(SUBMITTED, IN_REVIEW, NEEDS_COMPLETION);
    public static final Set<DossierStatus> AWAITING_REVIEW = EnumSet.of(SUBMITTED, IN_REVIEW);
    public static final Set<DossierStatus> DECISIONS = EnumSet.of(APPROVED, REJECTED, NEEDS_COMPLETION);
    public static final Set<DossierStatus> STUDENT_EDITABLE = EnumSet.of(DRAFT, NEEDS_COMPLETION);

    private final String label;

    DossierStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean occupiesQuota() {
        return OCCUPYING.contains(this);
    }

    public boolean isPending() {
        return PENDING.contains(this);
    }

    public boolean isDecision() {
        return DECISIONS.contains(this);
    }

    public boolean isEditableByStudent() {
        return STUDENT_EDITABLE.contains(this);
    }

    public boolean isAwaitingReview() {
        return AWAITING_REVIEW.contains(this);
    }
}
