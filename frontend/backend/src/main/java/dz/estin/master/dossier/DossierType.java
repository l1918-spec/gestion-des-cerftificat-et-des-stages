package dz.estin.master.dossier;

public enum DossierType {
    CERTIFICATION("Certification"),
    INTERNSHIP("Stage");

    private final String label;

    DossierType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
