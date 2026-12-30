package com.alive.backend.dto.home;

import com.alive.backend.dto.checkin.CheckinHistoryItem;
import com.alive.backend.dto.guardian.GuardianResponse;
import java.time.LocalDate;
import java.util.List;

public record HomeResponse(
        Long userId,
        String displayName,
        String languageCode,
        String timezone,
        LocalDate today,
        boolean checkedInToday,
        long guardianCount,
        String activeEventStatus,
        List<GuardianResponse> guardians,
        List<CheckinHistoryItem> recentCheckins,
        List<Integer> reminderHours,
        int missedDaysThreshold,
        int guardianLimit) {
}
