package com.um.springbootprojstructure.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetRequest(
        @NotBlank @Size(min = 3, max = 254) String identifier
) {
}

