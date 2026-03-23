package com.um.springbootprojstructure.auth;

import com.um.springbootprojstructure.api.ApiResponse;
import com.um.springbootprojstructure.auth.dto.ChangePasswordRequest;
import com.um.springbootprojstructure.auth.dto.LoginRequest;
import com.um.springbootprojstructure.auth.dto.IssueApiKeyRequest;
import com.um.springbootprojstructure.auth.dto.MfaChallengeRequest;
import com.um.springbootprojstructure.auth.dto.MfaVerifyRequest;
import com.um.springbootprojstructure.auth.dto.RegisterRequest;
import com.um.springbootprojstructure.auth.dto.ResetConfirmRequest;
import com.um.springbootprojstructure.auth.dto.ResetRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final ApiKeyService apiKeyService;

    public AuthController(AuthService authService, ApiKeyService apiKeyService) {
        this.authService = authService;
        this.apiKeyService = apiKeyService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegistrationResult>> register(@Valid @RequestBody RegisterRequest req) {
        RegistrationResult result = authService.register(req.username(), req.email(), req.password());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("REGISTERED", "Registration successful", result));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResult> login(@Valid @RequestBody LoginRequest req) {
        LoginResult result = authService.login(req.identifier(), req.password());
        if ("MFA_REQUIRED".equals(result.status())) {
            return ApiResponse.ok("MFA_REQUIRED", "MFA required", result);
        }
        return ApiResponse.ok("AUTHENTICATED", "Login successful", result);
    }

    @PostMapping("/change-password")
    public ApiResponse<Map<String, Object>> changePassword(
            @RequestHeader(name = "X-Session-Token", required = false) String sessionToken,
            @Valid @RequestBody ChangePasswordRequest req
    ) {
        authService.changePassword(sessionToken, req.currentPassword(), req.newPassword());
        return ApiResponse.ok("PASSWORD_CHANGED", "Password updated", Map.of("status", "PASSWORD_CHANGED"));
    }

    @PostMapping("/reset-request")
    public ApiResponse<ResetRequestResult> resetRequest(@Valid @RequestBody ResetRequest req) {
        ResetRequestResult result = authService.resetRequest(req.identifier());
        return ApiResponse.ok("RESET_REQUEST_ACCEPTED", "Reset request accepted", result);
    }

    @PostMapping("/reset-confirm")
    public ApiResponse<Map<String, Object>> resetConfirm(@Valid @RequestBody ResetConfirmRequest req) {
        authService.resetConfirm(req.resetToken(), req.newPassword());
        return ApiResponse.ok("RESET_CONFIRMED", "Password reset confirmed", Map.of("status", "RESET_CONFIRMED"));
    }

    @PostMapping("/mfa/challenge")
    public ApiResponse<MfaChallengeResult> mfaChallenge(@Valid @RequestBody MfaChallengeRequest req) {
        MfaChallengeResult result = authService.mfaChallenge(req.firstFactorToken());
        return ApiResponse.ok("OTP_SENT", "MFA passcode sent", result);
    }

    @PostMapping("/mfa/verify")
    public ApiResponse<LoginResult> mfaVerify(@Valid @RequestBody MfaVerifyRequest req) {
        LoginResult result = authService.mfaVerify(req.firstFactorToken(), req.challengeId(), req.passcode());
        return ApiResponse.ok("AUTHENTICATED", "MFA verified", result);
    }

    @PostMapping("/api-keys")
    public ApiResponse<IssueApiKeyResult> issueApiKey(
            @RequestHeader(name = "X-Session-Token", required = false) String sessionToken,
            @Valid @RequestBody IssueApiKeyRequest req
    ) {
        IssueApiKeyResult result = apiKeyService.issueKey(sessionToken, req.name());
        return ApiResponse.ok("API_KEY_ISSUED", "API key issued", result);
    }

    @GetMapping("/api-keys")
    public ApiResponse<java.util.List<ApiKeySummary>> listApiKeys(
            @RequestHeader(name = "X-Session-Token", required = false) String sessionToken
    ) {
        return ApiResponse.ok("API_KEYS_LISTED", "API keys listed", apiKeyService.listKeys(sessionToken));
    }

    @DeleteMapping("/api-keys/{keyId}")
    public ApiResponse<Map<String, Object>> revokeApiKey(
            @RequestHeader(name = "X-Session-Token", required = false) String sessionToken,
            @PathVariable long keyId
    ) {
        apiKeyService.revokeKey(sessionToken, keyId);
        return ApiResponse.ok("API_KEY_REVOKED", "API key revoked", Map.of("status", "API_KEY_REVOKED", "keyId", keyId));
    }
}

