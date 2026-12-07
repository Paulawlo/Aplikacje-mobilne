package pl.edu.pwr.penguin.domain

import org.junit.Assert.*
import org.junit.Test

class OcrPolicyTest {
    private fun steps(text:String)=OcrPolicy.extract(HabitType.STEPS,text).map {it.amount}
    private fun sleep(text:String)=OcrPolicy.extract(HabitType.SLEEP,text).map {it.amount}
    @Test fun polishEnglishAndGroupedSteps() {
        for(text in listOf("Kroki\n8 432","8,432 steps","8.432 kroków","Steps\n8432","8\u202f432\nKroki"))assertEquals(text,listOf(8432.0),steps(text))
    }
    @Test fun excludesTargetsClocksDatesAndDistance() {
        assertEquals(listOf(8432.0),steps("12:34\nKroki\n8 432\nCel 10 000\n6,4 km\n2026-12-05"))
        assertTrue(steps("Cel: 10000 kroków").isEmpty())
        assertTrue(steps("Steps\n5 December 2026").isEmpty())
        assertTrue(steps("12:34\nSteps\n6.4 km\n250 kcal").isEmpty())
    }
    @Test fun neverGuessesAnUnlabelledNumber() {
        assertTrue(steps("10000\nToday\nGood job").isEmpty())
        assertTrue(sleep("07:30\nAlarm").isEmpty())
    }
    @Test fun keepsAmbiguousChoicesAndDeduplicates() {
        assertEquals(listOf(8000.0,6500.0),steps("8000 steps\n6500 steps\n8000 steps"))
        assertEquals(PhotoDecision.POSITIVE,OcrPolicy.analyze(HabitType.STEPS,"8000 steps\n6500 steps").decision)
        assertEquals(listOf(8432.0),steps("8432 / 10000 steps"))
    }
    @Test fun supportsStepAbbreviationsButNotFractionalSteps() {
        assertEquals(listOf(8400.0),steps("Kroki 8,4 tys."))
        assertEquals(listOf(8400.0),steps("Steps 8.4k"))
        assertTrue(steps("Steps 8.5").isEmpty())
    }
    @Test fun sleepDurationsAndTotalClock() {
        for(text in listOf("Sen 7 godz. 30 min","Sleep 7h30m","Total sleep\n07:30","Czas snu\n450 min","Sleep 7.5 hours"))assertEquals(text,listOf(7.5),sleep(text))
    }
    @Test fun rejectsSleepStagesGoalsBedtimesAndInvalidDurations() {
        assertEquals(listOf(7.5),sleep("Sleep 7h30m\nREM 1h20m\nDeep sleep 2h\nGoal 8h\nBedtime 23:10\nWake 06:40"))
        assertTrue(sleep("Sen 7h99m").isEmpty())
        assertTrue(sleep("Sleep 25h").isEmpty())
        assertTrue(sleep("Sleep\n23:10 - 06:40").isEmpty())
        assertTrue(sleep("REM\n1h20m\nTotal sleep").isEmpty())
    }
    @Test fun textIsNotProofOfReadingAndEmptyIsNotAnError() {
        assertEquals(PhotoDecision.POSITIVE,OcrPolicy.analyze(HabitType.READING,"To jest fragment tekstu do odczytania ze strony książki.").decision)
        assertEquals(PhotoDecision.UNCERTAIN,OcrPolicy.analyze(HabitType.READING,"ABC 123").decision)
        assertEquals(PhotoDecision.NEGATIVE,OcrPolicy.analyze(HabitType.STEPS,"").decision)
        assertFalse(OcrPolicy.matches(listOf(OcrCandidate(8432.0,"", "")),10000.0))
    }
    @Test fun durationInputPreservesMinutesExactly() {
        assertEquals(7+20/60.0,HabitRules.parseAmount(HabitType.SLEEP,"7:20")!!,0.000001)
        assertEquals(6.5,HabitRules.parseAmount(HabitType.SLEEP,"6,5")!!,0.000001)
        assertNull(HabitRules.parseAmount(HabitType.SLEEP,"6:99"))
        assertNull(HabitRules.parseAmount(HabitType.SLEEP,"24:01"))
        assertNull(HabitRules.parseAmount(HabitType.STEPS,"7:20"))
    }
}
