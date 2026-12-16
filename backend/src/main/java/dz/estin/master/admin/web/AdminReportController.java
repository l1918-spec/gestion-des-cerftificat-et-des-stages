package dz.estin.master.admin.web;

import dz.estin.master.admin.DashboardService;
import dz.estin.master.admin.DashboardService.Dashboard;
import dz.estin.master.admin.DashboardService.SummaryReport;
import dz.estin.master.admin.StudentFilter;
import dz.estin.master.audit.AuditService;
import dz.estin.master.audit.AuditService.AuditEntryResponse;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Authorities;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.export.ExportService;
import dz.estin.master.export.ExportService.ExportFile;
import dz.estin.master.export.ExportService.ExportRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administration : tableau de bord, rapports et traçabilité")
public class AdminReportController {

    private final DashboardService dashboardService;
    private final ExportService exportService;
    private final AuditService auditService;

    public AdminReportController(DashboardService dashboardService, ExportService exportService,
                                 AuditService auditService) {
        this.dashboardService = dashboardService;
        this.exportService = exportService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize(Authorities.STAFF)
    @Operation(summary = "Statistiques globales de la plateforme")
    public ApiResponse<Dashboard> dashboard(@RequestParam(required = false) String program,
                                            @RequestParam(required = false) String specialty,
                                            @RequestParam(name = "year", required = false) String academicYear) {
        return ApiResponse.ok(dashboardService.dashboard(new StudentFilter(null, program, specialty, academicYear)));
    }

    @GetMapping("/reports/summary")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Rapport de synthèse sur une période")
    public ApiResponse<SummaryReport> summary(
            @RequestParam(required = false) String program,
            @RequestParam(required = false) String specialty,
            @RequestParam(name = "year", required = false) String academicYear,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.ok(dashboardService.summary(new StudentFilter(null, program, specialty, academicYear),
                from, to));
    }

    @PostMapping("/exports")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Exporter en PDF ou Excel (admissibilité ou dossiers)")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal AuthenticatedUser user,
                                         @Valid @RequestBody ExportRequest request) {
        ExportFile file = exportService.export(user, request);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.filename()).build().toString())
                .body(file.content());
    }

    @GetMapping("/audit")
    @PreAuthorize(Authorities.SUPER_ADMIN)
    @Operation(summary = "Journal d'audit")
    public ApiResponse<List<AuditEntryResponse>> audit(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) String targetId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String order) {
        return ApiResponse.page(auditService.search(action, actorId, targetId, from, to, page, pageSize, order));
    }
}
