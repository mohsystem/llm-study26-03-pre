package com.um.springbootprojstructure.auth;

import java.security.SecureRandom;

final class OtpGenerator {
    private static final SecureRandom RNG = new SecureRandom();

    private OtpGenerator() {
    }

    static String generate6Digits() {
        int n = RNG.nextInt(1_000_000);
        return String.format("%06d", n);
    }
}

