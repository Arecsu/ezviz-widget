package com.ezvizwidget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore("widget_state")

class WidgetStateStore(private val context: Context) {

    suspend fun bindWidget(widgetId: Int, serial: String) {
        context.widgetDataStore.edit { prefs ->
            prefs[stringPreferencesKey("widget_${widgetId}_serial")] = serial
        }
    }

    suspend fun getWidgetSerial(widgetId: Int): String? {
        val prefs = context.widgetDataStore.data.first()
        return prefs[stringPreferencesKey("widget_${widgetId}_serial")]
    }

    suspend fun setWidgetState(widgetId: Int, isOn: Boolean) {
        context.widgetDataStore.edit { prefs ->
            prefs[booleanPreferencesKey("widget_${widgetId}_on")] = isOn
        }
    }

    suspend fun getWidgetState(widgetId: Int): Boolean {
        val prefs = context.widgetDataStore.data.first()
        return prefs[booleanPreferencesKey("widget_${widgetId}_on")] ?: false
    }

    fun widgetStateFlow(widgetId: Int): Flow<Boolean> =
        context.widgetDataStore.data.map { prefs ->
            prefs[booleanPreferencesKey("widget_${widgetId}_on")] ?: false
        }

    suspend fun updateStateBySerial(serial: String, isOn: Boolean) {
        context.widgetDataStore.edit { prefs ->
            prefs.asMap().forEach { (key, value) ->
                if (key.name.endsWith("_serial") && value == serial) {
                    val widgetId = key.name.removePrefix("widget_").removeSuffix("_serial").toIntOrNull()
                    if (widgetId != null) {
                        prefs[booleanPreferencesKey("widget_${widgetId}_on")] = isOn
                    }
                }
            }
        }
    }

    suspend fun removeWidget(widgetId: Int) {
        context.widgetDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("widget_${widgetId}_serial"))
            prefs.remove(booleanPreferencesKey("widget_${widgetId}_on"))
        }
    }
}
