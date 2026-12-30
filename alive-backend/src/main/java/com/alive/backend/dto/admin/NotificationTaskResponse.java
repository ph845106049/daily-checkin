package com.alive.backend.dto.admin;

import java.time.LocalDateTime;

public record NotificationTaskResponse(
        Long id,
        String receiverType,
        String receiverTarget,
        String channel,
        String locale,
        String templateCode,
        String sendStatus,
        String providerMessageId,
        String failureReason,
        Integer retryCount,
        LocalDateTime sentAt,
        LocalDateTime firstViewedAt,
        String feedbackStatus,
        LocalDateTime feedbackAt,
        LocalDateTime createdAt) {
}
