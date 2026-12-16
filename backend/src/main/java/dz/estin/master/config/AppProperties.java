package dz.estin.master.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String zone,
        Security security,
        Auth auth,
        Bootstrap bootstrap,
        Storage storage,
        Records records,
        Eligibility eligibility,
        Mail mail,
        Cors cors,
        RateLimit rateLimit) {

    public record Security(String jwtSecret, String jwtIssuer, long jwtExpirationMinutes, External external) {

        public boolean externalEnabled() {
            return external != null && external.jwkSetUri() != null && !external.jwkSetUri().isBlank();
        }
    }

    public record External(String jwkSetUri, String issuer, String emailClaim, boolean autoProvisionStudents) {
    }

    public record Auth(
            String allowedEmailDomain,
            long verificationCodeTtlMinutes,
            int verificationMaxAttempts,
            long resendCooldownSeconds,
            int maxFailedLogins,
            long lockMinutes) {
    }

    public record Bootstrap(String adminEmail, String adminPassword) {
    }

    public record Storage(String root, long maxFileSizeBytes) {
    }

    public record Records(int maxPerType, int maxDraftsPerType) {
    }

    public record Eligibility(int defaultThreshold) {
    }

    public record Mail(boolean enabled, String from) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record RateLimit(int authRequestsPerMinute) {
    }
}
