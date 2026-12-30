package com.alive.backend.dto.open;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record OpenEventResponse(
        Long eventId,
        String displayName,
        String mobileMasked,
        Integer missedDays,
        String status,
        LocalDate eventDate,
        LocalDateTime latestCheckinAt,
        String feedbackStatus,
        String receiverType,
        String receiverName,
        String receiverTargetMasked,
        LocalDateTime updatedAt,
        List<OpenCheckinItem> recentCheckins) {
}
