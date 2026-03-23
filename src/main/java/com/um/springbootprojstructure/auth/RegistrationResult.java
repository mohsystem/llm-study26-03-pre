package com.um.springbootprojstructure.auth;

public record RegistrationResult(
        long userId,
        String publicRef,
        String status
) {
}

