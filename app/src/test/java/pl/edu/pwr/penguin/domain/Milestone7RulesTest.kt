package pl.edu.pwr.penguin.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class Milestone7RulesTest {
    @Test fun m1PairExamplesRequireBothPeopleAtWeeklyThreshold() {
        assertTrue(listOf(75.0 to 100.0,90.0 to 100.0).all{HabitRules.weeklyQualified(it.first,it.second)})
        assertFalse(listOf(100.0 to 100.0,74.9 to 100.0).all{HabitRules.weeklyQualified(it.first,it.second)})
        assertTrue(HabitRules.weeklyQualified(0.0,0.0))
    }
    @Test fun sickPairUsesWorstMemberAndExactBoundary() {
        assertEquals(-1.0,HabitRules.healthDelta(listOf(10.0 to 10.0,7.4 to 10.0)),0.0)
        assertEquals(0.0,HabitRules.healthDelta(listOf(10.0 to 10.0,7.5 to 10.0)),0.0)
        assertEquals(1.0,HabitRules.healthDelta(listOf(10.0 to 10.0,7.6 to 10.0)),0.0)
        assertEquals(1.5,HabitRules.healthDelta(listOf(9.0 to 10.0,9.0 to 10.0)),0.0)
        assertEquals(1.0,HabitRules.healthDelta(emptyList()),0.0)
    }
    @Test fun completedHistoryIsUnaffectedByNextMondayGoalChange() {
        val monday=LocalDate.of(2026,12,7)
        val old=Habit(name="Czytanie",type=HabitType.READING,goal=5.0,days=setOf(DayOfWeek.SUNDAY),nextGoal=10.0,nextDays=setOf(DayOfWeek.MONDAY),effectiveDate=monday)
        assertEquals(8.0,HabitRules.points(old.type,4.0,HabitRules.applyScheduled(old,monday.minusDays(1)).goal),0.0)
        val new=HabitRules.applyScheduled(old,monday)
        assertEquals(4.0,HabitRules.points(new.type,4.0,new.goal),0.0)
        assertEquals(setOf(DayOfWeek.MONDAY),new.days)
        assertNull(new.effectiveDate)
    }
    @Test fun thresholdsUseUnroundedTotalAndRejectInvalidInput() {
        assertFalse(HabitRules.weeklyQualified(74.99,100.0))
        for(pair in listOf(-1.0 to 10.0,11.0 to 10.0,Double.NaN to 10.0,5.0 to Double.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java){HabitRules.weeklyQualified(pair.first,pair.second)}
        }
        assertThrows(IllegalArgumentException::class.java){HabitRules.points(HabitType.READING,Double.NaN,5.0)}
    }
}
