package com.um.springbootprojstructure.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IssueApiKeyRequest(
        @NotBlank @Size(min = 1, max = 100) String name
) {
}

