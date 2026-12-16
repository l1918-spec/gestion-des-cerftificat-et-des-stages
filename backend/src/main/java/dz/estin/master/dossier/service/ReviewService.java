package dz.estin.master.dossier.service;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.common.util.Text;
import dz.estin.master.document.DocumentKind;
import dz.estin.master.document.DocumentService;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.history.DossierAction;
import dz.estin.master.history.HistoryService;
import dz.estin.master.notification.NotificationService;
import dz.estin.master.student.StudentRepository;
import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private static final EnumSet<DossierStatus> CANCEL_APPROVAL_TARGETS =
            EnumSet.of(DossierStatus.NEEDS_COMPLETION, DossierStatus.REJECTED);

    private final DossierAccess access;
    private final StudentRepository students;
    private final DocumentService documentService;
    private final QuotaService quotaService;
    private final DuplicateService duplicateService;
    private final HistoryService history;
    private final EligibilityService eligibilityService;
    private final NotificationService notificationService;
    private final DossierService dossierService;
    private final Clock clock;

    public ReviewService(DossierAccess access, StudentRepository students, DocumentService documentService,
                         QuotaService quotaService, DuplicateService duplicateService, HistoryService history,
                         EligibilityService eligibilityService, NotificationService notificationService,
                         DossierService dossierService, Clock clock) {
        this.access = access;
        this.students = students;
        this.documentService = documentService;
        this.quotaService = quotaService;
        this.duplicateService = duplicateService;
        this.history = history;
        this.eligibilityService = eligibilityService;
        this.notificationService = notificationService;
        this.dossierService = dossierService;
        this.clock = clock;
    }

    @Transactional
    public DossierResponse startReview(AuthenticatedUser staff, UUID dossierId) {
        Dossier dossier = access.loadForStaff(dossierId);
        if (dossier.getStatus() != DossierStatus.SUBMITTED) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Seul un dossier soumis peut être pris en charge.");
        }
        dossier.startReview(staff.id());
        history.record(dossier, DossierAction.REVIEW_STARTED, DossierStatus.SUBMITTED, DossierStatus.IN_REVIEW,
                null, staff, null);
        return dossierService.toResponse(dossier, true);
    }

    @Transactional
    public DossierResponse decide(AuthenticatedUser staff, UUID dossierId, DossierStatus decision, String reason) {
        Dossier dossier = access.loadForStaff(dossierId);
        DossierStatus from = dossier.getStatus();
        if (!from.isAwaitingReview()) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Une décision ne peut être prise que sur un dossier soumis ou en cours de vérification.");
        }
        String cleanReason = validateDecision(decision, reason);
        if (decision == DossierStatus.APPROVED) {
            requireCompleteDocuments(dossier);
        }
        dossier.applyDecision(decision, cleanReason, staff.id(), clock.instant());
        history.record(dossier, actionFor(decision), from, decision, cleanReason, staff, null);
        eligibilityService.recompute(dossier.getStudent().getId());
        notificationService.dossierDecided(dossier, decision, cleanReason, false);
        return dossierService.toResponse(dossier, true);
    }

    @Transactional
    public DossierResponse reviseDecision(AuthenticatedUser admin, UUID dossierId, DossierStatus newStatus,
                                          String reason) {
        Dossier dossier = access.loadForStaff(dossierId);
        students.lockById(dossier.getStudent().getId())
                .orElseThrow(() -> ApiException.notFound("Étudiant introuvable."));
        DossierStatus from = dossier.getStatus();
        if (!from.isDecision()) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Seule une décision déjà prise (validé, refusé, à compléter) peut être modifiée.");
        }
        if (newStatus == null || !newStatus.isDecision() || newStatus == from) {
            throw ApiException.unprocessable("INVALID_DECISION",
                    "Le nouveau statut doit être une décision différente de l'actuelle (APPROVED, REJECTED, NEEDS_COMPLETION).");
        }
        String cleanReason = Text.clean(reason);
        if (cleanReason == null) {
            throw ApiException.unprocessable("REASON_REQUIRED", "Le motif de la modification est obligatoire.");
        }
        if (!from.occupiesQuota() && newStatus.occupiesQuota()) {
            quotaService.assertSlotAvailable(dossier.getStudent().getId(), dossier.getType());
            duplicateService.assertNoExactDuplicate(dossier);
        }
        if (newStatus == DossierStatus.APPROVED) {
            requireCompleteDocuments(dossier);
        }
        dossier.applyDecision(newStatus, cleanReason, admin.id(), clock.instant());
        history.record(dossier, DossierAction.DECISION_REVISED, from, newStatus, cleanReason, admin, null);
        eligibilityService.recompute(dossier.getStudent().getId());
        notificationService.dossierDecided(dossier, newStatus, cleanReason, true);
        return dossierService.toResponse(dossier, true);
    }

    @Transactional
    public DossierResponse cancelApproval(AuthenticatedUser admin, UUID dossierId, DossierStatus newStatus,
                                          String reason) {
        Dossier dossier = access.loadForStaff(dossierId);
        if (dossier.getStatus() != DossierStatus.APPROVED) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION", "Ce dossier n'est pas validé.");
        }
        if (newStatus == null || !CANCEL_APPROVAL_TARGETS.contains(newStatus)) {
            throw ApiException.unprocessable("INVALID_DECISION",
                    "Après annulation, le statut doit être NEEDS_COMPLETION ou REJECTED.");
        }
        return reviseDecision(admin, dossierId, newStatus, reason);
    }

    private String validateDecision(DossierStatus decision, String reason) {
        if (decision == null || !decision.isDecision()) {
            throw ApiException.unprocessable("INVALID_DECISION",
                    "La décision doit être APPROVED, REJECTED ou NEEDS_COMPLETION.");
        }
        String cleanReason = Text.clean(reason);
        if (decision != DossierStatus.APPROVED && cleanReason == null) {
            throw ApiException.unprocessable("REASON_REQUIRED",
                    "Un motif est obligatoire pour un refus ou une demande de correction.");
        }
        return cleanReason;
    }

    private void requireCompleteDocuments(Dossier dossier) {
        List<DocumentKind> missing = documentService.missingRequiredKinds(dossier);
        if (!missing.isEmpty()) {
            throw ApiException.unprocessable("MISSING_DOCUMENTS",
                    "Le dossier ne peut pas être validé sans toutes ses pièces obligatoires.",
                    missing.stream().map(kind -> new ErrorDetail("documents." + kind.name(), kind.getLabel())).toList());
        }
    }

    private static DossierAction actionFor(DossierStatus decision) {
        return switch (decision) {
            case APPROVED -> DossierAction.APPROVED;
            case REJECTED -> DossierAction.REJECTED;
            default -> DossierAction.CORRECTION_REQUESTED;
        };
    }
}
