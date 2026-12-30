package com.alive.backend.dto.admin;

import java.time.LocalDate;
import java.util.List;

public record AdminEventStats(
        Long total,
        Long active,
        Long unreachable,
        Long closed,
        Long safeConfirmed,
        Long notifications,
        Long failedNotifications,
        List<Day> trend) {

    public record Day(LocalDate date, Long total, Long active) {}
}
