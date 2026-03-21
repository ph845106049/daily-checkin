package com.alive.backend.dto.admin;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminEventSummaryResponse(
        Long eventId,
        Long userId,
        String displayName,
        String mobileMasked,
        Integer missedDays,
        String status,
        LocalDate eventDate,
        LocalDateTime latestCheckinAt,
        long guardianCount,
        long notificationCount,
        LocalDateTime createdAt) {
}
