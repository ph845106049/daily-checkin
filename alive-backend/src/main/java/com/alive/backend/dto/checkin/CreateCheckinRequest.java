package com.alive.backend.dto.checkin;

import jakarta.validation.constraints.Size;

public record CreateCheckinRequest(
        @Size(max = 500, message = "messageText length must be less than or equal to 500")
        String messageText) {
}
