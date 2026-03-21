package com.alive.backend.domain.event;

public enum SafetyEventStatus {
    PENDING_TRIGGER,
    TRIGGERED,
    NOTIFIED,
    SAFE_CONFIRMED,
    UNREACHABLE,
    CLOSED
}
