package dz.estin.master.dossier.web;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.DuplicateCheckRequest;
import dz.estin.master.dossier.dto.DossierDtos.DuplicateCheckResponse;
import dz.estin.master.dossier.service.DossierService;
import dz.estin.master.dossier.service.SubmissionService;
import dz.estin.master.history.HistoryService.DossierEventResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/records")
@Tag(name = "Dossiers")
public class RecordController {

    private static final String STUDENT_ONLY = "hasRole('STUDENT')";

    private final DossierService dossierService;
    private final SubmissionService submissionService;

    public RecordController(DossierService dossierService, SubmissionService submissionService) {
        this.dossierService = dossierService;
        this.submissionService = submissionService;
    }

    @GetMapping("/{id}")
    public ApiResponse<DossierResponse> get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiResponse.ok(dossierService.get(user, id));
    }

    @GetMapping("/{id}/history")
    public ApiResponse<List<DossierEventResponse>> history(@AuthenticationPrincipal AuthenticatedUser user,
                                                           @PathVariable UUID id) {
        return ApiResponse.ok(dossierService.history(user, id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(STUDENT_ONLY)
    public ApiResponse<Void> deleteDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        dossierService.deleteDraft(user, id);
        return ApiResponse.ok(null, "Brouillon supprimé.");
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize(STUDENT_ONLY)
    public ApiResponse<DossierResponse> withdraw(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiResponse.ok(submissionService.withdraw(user, id), "Dossier retiré et repassé en brouillon.");
    }

    @PostMapping("/check-duplicate")
    @PreAuthorize(STUDENT_ONLY)
    public ApiResponse<DuplicateCheckResponse> checkDuplicate(@AuthenticationPrincipal AuthenticatedUser user,
                                                              @Valid @RequestBody DuplicateCheckRequest request) {
        return ApiResponse.ok(dossierService.checkDuplicate(user, request));
    }
}
