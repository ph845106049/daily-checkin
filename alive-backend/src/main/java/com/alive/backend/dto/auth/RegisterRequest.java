package com.alive.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "mobile is required") String mobile,
        @NotBlank(message = "password is required")
        @Size(min = 6, max = 32, message = "password length must be between 6 and 32")
        String password,
        @NotBlank(message = "displayName is required") String displayName,
        String languageCode,
        String timezone) {
}
