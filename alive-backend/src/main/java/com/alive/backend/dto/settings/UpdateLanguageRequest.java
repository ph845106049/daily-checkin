package com.alive.backend.dto.settings;

import jakarta.validation.constraints.NotBlank;

public record UpdateLanguageRequest(@NotBlank(message = "languageCode is required") String languageCode) {
}
