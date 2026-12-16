package dz.estin.master.auth;

import dz.estin.master.auth.dto.AuthDtos.AuthUserResponse;
import dz.estin.master.auth.dto.AuthDtos.ChangePasswordRequest;
import dz.estin.master.auth.dto.AuthDtos.CodeSentResponse;
import dz.estin.master.auth.dto.AuthDtos.EmailRequest;
import dz.estin.master.auth.dto.AuthDtos.LoginRequest;
import dz.estin.master.auth.dto.AuthDtos.RegisterRequest;
import dz.estin.master.auth.dto.AuthDtos.ResetPasswordRequest;
import dz.estin.master.auth.dto.AuthDtos.TokenResponse;
import dz.estin.master.auth.dto.AuthDtos.VerifyCodeRequest;
import dz.estin.master.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentification")
public class AuthController {

    private static final String GENERIC_CODE_MESSAGE =
            "Si un compte correspond à cette adresse, un code vient d'être envoyé.";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CodeSentResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request), "Un code de confirmation a été envoyé par courriel.");
    }

    @PostMapping("/verify")
    public ApiResponse<TokenResponse> verify(@Valid @RequestBody VerifyCodeRequest request) {
        return ApiResponse.ok(authService.verify(request), "Compte confirmé.");
    }

    @PostMapping("/resend-code")
    public ApiResponse<Void> resendCode(@Valid @RequestBody EmailRequest request) {
        authService.resendActivationCode(request.email());
        return ApiResponse.ok(null, GENERIC_CODE_MESSAGE);
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        authService.forgotPassword(request.email());
        return ApiResponse.ok(null, GENERIC_CODE_MESSAGE);
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.ok(null, "Mot de passe réinitialisé.");
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal AuthenticatedUser user,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(user, request);
        return ApiResponse.ok(null, "Mot de passe modifié.");
    }

    @GetMapping("/me")
    public ApiResponse<AuthUserResponse> me(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(authService.me(user));
    }
}
