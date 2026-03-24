package com.ezvizwidget.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

class CredentialStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            "ezviz_credentials",
            masterKey,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    var account: String
        get() = prefs.getString("account", "") ?: ""
        set(value) = prefs.edit().putString("account", value).apply()

    var passwordMd5: String
        get() = prefs.getString("password_md5", "") ?: ""
        set(value) = prefs.edit().putString("password_md5", value).apply()

    var sessionId: String
        get() = prefs.getString("session_id", "") ?: ""
        set(value) = prefs.edit().putString("session_id", value).apply()

    var rfSessionId: String
        get() = prefs.getString("rf_session_id", "") ?: ""
        set(value) = prefs.edit().putString("rf_session_id", value).apply()

    var apiUrl: String
        get() = prefs.getString("api_url", "") ?: ""
        set(value) = prefs.edit().putString("api_url", value).apply()

    var featureCode: String
        get() = prefs.getString("feature_code", "") ?: ""
        set(value) = prefs.edit().putString("feature_code", value).apply()

    val isLoggedIn: Boolean get() = account.isNotBlank() && passwordMd5.isNotBlank()

    fun saveLoginResult(
        account: String,
        passwordMd5: String,
        sessionId: String,
        rfSessionId: String,
        apiUrl: String,
        featureCode: String,
    ) {
        this.account = account
        this.passwordMd5 = passwordMd5
        this.sessionId = sessionId
        this.rfSessionId = rfSessionId
        this.apiUrl = apiUrl
        this.featureCode = featureCode
    }

    fun clear() = prefs.edit().clear().apply()
}
