package com.um.springbootprojstructure.auth;

import java.security.SecureRandom;
import java.util.Base64;

final class TokenGenerator {
    private static final SecureRandom RNG = new SecureRandom();

    private TokenGenerator() {
    }

    static String generateUrlSafeToken(int bytes) {
        byte[] buf = new byte[bytes];
        RNG.nextBytes(buf);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buf);
    }
}

