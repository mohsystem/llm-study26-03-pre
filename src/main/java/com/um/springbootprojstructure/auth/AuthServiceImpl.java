package com.um.springbootprojstructure.auth;

import com.um.springbootprojstructure.api.OperationRejectedException;
import com.um.springbootprojstructure.auth.sms.SmsGatewayClient;
import com.um.springbootprojstructure.user.AccountStatus;
import com.um.springbootprojstructure.user.User;
import com.um.springbootprojstructure.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final SessionTokenRepository sessionTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PreAuthSessionRepository preAuthSessionRepository;
    private final MfaChallengeRepository mfaChallengeRepository;
    private final SmsGatewayClient smsGatewayClient;
    private final PasswordEncoder passwordEncoder;
    private final Duration sessionTtl;
    private final Duration resetTtl;
    private final Duration firstFactorTtl;
    private final Duration mfaOtpTtl;

    public AuthServiceImpl(
            UserRepository userRepository,
            SessionTokenRepository sessionTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PreAuthSessionRepository preAuthSessionRepository,
            MfaChallengeRepository mfaChallengeRepository,
            SmsGatewayClient smsGatewayClient,
            PasswordEncoder passwordEncoder,
            @Value("${auth.session.ttl-seconds:86400}") long sessionTtlSeconds,
            @Value("${auth.reset.ttl-seconds:900}") long resetTtlSeconds,
            @Value("${auth.mfa.first-factor.ttl-seconds:300}") long firstFactorTtlSeconds,
            @Value("${auth.mfa.otp.ttl-seconds:300}") long otpTtlSeconds
    ) {
        this.userRepository = userRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.preAuthSessionRepository = preAuthSessionRepository;
        this.mfaChallengeRepository = mfaChallengeRepository;
        this.smsGatewayClient = smsGatewayClient;
        this.passwordEncoder = passwordEncoder;
        this.sessionTtl = Duration.ofSeconds(sessionTtlSeconds);
        this.resetTtl = Duration.ofSeconds(resetTtlSeconds);
        this.firstFactorTtl = Duration.ofSeconds(firstFactorTtlSeconds);
        this.mfaOtpTtl = Duration.ofSeconds(otpTtlSeconds);
    }

    @Override
    public RegistrationResult register(String username, String email, String password) {
        boolean usernameExists = userRepository.existsByUsernameIgnoreCase(username);
        boolean emailExists = userRepository.existsByEmailIgnoreCase(email);
        if (usernameExists || emailExists) {
            throw new DuplicateAccountException(
                    "Account already exists",
                    Map.of("usernameExists", usernameExists, "emailExists", emailExists)
            );
        }

        String hash = passwordEncoder.encode(password);
        User saved = userRepository.save(new User(username, email, hash));
        return new RegistrationResult(saved.getId(), saved.getPublicRef(), "REGISTERED");
    }

    @Override
    public LoginResult login(String identifier, String password) {
        Optional<User> userOpt = looksLikeEmail(identifier)
                ? userRepository.findByEmailIgnoreCase(identifier)
                : userRepository.findByUsernameIgnoreCase(identifier);

        User user = userOpt.orElseThrow(BadCredentialsException::new);
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new BadCredentialsException();
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadCredentialsException();
        }

        if (user.isMfaEnabled()) {
            String firstFactorToken = TokenGenerator.generateUrlSafeToken(32);
            String tokenHash = TokenHasher.sha256Hex(firstFactorToken);
            preAuthSessionRepository.save(new PreAuthSession(user, tokenHash, Instant.now().plus(firstFactorTtl)));
            return new LoginResult(user.getId(), user.getPublicRef(), "MFA_REQUIRED", null, null, firstFactorToken);
        }

        IssuedSession issued = issueSession(user);
        return new LoginResult(user.getId(), user.getPublicRef(), "AUTHENTICATED", issued.sessionToken(), issued.expiresAt(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public User requireUserBySessionToken(String sessionToken) {
        if (sessionToken == null || sessionToken.isBlank()) {
            throw new UnauthorizedException("Missing session token");
        }
        String tokenHash = TokenHasher.sha256Hex(sessionToken);
        SessionToken st = sessionTokenRepository
                .findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(tokenHash, Instant.now())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired session token"));
        return st.getUser();
    }

    @Override
    public void changePassword(String sessionToken, String currentPassword, String newPassword) {
        User user = requireUserBySessionToken(sessionToken);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new OperationRejectedException(
                    "PASSWORD_CHANGE_REJECTED",
                    "Current password is incorrect",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "CURRENT_PASSWORD_INVALID")
            );
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Override
    public ResetRequestResult resetRequest(String identifier) {
        String resetToken = TokenGenerator.generateUrlSafeToken(32);
        String tokenHash = TokenHasher.sha256Hex(resetToken);

        Optional<User> userOpt = looksLikeEmail(identifier)
                ? userRepository.findByEmailIgnoreCase(identifier)
                : userRepository.findByUsernameIgnoreCase(identifier);

        userOpt.ifPresent(user -> passwordResetTokenRepository.save(
                new PasswordResetToken(user, tokenHash, Instant.now().plus(resetTtl))
        ));

        return new ResetRequestResult("RESET_REQUEST_ACCEPTED", resetToken);
    }

    @Override
    public void resetConfirm(String resetToken, String newPassword) {
        if (resetToken == null || resetToken.isBlank()) {
            throw new OperationRejectedException(
                    "RESET_CONFIRM_REJECTED",
                    "Reset token is invalid",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "INVALID_TOKEN")
            );
        }
        String tokenHash = TokenHasher.sha256Hex(resetToken);
        PasswordResetToken prt = passwordResetTokenRepository
                .findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(tokenHash, Instant.now())
                .orElseThrow(() -> new OperationRejectedException(
                        "RESET_CONFIRM_REJECTED",
                        "Reset token is invalid or expired",
                        HttpStatus.CONFLICT,
                        Map.of("reason", "INVALID_OR_EXPIRED_TOKEN")
                ));

        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        prt.markUsed();
        userRepository.save(user);
        passwordResetTokenRepository.save(prt);
    }

    @Override
    public MfaChallengeResult mfaChallenge(String firstFactorToken) {
        PreAuthSession preAuth = requirePreAuth(firstFactorToken);
        User user = preAuth.getUser();
        if (!user.isMfaEnabled()) {
            throw new OperationRejectedException(
                    "MFA_CHALLENGE_REJECTED",
                    "MFA is not enabled for this user",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "MFA_NOT_ENABLED")
            );
        }
        if (user.getPhoneNumber() == null || user.getPhoneNumber().isBlank()) {
            throw new OperationRejectedException(
                    "MFA_CHALLENGE_REJECTED",
                    "User phone number is missing",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "PHONE_MISSING")
            );
        }

        String passcode = OtpGenerator.generate6Digits();
        String otpHash = TokenHasher.sha256Hex(firstFactorToken + ":" + passcode);
        String preAuthTokenHash = TokenHasher.sha256Hex(firstFactorToken);
        MfaChallenge challenge = mfaChallengeRepository.save(
                new MfaChallenge(user, preAuthTokenHash, otpHash, Instant.now().plus(mfaOtpTtl))
        );

        smsGatewayClient.sendMessage(user.getPhoneNumber(), "Your verification code is: " + passcode);
        return new MfaChallengeResult("OTP_SENT", challenge.getChallengeId());
    }

    @Override
    public LoginResult mfaVerify(String firstFactorToken, String challengeId, String passcode) {
        if (challengeId == null || challengeId.isBlank()) {
            throw new OperationRejectedException(
                    "MFA_VERIFY_REJECTED",
                    "Challenge id is required",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "CHALLENGE_ID_MISSING")
            );
        }
        PreAuthSession preAuth = requirePreAuth(firstFactorToken);
        String preAuthTokenHash = TokenHasher.sha256Hex(firstFactorToken);

        MfaChallenge challenge = mfaChallengeRepository
                .findByChallengeIdAndVerifiedAtIsNullAndExpiresAtAfter(challengeId, Instant.now())
                .orElseThrow(() -> new OperationRejectedException(
                        "MFA_VERIFY_REJECTED",
                        "Challenge is invalid or expired",
                        HttpStatus.CONFLICT,
                        Map.of("reason", "INVALID_OR_EXPIRED_CHALLENGE")
                ));

        if (!challenge.getPreAuthTokenHash().equals(preAuthTokenHash) || !challenge.getUser().getId().equals(preAuth.getUser().getId())) {
            throw new OperationRejectedException(
                    "MFA_VERIFY_REJECTED",
                    "Challenge does not match first-factor session",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "CHALLENGE_MISMATCH")
            );
        }

        String expectedHash = TokenHasher.sha256Hex(firstFactorToken + ":" + passcode);
        if (!expectedHash.equals(challenge.getOtpHash())) {
            throw new OperationRejectedException(
                    "MFA_VERIFY_REJECTED",
                    "Invalid passcode",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "INVALID_PASSCODE")
            );
        }

        challenge.markVerified();
        preAuth.markUsed();
        mfaChallengeRepository.save(challenge);
        preAuthSessionRepository.save(preAuth);

        User user = preAuth.getUser();
        IssuedSession issued = issueSession(user);
        return new LoginResult(user.getId(), user.getPublicRef(), "AUTHENTICATED", issued.sessionToken(), issued.expiresAt(), null);
    }

    private boolean looksLikeEmail(String identifier) {
        return identifier != null && identifier.contains("@");
    }

    private PreAuthSession requirePreAuth(String firstFactorToken) {
        if (firstFactorToken == null || firstFactorToken.isBlank()) {
            throw new OperationRejectedException(
                    "MFA_REQUIRED",
                    "firstFactorToken is required",
                    HttpStatus.CONFLICT,
                    Map.of("reason", "FIRST_FACTOR_TOKEN_MISSING")
            );
        }
        String tokenHash = TokenHasher.sha256Hex(firstFactorToken);
        return preAuthSessionRepository
                .findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(tokenHash, Instant.now())
                .orElseThrow(() -> new OperationRejectedException(
                        "MFA_REQUIRED",
                        "firstFactorToken is invalid or expired",
                        HttpStatus.CONFLICT,
                        Map.of("reason", "FIRST_FACTOR_TOKEN_INVALID_OR_EXPIRED")
                ));
    }

    private IssuedSession issueSession(User user) {
        Instant expiresAt = Instant.now().plus(sessionTtl);
        String sessionToken = TokenGenerator.generateUrlSafeToken(32);
        String tokenHash = TokenHasher.sha256Hex(sessionToken);
        sessionTokenRepository.save(new SessionToken(user, tokenHash, expiresAt));
        return new IssuedSession(sessionToken, expiresAt);
    }

    private record IssuedSession(String sessionToken, Instant expiresAt) {
    }
}

