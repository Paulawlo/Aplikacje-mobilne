package pl.edu.pwr.penguin.domain

import org.junit.Assert.*
import org.junit.Test

class PaperPolicyTest {
    private fun label(name: String, score: Float) = DetectedLabel(name, score, 273)
    @Test fun positiveBoundaryAndUncertaintyAreExplicit() {
        assertEquals(PhotoDecision.POSITIVE, PaperPolicy.decide(listOf(label("Paper", PaperPolicy.POSITIVE_THRESHOLD))))
        assertEquals(PhotoDecision.UNCERTAIN, PaperPolicy.decide(listOf(label("Paper", PaperPolicy.UNCERTAIN_THRESHOLD))))
        assertEquals(PhotoDecision.UNCERTAIN, PaperPolicy.decide(emptyList()))
    }
    @Test fun competingObjectWithoutPaperIsNegative() {
        assertEquals(PhotoDecision.NEGATIVE, PaperPolicy.decide(listOf(label("Cup", .95f))))
        assertEquals(PhotoDecision.UNCERTAIN, PaperPolicy.decide(listOf(label("Cup", .3f))))
        assertEquals(PhotoDecision.UNCERTAIN, PaperPolicy.decide(listOf(label("Cup", .95f),label("Paper", .4f))))
    }
    @Test fun onlyExactPaperLabelCanAcceptAnImage() {
        for (text in listOf("Book", "Fiction", "Comics", "Wallpaper", "Newspaper")) {
            assertNotEquals(PhotoDecision.POSITIVE, PaperPolicy.decide(listOf(label(text, .99f))))
        }
    }
    @Test fun invalidConfidenceCannotAccept() {
        for(score in listOf(Float.NaN, Float.POSITIVE_INFINITY, -1f, 1.01f)) {
            assertEquals(PhotoDecision.UNCERTAIN, PaperPolicy.decide(listOf(label("Paper", score))))
        }
    }
    @Test fun confidenceIsNotAPageCountOrProofOfReading() {
        assertEquals(8.0, HabitRules.points(HabitType.READING,4.0,5.0),.001)
        assertEquals(PhotoDecision.POSITIVE,PaperPolicy.decide(listOf(label("paper",1f))))
    }
}
