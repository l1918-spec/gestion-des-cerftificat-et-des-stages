package dz.estin.master.eligibility;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.audit.AuditService;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.config.AppProperties;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.eligibility.EligibilityPolicy.EligibilityResult;
import dz.estin.master.student.StudentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EligibilityService {

    private static final Logger log = LoggerFactory.getLogger(EligibilityService.class);

    private final StudentEligibilityRepository eligibilities;
    private final EligibilitySettingsRepository settings;
    private final DossierRepository dossiers;
    private final StudentRepository students;
    private final AuditService audit;
    private final AppProperties properties;
    private final Clock clock;

    public EligibilityService(StudentEligibilityRepository eligibilities, EligibilitySettingsRepository settings,
                              DossierRepository dossiers, StudentRepository students, AuditService audit,
                              AppProperties properties, Clock clock) {
        this.eligibilities = eligibilities;
        this.settings = settings;
        this.dossiers = dossiers;
        this.students = students;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public StudentEligibility recompute(UUID studentId) {
        int vc = 0;
        int vi = 0;
        int pc = 0;
        int pi = 0;
        int incomplete = 0;
        for (Object[] row : dossiers.countByTypeAndStatus(studentId)) {
            DossierType type = (DossierType) row[0];
            DossierStatus status = (DossierStatus) row[1];
            int count = ((Number) row[2]).intValue();
            if (status == DossierStatus.APPROVED) {
                if (type == DossierType.CERTIFICATION) {
                    vc += count;
                } else {
                    vi += count;
                }
            } else if (status.isPending()) {
                if (type == DossierType.CERTIFICATION) {
                    pc += count;
                } else {
                    pi += count;
                }
            }
            if (status == DossierStatus.NEEDS_COMPLETION) {
                incomplete += count;
            }
        }
        EligibilityResult result = EligibilityPolicy.evaluate(vc, vi, pc, pi, currentThreshold());
        StudentEligibility eligibility = findOrCreate(studentId);
        eligibility.apply(result, incomplete, clock.instant());
        return eligibility;
    }

    @Transactional
    public int recomputeAll() {
        List<UUID> ids = eligibilities.findAllStudentIds();
        ids.forEach(this::recompute);
        return ids.size();
    }

    @Transactional
    public int ensureRowsForAllStudents() {
        return eligibilities.insertMissingRows();
    }

    @Transactional
    public EligibilityResponse forStudent(UUID studentId) {
        StudentEligibility eligibility = eligibilities.findById(studentId).orElseGet(() -> recompute(studentId));
        return EligibilityResponse.from(eligibility);
    }

    @Transactional(readOnly = true)
    public int currentThreshold() {
        return settings.findById(EligibilitySettings.SINGLETON_ID)
                .map(EligibilitySettings::getThreshold)
                .orElse(properties.eligibility().defaultThreshold());
    }

    @Transactional(readOnly = true)
    public SettingsResponse settings() {
        EligibilitySettings current = loadSettings();
        return new SettingsResponse(current.getThreshold(), properties.records().maxPerType(),
                current.getUpdatedBy(), current.getUpdatedAt());
    }

    @Transactional
    public SettingsResponse updateThreshold(AuthenticatedUser actor, int threshold) {
        int maxReachable = properties.records().maxPerType() * DossierType.values().length;
        if (threshold < 1 || threshold > maxReachable) {
            throw ApiException.unprocessable("INVALID_THRESHOLD",
                    "Le seuil doit être compris entre 1 et %d.".formatted(maxReachable));
        }
        EligibilitySettings current = loadSettings();
        int previous = current.getThreshold();
        Instant now = clock.instant();
        current.update(threshold, actor.id(), now);
        audit.record(actor, "ELIGIBILITY_THRESHOLD_UPDATED", "SETTINGS", "eligibility",
                "threshold %d -> %d".formatted(previous, threshold));
        int recomputed = recomputeAll();
        log.info("Eligibility threshold changed from {} to {}; {} students recomputed", previous, threshold, recomputed);
        return new SettingsResponse(threshold, properties.records().maxPerType(), actor.id(), now);
    }

    private EligibilitySettings loadSettings() {
        return settings.findById(EligibilitySettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("Eligibility settings row is missing"));
    }

    private StudentEligibility findOrCreate(UUID studentId) {
        return eligibilities.findById(studentId).orElseGet(() -> eligibilities.save(
                new StudentEligibility(students.getReferenceById(studentId), currentThreshold(), clock.instant())));
    }

    public record SettingsResponse(int threshold, int maxPerType, UUID updatedBy, Instant updatedAt) {
    }
}
