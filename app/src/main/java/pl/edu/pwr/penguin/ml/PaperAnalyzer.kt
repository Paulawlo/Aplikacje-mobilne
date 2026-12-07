package pl.edu.pwr.penguin.ml

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.SystemClock
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.edu.pwr.penguin.domain.*
import java.io.File
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

class PaperAnalyzer(private val createLabeler: () -> ImageLabeler = {
    ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.10f).build())
}) {
    suspend fun analyze(file: File, deleteAfter: Boolean = true): PhotoAnalysis = withContext(Dispatchers.IO) {
        val start = SystemClock.elapsedRealtime()
        var bitmap: Bitmap? = null
        try {
            require(file.length() in 1..25L * 1024 * 1024)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
            val decoded = requireNotNull(BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }))
            bitmap = decoded
            val matrix = Matrix()
            when (ExifInterface(file).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.setRotate(-90f); matrix.postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            }
            if (!matrix.isIdentity) {
                bitmap = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (bitmap !== decoded) decoded.recycle()
            }
            val labeler = createLabeler()
            try {
                // This suspension waits for the actual Task even during cancellation. The bitmap
                // and labeler must remain alive until native inference has really finished.
                val labels = suspendCoroutine<List<DetectedLabel>> { continuation ->
                    labeler.process(InputImage.fromBitmap(requireNotNull(bitmap), 0))
                        .addOnSuccessListener(Executor { it.run() }) { result ->
                            continuation.resume(result.map { DetectedLabel(it.text, it.confidence, it.index) }.sortedByDescending { it.confidence })
                        }
                        .addOnFailureListener(Executor { it.run() }) { continuation.resumeWithException(it) }
                }
                PhotoAnalysis(PaperPolicy.decide(labels), labels, SystemClock.elapsedRealtime() - start)
            } finally { labeler.close() }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { PhotoAnalysis(PhotoDecision.ERROR, elapsedMs = SystemClock.elapsedRealtime() - start, problem = "Nie udało się odczytać zdjęcia lub uruchomić modelu. Spróbuj ponownie albo zapisz wynik ręcznie.") }
        finally { bitmap?.recycle(); if (deleteAfter) file.delete() }
    }
}
