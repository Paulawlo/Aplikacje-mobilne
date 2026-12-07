package pl.edu.pwr.penguin.domain

enum class PhotoDecision { POSITIVE, NEGATIVE, UNCERTAIN, ERROR }
data class DetectedLabel(val text: String, val confidence: Float, val index: Int)
data class PhotoAnalysis(
    val decision: PhotoDecision,
    val labels: List<DetectedLabel> = emptyList(),
    val elapsedMs: Long = 0,
    val problem: String? = null,
    val model: String = "mlkit-image-labeling-17.0.9-bundled",
    val policy: String = PaperPolicy.VERSION,
    val engine: String = "LABELS",
    val recognizedText: String = "",
    val candidates: List<OcrCandidate> = emptyList(),
)

/** Detects paper only. It never asserts that a book was read or counts pages. */
object PaperPolicy {
    const val VERSION = "paper-v1-pilot-2026-12-05"
    const val POSITIVE_THRESHOLD = 0.75f
    const val UNCERTAIN_THRESHOLD = 0.35f
    const val OTHER_THRESHOLD = 0.70f
    fun decide(labels: List<DetectedLabel>, positiveThreshold: Float = POSITIVE_THRESHOLD): PhotoDecision {
        require(positiveThreshold in UNCERTAIN_THRESHOLD..1f)
        val valid = labels.filter { it.confidence.isFinite() && it.confidence in 0f..1f }
        val paper = valid.filter { it.text.equals("Paper", ignoreCase = true) }.maxOfOrNull { it.confidence } ?: 0f
        return when {
            paper >= positiveThreshold -> PhotoDecision.POSITIVE
            paper >= UNCERTAIN_THRESHOLD -> PhotoDecision.UNCERTAIN
            valid.any { !it.text.equals("Paper", true) && it.confidence >= OTHER_THRESHOLD } -> PhotoDecision.NEGATIVE
            else -> PhotoDecision.UNCERTAIN
        }
    }
}
