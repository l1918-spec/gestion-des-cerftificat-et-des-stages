package dz.estin.master.admin;

import dz.estin.master.auth.AccountStatus;
import dz.estin.master.auth.Role;
import dz.estin.master.config.AppProperties;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.eligibility.EligibilityStatus;
import dz.estin.master.eligibility.StudentEligibility;
import dz.estin.master.history.DossierAction;
import dz.estin.master.history.DossierEventRepository;
import dz.estin.master.student.Student;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final EntityManager entityManager;
    private final DossierEventRepository events;
    private final ZoneId zone;

    public DashboardService(EntityManager entityManager, DossierEventRepository events, AppProperties properties) {
        this.entityManager = entityManager;
        this.events = events;
        this.zone = ZoneId.of(properties.zone());
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(StudentFilter filter) {
        StudentFilter effective = filter == null ? StudentFilter.empty() : filter;
        Map<DossierType, Map<DossierStatus, Long>> dossierCounts = dossierCounts(effective, null, null);
        Map<EligibilityStatus, Long> eligibility = eligibilityCounts(effective);
        return new Dashboard(
                countStudents(effective, false),
                countStudents(effective, true),
                countAccounts(),
                TypeStats.from(dossierCounts.get(DossierType.CERTIFICATION)),
                TypeStats.from(dossierCounts.get(DossierType.INTERNSHIP)),
                eligibility.getOrDefault(EligibilityStatus.ELIGIBLE, 0L),
                eligibility.getOrDefault(EligibilityStatus.NOT_ELIGIBLE, 0L),
                eligibility.getOrDefault(EligibilityStatus.PENDING_REVIEW, 0L),
                dossierCounts.values().stream()
                        .mapToLong(byStatus -> byStatus.getOrDefault(DossierStatus.NEEDS_COMPLETION, 0L))
                        .sum(),
                countStudentsWithIncomplete(effective));
    }

    @Transactional(readOnly = true)
    public SummaryReport summary(StudentFilter filter, LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now(zone) : to;
        LocalDate start = from == null ? end.minusMonths(1) : from;
        Instant startInstant = start.atStartOfDay(zone).toInstant();
        Instant endInstant = end.plusDays(1).atStartOfDay(zone).toInstant();
        Map<DossierAction, Long> actions = new EnumMap<>(DossierAction.class);
        for (Object[] row : events.countActionsBetween(startInstant, endInstant)) {
            actions.put((DossierAction) row[0], ((Number) row[1]).longValue());
        }
        Map<DossierType, Map<DossierStatus, Long>> decidedInPeriod = dossierCounts(
                filter == null ? StudentFilter.empty() : filter, startInstant, endInstant);
        Map<DossierType, Long> approvedInPeriod = new EnumMap<>(DossierType.class);
        for (DossierType type : DossierType.values()) {
            approvedInPeriod.put(type, decidedInPeriod.get(type).getOrDefault(DossierStatus.APPROVED, 0L));
        }
        return new SummaryReport(Instant.now(), start, end, dashboard(filter), actions, approvedInPeriod);
    }

    private Map<DossierType, Map<DossierStatus, Long>> dossierCounts(StudentFilter filter, Instant decidedFrom,
                                                                     Instant decidedTo) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = cb.createTupleQuery();
        Root<Dossier> dossier = query.from(Dossier.class);
        Join<Dossier, Student> student = dossier.join("student");
        List<Predicate> predicates = filter.predicates(cb, student);
        predicates.add(cb.notEqual(dossier.get("status"), DossierStatus.DRAFT));
        if (decidedFrom != null) {
            predicates.add(cb.greaterThanOrEqualTo(dossier.<Instant>get("lastDecisionAt"), decidedFrom));
        }
        if (decidedTo != null) {
            predicates.add(cb.lessThan(dossier.<Instant>get("lastDecisionAt"), decidedTo));
        }
        query.multiselect(dossier.get("type"), dossier.get("status"), cb.count(dossier))
                .where(predicates.toArray(Predicate[]::new))
                .groupBy(dossier.get("type"), dossier.get("status"));
        Map<DossierType, Map<DossierStatus, Long>> result = new EnumMap<>(DossierType.class);
        for (DossierType type : DossierType.values()) {
            result.put(type, new EnumMap<>(DossierStatus.class));
        }
        for (Tuple tuple : entityManager.createQuery(query).getResultList()) {
            result.get(tuple.get(0, DossierType.class)).put(tuple.get(1, DossierStatus.class), tuple.get(2, Long.class));
        }
        return result;
    }

    private Map<EligibilityStatus, Long> eligibilityCounts(StudentFilter filter) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = cb.createTupleQuery();
        Root<StudentEligibility> eligibility = query.from(StudentEligibility.class);
        Join<StudentEligibility, Student> student = eligibility.join("student");
        List<Predicate> predicates = filter.predicates(cb, student);
        predicates.add(cb.isNotNull(student.get("registeredAt")));
        query.multiselect(eligibility.get("status"), cb.count(eligibility))
                .where(predicates.toArray(Predicate[]::new))
                .groupBy(eligibility.get("status"));
        Map<EligibilityStatus, Long> result = new EnumMap<>(EligibilityStatus.class);
        for (Tuple tuple : entityManager.createQuery(query).getResultList()) {
            result.put(tuple.get(0, EligibilityStatus.class), tuple.get(1, Long.class));
        }
        return result;
    }

    private long countStudents(StudentFilter filter, boolean registeredOnly) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<Student> student = query.from(Student.class);
        List<Predicate> predicates = filter.predicates(cb, student);
        if (registeredOnly) {
            predicates.add(cb.isNotNull(student.get("registeredAt")));
        }
        query.select(cb.count(student)).where(predicates.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getSingleResult();
    }

    private long countStudentsWithIncomplete(StudentFilter filter) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<StudentEligibility> eligibility = query.from(StudentEligibility.class);
        Join<StudentEligibility, Student> student = eligibility.join("student");
        List<Predicate> predicates = filter.predicates(cb, student);
        predicates.add(cb.greaterThan(eligibility.<Integer>get("incompleteDossiers"), 0));
        query.select(cb.count(eligibility)).where(predicates.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getSingleResult();
    }

    private long countAccounts() {
        return entityManager.createQuery(
                        "select count(a) from UserAccount a where a.role = :role and a.status = :status", Long.class)
                .setParameter("role", Role.STUDENT)
                .setParameter("status", AccountStatus.ACTIVE)
                .getSingleResult();
    }

    public record TypeStats(long declared, long approved, long rejected, long pending, long needsCompletion) {

        static TypeStats from(Map<DossierStatus, Long> counts) {
            long approved = counts.getOrDefault(DossierStatus.APPROVED, 0L);
            long rejected = counts.getOrDefault(DossierStatus.REJECTED, 0L);
            long pending = counts.getOrDefault(DossierStatus.SUBMITTED, 0L)
                    + counts.getOrDefault(DossierStatus.IN_REVIEW, 0L);
            long needsCompletion = counts.getOrDefault(DossierStatus.NEEDS_COMPLETION, 0L);
            return new TypeStats(approved + rejected + pending + needsCompletion, approved, rejected, pending,
                    needsCompletion);
        }
    }

    public record Dashboard(
            long totalStudents,
            long registeredStudents,
            long activeStudentAccounts,
            TypeStats certifications,
            TypeStats internships,
            long eligibleStudents,
            long notEligibleStudents,
            long pendingReviewStudents,
            long incompleteDossiers,
            long studentsWithIncompleteDossiers) {
    }

    public record SummaryReport(
            Instant generatedAt,
            LocalDate from,
            LocalDate to,
            Dashboard dashboard,
            Map<DossierAction, Long> actionsInPeriod,
            Map<DossierType, Long> approvedInPeriod) {
    }
}
