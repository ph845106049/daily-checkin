package com.alive.backend.dto.checkin;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CheckinHistoryItem(Long id, LocalDate checkinDate, LocalDateTime checkinTime, String messageText) {
}
