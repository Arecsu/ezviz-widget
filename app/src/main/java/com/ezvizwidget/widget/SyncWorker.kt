package com.ezvizwidget.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.datastore.preferences.core.Preferences
import androidx.work.*
import com.ezvizwidget.EzvizApp
import com.ezvizwidget.api.LoginResult
import com.ezvizwidget.api.SessionExpiredException
import java.util.concurrent.TimeUnit

class SyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = EzvizApp.instance
        if (!app.credentialStore.isLoggedIn) return Result.failure()

        try {
            syncWidgets(app)
            return Result.success()
        } catch (e: SessionExpiredException) {
            val creds = app.credentialStore
            val loginResult = app.apiClient.login(creds.account, creds.passwordMd5, creds.featureCode)
            if (loginResult is LoginResult.Success) {
                creds.sessionId = loginResult.sessionId
                creds.rfSessionId = loginResult.rfSessionId
                creds.apiUrl = loginResult.apiUrl
                syncWidgets(app)
                return Result.success()
            }
            return Result.failure()
        } catch (e: Exception) {
            return Result.retry()
        }
    }

    private suspend fun syncWidgets(app: EzvizApp) {
        val devices = app.apiClient.getDevices()
        val deviceMap = devices.associateBy { it.serial }

        val manager = GlanceAppWidgetManager(applicationContext)
        val glanceIds = manager.getGlanceIds(EzvizWidget::class.java)

        for (glanceId in glanceIds) {
            try {
                val prefs = getAppWidgetState<Preferences>(applicationContext, PreferencesGlanceStateDefinition, glanceId)
                val serial = prefs[stringPreferencesKey("serial")] ?: continue
                val device = deviceMap[serial] ?: continue

                updateAppWidgetState(applicationContext, glanceId) { mutablePrefs ->
                    mutablePrefs[booleanPreferencesKey("defenceOn")] = device.defenceOn
                    mutablePrefs[booleanPreferencesKey("soundOn")] = device.alarmSoundOn
                    mutablePrefs[booleanPreferencesKey("lightOn")] = device.lightNotificationOn
                }
                EzvizWidget().update(applicationContext, glanceId)
            } catch (_: Exception) {}
        }
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    "ezviz_sync",
                    ExistingPeriodicWorkPolicy.REPLACE,
                    request,
                )
        }
    }
}
