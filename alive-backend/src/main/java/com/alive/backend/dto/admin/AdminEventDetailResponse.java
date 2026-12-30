package com.alive.backend.dto.admin;

import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.guardian.GuardianResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AdminEventDetailResponse(
        Long eventId,
        Long userId,
        String displayName,
        String mobileMasked,
        Integer missedDays,
        String status,
        LocalDate eventDate,
        LocalDateTime latestCheckinAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long assignedAdminId,
        LocalDateTime closedAt,
        long guardianCount,
        long notificationCount,
        List<GuardianResponse> guardians,
        List<CheckinHistoryItem> recentCheckins,
        List<NotificationTaskResponse> notifications) {
}
