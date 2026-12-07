package pl.edu.pwr.penguin

import android.app.Application
import androidx.lifecycle.*
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.edu.pwr.penguin.data.*
import pl.edu.pwr.penguin.domain.*
import java.time.*

@RunWith(AndroidJUnit4::class)
class Milestone7RegressionTest {
    private val instrumentation get()=InstrumentationRegistry.getInstrumentation()
    private val app get()=instrumentation.targetContext.applicationContext as Application
    private fun main(block:()->Unit)=instrumentation.runOnMainSync(block)
    private suspend fun until(block:()->Boolean)=withTimeout(20000){while(!block()) delay(40)}
    class MutableClock(var current:Instant,private val zone:ZoneId):Clock(){
        override fun instant()=current
        override fun getZone()=zone
        override fun withZone(zone:ZoneId)=MutableClock(current,zone)
    }
    private fun makeVm(store:ViewModelStore,clock:Clock,handle:SavedStateHandle=SavedStateHandle()):PenguinViewModel {
        lateinit var vm:PenguinViewModel
        main{vm=ViewModelProvider(store,object:ViewModelProvider.Factory{
            @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(modelClass:Class<T>):T=PenguinViewModel(app,handle,clock) as T
        })[PenguinViewModel::class.java]};return vm
    }
    @Test fun midnightSaveUsesNewDateAndMondayGoalWithoutWaitingThirtySeconds()=runBlocking {
        val clock=MutableClock(Instant.parse("2026-12-06T22:59:59Z"),ZoneId.of("Europe/Warsaw"))
        val store=ViewModelStore();val vm=makeVm(store,clock)
        try{
            until{vm.loaded};val name="Midnight "+System.nanoTime()
            main{vm.edit(null);vm.saveHabit(name,HabitType.READING,"5",DayOfWeek.entries.toSet())}
            until{!vm.busy && vm.habits.any{it.name==name}}
            val id=vm.habits.single{it.name==name}.id
            main{vm.edit(id);vm.saveHabit(name,HabitType.READING,"10",DayOfWeek.entries.toSet())}
            until{!vm.busy && vm.habits.single{it.id==id}.nextGoal==10.0}
            main{vm.entry(id)};assertEquals(LocalDate.of(2026,12,6),vm.today)
            clock.current=Instant.parse("2026-12-06T23:00:00Z")
            main{vm.saveEntry("4")}
            until{!vm.busy && vm.entries.any{it.habitId==id}}
            val entry=PenguinDatabase.get(app).habitDao().allEntries().single{it.habitId==id}
            assertEquals("2026-12-07",entry.date);assertEquals(4.0,entry.points,0.0)
        }finally{main{store.clear()}}
    }
    @Test fun sameInstantUsesInjectedTimeZoneAndDraftSurvivesNavigation()=runBlocking {
        val instant=Instant.parse("2026-12-05T23:30:00Z")
        val store=ViewModelStore();val handle=SavedStateHandle()
        val vm=makeVm(store,Clock.fixed(instant,ZoneId.of("Europe/Warsaw")),handle)
        try{
            until{vm.loaded};assertEquals(LocalDate.of(2026,12,6),vm.today)
            main{vm.onboarding(true);vm.storePlanDraft(mapOf("reading" to "19"));vm.navigate(Screen.MOTIVATION);vm.chooseMotivation("support")}
            assertEquals("19",vm.planDraft("reading","5"));assertEquals("19",handle.get<String>("plan.reading"))
        }finally{main{store.clear()}}
        val other=ViewModelStore();val utc=makeVm(other,Clock.fixed(instant,ZoneId.of("UTC")))
        try{until{utc.loaded};assertEquals(LocalDate.of(2026,12,5),utc.today)}finally{main{other.clear()}}
    }
    @Test fun fileDatabaseReopensWithEntryQueueAndEvidenceUnchanged()=runBlocking {
        val name="m7-restart-test.db";app.deleteDatabase(name)
        fun open()=Room.databaseBuilder(app,PenguinDatabase::class.java,name).addMigrations(PenguinDatabase.MIGRATION_1_2).build()
        val habit=Habit(id="persist",name="Czytanie",type=HabitType.READING,goal=5.0,days=DayOfWeek.entries.toSet())
        var db=open()
        try{
            db.habitDao().insertHabit(habit.toRow())
            db.habitDao().saveEntry(EntryRow("e","persist","2026-12-05",4.0,8.0,"Wpis ręczny","MANUAL_UNVERIFIED","LOCAL_ONLY","Czytanie","stron"),PendingOperation("p","e"),PhotoEvidenceRow("e","UNCERTAIN","[]",10,"test","test"))
            db.close();db=open()
            assertEquals(8.0,db.habitDao().allEntries().single().points,0.0)
            assertEquals("p",db.habitDao().allPending().single().id)
            assertEquals("UNCERTAIN",db.habitDao().allEvidence().single().decision)
        }finally{db.close();app.deleteDatabase(name)}
    }
}
