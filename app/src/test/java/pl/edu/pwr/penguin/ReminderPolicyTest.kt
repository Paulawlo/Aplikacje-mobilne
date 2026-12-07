package pl.edu.pwr.penguin

import org.junit.Assert.*
import org.junit.Test
import pl.edu.pwr.penguin.domain.*
import java.time.DayOfWeek
import java.time.LocalDate

class ReminderPolicyTest {
    private val today=LocalDate.of(2026,12,5)
    private val habit=Habit(name="Czytanie",type=HabitType.READING,goal=5.0,days=DayOfWeek.entries.toSet())
    private val entry=HabitEntry(habit.id,today,4.0,8.0,"Wpis ręczny")
    @Test fun onlyUnfinishedPlannedHabitTriggersReminder(){
        assertTrue(ReminderPolicy.shouldNotify(listOf(habit),emptyList(),today))
        assertFalse(ReminderPolicy.shouldNotify(listOf(habit),listOf(entry),today))
        assertFalse(ReminderPolicy.shouldNotify(listOf(habit.copy(archived=true)),emptyList(),today))
        assertFalse(ReminderPolicy.shouldNotify(listOf(habit.copy(days=setOf(DayOfWeek.MONDAY))),emptyList(),today))
        assertFalse(ReminderPolicy.shouldNotify(emptyList(),emptyList(),today))
    }
    @Test fun AnotherDaysEntryDoesNotSuppressReminder(){
        assertTrue(ReminderPolicy.shouldNotify(listOf(habit),listOf(entry.copy(date=today.minusDays(1))),today))
    }
}
