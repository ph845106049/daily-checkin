package com.alive.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "mobile is required")
        @Pattern(regexp = "[+]?[0-9]{8,15}", message = "mobile must contain 8 to 15 digits with an optional +")
        String mobile,
        @NotBlank(message = "password is required")
        @Size(min = 6, max = 32, message = "password length must be between 6 and 32")
        String password,
        @NotBlank(message = "displayName is required")
        @Size(max = 64, message = "displayName is too long")
        String displayName,
        @Size(max = 16, message = "languageCode is too long") String languageCode,
        @Size(max = 64, message = "timezone is too long") String timezone) {
}
