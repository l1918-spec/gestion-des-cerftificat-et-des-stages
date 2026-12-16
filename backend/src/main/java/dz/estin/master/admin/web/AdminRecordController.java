package dz.estin.master.admin.web;

import dz.estin.master.admin.AdminDossierFilter;
import dz.estin.master.admin.AdminDossierService;
import dz.estin.master.admin.AdminDossierService.AdminDossierDetail;
import dz.estin.master.admin.StudentFilter;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Authorities;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.AdminDossierRow;
import dz.estin.master.dossier.dto.DossierDtos.DecisionRequest;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.ReviseDecisionRequest;
import dz.estin.master.dossier.dto.DossierDtos.SuspectedDuplicate;
import dz.estin.master.dossier.service.ReviewService;
import dz.estin.master.history.HistoryService.DossierEventResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/records")
@PreAuthorize(Authorities.STAFF)
@Tag(name = "Administration : dossiers")
public class AdminRecordController {

    private final AdminDossierService adminDossierService;
    private final ReviewService reviewService;

    public AdminRecordController(AdminDossierService adminDossierService, ReviewService reviewService) {
        this.adminDossierService = adminDossierService;
        this.reviewService = reviewService;
    }

    @GetMapping
    @Operation(summary = "File d'examen et recherche des dossiers")
    public ApiResponse<List<AdminDossierRow>> search(
            @RequestParam(name = "status", required = false) List<DossierStatus> statuses,
            @RequestParam(required = false) DossierType type,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) String program,
            @RequestParam(required = false) String specialty,
            @RequestParam(name = "year", required = false) String academicYear,
            @RequestParam(required = false) Boolean suspectedDuplicate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate submittedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate submittedTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate decidedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate decidedTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order) {
        AdminDossierFilter filter = new AdminDossierFilter(statuses, type, studentId,
                new StudentFilter(query, program, specialty, academicYear), suspectedDuplicate,
                submittedFrom, submittedTo, decidedFrom, decidedTo);
        return ApiResponse.page(adminDossierService.search(filter, page, pageSize, sort, order));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Dossier complet : pièces, versions, historique, doublons suspects, admissibilité")
    public ApiResponse<AdminDossierDetail> detail(@PathVariable UUID id) {
        return ApiResponse.ok(adminDossierService.detail(id));
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Historique des décisions et des versions")
    public ApiResponse<List<DossierEventResponse>> history(@PathVariable UUID id) {
        return ApiResponse.ok(adminDossierService.history(id));
    }

    @GetMapping("/{id}/duplicates")
    @Operation(summary = "Doublons suspects d'un dossier")
    public ApiResponse<List<SuspectedDuplicate>> duplicates(@PathVariable UUID id) {
        return ApiResponse.ok(adminDossierService.duplicates(id));
    }

    @PostMapping("/{id}/start-review")
    @Operation(summary = "Prendre en charge un dossier soumis")
    public ApiResponse<DossierResponse> startReview(@AuthenticationPrincipal AuthenticatedUser user,
                                                    @PathVariable UUID id) {
        return ApiResponse.ok(reviewService.startReview(user, id), "Dossier pris en charge.");
    }

    @PostMapping("/{id}/decision")
    @Operation(summary = "Valider, refuser ou demander une correction (motif obligatoire sauf validation)")
    public ApiResponse<DossierResponse> decide(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                               @Valid @RequestBody DecisionRequest request) {
        return ApiResponse.ok(reviewService.decide(user, id, request.decision(), request.reason()),
                "Décision enregistrée.");
    }

    @PostMapping("/{id}/revise-decision")
    @PreAuthorize(Authorities.SUPER_ADMIN)
    @Operation(summary = "Modifier une décision déjà prise (administrateur habilité)")
    public ApiResponse<DossierResponse> revise(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                               @Valid @RequestBody ReviseDecisionRequest request) {
        return ApiResponse.ok(reviewService.reviseDecision(user, id, request.newStatus(), request.reason()),
                "Décision modifiée.");
    }

    @PostMapping("/{id}/cancel-approval")
    @PreAuthorize(Authorities.SUPER_ADMIN)
    @Operation(summary = "Annuler une validation avec motif (administrateur habilité)")
    public ApiResponse<DossierResponse> cancelApproval(@AuthenticationPrincipal AuthenticatedUser user,
                                                       @PathVariable UUID id,
                                                       @Valid @RequestBody ReviseDecisionRequest request) {
        return ApiResponse.ok(reviewService.cancelApproval(user, id, request.newStatus(), request.reason()),
                "Validation annulée.");
    }
}
