package com.alive.backend.dto.guardian;

import jakarta.validation.constraints.NotBlank;

public record CreateGuardianRequest(
        @NotBlank(message = "guardianName is required") String guardianName,
        @NotBlank(message = "relationType is required") String relationType,
        @NotBlank(message = "mobile is required") String mobile) {
}
