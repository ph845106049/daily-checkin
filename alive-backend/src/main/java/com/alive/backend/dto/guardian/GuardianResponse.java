package com.alive.backend.dto.guardian;

import java.time.LocalDateTime;

public record GuardianResponse(
        Long id,
        String guardianName,
        String relationType,
        String mobileMasked,
        String status,
        LocalDateTime verifiedAt) {
}
