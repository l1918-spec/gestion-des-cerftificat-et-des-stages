package dz.estin.master.auth.verification;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, UUID> {

    Optional<VerificationCode> findFirstByUser_IdAndPurposeOrderByCreatedAtDesc(UUID userId, VerificationPurpose purpose);

    Optional<VerificationCode> findFirstByUser_IdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            UUID userId, VerificationPurpose purpose);

    @Modifying(flushAutomatically = true)
    @Query("""
            update VerificationCode v set v.consumedAt = :now
            where v.user.id = :userId and v.purpose = :purpose and v.consumedAt is null
            """)
    int invalidateActive(@Param("userId") UUID userId, @Param("purpose") VerificationPurpose purpose,
                         @Param("now") Instant now);
}
