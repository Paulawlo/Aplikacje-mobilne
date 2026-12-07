package pl.edu.pwr.penguin.domain

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

data class OcrCandidate(val amount: Double, val label: String, val context: String)

/** Proposals only: labels and units are required; dates/authenticity are never inferred. */
object OcrPolicy {
    const val VERSION = "ocr-latin-v1"
    const val MODEL = "mlkit-text-recognition-16.0.1-bundled"
    private fun normalize(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT).replace('ł','l'),Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").replace('\u00a0',' ').replace('\u202f',' ')
    private val stepsLabel = Regex("\\b(kroki|krokow|steps?|step count)\\b")
    private val sleepLabel = Regex("\\b(sen|snu|sleep|slept|asleep|spales|spalas)\\b")
    private val excluded = Regex("\\b(cel|celu|goal|target|average|sredni[aey]?|srednio|weekly|tygodniow[aey]?)\\b")
    private val sleepParts = Regex("\\b(rem|deep|light|awake|gleboki|glebokiego|plytki|plytkiego|czuwanie|bedtime|wake|pobudka|zasniecia|zasniecie)\\b")
    private val integer = Regex("(?<![\\d.,])(?:\\d{1,3}(?:[ .,]\\d{3})+|\\d{1,7})(?![\\d.,])")
    private val hours = Regex("(?<![\\d.,])(\\d{1,2})\\s*(?:h(?![a-z])|godz(?:in(?:y|a)?)?\\.?|hours?\\b|hrs?\\b)(?:\\s*(\\d{1,2})\\s*(?:min(?:ut(?:y|a)?)?\\.?|m\\b))?")
    private val minutes = Regex("(?<![\\d.,])(\\d{1,3})\\s*(?:min(?:ut(?:y|a)?)?\\.?|m\\b)")
    private val decimalHours = Regex("(?<![\\d.,])(\\d{1,2}[.,]\\d{1,2})\\s*(?:h\\b|godz(?:in(?:y|a)?)?\\.?|hours?\\b)")
    private val clock = Regex("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)")

    fun analyze(type: HabitType, text: String, elapsedMs: Long = 0): PhotoAnalysis {
        val safe=text.take(20_000)
        val candidates=if(type==HabitType.READING) emptyList() else extract(type,safe)
        val words=Regex("\\p{L}{2,}").findAll(safe).count()
        val enoughText=safe.count { it.isLetter() } >= 25 && words >= 4
        val decision=when {
            safe.isBlank() -> PhotoDecision.NEGATIVE
            type==HabitType.READING && enoughText -> PhotoDecision.POSITIVE
            type!=HabitType.READING && candidates.isNotEmpty() -> PhotoDecision.POSITIVE
            else -> PhotoDecision.UNCERTAIN
        }
        return PhotoAnalysis(decision,elapsedMs=elapsedMs,model=MODEL,policy=VERSION,engine="OCR",recognizedText=safe,candidates=candidates)
    }

    fun matches(candidates: List<OcrCandidate>, amount: Double): Boolean = amount.isFinite() && candidates.any { abs(it.amount-amount)<0.000001 }

    fun extract(type: HabitType, text: String): List<OcrCandidate> {
        val original=text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        val lines=original.map(::normalize)
        val found=mutableListOf<OcrCandidate>()
        for(i in lines.indices) {
            val line=lines[i]
            if(excluded.containsMatchIn(line) || (type==HabitType.SLEEP && sleepParts.containsMatchIn(line))) continue
            if(type==HabitType.SLEEP && lines.getOrNull(i-1)?.let {sleepParts.containsMatchIn(it)}==true && !sleepLabel.containsMatchIn(line))continue
            val neighbors=listOfNotNull(lines.getOrNull(i-1),lines.getOrNull(i+1)).filterNot { excluded.containsMatchIn(it) || (type==HabitType.SLEEP && sleepParts.containsMatchIn(it)) }
            val context=(listOf(line)+neighbors).joinToString(" ")
            val preview=original.subList(maxOf(0,i-1),minOf(original.size,i+2)).joinToString(" · ").take(180)
            fun add(value:Double,label:String) { if(value.isFinite() && value>=0 && value<=(if(type==HabitType.SLEEP)24.0 else 200_000.0)) found+=OcrCandidate(value,label,preview) }
            if(type==HabitType.STEPS && stepsLabel.containsMatchIn(context)) {
                if(Regex("\\b(january|february|march|april|may|june|july|august|september|october|november|december|stycznia|lutego|marca|kwietnia|maja|czerwca|lipca|sierpnia|wrzesnia|pazdziernika|listopada|grudnia)\\b").containsMatchIn(line))continue
                // Ignore status-bar clocks, dates, distances, and the denominator of a goal counter.
                if(Regex("\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}|\\d{1,2}[/.]\\d{1,2}[/.]\\d{2,4}").containsMatchIn(line))continue
                val valueLine=clock.replace(line,"").substringBefore('/')
                val short=Regex("(?<![\\d.,])(\\d{1,3}(?:[.,]\\d{1,2})?)\\s*(?:tys\\.?|k\\b)").findAll(valueLine).toList()
                short.forEach { m -> val value=m.groupValues[1].replace(',','.').toDouble()*1000; if(value%1.0<0.000001)add(value,"${value.toLong()} kroków") }
                val withoutShort=Regex("(?<![\\d.,])(\\d{1,3}(?:[.,]\\d{1,2})?)\\s*(?:tys\\.?|k\\b)").replace(valueLine,"")
                // A distance/calorie/heart-rate row next to a steps heading is not a step result.
                if(Regex("\\b(km|kcal|cal|bpm|metry|kilometrow)\\b").containsMatchIn(withoutShort))continue
                integer.findAll(withoutShort).forEach { m -> val value=m.value.replace(Regex("[ .,]"),"").toDouble();add(value,"${value.toLong()} kroków") }
            }
            if(type==HabitType.SLEEP && sleepLabel.containsMatchIn(context)) {
                val h=hours.findAll(line).toList()
                h.forEach { m -> val minute=m.groupValues[2].toIntOrNull() ?: 0; if(minute<60) {val hour=m.groupValues[1].toInt();add(hour+minute/60.0,"${hour} godz. ${minute} min")} }
                decimalHours.findAll(line).forEach { m -> val value=m.groupValues[1].replace(',','.').toDouble();add(value,"${m.groupValues[1]} godz.") }
                if(h.isEmpty() && !decimalHours.containsMatchIn(line)) minutes.findAll(line).forEach { m -> val minute=m.groupValues[1].toInt();add(minute/60.0,"${minute/60} godz. ${minute%60} min") }
                val clocks=clock.findAll(line).toList()
                if(clocks.size==1 && Regex("czas snu|sleep duration|total sleep|laczn.*(?:sen|snu)").containsMatchIn(context)) {
                    val m=clocks.single();val minute=m.groupValues[2].toInt();if(minute<60)add(m.groupValues[1].toInt()+minute/60.0,"${m.groupValues[1]} godz. $minute min")
                }
            }
        }
        return found.distinctBy { it.amount }.take(12)
    }
}
