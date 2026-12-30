package com.alive.backend.dto.job;

public record NotificationDispatchResponse(int scannedTasks, int sentTasks, int failedTasks, int cancelledTasks) {
}
