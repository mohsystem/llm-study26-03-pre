package com.um.springbootprojstructure.auth;

import com.um.springbootprojstructure.user.User;

public interface AuthService {

    RegistrationResult register(String username, String email, String password);

    LoginResult login(String identifier, String password);

    User requireUserBySessionToken(String sessionToken);

    void changePassword(String sessionToken, String currentPassword, String newPassword);

    ResetRequestResult resetRequest(String identifier);

    void resetConfirm(String resetToken, String newPassword);

    MfaChallengeResult mfaChallenge(String firstFactorToken);

    LoginResult mfaVerify(String firstFactorToken, String challengeId, String passcode);
}

