package dz.estin.master.admin.web;

import dz.estin.master.admin.StudentAdminService;
import dz.estin.master.admin.StudentAdminService.ImportResult;
import dz.estin.master.admin.StudentAdminService.StudentDetail;
import dz.estin.master.admin.StudentAdminService.StudentEligibilityRow;
import dz.estin.master.admin.StudentEligibilityFilter;
import dz.estin.master.admin.StudentFilter;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Authorities;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.eligibility.EligibilityResponse;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.eligibility.EligibilityService.SettingsResponse;
import dz.estin.master.eligibility.EligibilityStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administration : étudiants et admissibilité")
public class AdminStudentController {

    private final StudentAdminService studentAdminService;
    private final EligibilityService eligibilityService;

    public AdminStudentController(StudentAdminService studentAdminService, EligibilityService eligibilityService) {
        this.studentAdminService = studentAdminService;
        this.eligibilityService = eligibilityService;
    }

    @GetMapping({"/students", "/eligibility"})
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Liste des étudiants avec leur admissibilité, filtrable")
    public ApiResponse<List<StudentEligibilityRow>> students(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) String program,
            @RequestParam(required = false) String specialty,
            @RequestParam(name = "year", required = false) String academicYear,
            @RequestParam(name = "eligibility", required = false) EligibilityStatus status,
            @RequestParam(required = false) Boolean hasIncomplete,
            @RequestParam(required = false) Boolean registered,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order) {
        StudentEligibilityFilter filter = new StudentEligibilityFilter(
                new StudentFilter(query, program, specialty, academicYear), status, hasIncomplete, registered);
        return ApiResponse.page(studentAdminService.search(filter, page, pageSize, sort, order));
    }

    @GetMapping("/students/{id}")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Fiche étudiant : profil, admissibilité, quotas, dossiers")
    public ApiResponse<StudentDetail> student(@PathVariable UUID id) {
        return ApiResponse.ok(studentAdminService.detail(id));
    }

    @GetMapping("/students/{id}/eligibility")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Admissibilité d'un étudiant")
    public ApiResponse<EligibilityResponse> studentEligibility(@PathVariable UUID id) {
        return ApiResponse.ok(studentAdminService.eligibility(id));
    }

    @PostMapping(value = "/students/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(Authorities.SUPER_ADMIN)
    @Operation(summary = "Importer ou mettre à jour la base étudiante (CSV)")
    public ApiResponse<ImportResult> importStudents(@AuthenticationPrincipal AuthenticatedUser user,
                                                    @RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(studentAdminService.importCsv(user, file), "Import terminé.");
    }

    @GetMapping("/settings/eligibility")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Paramètres d'admissibilité")
    public ApiResponse<SettingsResponse> settings() {
        return ApiResponse.ok(eligibilityService.settings());
    }

    @PutMapping("/settings/eligibility")
    @PreAuthorize(Authorities.SUPER_ADMIN)
    @Operation(summary = "Modifier le seuil d'admissibilité et recalculer tous les étudiants")
    public ApiResponse<SettingsResponse> updateSettings(@AuthenticationPrincipal AuthenticatedUser user,
                                                        @Valid @RequestBody ThresholdRequest request) {
        return ApiResponse.ok(eligibilityService.updateThreshold(user, request.threshold()),
                "Seuil mis à jour et admissibilités recalculées.");
    }

    public record ThresholdRequest(@NotNull Integer threshold) {
    }
}
