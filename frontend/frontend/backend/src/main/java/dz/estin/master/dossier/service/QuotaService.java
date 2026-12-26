package dz.estin.master.dossier.service;

import dz.estin.master.common.exception.ApiException;
import dz.estin.master.config.AppProperties;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.QuotaResponse;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuotaService {

    private final DossierRepository dossiers;
    private final AppProperties properties;

    public QuotaService(DossierRepository dossiers, AppProperties properties) {
        this.dossiers = dossiers;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public QuotaResponse quota(UUID studentId, DossierType type) {
        int max = properties.records().maxPerType();
        long used = dossiers.countByStudent_IdAndTypeAndStatusIn(studentId, type, DossierStatus.OCCUPYING);
        long drafts = dossiers.countByStudent_IdAndTypeAndStatus(studentId, type, DossierStatus.DRAFT);
        return new QuotaResponse(type, max, used, Math.max(0, max - used), drafts);
    }

    @Transactional(readOnly = true)
    public List<QuotaResponse> quotas(UUID studentId) {
        return Arrays.stream(DossierType.values()).map(type -> quota(studentId, type)).toList();
    }

    public void assertSlotAvailable(UUID studentId, DossierType type) {
        QuotaResponse quota = quota(studentId, type);
        if (quota.remaining() <= 0) {
            throw ApiException.conflict("QUOTA_EXCEEDED",
                    "Limite atteinte : %d dossiers de type %s occupent déjà toutes les places. Un dossier refusé libère une place."
                            .formatted(quota.max(), type.getLabel().toLowerCase(Locale.ROOT)));
        }
    }

    public void assertDraftCapacity(UUID studentId, DossierType type) {
        long drafts = dossiers.countByStudent_IdAndTypeAndStatus(studentId, type, DossierStatus.DRAFT);
        if (drafts >= properties.records().maxDraftsPerType()) {
            throw ApiException.conflict("DRAFT_LIMIT_REACHED",
                    "Vous avez déjà %d brouillons de ce type. Supprimez ou soumettez-en un avant d'en créer un autre."
                            .formatted(drafts));
        }
    }
}
