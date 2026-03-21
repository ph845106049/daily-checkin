package com.alive.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "mobile is required") String mobile,
        @NotBlank(message = "password is required") String password) {
}
