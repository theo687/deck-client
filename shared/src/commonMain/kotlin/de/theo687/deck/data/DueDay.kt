package de.theo687.deck.data

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlinx.datetime.Instant

/**
 * Fälligkeitstage als „Tage seit 1970“ in lokaler Zeit (plattformunabhängiger Ersatz für java.time).
 * Gleiche Semantik wie bisher in DeckRepository.
 */
object DueDay {
    /** „2026-12-24T00:00:00+00:00“ → Epoch-Tag in [zone]; ungültig oder leer → null. */
    fun parse(raw: String?, zone: TimeZone = TimeZone.currentSystemDefault()): Long? {
        if (raw.isNullOrBlank()) return null
        return runCatching { Instant.parse(raw).toLocalDateTime(zone).date.toEpochDays().toLong() }
            .recoverCatching { LocalDate.parse(raw.take(10)).toEpochDays().toLong() }
            .getOrNull()
    }

    /** Epoch-Tag → ISO-Zeitstempel (Mitternacht in [zone]) für den Server. */
    fun toIso(epochDay: Long?, zone: TimeZone = TimeZone.currentSystemDefault()): String? {
        if (epochDay == null) return null
        val start = LocalDate.fromEpochDays(epochDay.toInt()).atStartOfDayIn(zone)
        return start.format(DateTimeComponents.Formats.ISO_DATE_TIME_OFFSET, zone.offsetAt(start))
    }

    /** Heutiger Epoch-Tag in [zone]. */
    fun today(zone: TimeZone = TimeZone.currentSystemDefault()): Long =
        Clock.System.todayIn(zone).toEpochDays().toLong()

    /** Aktueller Zeitpunkt als ISO-Zeitstempel mit lokalem Offset. */
    fun nowIso(zone: TimeZone = TimeZone.currentSystemDefault()): String {
        val now = Clock.System.now()
        return now.format(DateTimeComponents.Formats.ISO_DATE_TIME_OFFSET, zone.offsetAt(now))
    }

    /** Datum zu einem Epoch-Tag. */
    fun date(epochDay: Long): LocalDate = LocalDate.fromEpochDays(epochDay.toInt())

    /** Wochentag nach ISO: Montag = 1 … Sonntag = 7. */
    fun weekday(epochDay: Long): Int = date(epochDay).dayOfWeek.isoDayNumber

    /** Zeitpunkt (Millisekunden seit 1970) → Epoch-Tag in [zone]. */
    fun ofMillis(millis: Long, zone: TimeZone = TimeZone.currentSystemDefault()): Long =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date.toEpochDays().toLong()

    /** Uhrzeit „HH:mm“ eines Zeitpunkts in [zone]. */
    fun clockTime(millis: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
        val t = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone)
        return "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
    }
}
