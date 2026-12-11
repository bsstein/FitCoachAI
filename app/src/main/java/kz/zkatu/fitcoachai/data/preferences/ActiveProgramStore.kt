package kz.zkatu.fitcoachai.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.activeProgramDataStore by preferencesDataStore(name = "active_program")

data class ActiveProgramSelection(val programId: Long = 0L, val dayNumber: Int = 1)

/** Persists only UI selection; program content continues to live in Room. */
class ActiveProgramStore(private val context: Context) {
    private val programIdKey = longPreferencesKey("active_program_id")
    private val dayKey = intPreferencesKey("active_day_number")

    val selection: Flow<ActiveProgramSelection> = context.activeProgramDataStore.data.map { prefs ->
        ActiveProgramSelection(prefs[programIdKey] ?: 0L, (prefs[dayKey] ?: 1).coerceAtLeast(1))
    }

    suspend fun setActive(programId: Long, dayNumber: Int = 1) {
        context.activeProgramDataStore.edit { prefs ->
            prefs[programIdKey] = programId
            prefs[dayKey] = dayNumber.coerceAtLeast(1)
        }
    }

    suspend fun setDay(dayNumber: Int) {
        context.activeProgramDataStore.edit { it[dayKey] = dayNumber.coerceAtLeast(1) }
    }
}
