package dz.estin.master.audit;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.UserAccount;
import dz.estin.master.common.api.PageParams;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;

@Service
public class AuditService {

    private static final Map<String, String> SORTABLE = Map.of("createdAt", "createdAt", "action", "action");

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuthenticatedUser actor, String action, String targetType, Object targetId, String details) {
        repository.save(new AuditLog(
                actor == null ? null : actor.id(),
                actor == null ? null : actor.email(),
                action, targetType, targetId == null ? null : targetId.toString(), details));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordForAccount(UserAccount actor, String action, String targetType, Object targetId, String details) {
        repository.save(new AuditLog(
                actor == null ? null : actor.getId(),
                actor == null ? null : actor.getEmail(),
                action, targetType, targetId == null ? null : targetId.toString(), details));
    }

    @Transactional(readOnly = true)
    public Page<AuditEntryResponse> search(String action, UUID actorId, String targetId, Instant from, Instant to,
                                           Integer page, Integer pageSize, String order) {
        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (action != null && !action.isBlank()) {
                predicates.add(cb.equal(root.get("action"), action.strip().toUpperCase()));
            }
            if (actorId != null) {
                predicates.add(cb.equal(root.get("actorId"), actorId));
            }
            if (targetId != null && !targetId.isBlank()) {
                predicates.add(cb.equal(root.get("targetId"), targetId.strip()));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.<Instant>get("createdAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return repository.findAll(spec, PageParams.of(page, pageSize, "createdAt", order, SORTABLE, "createdAt"))
                .map(AuditEntryResponse::from);
    }

    public record AuditEntryResponse(UUID id, UUID actorId, String actorEmail, String action, String targetType,
                                     String targetId, String details, Instant createdAt) {
        static AuditEntryResponse from(AuditLog log) {
            return new AuditEntryResponse(log.getId(), log.getActorId(), log.getActorEmail(), log.getAction(),
                    log.getTargetType(), log.getTargetId(), log.getDetails(), log.getCreatedAt());
        }
    }
}
