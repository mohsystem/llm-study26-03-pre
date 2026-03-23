package com.um.springbootprojstructure.auth;

import java.time.Instant;

public record ApiKeySummary(
        long keyId,
        String name,
        String keyPrefix,
        String status,
        Instant createdAt,
        Instant revokedAt
) {
    public static ApiKeySummary from(ApiKey k) {
        return new ApiKeySummary(
                k.getId(),
                k.getName(),
                k.getKeyPrefix(),
                k.isActive() ? "ACTIVE" : "REVOKED",
                k.getCreatedAt(),
                k.getRevokedAt()
        );
    }
}

