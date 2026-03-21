package com.alive.backend.dto.open;

import java.time.LocalDateTime;

public record OpenFeedbackResponse(
        Long eventId, String status, LocalDateTime closedAt, boolean actionApplied, String message) {
}
