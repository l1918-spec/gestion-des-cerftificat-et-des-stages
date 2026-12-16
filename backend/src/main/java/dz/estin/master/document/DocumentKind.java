package dz.estin.master.document;

import dz.estin.master.dossier.DossierType;
import java.util.Arrays;
import java.util.List;

public enum DocumentKind {
    CERTIFICATE_PROOF(DossierType.CERTIFICATION, "Justificatif officiel"),
    INTERNSHIP_ATTESTATION(DossierType.INTERNSHIP, "Attestation de stage"),
    INTERNSHIP_AGREEMENT(DossierType.INTERNSHIP, "Convention de stage"),
    INTERNSHIP_REPORT(DossierType.INTERNSHIP, "Rapport de stage");

    private final DossierType dossierType;
    private final String label;

    DocumentKind(DossierType dossierType, String label) {
        this.dossierType = dossierType;
        this.label = label;
    }

    public static List<DocumentKind> requiredFor(DossierType type) {
        return Arrays.stream(values()).filter(kind -> kind.dossierType == type).toList();
    }

    public DossierType getDossierType() {
        return dossierType;
    }

    public String getLabel() {
        return label;
    }
}
