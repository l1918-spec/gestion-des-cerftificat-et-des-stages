package dz.estin.master.student;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.dossier.DossierMapper;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.dto.DossierDtos.QuotaResponse;
import dz.estin.master.dossier.service.QuotaService;
import dz.estin.master.eligibility.EligibilityResponse;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.notification.NotificationService;
import dz.estin.master.student.dto.StudentProfile;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentSpaceService {

    private final StudentRepository students;
    private final DossierRepository dossiers;
    private final EligibilityService eligibilityService;
    private final QuotaService quotaService;
    private final NotificationService notificationService;
    private final DossierMapper mapper;

    public StudentSpaceService(StudentRepository students, DossierRepository dossiers,
                               EligibilityService eligibilityService, QuotaService quotaService,
                               NotificationService notificationService, DossierMapper mapper) {
        this.students = students;
        this.dossiers = dossiers;
        this.eligibilityService = eligibilityService;
        this.quotaService = quotaService;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional
    public StudentDashboard dashboard(AuthenticatedUser user) {
        UUID studentId = user.requireStudentId();
        Student student = students.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Étudiant introuvable."));
        Map<DossierType, Map<DossierStatus, Long>> counts = new EnumMap<>(DossierType.class);
        for (DossierType type : DossierType.values()) {
            counts.put(type, new EnumMap<>(DossierStatus.class));
        }
        for (Object[] row : dossiers.countByTypeAndStatus(studentId)) {
            counts.get((DossierType) row[0]).put((DossierStatus) row[1], ((Number) row[2]).longValue());
        }
        List<DossierSummary> remarks = dossiers
                .findTop10ByStudent_IdAndLastDecisionReasonIsNotNullOrderByLastDecisionAtDesc(studentId).stream()
                .map(mapper::toSummary)
                .toList();
        return new StudentDashboard(
                StudentProfile.from(student),
                eligibilityService.forStudent(studentId),
                quotaService.quotas(studentId),
                counts,
                remarks,
                notificationService.unreadCount(user.id()));
    }

    @Transactional
    public EligibilityResponse eligibility(AuthenticatedUser user) {
        return eligibilityService.forStudent(user.requireStudentId());
    }

    @Transactional(readOnly = true)
    public List<QuotaResponse> quotas(AuthenticatedUser user) {
        return quotaService.quotas(user.requireStudentId());
    }

    public record StudentDashboard(
            StudentProfile profile,
            EligibilityResponse eligibility,
            List<QuotaResponse> quotas,
            Map<DossierType, Map<DossierStatus, Long>> dossierCounts,
            List<DossierSummary> remarks,
            long unreadNotifications) {
    }
}
