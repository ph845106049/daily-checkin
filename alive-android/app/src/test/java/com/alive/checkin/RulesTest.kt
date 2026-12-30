package com.alive.checkin

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class RulesTest {
    @Test fun onlyLocalDebugAddressesCanUseHttp() {
        assertEquals("http://10.0.2.2:8080", origin("http://10.0.2.2:8080/", true))
        assertEquals("https://api.example.org", origin("https://api.example.org/", false))
        for (server in listOf("http://example.org", "http://127.0.0.1:8000", "https://me@host",
            "https://server/path", "https://host?token=something", "https://host:99999", "file:///etc")) {
            assertThrows(Problem::class.java) { origin(server, false) }
        }
        assertThrows(Problem::class.java) { origin("http://localhost.other.org", true) }
    }

    @Test fun scheduleInAccountTimeZone() {
        val now = ZonedDateTime.parse("2026-12-31T10:00:00+09:00[Asia/Tokyo]")
        val times = listOf(10, 20)
        assertEquals(now.withHour(20), nextReminder(now, times, null))
        assertEquals(now.plusDays(1), nextReminder(now, times, "2026-12-31"))
        assertEquals(now.plusDays(1), nextReminder(now.withHour(23), times, null))
        assertNull(nextReminder(now, emptyList(), null))
        val gap = ZonedDateTime.parse("2025-03-09T00:00:00-05:00[America/New_York]")
        assertEquals(10, nextReminder(gap, listOf(2, 10), null)?.hour)
    }

    @Test fun matchServerLengthLimits() {
        assertTrue(isPhone("+819012345678"))
        assertFalse(isPhone("1234567"))
        assertFalse(isPhone("１２３４５６７８"))
        assertTrue(isPassword("あ".repeat(24)))
        assertFalse(isPassword("あ".repeat(25)))
        assertFalse(isPassword("      "))
    }
}
