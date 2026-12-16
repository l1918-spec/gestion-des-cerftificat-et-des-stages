package dz.estin.master.admin;

import dz.estin.master.common.api.PageParams;
import dz.estin.master.config.AppProperties;
import dz.estin.master.document.DocumentRepository;
import dz.estin.master.document.DocumentService;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierMapper;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.dto.DossierDtos.AdminDossierRow;
import dz.estin.master.dossier.dto.DossierDtos.DocumentResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.StudentSummary;
import dz.estin.master.dossier.dto.DossierDtos.SuspectedDuplicate;
import dz.estin.master.dossier.service.DossierAccess;
import dz.estin.master.dossier.service.DuplicateService;
import dz.estin.master.eligibility.EligibilityResponse;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.history.HistoryService;
import dz.estin.master.history.HistoryService.DossierEventResponse;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminDossierService {

    public static final Map<String, String> SORTABLE = Map.of(
            "submittedAt", "submittedAt",
            "lastDecisionAt", "lastDecisionAt",
            "updatedAt", "updatedAt",
            "title", "title",
            "status", "status",
            "type", "type",
            "studentName", "student.lastName");

    private final DossierRepository dossiers;
    private final DocumentRepository documents;
    private final DossierAccess access;
    private final DossierMapper mapper;
    private final DocumentService documentService;
    private final DuplicateService duplicateService;
    private final HistoryService history;
    private final EligibilityService eligibilityService;
    private final ZoneId zone;

    public AdminDossierService(DossierRepository dossiers, DocumentRepository documents, DossierAccess access,
                               DossierMapper mapper, DocumentService documentService, DuplicateService duplicateService,
                               HistoryService history, EligibilityService eligibilityService,
                               AppProperties properties) {
        this.dossiers = dossiers;
        this.documents = documents;
        this.access = access;
        this.mapper = mapper;
        this.documentService = documentService;
        this.duplicateService = duplicateService;
        this.history = history;
        this.eligibilityService = eligibilityService;
        this.zone = ZoneId.of(properties.zone());
    }

    @Transactional(readOnly = true)
    public Page<AdminDossierRow> search(AdminDossierFilter filter, Integer page, Integer pageSize, String sort,
                                        String order) {
        return dossiers.findAll(filter.toSpecification(zone),
                        PageParams.of(page, pageSize, sort, order, SORTABLE, "submittedAt"))
                .map(mapper::toAdminRow);
    }

    @Transactional(readOnly = true)
    public List<Dossier> exportRows(AdminDossierFilter filter, int limit) {
        return dossiers.findAll(filter.toSpecification(zone),
                PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "lastDecisionAt"))).getContent();
    }

    @Transactional
    public AdminDossierDetail detail(UUID dossierId) {
        Dossier dossier = access.loadForStaff(dossierId);
        return new AdminDossierDetail(
                mapper.toResponse(dossier, documents.findByDossierIdAndActiveTrueOrderByKindAsc(dossier.getId()), true),
                mapper.toStudentSummary(dossier.getStudent()),
                eligibilityService.forStudent(dossier.getStudent().getId()),
                documentService.allVersions(dossier.getId()),
                history.history(dossier.getId(), true),
                duplicateService.findSuspects(dossier));
    }

    @Transactional(readOnly = true)
    public List<DossierEventResponse> history(UUID dossierId) {
        Dossier dossier = access.loadForStaff(dossierId);
        return history.history(dossier.getId(), true);
    }

    @Transactional(readOnly = true)
    public List<SuspectedDuplicate> duplicates(UUID dossierId) {
        return duplicateService.findSuspects(access.loadForStaff(dossierId));
    }

    public record AdminDossierDetail(
            DossierResponse dossier,
            StudentSummary student,
            EligibilityResponse eligibility,
            List<DocumentResponse> documentVersions,
            List<DossierEventResponse> history,
            List<SuspectedDuplicate> suspectedDuplicates) {
    }
}
