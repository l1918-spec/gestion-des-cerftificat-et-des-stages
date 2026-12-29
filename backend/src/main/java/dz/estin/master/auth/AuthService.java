package dz.estin.master.auth;

import dz.estin.master.audit.AuditService;
import dz.estin.master.auth.dto.AuthDtos.AuthUserResponse;
import dz.estin.master.auth.dto.AuthDtos.ChangePasswordRequest;
import dz.estin.master.auth.dto.AuthDtos.CodeSentResponse;
import dz.estin.master.auth.dto.AuthDtos.LoginRequest;
import dz.estin.master.auth.dto.AuthDtos.RegisterRequest;
import dz.estin.master.auth.dto.AuthDtos.ResetPasswordRequest;
import dz.estin.master.auth.dto.AuthDtos.TokenResponse;
import dz.estin.master.auth.dto.AuthDtos.VerifyCodeRequest;
import dz.estin.master.auth.security.JwtService;
import dz.estin.master.auth.verification.VerificationCodeService;
import dz.estin.master.auth.verification.VerificationPurpose;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.common.util.Text;
import dz.estin.master.config.AppProperties;
import dz.estin.master.eligibility.EligibilityService;
import dz.estin.master.student.Student;
import dz.estin.master.student.StudentRepository;
import dz.estin.master.student.dto.StudentProfile;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final StudentRepository students;
    private final VerificationCodeService codes;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EligibilityService eligibilityService;
    private final AuditService audit;
    private final AppProperties properties;
    private final Clock clock;

    public AuthService(UserAccountRepository users, StudentRepository students, VerificationCodeService codes,
                       PasswordEncoder passwordEncoder, JwtService jwtService, EligibilityService eligibilityService,
                       AuditService audit, AppProperties properties, Clock clock) {
        this.users = users;
        this.students = students;
        this.codes = codes;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.eligibilityService = eligibilityService;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public CodeSentResponse register(RegisterRequest request) {
        String email = requireInstitutionalEmail(request.email());
        Student student = students.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.unprocessable("STUDENT_NOT_FOUND",
                        "Aucun dossier étudiant de l'ESTIN ne correspond à cette adresse institutionnelle."));
        Optional<UserAccount> existing = users.findByEmailIgnoreCase(email);
        UserAccount account;
        if (existing.isPresent()) {
            account = existing.get();
            if (account.getStatus() != AccountStatus.PENDING_VERIFICATION) {
                throw ApiException.conflict("ACCOUNT_EXISTS", "Un compte existe déjà pour cette adresse.");
            }
            account.changePassword(passwordEncoder.encode(request.password()));
        } else {
            if (users.existsByStudent_Id(student.getId())) {
                throw ApiException.conflict("ACCOUNT_EXISTS", "Un compte est déjà associé à ce dossier étudiant.");
            }
            account = users.save(new UserAccount(email, passwordEncoder.encode(request.password()), Role.STUDENT,
                    AccountStatus.PENDING_VERIFICATION, student));
            audit.recordForAccount(account, "ACCOUNT_REGISTERED", "USER", account.getId(), null);
        }
        codes.issue(account, VerificationPurpose.ACCOUNT_ACTIVATION);
        return new CodeSentResponse(email, properties.auth().verificationCodeTtlMinutes());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse verify(VerifyCodeRequest request) {
        UserAccount account = users.findByEmailIgnoreCase(Text.normalizeEmail(request.email()))
                .filter(candidate -> candidate.getStatus() == AccountStatus.PENDING_VERIFICATION)
                .orElseThrow(() -> ApiException.unprocessable("INVALID_CODE", "Code invalide ou expiré."));
        codes.verify(account, VerificationPurpose.ACCOUNT_ACTIVATION, request.code());
        Instant now = clock.instant();
        account.activate(now);
        account.registerSuccessfulLogin(now);
        Student student = account.getStudent();
        if (student != null) {
            student.markRegistered(now);
            eligibilityService.recompute(student.getId());
        }
        audit.recordForAccount(account, "ACCOUNT_VERIFIED", "USER", account.getId(), null);
        return token(account);
    }

    @Transactional
    public void resendActivationCode(String rawEmail) {
        users.findByEmailIgnoreCase(Text.normalizeEmail(rawEmail))
                .filter(account -> account.getStatus() == AccountStatus.PENDING_VERIFICATION)
                .ifPresent(account -> codes.issue(account, VerificationPurpose.ACCOUNT_ACTIVATION));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse login(LoginRequest request) {
        Instant now = clock.instant();
        UserAccount account = users.findByEmailIgnoreCase(Text.normalizeEmail(request.email()))
                .orElseThrow(AuthService::invalidCredentials);
        if (account.isLocked(now)) {
            audit.recordForAccount(account, "LOGIN_BLOCKED_ACCOUNT_LOCKED", "USER", account.getId(), null);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_LOCKED",
                    "Compte temporairement verrouillé après plusieurs échecs. Réessayez plus tard.");
        }
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            account.registerFailedLogin(properties.auth().maxFailedLogins(),
                    Duration.ofMinutes(properties.auth().lockMinutes()), now);
            audit.recordForAccount(account, "LOGIN_FAILED", "USER", account.getId(), null);
            throw invalidCredentials();
        }
        if (account.getStatus() == AccountStatus.PENDING_VERIFICATION) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_VERIFIED",
                    "Confirmez d'abord votre adresse avec le code reçu par courriel.");
        }
        if (account.getStatus() == AccountStatus.DISABLED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Ce compte est désactivé.");
        }
        account.registerSuccessfulLogin(now);
        return token(account);
    }

    @Transactional
    public void forgotPassword(String rawEmail) {
        users.findByEmailIgnoreCase(Text.normalizeEmail(rawEmail))
                .filter(account -> account.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(account -> codes.issue(account, VerificationPurpose.PASSWORD_RESET));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(ResetPasswordRequest request) {
        UserAccount account = users.findByEmailIgnoreCase(Text.normalizeEmail(request.email()))
                .filter(candidate -> candidate.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> ApiException.unprocessable("INVALID_CODE", "Code invalide ou expiré."));
        codes.verify(account, VerificationPurpose.PASSWORD_RESET, request.code());
        account.changePassword(passwordEncoder.encode(request.newPassword()));
        audit.recordForAccount(account, "PASSWORD_RESET", "USER", account.getId(), null);
    }

    @Transactional
    public void changePassword(AuthenticatedUser user, ChangePasswordRequest request) {
        UserAccount account = users.findById(user.id()).orElseThrow(AuthService::invalidCredentials);
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw ApiException.unprocessable("INVALID_PASSWORD", "Le mot de passe actuel est incorrect.");
        }
        account.changePassword(passwordEncoder.encode(request.newPassword()));
        audit.record(user, "PASSWORD_CHANGED", "USER", account.getId(), null);
    }

    @Transactional(readOnly = true)
    public AuthUserResponse me(AuthenticatedUser user) {
        UserAccount account = users.findByIdWithStudent(user.id()).orElseThrow(AuthService::invalidCredentials);
        return toResponse(account);
    }

    public String requireInstitutionalEmail(String rawEmail) {
        String email = Text.normalizeEmail(rawEmail);
        String domain = "@" + properties.auth().allowedEmailDomain().toLowerCase();
        if (email == null || !email.endsWith(domain) || email.length() <= domain.length()) {
            throw ApiException.unprocessable("INSTITUTIONAL_EMAIL_REQUIRED",
                    "Seules les adresses institutionnelles %s sont acceptées.".formatted(domain));
        }
        return email;
    }

    private TokenResponse token(UserAccount account) {
        JwtService.IssuedToken issued = jwtService.issue(account);
        return new TokenResponse(issued.value(), "Bearer", issued.expiresInSeconds(), toResponse(account));
    }

    private static AuthUserResponse toResponse(UserAccount account) {
        Student student = account.getStudent();
        return new AuthUserResponse(account.getId(), account.getEmail(), account.getRole(), account.getStatus(),
                account.getLastLoginAt(), student == null ? null : StudentProfile.from(student));
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Adresse ou mot de passe incorrect.");
    }
}
