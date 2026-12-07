package pl.edu.pwr.penguin

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.File

/** Synthetic fixtures, no personal data or third-party screenshot assets. */
object OcrFixtures {
    fun write(file:File,lines:List<String>):File {
        val bitmap=Bitmap.createBitmap(1200,1000,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap);canvas.drawColor(Color.WHITE)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=Color.BLACK;textSize=62f}
        lines.forEachIndexed {index,line ->canvas.drawText(line,60f,130f+index*110f,paint)}
        file.outputStream().use {bitmap.compress(Bitmap.CompressFormat.JPEG,96,it)}
        bitmap.recycle();return file
    }
    val reading=listOf("To jest tekst z mojej ksiazki.","Czytam dzisiaj kolejny rozdzial.","Maly krok ma znaczenie.")
    val steps=listOf("Steps","8 432","Goal 10 000","6.4 km")
    val sleep=listOf("Total sleep","7h 30m","REM 1h 20m","Goal 8h")
}
