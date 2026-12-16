package dz.estin.master.dossier.web;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.document.DocumentKind;
import dz.estin.master.document.DocumentService;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.CertificationCreateRequest;
import dz.estin.master.dossier.dto.DossierDtos.CertificationUpdateRequest;
import dz.estin.master.dossier.dto.DossierDtos.DocumentResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.service.DossierService;
import dz.estin.master.dossier.service.SubmissionService;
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
@RequestMapping("/api/v1/certifications")
@Tag(name = "Certifications")
public class CertificationController {

    private final DossierService dossierService;
    private final SubmissionService submissionService;
    private final DocumentService documentService;

    public CertificationController(DossierService dossierService, SubmissionService submissionService,
                                   DocumentService documentService) {
        this.dossierService = dossierService;
        this.submissionService = submissionService;
        this.documentService = documentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DossierResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
                                               @Valid @RequestBody CertificationCreateRequest request) {
        return ApiResponse.ok(dossierService.createCertification(user, request), "Brouillon enregistré.");
    }

    @GetMapping
    public ApiResponse<List<DossierSummary>> list(@AuthenticationPrincipal AuthenticatedUser user,
                                                  @RequestParam(required = false) DossierStatus status,
                                                  @RequestParam(required = false) Integer page,
                                                  @RequestParam(required = false) Integer pageSize,
                                                  @RequestParam(required = false) String sort,
                                                  @RequestParam(required = false) String order) {
        return ApiResponse.page(dossierService.listMine(user, DossierType.CERTIFICATION, status, page, pageSize,
                sort, order));
    }

    @GetMapping("/{id}")
    public ApiResponse<DossierResponse> get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiResponse.ok(dossierService.getOwned(user, id, DossierType.CERTIFICATION));
    }

    @PatchMapping("/{id}")
    public ApiResponse<DossierResponse> update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                               @Valid @RequestBody CertificationUpdateRequest request) {
        return ApiResponse.ok(dossierService.updateCertification(user, id, request), "Dossier mis à jour.");
    }

    @PostMapping("/{id}/submit")
    public ApiResponse<DossierResponse> submit(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return ApiResponse.ok(submissionService.submit(user, id, DossierType.CERTIFICATION),
                "Dossier soumis pour validation.");
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DocumentResponse> uploadDocument(@AuthenticationPrincipal AuthenticatedUser user,
                                                        @PathVariable UUID id,
                                                        @RequestParam(required = false) DocumentKind kind,
                                                        @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(documentService.upload(user, id, DossierType.CERTIFICATION, kind, file),
                "Justificatif déposé.");
    }
}
