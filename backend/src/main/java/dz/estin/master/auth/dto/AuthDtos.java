package dz.estin.master.auth.dto;

import dz.estin.master.auth.AccountStatus;
import dz.estin.master.auth.Role;
import dz.estin.master.student.dto.StudentProfile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    public static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{10,128}$";
    public static final String PASSWORD_MESSAGE =
            "Le mot de passe doit contenir au moins 10 caractères, dont au moins une lettre et un chiffre.";

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE) String password) {
    }

    public record VerifyCodeRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "Le code contient 6 chiffres.") String code) {
    }

    public record EmailRequest(@NotBlank @Email String email) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "Le code contient 6 chiffres.") String code,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record CodeSentResponse(String email, long expiresInMinutes) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn, AuthUserResponse user) {
    }

    public record AuthUserResponse(
            UUID id,
            String email,
            Role role,
            AccountStatus status,
            Instant lastLoginAt,
            StudentProfile student) {
    }

    public record StaffCreateRequest(
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE) String password,
            @NotNull Role role) {
    }

    public record StaffStatusRequest(@NotNull AccountStatus status) {
    }

    public record StaffResponse(UUID id, String email, Role role, AccountStatus status, Instant lastLoginAt,
                                Instant createdAt) {
    }
}
