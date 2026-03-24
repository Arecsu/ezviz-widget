package com.ezvizwidget.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.*
import com.ezvizwidget.EzvizApp
import com.ezvizwidget.api.LoginResult
import com.ezvizwidget.api.SessionExpiredException
import java.util.concurrent.TimeUnit

class ToggleWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = EzvizApp.instance
        val serial = inputData.getString("serial") ?: return Result.failure()
        val featureType = inputData.getString("featureType") ?: return Result.failure()
        val enable = inputData.getBoolean("enable", false)
        val widgetId = inputData.getInt("widgetId", -1)

        try {
            val success = executeToggle(app, serial, featureType, enable)
            if (!success) {
                rollback(widgetId, featureType, enable)
                return Result.failure()
            }
            return Result.success()
        } catch (e: SessionExpiredException) {
            val creds = app.credentialStore
            val loginResult = app.apiClient.login(creds.account, creds.passwordMd5, creds.featureCode)
            if (loginResult is LoginResult.Success) {
                creds.sessionId = loginResult.sessionId
                creds.rfSessionId = loginResult.rfSessionId
                creds.apiUrl = loginResult.apiUrl
                val success = executeToggle(app, serial, featureType, enable)
                if (!success) {
                    rollback(widgetId, featureType, enable)
                    return Result.failure()
                }
                return Result.success()
            }
            rollback(widgetId, featureType, enable)
            return Result.failure()
        } catch (e: Exception) {
            rollback(widgetId, featureType, enable)
            return Result.failure()
        }
    }

    private suspend fun executeToggle(app: EzvizApp, serial: String, featureType: String, enable: Boolean): Boolean {
        return when (featureType) {
            "defence" -> app.apiClient.toggleDefence(serial, enable)
            "sound" -> app.apiClient.toggleAlarmSound(serial, enable)
            "light" -> app.apiClient.toggleLightNotification(serial, enable)
            else -> false
        }
    }

    private suspend fun rollback(widgetId: Int, featureType: String, enable: Boolean) {
        if (widgetId >= 0) {
            try {
                val prefKey = when (featureType) {
                    "defence" -> booleanPreferencesKey("defenceOn")
                    "sound" -> booleanPreferencesKey("soundOn")
                    "light" -> booleanPreferencesKey("lightOn")
                    else -> return
                }
                val manager = GlanceAppWidgetManager(applicationContext)
                val glanceId = manager.getGlanceIdBy(widgetId)
                updateAppWidgetState(applicationContext, glanceId) { prefs ->
                    prefs[prefKey] = !enable
                }
                EzvizWidget().update(applicationContext, glanceId)
            } catch (_: Exception) {}
        }
    }

    companion object {
        fun enqueue(context: Context, serial: String, featureType: String, enable: Boolean, widgetId: Int) {
            val data = workDataOf(
                "serial" to serial,
                "featureType" to featureType,
                "enable" to enable,
                "widgetId" to widgetId,
            )
            val request = OneTimeWorkRequestBuilder<ToggleWorker>()
                .setInputData(data)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    "toggle_${serial}_$featureType",
                    ExistingWorkPolicy.REPLACE,
                    request,
                )
        }
    }
}
