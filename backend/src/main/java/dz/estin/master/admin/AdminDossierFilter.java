package dz.estin.master.admin;

import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.student.Student;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public record AdminDossierFilter(
        List<DossierStatus> statuses,
        DossierType type,
        UUID studentId,
        StudentFilter student,
        Boolean suspectedDuplicate,
        LocalDate submittedFrom,
        LocalDate submittedTo,
        LocalDate decidedFrom,
        LocalDate decidedTo) {

    public Specification<Dossier> toSpecification(ZoneId zone) {
        return (root, query, cb) -> {
            Join<Dossier, Student> studentJoin = root.join("student");
            List<Predicate> predicates = (student == null ? StudentFilter.empty() : student)
                    .predicates(cb, studentJoin);
            predicates.add(cb.notEqual(root.get("status"), DossierStatus.DRAFT));
            if (statuses != null && !statuses.isEmpty()) {
                predicates.add(root.get("status").in(statuses));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (studentId != null) {
                predicates.add(cb.equal(studentJoin.get("id"), studentId));
            }
            if (suspectedDuplicate != null) {
                predicates.add(cb.equal(root.get("suspectedDuplicate"), suspectedDuplicate));
            }
            if (submittedFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("submittedAt"), startOf(submittedFrom, zone)));
            }
            if (submittedTo != null) {
                predicates.add(cb.lessThan(root.<Instant>get("submittedAt"), startOf(submittedTo.plusDays(1), zone)));
            }
            if (decidedFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("lastDecisionAt"), startOf(decidedFrom, zone)));
            }
            if (decidedTo != null) {
                predicates.add(cb.lessThan(root.<Instant>get("lastDecisionAt"), startOf(decidedTo.plusDays(1), zone)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Instant startOf(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }
}
