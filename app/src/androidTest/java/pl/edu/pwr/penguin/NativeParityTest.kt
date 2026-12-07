package pl.edu.pwr.penguin

import android.app.Application
import android.app.NotificationManager
import androidx.lifecycle.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.edu.pwr.penguin.data.PenguinDatabase
import pl.edu.pwr.penguin.data.EntryRow
import pl.edu.pwr.penguin.data.PendingOperation
import pl.edu.pwr.penguin.data.toHabit
import pl.edu.pwr.penguin.data.toRow
import pl.edu.pwr.penguin.domain.*
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class NativeParityTest {
    private val instrumentation get()=InstrumentationRegistry.getInstrumentation()
    private val app get()=instrumentation.targetContext.applicationContext as Application
    private fun main(block:()->Unit)=instrumentation.runOnMainSync(block)
    private suspend fun until(block:()->Boolean)=withTimeout(20000){while(!block()) delay(40)}
    @Test fun replanPreservesHistoryAndMotivationCanBeCancelled()=runBlocking {
        val store=ViewModelStore();lateinit var vm:PenguinViewModel
        main{vm=ViewModelProvider(store,object:ViewModelProvider.Factory{
            @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(modelClass:Class<T>):T=PenguinViewModel(app,SavedStateHandle()) as T
        })[PenguinViewModel::class.java]}
        try {
            main{vm.start()};until{!vm.busy && vm.habits.isNotEmpty()}
            val dao=PenguinDatabase.get(app).habitDao();val before=dao.allEntries();val ids=vm.habits.map{it.id}.toSet()
            val activeIds=vm.habits.filterNot{it.archived}.map{it.id}.toSet()
            main{vm.onboarding(true);vm.chooseMotivation("direct");vm.applyPlan(mapOf(HabitType.READING to 12.0,HabitType.SLEEP to 7.5,HabitType.STEPS to 5000.0))}
            until{!vm.busy && vm.screen==Screen.HOME && vm.habits.filter{it.id in activeIds}.all{it.nextGoal!=null} && HabitType.entries.all{type->vm.habits.any{!it.archived && it.type==type}}}
            assertEquals(before,dao.allEntries());assertTrue(vm.habits.map{it.id}.toSet().containsAll(ids))
            assertTrue(vm.habits.filter{it.id in activeIds}.all{it.effectiveDate==HabitRules.nextMonday(vm.today)})
            main{vm.editMotivation();vm.cancelOnboarding()}
            assertEquals("direct",vm.settings.motivation);assertEquals(Screen.SETTINGS,vm.screen)
            main{vm.updateSettings(vm.settings.copy(dark=true))}
            assertTrue(LocalSettings(app).read().dark)
        } finally {main{store.clear()}}
    }
    @Test fun actualWorkerPostsNotificationAndSchedulesNextDay()=runBlocking {
        val settings=LocalSettings(app);val before=settings.read()
        val manager=WorkManager.getInstance(app)
        try {
            PenguinDatabase.get(app).habitDao().insertHabit(Habit(name="Przypomnienie test "+System.nanoTime(),type=HabitType.READING,goal=5.0,days=java.time.DayOfWeek.entries.toSet()).toRow())
            app.getSystemService(NotificationManager::class.java).cancel(100)
            settings.save(before.copy(reminders=true))
            val request=OneTimeWorkRequestBuilder<ReminderWorker>().build()
            manager.enqueue(request).result.get()
            withTimeout(20000){while(manager.getWorkInfoById(request.id).get()?.state!=WorkInfo.State.SUCCEEDED) delay(100)}
            assertTrue(app.getSystemService(NotificationManager::class.java).activeNotifications.any{it.id==100})
            assertTrue(manager.getWorkInfosForUniqueWork(Reminders.WORK).get().any{it.state==WorkInfo.State.ENQUEUED})
        } finally {settings.save(before);Reminders.schedule(app,before);app.getSystemService(NotificationManager::class.java).cancel(100)}
    }
    @Test fun workerSkipsNotificationAfterAllPlannedEntriesAreSaved()=runBlocking {
        val dao=PenguinDatabase.get(app).habitDao();val today=LocalDate.now()
        val existing=dao.allEntries()
        dao.observeHabits().first().map{HabitRules.applyScheduled(it.toHabit(),today)}.filter{!it.archived && today.dayOfWeek in it.days}.forEach{habit->
            if(existing.none{it.habitId==habit.id && it.date==today.toString()}){
                val id=UUID.randomUUID().toString()
                dao.saveEntry(EntryRow(id,habit.id,today.toString(),habit.goal,10.0,"Wpis testowy","MANUAL","LOCAL_ONLY",habit.name,habit.type.unit),PendingOperation(UUID.randomUUID().toString(),id))
            }
        }
        val preferences=LocalSettings(app);val before=preferences.read();val manager=WorkManager.getInstance(app)
        try{
            app.getSystemService(NotificationManager::class.java).cancel(100);preferences.save(before.copy(reminders=true))
            val request=OneTimeWorkRequestBuilder<ReminderWorker>().build();manager.enqueue(request).result.get()
            withTimeout(20000){while(manager.getWorkInfoById(request.id).get()?.state!=WorkInfo.State.SUCCEEDED) delay(100)}
            assertFalse(app.getSystemService(NotificationManager::class.java).activeNotifications.any{it.id==100})
        }finally{preferences.save(before);Reminders.schedule(app,before)}
    }
}
