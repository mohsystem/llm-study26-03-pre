package com.um.springbootprojstructure.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MfaVerifyRequest(
        @NotBlank @Size(min = 10, max = 200) String firstFactorToken,
        @NotBlank @Size(min = 10, max = 100) String challengeId,
        @NotBlank @Size(min = 4, max = 10) String passcode
) {
}

