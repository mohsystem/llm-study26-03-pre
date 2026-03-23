package com.um.springbootprojstructure.user;

import java.time.Instant;

public record UserSummary(
        long id,
        String publicRef,
        String username,
        String email,
        UserRole role,
        AccountStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserSummary from(User u) {
        return new UserSummary(
                u.getId(),
                u.getPublicRef(),
                u.getUsername(),
                u.getEmail(),
                u.getRole(),
                u.getStatus(),
                u.getCreatedAt(),
                u.getUpdatedAt()
        );
    }
}

