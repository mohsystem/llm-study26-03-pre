package com.um.springbootprojstructure.auth;

import java.time.Instant;

public record LoginResult(
        long userId,
        String publicRef,
        String status,
        String sessionToken,
        Instant expiresAt,
        String firstFactorToken
) {
}

