package com.alive.backend.dto.job;

public record CheckinReminderScanResponse(int scannedUsers, int matchedUsers, int createdTasks) {
}
