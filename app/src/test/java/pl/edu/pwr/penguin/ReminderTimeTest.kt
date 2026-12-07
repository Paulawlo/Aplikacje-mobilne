package pl.edu.pwr.penguin

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class ReminderTimeTest {
    @Test fun upcomingTimeIsToday() {
        val now=ZonedDateTime.parse("2026-12-05T18:00:00+01:00[Europe/Warsaw]")
        assertEquals(3_600_000L,Reminders.delayMillis(19,0,now))
    }
    @Test fun pastOrExactTimeMovesToTomorrow() {
        val now=ZonedDateTime.parse("2026-12-05T19:00:00+01:00[Europe/Warsaw]")
        assertEquals(86_400_000L,Reminders.delayMillis(19,0,now))
    }
    @Test fun nextReminderUsesLocalTimeAcrossSummerTimeChange() {
        val now=ZonedDateTime.parse("2026-03-28T19:00:00+01:00[Europe/Warsaw]")
        assertEquals(23*3_600_000L,Reminders.delayMillis(19,0,now))
    }
}
