package dz.estin.master.admin;

import dz.estin.master.eligibility.EligibilityStatus;
import dz.estin.master.eligibility.StudentEligibility;
import dz.estin.master.student.Student;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public record StudentEligibilityFilter(
        StudentFilter student,
        EligibilityStatus status,
        Boolean hasIncomplete,
        Boolean registered) {

    public Specification<StudentEligibility> toSpecification() {
        return (root, query, cb) -> {
            Join<StudentEligibility, Student> studentJoin = root.join("student");
            List<Predicate> predicates = (student == null ? StudentFilter.empty() : student)
                    .predicates(cb, studentJoin);
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (Boolean.TRUE.equals(hasIncomplete)) {
                predicates.add(cb.greaterThan(root.<Integer>get("incompleteDossiers"), 0));
            } else if (Boolean.FALSE.equals(hasIncomplete)) {
                predicates.add(cb.equal(root.get("incompleteDossiers"), 0));
            }
            if (Boolean.TRUE.equals(registered)) {
                predicates.add(cb.isNotNull(studentJoin.get("registeredAt")));
            } else if (Boolean.FALSE.equals(registered)) {
                predicates.add(cb.isNull(studentJoin.get("registeredAt")));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
