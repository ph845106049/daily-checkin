package com.alive.backend.domain.event;

import java.util.List;

public enum SafetyEventStatus {
    PENDING_TRIGGER,
    TRIGGERED,
    NOTIFIED,
    SAFE_CONFIRMED,
    UNREACHABLE,
    CLOSED;

    public static final List<SafetyEventStatus> ACTIVE = List.of(PENDING_TRIGGER, TRIGGERED, NOTIFIED, UNREACHABLE);
}
