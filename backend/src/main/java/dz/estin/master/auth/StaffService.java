package dz.estin.master.auth;

import dz.estin.master.audit.AuditService;
import dz.estin.master.auth.dto.AuthDtos.StaffCreateRequest;
import dz.estin.master.auth.dto.AuthDtos.StaffResponse;
import dz.estin.master.common.api.PageParams;
import dz.estin.master.common.exception.ApiException;
import java.time.Clock;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffService {

    private static final EnumSet<Role> STAFF_ROLES = EnumSet.of(Role.REVIEWER, Role.ADMIN, Role.SUPER_ADMIN);
    private static final Map<String, String> SORTABLE = Map.of("createdAt", "createdAt", "email", "email", "role", "role");

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService audit;
    private final Clock clock;

    public StaffService(UserAccountRepository users, PasswordEncoder passwordEncoder, AuthService authService,
                        AuditService audit, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public StaffResponse create(AuthenticatedUser actor, StaffCreateRequest request) {
        if (!STAFF_ROLES.contains(request.role())) {
            throw ApiException.unprocessable("INVALID_ROLE", "Le rôle doit être REVIEWER, ADMIN ou SUPER_ADMIN.");
        }
        String email = authService.requireInstitutionalEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("ACCOUNT_EXISTS", "Un compte existe déjà pour cette adresse.");
        }
        UserAccount account = new UserAccount(email, passwordEncoder.encode(request.password()), request.role(),
                AccountStatus.ACTIVE, null);
        account.activate(clock.instant());
        UserAccount saved = users.save(account);
        audit.record(actor, "STAFF_CREATED", "USER", saved.getId(), request.role().name());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<StaffResponse> list(Integer page, Integer pageSize, String sort, String order) {
        return users.findByRoleIn(STAFF_ROLES, PageParams.of(page, pageSize, sort, order, SORTABLE, "createdAt"))
                .map(StaffService::toResponse);
    }

    @Transactional
    public StaffResponse changeStatus(AuthenticatedUser actor, UUID accountId, AccountStatus status) {
        if (actor.id().equals(accountId)) {
            throw ApiException.conflict("SELF_STATUS_CHANGE", "Vous ne pouvez pas modifier l'état de votre propre compte.");
        }
        if (status == AccountStatus.PENDING_VERIFICATION) {
            throw ApiException.unprocessable("INVALID_STATUS", "Le statut doit être ACTIVE ou DISABLED.");
        }
        UserAccount account = users.findById(accountId)
                .orElseThrow(() -> ApiException.notFound("Compte introuvable."));
        AccountStatus previous = account.getStatus();
        account.changeStatus(status);
        audit.record(actor, "ACCOUNT_STATUS_CHANGED", "USER", accountId, previous + " -> " + status);
        return toResponse(account);
    }

    static StaffResponse toResponse(UserAccount account) {
        return new StaffResponse(account.getId(), account.getEmail(), account.getRole(), account.getStatus(),
                account.getLastLoginAt(), account.getCreatedAt());
    }
}
