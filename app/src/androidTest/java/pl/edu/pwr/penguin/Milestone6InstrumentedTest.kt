package pl.edu.pwr.penguin

import android.content.Context
import android.os.Build
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.edu.pwr.penguin.data.*
import pl.edu.pwr.penguin.domain.*
import pl.edu.pwr.penguin.ml.*
import java.io.File
import java.time.DayOfWeek
import com.google.mlkit.vision.label.ImageLabeler
import com.google.android.gms.tasks.Tasks
import java.lang.reflect.Proxy

@RunWith(AndroidJUnit4::class)
class Milestone6InstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun habit(id: String="h") = Habit(id=id,name="Czytanie",type=HabitType.READING,goal=5.0,days=DayOfWeek.entries.toSet()).toRow()
    private fun entry(id: String, date: String="2026-12-05") = EntryRow(id,"h",date,4.0,8.0,"Wykryto papier; liczba stron zadeklarowana","OBJECT_DETECTED","LOCAL_ONLY","Czytanie","stron")
    @Test fun duplicateSaveHasOneEntryOneOutboxAndOneEvidence() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,PenguinDatabase::class.java).build()
        try {
            val dao=db.habitDao();dao.insertHabit(habit())
            val saved=coroutineScope { (1..2).map { n -> async(Dispatchers.IO) { val id="e$n";dao.saveEntry(entry(id),PendingOperation("p$n",id),PhotoEvidenceRow(id,"POSITIVE","[]",12,"test-model","test-policy")) } }.awaitAll() }
            assertEquals(1,saved.count { it });assertEquals(1,dao.allEntries().size);assertEquals(1,dao.allPending().size);assertEquals(1,dao.allEvidence().size)
            assertEquals("OBJECT_DETECTED",dao.allEntries().single().verificationStatus)
        } finally { db.close() }
    }
    @Test fun outboxFailureRollsBackEntry() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,PenguinDatabase::class.java).build()
        try {
            val dao=db.habitDao();dao.insertHabit(habit());dao.saveEntry(entry("e1"),PendingOperation("same","e1"))
            var failed=false
            try { dao.saveEntry(entry("e2","2026-12-06"),PendingOperation("same","e2")) } catch (_: Exception) { failed=true }
            assertTrue(failed);assertEquals(1,dao.allEntries().size);assertEquals(1,dao.allPending().size)
        } finally { db.close() }
    }
    @Test fun unreadableImageReturnsErrorAndDeletesTemporaryCopy() = runBlocking {
        val file=File.createTempFile("proof_",".jpg",context.cacheDir).apply { writeText("not an image") }
        val result=PaperAnalyzer().analyze(file)
        assertEquals(PhotoDecision.ERROR,result.decision);assertFalse(file.exists())
    }
    @Test fun modelTaskFailureReturnsErrorClosesClientAndDeletesImage() = runBlocking {
        var closed=false
        val client=Proxy.newProxyInstance(ImageLabeler::class.java.classLoader,arrayOf(ImageLabeler::class.java)) { _,method,_ ->
            when(method.name) { "process" -> Tasks.forException<Any>(IllegalStateException("Injected model failure")); "close" -> { closed=true;null }; else -> null }
        } as ImageLabeler
        val file=File.createTempFile("proof_",".jpg",context.cacheDir)
        InstrumentationRegistry.getInstrumentation().context.assets.open("corpus/paper-5.jpg").use { input -> file.outputStream().use { input.copyTo(it) } }
        val result=PaperAnalyzer { client }.analyze(file)
        assertEquals(PhotoDecision.ERROR,result.decision);assertTrue(closed);assertFalse(file.exists())
    }
    @Test fun temporarySweepKeepsOnlyActiveCaptureAndNeverTouchesGallery() {
        val files=PhotoFiles(context);val active=files.create();val orphan=files.create()
        val original=File(context.cacheDir,"gallery-original-test.jpg").apply { writeText("original") }
        files.sweep(active.absolutePath)
        assertTrue(active.exists());assertFalse(orphan.exists());assertNull(files.owned(original.path));assertEquals("original",original.readText())
        active.delete();original.delete()
    }
    @Test fun migrateVersionOnePreservesHistoryAndPendingQueue() = runBlocking {
        val name="m6-migration-test.db";context.deleteDatabase(name)
        context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null).use { db ->
            db.execSQL("CREATE TABLE habits (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, type TEXT NOT NULL, goal REAL NOT NULL, days TEXT NOT NULL, archived INTEGER NOT NULL, nextGoal REAL, nextDays TEXT, effectiveDate TEXT)")
            db.execSQL("CREATE TABLE entries (id TEXT NOT NULL PRIMARY KEY, habitId TEXT NOT NULL, date TEXT NOT NULL, amount REAL NOT NULL, points REAL NOT NULL, source TEXT NOT NULL, verificationStatus TEXT NOT NULL, syncStatus TEXT NOT NULL, habitName TEXT NOT NULL, habitUnit TEXT NOT NULL, FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE RESTRICT)")
            db.execSQL("CREATE UNIQUE INDEX index_entries_habitId_date ON entries(habitId,date)")
            db.execSQL("CREATE TABLE pending_operations (id TEXT NOT NULL PRIMARY KEY, entryId TEXT NOT NULL, status TEXT NOT NULL)")
            db.execSQL("CREATE UNIQUE INDEX index_pending_operations_entryId ON pending_operations(entryId)")
            db.execSQL("INSERT INTO habits VALUES ('h','Czytanie','READING',5,'1,2,3,4,5,6,7',0,NULL,NULL,NULL)")
            db.execSQL("INSERT INTO entries VALUES ('old','h','2026-12-04',4,8,'Wpis testowy bez OCR','UNVERIFIED','LOCAL_ONLY','Czytanie','stron')")
            db.execSQL("INSERT INTO pending_operations VALUES ('old-op','old','WAITING_FOR_VERIFICATION')")
            db.version=1
        }
        val db=Room.databaseBuilder(context,PenguinDatabase::class.java,name).addMigrations(PenguinDatabase.MIGRATION_1_2).build()
        try { val dao=db.habitDao();assertEquals("old",dao.allEntries().single().id);assertEquals("WAITING_FOR_VERIFICATION",dao.allPending().single().status);assertTrue(dao.allEvidence().isEmpty()) }
        finally { db.close();context.deleteDatabase(name) }
    }
    @Test fun evaluateBundledModelOnSeparatePilotSplits() = runBlocking {
        val testContext=InstrumentationRegistry.getInstrumentation().context
        val manifest=JSONArray(testContext.assets.open("corpus/manifest.json").bufferedReader().use { it.readText() })
        val analyzer=PaperAnalyzer();val output=File(context.filesDir,"ml-evaluation.jsonl")
        output.bufferedWriter().use { writer ->
            for(i in 0 until manifest.length()) {
                val sample=manifest.getJSONObject(i)
                val file=File.createTempFile("proof_",".jpg",context.cacheDir)
                testContext.assets.open("corpus/"+sample.getString("file")).use { input -> file.outputStream().use { input.copyTo(it) } }
                val result=analyzer.analyze(file)
                val labels=JSONArray().apply { result.labels.forEach { put(JSONObject().put("text",it.text).put("index",it.index).put("confidence",it.confidence.toDouble())) } }
                val row=JSONObject(sample.toString()).put("decision",result.decision.name).put("elapsed_ms",result.elapsedMs).put("labels",labels).put("model",result.model).put("policy",result.policy).put("api",Build.VERSION.SDK_INT).put("device",Build.MODEL)
                writer.write(row.toString());writer.newLine();writer.flush()
                assertNotEquals(sample.getString("id"),PhotoDecision.ERROR,result.decision);assertFalse(file.exists())
            }
        }
        assertTrue(output.length()>0)
    }
}
