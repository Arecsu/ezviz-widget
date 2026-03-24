package com.ezvizwidget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.cameraDataStore: DataStore<Preferences> by preferencesDataStore("cameras")

@Serializable
data class CameraConfig(
    val serial: String,
    val ezvizName: String,
    val customName: String,
    val enabled: Boolean,
)

class CameraRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val camerasKey = stringPreferencesKey("camera_configs")

    val camerasFlow: Flow<List<CameraConfig>> = context.cameraDataStore.data.map { prefs ->
        val raw = prefs[camerasKey] ?: "[]"
        json.decodeFromString<List<CameraConfig>>(raw)
    }

    suspend fun getCameras(): List<CameraConfig> = camerasFlow.first()

    suspend fun saveCameras(cameras: List<CameraConfig>) {
        context.cameraDataStore.edit { prefs ->
            prefs[camerasKey] = json.encodeToString(cameras)
        }
    }

    suspend fun getEnabledCameras(): List<CameraConfig> =
        getCameras().filter { it.enabled }

    suspend fun getCameraBySerial(serial: String): CameraConfig? =
        getCameras().firstOrNull { it.serial == serial }
}
