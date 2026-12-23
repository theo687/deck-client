package de.theo687.deck.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DueDayTest {
    private val utc = TimeZone.UTC
    private val berlin = TimeZone.of("Europe/Berlin")
    private fun day(y: Int, m: Int, d: Int) = LocalDate(y, m, d).toEpochDays().toLong()

    @Test fun parsesOffsetDateTime() =
        assertEquals(day(2026, 12, 24), DueDay.parse("2026-12-24T00:00:00+00:00", utc))

    @Test fun parsesInLocalZone() =
        // 23:00 UTC am 23.12. ist in Berlin schon der 24.12.
        assertEquals(day(2026, 12, 24), DueDay.parse("2026-12-23T23:00:00+00:00", berlin))

    @Test fun parsesPlainDate() =
        assertEquals(day(2026, 12, 24), DueDay.parse("2026-12-24", utc))

    @Test fun emptyOrBrokenIsNull() {
        assertNull(DueDay.parse(null, utc))
        assertNull(DueDay.parse("", utc))
        assertNull(DueDay.parse("kaputt", utc))
    }

    @Test fun toIsoRoundTrips() {
        val d = day(2026, 12, 24)
        val iso = DueDay.toIso(d, utc)
        assertEquals("2026-12-24T00:00:00Z", iso)
        assertEquals(d, DueDay.parse(iso, utc))
        assertNull(DueDay.toIso(null, utc))
    }

    @Test fun toIsoUsesLocalOffset() {
        val iso = DueDay.toIso(day(2026, 12, 24), berlin)
        assertEquals("2026-12-24T00:00:00+01:00", iso)
        assertEquals(day(2026, 12, 24), DueDay.parse(iso, berlin))
    }

    @Test fun weekdayIsIso() {
        assertEquals(4, DueDay.weekday(day(2026, 12, 24))) // Donnerstag
        assertEquals(7, DueDay.weekday(day(2026, 12, 27))) // Sonntag
    }

    @Test fun millisToLocalDayAndTime() {
        val millis = 1798066800000L // 2026-12-23T23:00:00Z
        assertEquals(day(2026, 12, 24), DueDay.ofMillis(millis, berlin))
        assertEquals("00:00", DueDay.clockTime(millis, berlin))
        assertEquals("23:00", DueDay.clockTime(millis, utc))
    }
}
