package dz.estin.master.auth.verification;

import dz.estin.master.auth.UserAccount;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.config.AppProperties;
import dz.estin.master.notification.MailService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationCodeService {

    private final SecureRandom random = new SecureRandom();
    private final VerificationCodeRepository codes;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final AppProperties properties;
    private final Clock clock;

    public VerificationCodeService(VerificationCodeRepository codes, PasswordEncoder passwordEncoder,
                                   MailService mailService, AppProperties properties, Clock clock) {
        this.codes = codes;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public void issue(UserAccount user, VerificationPurpose purpose) {
        Instant now = clock.instant();
        Duration cooldown = Duration.ofSeconds(properties.auth().resendCooldownSeconds());
        codes.findFirstByUser_IdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose)
                .filter(last -> last.getCreatedAt().plus(cooldown).isAfter(now))
                .ifPresent(last -> {
                    throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "CODE_RECENTLY_SENT",
                            "Un code vient d'être envoyé. Patientez une minute avant d'en demander un autre.");
                });
        codes.invalidateActive(user.getId(), purpose, now);
        String code = "%06d".formatted(random.nextInt(1_000_000));
        Instant expiresAt = now.plus(Duration.ofMinutes(properties.auth().verificationCodeTtlMinutes()));
        codes.save(new VerificationCode(user, purpose, passwordEncoder.encode(code), expiresAt));
        mailService.sendAfterCommit(user.getEmail(), subjectFor(purpose), bodyFor(purpose, code));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void verify(UserAccount user, VerificationPurpose purpose, String code) {
        Instant now = clock.instant();
        VerificationCode current = codes
                .findFirstByUser_IdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user.getId(), purpose)
                .orElseThrow(() -> ApiException.unprocessable("INVALID_CODE", "Code invalide ou expiré."));
        if (current.getExpiresAt().isBefore(now)) {
            throw ApiException.unprocessable("CODE_EXPIRED", "Le code a expiré. Demandez un nouveau code.");
        }
        if (current.getAttempts() >= properties.auth().verificationMaxAttempts()) {
            throw ApiException.unprocessable("CODE_ATTEMPTS_EXCEEDED",
                    "Nombre maximal de tentatives atteint. Demandez un nouveau code.");
        }
        current.registerAttempt();
        if (!passwordEncoder.matches(code, current.getCodeHash())) {
            throw ApiException.unprocessable("INVALID_CODE", "Code invalide ou expiré.");
        }
        current.consume(now);
    }

    private String subjectFor(VerificationPurpose purpose) {
        return purpose == VerificationPurpose.PASSWORD_RESET
                ? "ESTIN-Master : réinitialisation du mot de passe"
                : "ESTIN-Master : confirmation de votre compte";
    }

    private String bodyFor(VerificationPurpose purpose, String code) {
        String action = purpose == VerificationPurpose.PASSWORD_RESET
                ? "réinitialiser votre mot de passe"
                : "confirmer votre compte ESTIN-Master";
        return """
                Bonjour,

                Votre code pour %s est : %s

                Ce code expire dans %d minutes. Si vous n'êtes pas à l'origine de cette demande, ignorez ce message.
                """.formatted(action, code, properties.auth().verificationCodeTtlMinutes());
    }
}
