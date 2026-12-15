package com.example.myshelf.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private val reminderEnabledKey = booleanPreferencesKey("reminder_enabled")
    private val reminderHourKey = intPreferencesKey("reminder_hour")
    private val lastSyncKey = longPreferencesKey("last_sync")

    val reminderEnabled: Flow<Boolean> = context.dataStore.data.map { it[reminderEnabledKey] ?: false }
    val reminderHour: Flow<Int> = context.dataStore.data.map { it[reminderHourKey] ?: 20 }
    val lastSyncAt: Flow<Long> = context.dataStore.data.map { it[lastSyncKey] ?: 0L }

    suspend fun setReminder(enabled: Boolean, hour: Int) {
        context.dataStore.edit {
            it[reminderEnabledKey] = enabled
            it[reminderHourKey] = hour
        }
    }

    suspend fun setLastSync(time: Long) {
        context.dataStore.edit { it[lastSyncKey] = time }
    }
}
