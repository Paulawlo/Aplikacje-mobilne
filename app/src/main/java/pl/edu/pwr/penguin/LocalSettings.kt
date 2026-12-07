package pl.edu.pwr.penguin

import android.content.Context

data class UserSettings(val dark: Boolean = false, val motivation: String = "support",
    val reminders: Boolean = false, val hour: Int = 19, val minute: Int = 0)

class LocalSettings(context: Context) {
    private val prefs = context.getSharedPreferences("penguin_settings", Context.MODE_PRIVATE)
    fun read() = UserSettings(prefs.getBoolean("dark", false), prefs.getString("motivation", "support") ?: "support",
        prefs.getBoolean("reminders", false), prefs.getInt("hour", 19), prefs.getInt("minute", 0))
    fun save(value: UserSettings) { prefs.edit().putBoolean("dark", value.dark)
        .putString("motivation", value.motivation).putBoolean("reminders", value.reminders)
        .putInt("hour", value.hour).putInt("minute", value.minute).apply() }
}
