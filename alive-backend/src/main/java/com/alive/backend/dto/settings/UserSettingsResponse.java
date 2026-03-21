package com.alive.backend.dto.settings;

public record UserSettingsResponse(Long userId, String languageCode, String timezone) {
}
