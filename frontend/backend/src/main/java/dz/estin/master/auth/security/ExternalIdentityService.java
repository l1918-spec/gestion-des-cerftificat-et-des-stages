package dz.estin.master.auth.security;

import dz.estin.master.audit.AuditService;
import dz.estin.master.auth.AccountStatus;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Role;
import dz.estin.master.auth.UserAccount;
import dz.estin.master.auth.UserAccountRepository;
import dz.estin.master.common.util.Text;
import dz.estin.master.config.AppProperties;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.student.Student;
import dz.estin.master.student.StudentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExternalIdentityService {

    private final UserAccountRepository users;
    private final StudentRepository students;
    private final PasswordEncoder passwordEncoder;
    private final EligibilityService eligibilityService;
    private final AuditService audit;
    private final AppProperties properties;
    private final Clock clock;

    public ExternalIdentityService(UserAccountRepository users, StudentRepository students,
                                   PasswordEncoder passwordEncoder, EligibilityService eligibilityService,
                                   AuditService audit, AppProperties properties, Clock clock) {
        this.users = users;
        this.students = students;
        this.passwordEncoder = passwordEncoder;
        this.eligibilityService = eligibilityService;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public AuthenticatedUser resolve(Jwt jwt) {
        AppProperties.External external = properties.security().external();
        String email = Text.normalizeEmail(jwt.getClaimAsString(external.emailClaim()));
        String domain = "@" + properties.auth().allowedEmailDomain().toLowerCase(Locale.ROOT);
        if (email == null || !email.endsWith(domain)) {
            throw new BadCredentialsException("Institutional email claim missing");
        }
        UserAccount account = users.findByEmailIgnoreCase(email).orElse(null);
        if (account == null) {
            account = provisionStudent(email, external);
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadCredentialsException("Account unavailable");
        }
        Student student = account.getStudent();
        return new AuthenticatedUser(account.getId(), account.getEmail(), account.getRole(),
                student == null ? null : student.getId());
    }

    private UserAccount provisionStudent(String email, AppProperties.External external) {
        if (!external.autoProvisionStudents()) {
            throw new BadCredentialsException("No local account");
        }
        Student student = students.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Unknown student"));
        if (users.existsByStudent_Id(student.getId())) {
            throw new BadCredentialsException("Student already linked to another account");
        }
        Instant now = clock.instant();
        UserAccount account = new UserAccount(email, passwordEncoder.encode(UUID.randomUUID().toString()),
                Role.STUDENT, AccountStatus.ACTIVE, student);
        account.activate(now);
        student.markRegistered(now);
        UserAccount saved = users.save(account);
        eligibilityService.recompute(student.getId());
        audit.recordForAccount(saved, "ACCOUNT_PROVISIONED_FROM_SIG", "USER", saved.getId(), null);
        return saved;
    }
}
