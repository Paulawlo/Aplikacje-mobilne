package pl.edu.pwr.penguin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.edu.pwr.penguin.domain.*
import pl.edu.pwr.penguin.ml.OcrAnalyzer
import java.io.File

@RunWith(AndroidJUnit4::class)
class OcrInstrumentedTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private suspend fun analyze(name:String,type:HabitType,lines:List<String>):PhotoAnalysis {
        val file=OcrFixtures.write(File(context.cacheDir,"ocr-$name.jpg"),lines)
        val result=OcrAnalyzer().analyze(file,type)
        assertFalse("Temporary source must be removed",file.exists())
        File(context.filesDir,"ocr-tests.jsonl").appendText(JSONObject().put("fixture",name).put("type",type.name)
            .put("decision",result.decision.name).put("text",result.recognizedText).put("elapsedMs",result.elapsedMs).put("model",result.model).toString()+"\n")
        return result
    }
    @Test fun readsTextFromPageWithoutClaimingPages()=runBlocking {
        val result=analyze("reading",HabitType.READING,OcrFixtures.reading)
        assertEquals(PhotoDecision.POSITIVE,result.decision);assertTrue(result.recognizedText.contains("tekst",true));assertTrue(result.candidates.isEmpty())
    }
    @Test fun readsStepsAndIgnoresGoalAndDistance()=runBlocking {
        val result=analyze("steps",HabitType.STEPS,OcrFixtures.steps)
        assertEquals(PhotoDecision.POSITIVE,result.decision);assertEquals(listOf(8432.0),result.candidates.map {it.amount})
    }
    @Test fun readsSleepDurationNotStages()=runBlocking {
        val result=analyze("sleep",HabitType.SLEEP,OcrFixtures.sleep)
        assertEquals(PhotoDecision.POSITIVE,result.decision);assertEquals(listOf(7.5),result.candidates.map {it.amount})
    }
    @Test fun emptyAndCorruptImageRemainSeparate()=runBlocking {
        assertEquals(PhotoDecision.NEGATIVE,analyze("blank",HabitType.READING,emptyList()).decision)
        val file=File(context.cacheDir,"ocr-corrupt.jpg").apply {writeText("not an image")}
        assertEquals(PhotoDecision.ERROR,OcrAnalyzer().analyze(file,HabitType.STEPS).decision);assertFalse(file.exists())
    }
    @Test fun honoursExifRotationAndKeepsCallerOwnedOriginal()=runBlocking {
        val file=OcrFixtures.write(File(context.cacheDir,"ocr-exif.jpg"),OcrFixtures.steps)
        val decoded=BitmapFactory.decodeFile(file.path)
        val rotated=Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,Matrix().apply {setRotate(180f)},true)
        file.outputStream().use {rotated.compress(Bitmap.CompressFormat.JPEG,96,it)}
        decoded.recycle();rotated.recycle()
        ExifInterface(file).apply {setAttribute(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_ROTATE_180.toString());saveAttributes()}
        try {val result=OcrAnalyzer().analyze(file,HabitType.STEPS,deleteAfter=false);assertEquals(listOf(8432.0),result.candidates.map {it.amount});assertTrue(file.exists())}
        finally {file.delete()}
    }
}
