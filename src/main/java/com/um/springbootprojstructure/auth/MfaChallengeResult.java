package com.um.springbootprojstructure.auth;

public record MfaChallengeResult(
        String status,
        String challengeId
) {
}

