package dz.estin.master.eligibility;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface StudentEligibilityRepository
        extends JpaRepository<StudentEligibility, UUID>, JpaSpecificationExecutor<StudentEligibility> {

    @Override
    @EntityGraph(attributePaths = "student")
    Page<StudentEligibility> findAll(Specification<StudentEligibility> spec, Pageable pageable);

    @Query("select e.studentId from StudentEligibility e")
    List<UUID> findAllStudentIds();

    @Modifying
    @Query(value = """
            insert into student_eligibility (student_id, validated_certifications, validated_internships,
                validated_total, pending_certifications, pending_internships, pending_total,
                incomplete_dossiers, threshold, remaining, status, computed_at)
            select s.id, 0, 0, 0, 0, 0, 0, 0, st.threshold, st.threshold, 'NOT_ELIGIBLE', now()
            from students s cross join eligibility_settings st
            where st.id = 1
              and not exists (select 1 from student_eligibility e where e.student_id = s.id)
            """, nativeQuery = true)
    int insertMissingRows();
}
