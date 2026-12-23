package de.theo687.deck.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DueDayTest {
    private val utc = ZoneId.of("UTC")

    @Test fun parsesOffsetDateTime() =
        assertEquals(LocalDate.of(2026, 12, 24).toEpochDay(), DeckRepository.parseDueDay("2026-12-24T00:00:00+00:00", utc))

    @Test fun emptyOrBrokenIsNull() {
        assertNull(DeckRepository.parseDueDay(null, utc))
        assertNull(DeckRepository.parseDueDay("", utc))
        assertNull(DeckRepository.parseDueDay("kaputt", utc))
    }

    @Test fun dueIsoRoundTrips() {
        val day = LocalDate.of(2026, 12, 24).toEpochDay()
        val iso = DeckRepository.dueIso(day, utc)
        assertEquals("2026-12-24T00:00:00Z", iso)
        assertEquals(day, DeckRepository.parseDueDay(iso, utc))
        assertNull(DeckRepository.dueIso(null, utc))
    }
}
