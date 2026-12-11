package kz.zkatu.fitcoachai.notifications

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore by preferencesDataStore("workout_reminders")
data class ReminderSettings(val enabled: Boolean = false, val days: Set<Int> = setOf(1, 3, 5), val hour: Int = 18, val minute: Int = 0)
class ReminderPreferences(private val context: Context) {
    private val enabledKey = booleanPreferencesKey("enabled"); private val daysKey = stringPreferencesKey("days")
    private val hourKey = intPreferencesKey("hour"); private val minuteKey = intPreferencesKey("minute")
    val settings = context.reminderDataStore.data.map { p -> ReminderSettings(p[enabledKey] ?: false, p[daysKey]?.split(',')?.mapNotNull { it.toIntOrNull() }?.toSet() ?: setOf(1,3,5), p[hourKey] ?: 18, p[minuteKey] ?: 0) }
    suspend fun save(value: ReminderSettings) = context.reminderDataStore.edit { p -> p[enabledKey] = value.enabled; p[daysKey] = value.days.sorted().joinToString(","); p[hourKey] = value.hour; p[minuteKey] = value.minute }
}
