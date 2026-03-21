package com.alive.backend.dto.auth;

public record AuthResponse(Long userId, String displayName, String languageCode, String timezone, String accessToken) {
}
