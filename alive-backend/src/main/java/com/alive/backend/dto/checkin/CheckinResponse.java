package com.alive.backend.dto.checkin;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CheckinResponse(
        Long checkinId, LocalDate checkinDate, LocalDateTime checkinTime, boolean closedActiveEvent) {
}
