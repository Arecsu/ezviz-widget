package com.ezvizwidget

import android.app.Application
import com.ezvizwidget.api.EzvizApiClient
import com.ezvizwidget.data.CameraRepository
import com.ezvizwidget.data.CredentialStore
import com.ezvizwidget.data.WidgetStateStore

class EzvizApp : Application() {

    lateinit var credentialStore: CredentialStore
        private set
    lateinit var cameraRepository: CameraRepository
        private set
    lateinit var widgetStateStore: WidgetStateStore
        private set
    lateinit var apiClient: EzvizApiClient
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        credentialStore = CredentialStore(this)
        cameraRepository = CameraRepository(this)
        widgetStateStore = WidgetStateStore(this)
        apiClient = EzvizApiClient()

        if (credentialStore.isLoggedIn && credentialStore.sessionId.isNotBlank()) {
            apiClient.restoreSession(
                storedApiUrl = credentialStore.apiUrl,
                storedSessionId = credentialStore.sessionId,
                storedRfSessionId = credentialStore.rfSessionId,
                storedFeatureCode = credentialStore.featureCode,
            )
        }

        if (credentialStore.isLoggedIn) {
            com.ezvizwidget.widget.SyncWorker.schedule(this)
        }
    }

    companion object {
        lateinit var instance: EzvizApp
            private set
    }
}
