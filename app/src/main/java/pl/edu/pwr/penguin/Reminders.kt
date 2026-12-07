package pl.edu.pwr.penguin

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.time.ZonedDateTime
import java.time.Duration
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import pl.edu.pwr.penguin.data.PenguinDatabase
import pl.edu.pwr.penguin.data.toHabit
import pl.edu.pwr.penguin.data.toEntry
import pl.edu.pwr.penguin.domain.*
import java.time.LocalDate

object ReminderPolicy {
    fun shouldNotify(habits: List<Habit>, entries: List<HabitEntry>, today: LocalDate): Boolean = habits.any { raw ->
        val habit=HabitRules.applyScheduled(raw,today)
        !habit.archived && today.dayOfWeek in habit.days && entries.none{it.habitId==habit.id && it.date==today}
    }
}

object Reminders {
    const val WORK = "penguin-daily-reminder"
    private const val CHANNEL = "habits"
    fun allowed(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    fun delayMillis(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }
    private fun request(settings: UserSettings) = OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInitialDelay(delayMillis(settings.hour, settings.minute), TimeUnit.MILLISECONDS).build()
    fun schedule(context: Context, settings: UserSettings) {
        val manager = WorkManager.getInstance(context)
        if (!settings.reminders) manager.cancelUniqueWork(WORK)
        else manager.enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, request(settings))
    }
    fun next(context: Context, settings: UserSettings) {
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request(settings))
    }
    fun notify(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Codzienne nawyki", NotificationManager.IMPORTANCE_DEFAULT))
        if (!allowed(context)) return
        val pending = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_penguin)
            .setContentTitle("Chwila na Twoje nawyki").setContentText("Zajrzyj do Pingwinka i zapisz dzisiejszy postęp.")
            .setContentIntent(pending).setAutoCancel(true).build()
        try { manager.notify(100, notification) } catch (_: SecurityException) { }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = LocalSettings(applicationContext).read()
        if (settings.reminders) {
            val dao=PenguinDatabase.get(applicationContext).habitDao()
            val unfinished=ReminderPolicy.shouldNotify(dao.observeHabits().first().map{it.toHabit()},dao.allEntries().map{it.toEntry()},LocalDate.now())
            if(unfinished) Reminders.notify(applicationContext)
            val current=LocalSettings(applicationContext).read()
            if(current.reminders && !isStopped) Reminders.next(applicationContext,current)
        }
        return Result.success()
    }
}

class ReminderClockReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        if(intent.action in setOf(Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED)) Reminders.schedule(context,LocalSettings(context).read())
    }
}
