package com.um.springbootprojstructure.auth;

public record IssueApiKeyResult(
        long keyId,
        String name,
        String keyPrefix,
        String apiKey,
        String status
) {
}

