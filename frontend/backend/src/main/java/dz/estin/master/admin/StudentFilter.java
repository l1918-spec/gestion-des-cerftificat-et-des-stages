package dz.estin.master.admin;

import dz.estin.master.common.util.Text;
import dz.estin.master.student.Student;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record StudentFilter(String query, String program, String specialty, String academicYear) {

    public static StudentFilter empty() {
        return new StudentFilter(null, null, null, null);
    }

    public List<Predicate> predicates(CriteriaBuilder cb, Path<Student> student) {
        List<Predicate> predicates = new ArrayList<>();
        if (!Text.isBlank(query)) {
            String pattern = Text.likePattern(query);
            predicates.add(cb.or(
                    cb.like(cb.lower(student.get("firstName")), pattern),
                    cb.like(cb.lower(student.get("lastName")), pattern),
                    cb.like(cb.lower(student.get("matricule")), pattern),
                    cb.like(cb.lower(student.get("email")), pattern)));
        }
        addEquals(predicates, cb, student.get("program"), program);
        addEquals(predicates, cb, student.get("specialty"), specialty);
        addEquals(predicates, cb, student.get("academicYear"), academicYear);
        return predicates;
    }

    private static void addEquals(List<Predicate> predicates, CriteriaBuilder cb, Path<String> path, String value) {
        if (!Text.isBlank(value)) {
            predicates.add(cb.equal(cb.lower(path), value.strip().toLowerCase(Locale.ROOT)));
        }
    }
}
