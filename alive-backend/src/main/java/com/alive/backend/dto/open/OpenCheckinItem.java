package com.alive.backend.dto.open;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record OpenCheckinItem(LocalDate checkinDate, LocalDateTime checkinTime) {
}
