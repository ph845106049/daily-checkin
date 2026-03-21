package com.alive.backend.dto.job;

public record MissedCheckinScanResponse(
        int scannedUsers, int createdEvents, int updatedEvents, int notificationTasks) {
}
