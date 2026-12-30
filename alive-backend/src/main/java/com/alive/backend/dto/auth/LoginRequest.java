package com.alive.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "mobile is required") @Size(max = 32, message = "mobile is too long") String mobile,
        @NotBlank(message = "password is required") @Size(max = 32, message = "password is too long") String password) {
}
