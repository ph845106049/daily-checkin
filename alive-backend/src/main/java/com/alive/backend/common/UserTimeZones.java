package com.alive.backend.common;

import java.time.DateTimeException;
import java.time.ZoneId;

public final class UserTimeZones {

    private static final ZoneId DEFAULT = ZoneId.of("Asia/Shanghai");

    private UserTimeZones() {
    }

    public static ZoneId parse(String timezone) {
        return timezone == null || timezone.isBlank() ? DEFAULT : ZoneId.of(timezone.strip());
    }

    // Existing accounts may predate time zone validation. Keep their check-ins and scans usable.
    public static ZoneId resolve(String timezone) {
        try {
            return parse(timezone);
        } catch (DateTimeException ignored) {
            return DEFAULT;
        }
    }
}
