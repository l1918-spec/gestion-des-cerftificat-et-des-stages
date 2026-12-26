package dz.estin.master.admin;

import dz.estin.master.audit.AuditService;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.UserAccountRepository;
import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.api.PageParams;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.common.util.Text;
import dz.estin.master.config.AppProperties;
import dz.estin.master.dossier.DossierMapper;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.dto.DossierDtos.QuotaResponse;
import dz.estin.master.dossier.service.QuotaService;
import dz.estin.master.eligibility.EligibilityResponse;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.eligibility.EligibilityStatus;
import dz.estin.master.eligibility.StudentEligibility;
import dz.estin.master.eligibility.StudentEligibilityRepository;
import dz.estin.master.student.Student;
import dz.estin.master.student.StudentRepository;
import dz.estin.master.student.dto.StudentProfile;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StudentAdminService {

    public static final Map<String, String> SORTABLE = Map.of(
            "lastName", "student.lastName",
            "matricule", "student.matricule",
            "program", "student.program",
            "validatedTotal", "validatedTotal",
            "pendingTotal", "pendingTotal",
            "status", "status",
            "computedAt", "computedAt");

    private static final List<String> CSV_COLUMNS =
            List.of("matricule", "first_name", "last_name", "email", "program", "specialty", "academic_year");
    private static final int MAX_IMPORT_LINES = 20_000;

    private final StudentRepository students;
    private final StudentEligibilityRepository eligibilities;
    private final DossierRepository dossiers;
    private final UserAccountRepository users;
    private final EligibilityService eligibilityService;
    private final QuotaService quotaService;
    private final DossierMapper mapper;
    private final AuditService audit;
    private final AppProperties properties;

    public StudentAdminService(StudentRepository students, StudentEligibilityRepository eligibilities,
                               DossierRepository dossiers, UserAccountRepository users,
                               EligibilityService eligibilityService, QuotaService quotaService,
                               DossierMapper mapper, AuditService audit, AppProperties properties) {
        this.students = students;
        this.eligibilities = eligibilities;
        this.dossiers = dossiers;
        this.users = users;
        this.eligibilityService = eligibilityService;
        this.quotaService = quotaService;
        this.mapper = mapper;
        this.audit = audit;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public Page<StudentEligibilityRow> search(StudentEligibilityFilter filter, Integer page, Integer pageSize,
                                              String sort, String order) {
        String effectiveOrder = sort == null && order == null ? "asc" : order;
        return eligibilities.findAll(filter.toSpecification(),
                        PageParams.of(page, pageSize, sort, effectiveOrder, SORTABLE, "lastName"))
                .map(StudentEligibilityRow::from);
    }

    @Transactional(readOnly = true)
    public List<StudentEligibilityRow> exportRows(StudentEligibilityFilter filter, int limit) {
        return eligibilities.findAll(filter.toSpecification(),
                        PageRequest.of(0, limit, Sort.by(Sort.Direction.ASC, "student.lastName")))
                .map(StudentEligibilityRow::from)
                .getContent();
    }

    @Transactional
    public StudentDetail detail(UUID studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Étudiant introuvable."));
        List<DossierSummary> studentDossiers = dossiers
                .findByStudent_IdAndStatusNotOrderByUpdatedAtDesc(studentId, DossierStatus.DRAFT).stream()
                .map(mapper::toSummary)
                .toList();
        return new StudentDetail(
                StudentProfile.from(student),
                users.existsByStudent_Id(studentId),
                eligibilityService.forStudent(studentId),
                quotaService.quotas(studentId),
                studentDossiers);
    }

    @Transactional
    public EligibilityResponse eligibility(UUID studentId) {
        if (!students.existsById(studentId)) {
            throw ApiException.notFound("Étudiant introuvable.");
        }
        return eligibilityService.forStudent(studentId);
    }

    @Transactional
    public ImportResult importCsv(AuthenticatedUser actor, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.unprocessable("EMPTY_FILE", "Le fichier est vide.");
        }
        String domain = "@" + properties.auth().allowedEmailDomain().toLowerCase(Locale.ROOT);
        int created = 0;
        int updated = 0;
        List<ErrorDetail> errors = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(),
                StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) {
                throw ApiException.unprocessable("EMPTY_FILE", "Le fichier est vide.");
            }
            char separator = header.contains(";") ? ';' : ',';
            List<String> columns = CsvLine.parse(stripBom(header), separator).stream()
                    .map(column -> column.strip().toLowerCase(Locale.ROOT))
                    .toList();
            if (!columns.containsAll(CSV_COLUMNS)) {
                throw ApiException.unprocessable("INVALID_CSV_HEADER", "Colonnes attendues : " + CSV_COLUMNS);
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber > MAX_IMPORT_LINES) {
                    errors.add(new ErrorDetail("line " + lineNumber, "Limite de lignes atteinte, import arrêté."));
                    break;
                }
                if (line.isBlank()) {
                    continue;
                }
                List<String> values = CsvLine.parse(line, separator);
                String matricule = value(values, columns, "matricule");
                String firstName = value(values, columns, "first_name");
                String lastName = value(values, columns, "last_name");
                String email = Text.normalizeEmail(value(values, columns, "email"));
                if (matricule == null || firstName == null || lastName == null || email == null) {
                    errors.add(new ErrorDetail("line " + lineNumber, "Matricule, nom, prénom et email sont obligatoires."));
                    continue;
                }
                if (!email.endsWith(domain)) {
                    errors.add(new ErrorDetail("line " + lineNumber, "Adresse non institutionnelle : " + email));
                    continue;
                }
                String program = value(values, columns, "program");
                String specialty = value(values, columns, "specialty");
                String academicYear = value(values, columns, "academic_year");
                Student existing = students.findByMatricule(matricule).orElse(null);
                Student sameEmail = students.findByEmailIgnoreCase(email).orElse(null);
                if (sameEmail != null && (existing == null || !sameEmail.getId().equals(existing.getId()))) {
                    errors.add(new ErrorDetail("line " + lineNumber, "Adresse déjà utilisée par un autre matricule."));
                    continue;
                }
                if (existing == null) {
                    students.saveAndFlush(new Student(matricule, firstName, lastName, email, program, specialty,
                            academicYear));
                    created++;
                } else {
                    existing.updateProfile(firstName, lastName, email, program, specialty, academicYear);
                    students.flush();
                    updated++;
                }
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        eligibilityService.ensureRowsForAllStudents();
        audit.record(actor, "STUDENTS_IMPORTED", "STUDENT", null,
                "created=%d updated=%d errors=%d".formatted(created, updated, errors.size()));
        return new ImportResult(created, updated, errors);
    }

    private static String value(List<String> values, List<String> columns, String column) {
        int index = columns.indexOf(column);
        return index >= 0 && index < values.size() ? Text.clean(values.get(index)) : null;
    }

    private static String stripBom(String header) {
        return header.startsWith("﻿") ? header.substring(1) : header;
    }

    public record StudentEligibilityRow(
            UUID studentId,
            String matricule,
            String firstName,
            String lastName,
            String email,
            String program,
            String specialty,
            String academicYear,
            boolean registered,
            int validatedCertifications,
            int validatedInternships,
            int validatedTotal,
            int pendingTotal,
            int incompleteDossiers,
            int threshold,
            int remaining,
            EligibilityStatus status,
            String statusLabel,
            Instant computedAt) {

        static StudentEligibilityRow from(StudentEligibility eligibility) {
            Student student = eligibility.getStudent();
            return new StudentEligibilityRow(student.getId(), student.getMatricule(), student.getFirstName(),
                    student.getLastName(), student.getEmail(), student.getProgram(), student.getSpecialty(),
                    student.getAcademicYear(), student.getRegisteredAt() != null,
                    eligibility.getValidatedCertifications(), eligibility.getValidatedInternships(),
                    eligibility.getValidatedTotal(), eligibility.getPendingTotal(),
                    eligibility.getIncompleteDossiers(), eligibility.getThreshold(), eligibility.getRemaining(),
                    eligibility.getStatus(), eligibility.getStatus().getLabel(), eligibility.getComputedAt());
        }
    }

    public record StudentDetail(
            StudentProfile profile,
            boolean hasAccount,
            EligibilityResponse eligibility,
            List<QuotaResponse> quotas,
            List<DossierSummary> dossiers) {
    }

    public record ImportResult(int created, int updated, List<ErrorDetail> errors) {
    }
}
