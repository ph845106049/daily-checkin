package com.alive.backend.dto.settings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateLanguageRequest(
        @NotBlank(message = "languageCode is required")
        @Size(max = 16, message = "languageCode is too long")
        String languageCode) {
}
