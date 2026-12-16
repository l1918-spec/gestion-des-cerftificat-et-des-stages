package dz.estin.master.auth;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStudent_Id(UUID studentId);

    Optional<UserAccount> findByStudent_Id(UUID studentId);

    long countByRoleAndStatus(Role role, AccountStatus status);

    Page<UserAccount> findByRoleIn(Collection<Role> roles, Pageable pageable);

    @Query("select a from UserAccount a left join fetch a.student where a.id = :id")
    Optional<UserAccount> findByIdWithStudent(@Param("id") UUID id);
}
