package dz.estin.master.dossier.service;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.document.DocumentKind;
import dz.estin.master.document.DocumentService;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.SuspectedDuplicate;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.history.DossierAction;
import dz.estin.master.history.HistoryService;
import dz.estin.master.student.StudentRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmissionService {

    private final StudentRepository students;
    private final DossierAccess access;
    private final DocumentService documentService;
    private final QuotaService quotaService;
    private final DuplicateService duplicateService;
    private final HistoryService history;
    private final EligibilityService eligibilityService;
    private final DossierService dossierService;
    private final Clock clock;

    public SubmissionService(StudentRepository students, DossierAccess access, DocumentService documentService,
                             QuotaService quotaService, DuplicateService duplicateService, HistoryService history,
                             EligibilityService eligibilityService, DossierService dossierService, Clock clock) {
        this.students = students;
        this.access = access;
        this.documentService = documentService;
        this.quotaService = quotaService;
        this.duplicateService = duplicateService;
        this.history = history;
        this.eligibilityService = eligibilityService;
        this.dossierService = dossierService;
        this.clock = clock;
    }

    @Transactional
    public DossierResponse submit(AuthenticatedUser user, UUID dossierId, DossierType expectedType) {
        UUID studentId = user.requireStudentId();
        students.lockById(studentId).orElseThrow(() -> ApiException.notFound("Étudiant introuvable."));
        Dossier dossier = access.loadOwned(user, dossierId, expectedType);
        DossierStatus from = dossier.getStatus();
        if (!from.isEditableByStudent()) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Ce dossier ne peut pas être soumis dans son état actuel (%s).".formatted(from.getLabel()));
        }
        List<ErrorDetail> errors = dossier.validateForSubmission(LocalDate.now(clock));
        for (DocumentKind missing : documentService.missingRequiredKinds(dossier)) {
            errors.add(new ErrorDetail("documents." + missing.name(),
                    "Pièce obligatoire manquante : " + missing.getLabel()));
        }
        if (!errors.isEmpty()) {
            throw ApiException.unprocessable("SUBMISSION_INCOMPLETE",
                    "Le dossier est incomplet. Corrigez les points signalés avant de le soumettre.", errors);
        }
        dossier.refreshFingerprint();
        if (from == DossierStatus.DRAFT) {
            quotaService.assertSlotAvailable(studentId, dossier.getType());
        }
        duplicateService.assertNoExactDuplicate(dossier);
        List<SuspectedDuplicate> suspects = duplicateService.findSuspects(dossier);
        dossier.markSubmitted(clock.instant(), !suspects.isEmpty());
        DossierResponse response = dossierService.toResponse(dossier, false);
        history.record(dossier,
                from == DossierStatus.DRAFT ? DossierAction.SUBMITTED : DossierAction.RESUBMITTED,
                from, DossierStatus.SUBMITTED, null, user, response);
        eligibilityService.recompute(studentId);
        return response;
    }

    @Transactional
    public DossierResponse withdraw(AuthenticatedUser user, UUID dossierId) {
        UUID studentId = user.requireStudentId();
        students.lockById(studentId).orElseThrow(() -> ApiException.notFound("Étudiant introuvable."));
        Dossier dossier = access.loadOwned(user, dossierId);
        if (dossier.getStatus() != DossierStatus.SUBMITTED) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Seul un dossier soumis et pas encore pris en charge peut être retiré.");
        }
        dossier.withdrawToDraft();
        history.record(dossier, DossierAction.WITHDRAWN, DossierStatus.SUBMITTED, DossierStatus.DRAFT, null, user, null);
        eligibilityService.recompute(studentId);
        return dossierService.toResponse(dossier, false);
    }
}
