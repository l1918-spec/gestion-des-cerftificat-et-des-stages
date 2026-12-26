package dz.estin.master.dossier.service;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class DossierAccess {

    private static final String NOT_FOUND = "Dossier introuvable.";

    private final DossierRepository dossiers;

    public DossierAccess(DossierRepository dossiers) {
        this.dossiers = dossiers;
    }

    public Dossier loadOwned(AuthenticatedUser user, UUID dossierId) {
        return dossiers.findOwned(dossierId, user.requireStudentId())
                .orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    public Dossier loadOwned(AuthenticatedUser user, UUID dossierId, DossierType expectedType) {
        Dossier dossier = loadOwned(user, dossierId);
        if (expectedType != null && dossier.getType() != expectedType) {
            throw ApiException.notFound(NOT_FOUND);
        }
        return dossier;
    }

    public Dossier loadForStaff(UUID dossierId) {
        return dossiers.findWithStudent(dossierId)
                .filter(dossier -> dossier.getStatus() != DossierStatus.DRAFT)
                .orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    public Dossier loadReadable(AuthenticatedUser user, UUID dossierId) {
        return user.isStaff() ? loadForStaff(dossierId) : loadOwned(user, dossierId);
    }

    public void requireStudentEditable(Dossier dossier) {
        if (!dossier.getStatus().isEditableByStudent()) {
            throw ApiException.conflict("DOSSIER_NOT_EDITABLE",
                    "Ce dossier ne peut plus être modifié dans son état actuel (%s)."
                            .formatted(dossier.getStatus().getLabel()));
        }
    }
}
