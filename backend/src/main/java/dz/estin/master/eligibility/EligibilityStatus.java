package dz.estin.master.eligibility;

public enum EligibilityStatus {
    ELIGIBLE("Admissible au Master"),
    PENDING_REVIEW("En attente de validation"),
    NOT_ELIGIBLE("Seuil non atteint");

    private final String label;

    EligibilityStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
