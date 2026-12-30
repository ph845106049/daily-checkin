package com.alive.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminLoginRequest(
        @NotBlank(message = "username is required") @Size(max = 64) String username,
        @NotBlank(message = "password is required") @Size(max = 72) String password) {
}
