package com.alive.backend.dto.guardian;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateGuardianRequest(
        @NotBlank(message = "guardianName is required")
        @Size(max = 64, message = "guardianName is too long")
        String guardianName,
        @NotBlank(message = "relationType is required")
        @Size(max = 32, message = "relationType is too long")
        String relationType,
        @NotBlank(message = "mobile is required")
        @Pattern(regexp = "[+]?[0-9]{8,15}", message = "mobile must contain 8 to 15 digits with an optional +")
        String mobile) {
}
