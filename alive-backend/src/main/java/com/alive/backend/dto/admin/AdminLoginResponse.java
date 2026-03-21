package com.alive.backend.dto.admin;

public record AdminLoginResponse(Long adminId, String username, String displayName, String accessToken) {
}
