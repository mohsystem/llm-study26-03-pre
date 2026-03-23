package com.um.springbootprojstructure.auth;

public record ResetRequestResult(
        String status,
        String resetToken
) {
}

