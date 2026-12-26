package dz.estin.master.export;

import dz.estin.master.admin.AdminDossierFilter;
import dz.estin.master.admin.AdminDossierService;
import dz.estin.master.admin.DashboardService;
import dz.estin.master.admin.DashboardService.Dashboard;
import dz.estin.master.admin.StudentAdminService;
import dz.estin.master.admin.StudentAdminService.StudentEligibilityRow;
import dz.estin.master.admin.StudentEligibilityFilter;
import dz.estin.master.admin.StudentFilter;
import dz.estin.master.audit.AuditService;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.config.AppProperties;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.eligibility.EligibilityStatus;
import dz.estin.master.student.Student;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExportService {

    private static final int MAX_ROWS = 10_000;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final StudentAdminService studentAdminService;
    private final AdminDossierService adminDossierService;
    private final DashboardService dashboardService;
    private final ExcelRenderer excelRenderer;
    private final PdfRenderer pdfRenderer;
    private final AuditService audit;
    private final Clock clock;
    private final ZoneId zone;

    public ExportService(StudentAdminService studentAdminService, AdminDossierService adminDossierService,
                         DashboardService dashboardService, ExcelRenderer excelRenderer, PdfRenderer pdfRenderer,
                         AuditService audit, Clock clock, AppProperties properties) {
        this.studentAdminService = studentAdminService;
        this.adminDossierService = adminDossierService;
        this.dashboardService = dashboardService;
        this.excelRenderer = excelRenderer;
        this.pdfRenderer = pdfRenderer;
        this.audit = audit;
        this.clock = clock;
        this.zone = ZoneId.of(properties.zone());
    }

    @Transactional
    public ExportFile export(AuthenticatedUser actor, ExportRequest request) {
        StudentFilter studentFilter = new StudentFilter(request.query(), request.program(), request.specialty(),
                request.academicYear());
        TabularReport report = request.report() == ReportKind.DOSSIERS
                ? dossiersReport(request, studentFilter)
                : eligibilityReport(request, studentFilter);
        byte[] content = request.format() == ExportFormat.XLSX
                ? excelRenderer.render(report)
                : pdfRenderer.render(report);
        String filename = "estin-master-%s-%s.%s".formatted(
                request.report().name().toLowerCase(),
                LocalDateTime.now(clock).format(FILE_STAMP),
                request.format().extension());
        audit.record(actor, "EXPORT_GENERATED", "REPORT", request.report().name(),
                request.format().name() + ", " + report.rows().size() + " lignes");
        return new ExportFile(filename, request.format().contentType(), content);
    }

    private TabularReport eligibilityReport(ExportRequest request, StudentFilter studentFilter) {
        Boolean registered = request.registeredOnly() == null ? Boolean.TRUE : request.registeredOnly();
        StudentEligibilityFilter filter = new StudentEligibilityFilter(studentFilter, request.eligibility(),
                request.hasIncomplete(), registered);
        List<StudentEligibilityRow> rows = studentAdminService.exportRows(filter, MAX_ROWS);
        Dashboard dashboard = dashboardService.dashboard(studentFilter);
        Map<String, String> summary = baseSummary();
        summary.put("Étudiants inscrits", String.valueOf(dashboard.registeredStudents()));
        summary.put("Admissibles", String.valueOf(dashboard.eligibleStudents()));
        summary.put("En attente de validation", String.valueOf(dashboard.pendingReviewStudents()));
        summary.put("Seuil non atteint", String.valueOf(dashboard.notEligibleStudents()));
        summary.put("Dossiers à compléter", String.valueOf(dashboard.incompleteDossiers()));
        summary.put("Lignes exportées", String.valueOf(rows.size()));
        List<String> headers = List.of("Matricule", "Nom", "Prénom", "Email", "Formation", "Spécialité", "Année",
                "Certif. validées", "Stages validés", "Total validé", "En attente", "À compléter", "Restant",
                "Statut");
        List<List<Object>> values = new ArrayList<>();
        for (StudentEligibilityRow row : rows) {
            values.add(List.of(
                    row.matricule(), row.lastName(), row.firstName(), row.email(),
                    nullToEmpty(row.program()), nullToEmpty(row.specialty()), nullToEmpty(row.academicYear()),
                    row.validatedCertifications(), row.validatedInternships(), row.validatedTotal(),
                    row.pendingTotal(), row.incompleteDossiers(), row.remaining(), row.statusLabel()));
        }
        return new TabularReport("Admissibilité au Master, ESTIN", "Admissibilite", summary, headers, values);
    }

    private TabularReport dossiersReport(ExportRequest request, StudentFilter studentFilter) {
        AdminDossierFilter filter = new AdminDossierFilter(request.statuses(), request.type(), null, studentFilter,
                null, null, null, request.from(), request.to());
        List<Dossier> dossiers = adminDossierService.exportRows(filter, MAX_ROWS);
        Map<String, String> summary = baseSummary();
        if (request.from() != null || request.to() != null) {
            summary.put("Période de décision", nullToEmpty(request.from()) + " au " + nullToEmpty(request.to()));
        }
        summary.put("Lignes exportées", String.valueOf(dossiers.size()));
        List<String> headers = List.of("Type", "Intitulé", "Matricule", "Étudiant", "Formation", "Statut",
                "Dépôts", "Soumis le", "Décision le", "Motif");
        List<List<Object>> values = new ArrayList<>();
        for (Dossier dossier : dossiers) {
            Student student = dossier.getStudent();
            values.add(List.of(
                    dossier.getType().getLabel(), dossier.getTitle(), student.getMatricule(), student.getFullName(),
                    nullToEmpty(student.getProgram()), dossier.getStatus().getLabel(), dossier.getSubmissionCount(),
                    formatInstant(dossier.getSubmittedAt()), formatInstant(dossier.getLastDecisionAt()),
                    nullToEmpty(dossier.getLastDecisionReason())));
        }
        return new TabularReport("Dossiers de certifications et de stages, ESTIN", "Dossiers", summary, headers,
                values);
    }

    private Map<String, String> baseSummary() {
        Map<String, String> summary = new LinkedHashMap<>();
        summary.put("Généré le", LocalDateTime.now(clock).format(DATE_TIME));
        return summary;
    }

    private String formatInstant(Instant instant) {
        return instant == null ? "" : LocalDateTime.ofInstant(instant, zone).format(DATE_TIME);
    }

    private static String nullToEmpty(Object value) {
        return value == null ? "" : value.toString();
    }

    public enum ExportFormat {
        PDF("pdf", "application/pdf"),
        XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        private final String extension;
        private final String contentType;

        ExportFormat(String extension, String contentType) {
            this.extension = extension;
            this.contentType = contentType;
        }

        public String extension() {
            return extension;
        }

        public String contentType() {
            return contentType;
        }
    }

    public enum ReportKind {
        ELIGIBILITY,
        DOSSIERS
    }

    public record ExportRequest(
            @Schema(example = "XLSX") @NotNull ExportFormat format,
            @Schema(example = "ELIGIBILITY") @NotNull ReportKind report,
            String query,
            String program,
            String specialty,
            String academicYear,
            @Schema(example = "ELIGIBLE") EligibilityStatus eligibility,
            Boolean hasIncomplete,
            Boolean registeredOnly,
            List<DossierStatus> statuses,
            DossierType type,
            LocalDate from,
            LocalDate to) {
    }

    public record ExportFile(String filename, String contentType, byte[] content) {
    }
}
