package pl.edu.pwr.penguin

import android.app.Application
import androidx.core.content.FileProvider
import androidx.lifecycle.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.edu.pwr.penguin.data.PenguinDatabase
import pl.edu.pwr.penguin.domain.*
import pl.edu.pwr.penguin.ml.PhotoFiles
import java.io.File
import java.time.DayOfWeek

@RunWith(AndroidJUnit4::class)
class PhotoFlowInstrumentedTest {
    private val instrumentation get()=InstrumentationRegistry.getInstrumentation()
    private val app get()=instrumentation.targetContext.applicationContext as Application
    private fun main(block:()->Unit)=instrumentation.runOnMainSync(block)
    private suspend fun until(block:()->Boolean)=withTimeout(20000) { while(!block()) delay(40) }
    private fun makeVm(store:ViewModelStore,handle:SavedStateHandle=SavedStateHandle()):PenguinViewModel {
        lateinit var vm:PenguinViewModel
        main { vm=ViewModelProvider(store,object:ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(modelClass:Class<T>):T=PenguinViewModel(app,handle) as T
        })[PenguinViewModel::class.java] }
        return vm
    }
    @Test fun galleryPositiveAndManualFallbackSaveHonestStatusesOnce()=runBlocking {
        val store=ViewModelStore();val vm=makeVm(store)
        var original:File?=null
        try {
            main { vm.start() };until { !vm.busy && vm.habits.isNotEmpty() }
            val name="Galeria test "+System.nanoTime()
            main { vm.edit(null);vm.saveHabit(name,HabitType.READING,"5",DayOfWeek.entries.toSet()) }
            until { !vm.busy && vm.habits.any { it.name==name } }
            val id=vm.habits.single { it.name==name }.id
            main { vm.entry(id);assertNotNull(vm.preparePhoto("4"));vm.onCameraResult(false) }
            assertFalse(vm.capturing);assertNull(vm.analysis);assertNotNull(vm.error)
            val folder=File(app.cacheDir,"camera").apply { mkdirs() }
            original=File(folder,"gallery_source_test.jpg")
            instrumentation.context.assets.open("corpus/paper-5.jpg").use { input -> original.outputStream().use { input.copyTo(it) } }
            val originalBytes=original.readBytes()
            val uri=FileProvider.getUriForFile(app,"${app.packageName}.fileprovider",original)
            main { assertNotNull(vm.preparePhoto("4"));vm.onGalleryResult(uri) }
            until { !vm.analyzing && vm.analysis!=null }
            assertEquals(PhotoDecision.POSITIVE,vm.analysis!!.result.decision)
            assertArrayEquals(originalBytes,original.readBytes())
            main { vm.saveEntry("4",manual=false);vm.saveEntry("4",manual=false) }
            until { !vm.busy && vm.entries.any { it.habitId==id } }
            val dao=PenguinDatabase.get(app).habitDao();val entries=dao.allEntries().filter { it.habitId==id }
            assertEquals(1,entries.size);val entry=entries.single()
            assertEquals("OBJECT_DETECTED",entry.verificationStatus);assertEquals(8.0,entry.points,.001)
            assertEquals(1,dao.allPending().count { it.entryId==entry.id });assertEquals(1,dao.allEvidence().count { it.entryId==entry.id })
            assertTrue(File(app.cacheDir,"camera").listFiles()!!.none { it.name.startsWith("proof_") })
            val manualName="Reczny test "+System.nanoTime()
            main { vm.edit(null);vm.saveHabit(manualName,HabitType.READING,"5",DayOfWeek.entries.toSet()) }
            until { !vm.busy && vm.habits.any { it.name==manualName } }
            val manualId=vm.habits.single { it.name==manualName }.id
            main { vm.entry(manualId);vm.saveEntry("2",manual=true) }
            until { !vm.busy && vm.entries.any { it.habitId==manualId } }
            val manual=dao.allEntries().single { it.habitId==manualId }
            assertEquals("MANUAL_UNVERIFIED",manual.verificationStatus);assertEquals(4.0,manual.points,.001)
        } finally { original?.delete();main { store.clear() } }
    }
    @Test fun interruptedAnalysisCannotRestorePositiveOrLeaveCaptureLocked() {
        val files=PhotoFiles(app);val file=files.create()
        val handle=SavedStateHandle(mapOf("photoPath" to file.path,"photoStage" to "analyzing","screen" to "ENTRY","selectedId" to "old"))
        val store=ViewModelStore()
        try { val vm=makeVm(store,handle);assertFalse(vm.capturing);assertNull(vm.analysis);assertNotNull(vm.error);assertFalse(file.exists()) }
        finally { main { store.clear() } }
    }
}
