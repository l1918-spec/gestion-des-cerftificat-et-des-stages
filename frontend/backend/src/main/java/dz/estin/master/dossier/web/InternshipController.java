package dz.estin.master.dossier.web;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.document.DocumentKind;
import dz.estin.master.document.DocumentService;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.DocumentResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.dto.DossierDtos.InternshipCreateRequest;
import dz.estin.master.dossier.dto.DossierDtos.InternshipUpdateRequest;
import dz.estin.master.dossier.service.DossierService;
import dz.estin.master.dossier.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/internships")
@Tag(name = "Stages")
public class InternshipController {

    private final DossierService dossierService;
    private final SubmissionService submissionService;
    private final DocumentService documentService;

    public InternshipController(DossierService dossierService, SubmissionService submissionService,
                                DocumentService documentService) {
        this.dossierService = dossierService;
        this.submissionService = submissionService;
        this.documentService = documentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un stage en brouillon")
    public ApiResponse<DossierResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
                                               @Valid @RequestBody InternshipCreateRequest request) {
        return ApiResponse.ok(dossierService.createInternship(user, request), "Brouillon enregistré.");
    }

    @GetMapping
    @Operation(summary = "Lister mes stages")
    public ApiResponse<List<DossierSummary>> list(@AuthenticationPrincipal AuthenticatedUser user,
                                                  @RequestParam(required = false) DossierStatus status,
                                                  @RequestParam(required = false) Integer page,
                                                  @RequestParam(required = false) Integer pageSize,
                                                  @RequestParam(required = false) String sort,
                                                  @RequestParam(required = false) String order) {
        return ApiResponse.page(dossierService.listMine(user, DossierType.INTERNSHIP, status, page, pageSize,
                sort, order));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un stage")
    public ApiResponse<DossierResponse> get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiResponse.ok(dossierService.getOwned(user, id, DossierType.INTERNSHIP));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Modifier un stage (brouillon ou à compléter)")
    public ApiResponse<DossierResponse> update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                               @Valid @RequestBody InternshipUpdateRequest request) {
        return ApiResponse.ok(dossierService.updateInternship(user, id, request), "Dossier mis à jour.");
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Soumettre un stage pour validation")
    public ApiResponse<DossierResponse> submit(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiResponse.ok(submissionService.submit(user, id, DossierType.INTERNSHIP),
                "Dossier soumis pour validation.");
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Déposer ou remplacer une pièce du stage (attestation, convention, rapport)")
    public ApiResponse<DocumentResponse> uploadDocument(@AuthenticationPrincipal AuthenticatedUser user,
                                                        @PathVariable UUID id,
                                                        @RequestParam DocumentKind kind,
                                                        @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(documentService.upload(user, id, DossierType.INTERNSHIP, kind, file),
                "Pièce déposée.");
    }
}
