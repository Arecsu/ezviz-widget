package com.ezvizwidget.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

class EzvizApiClient {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val authInterceptor = AuthInterceptor()
    private val client = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private var apiUrl = "apiieu.ezvizlife.com"
    private var sessionId = ""
    private var rfSessionId = ""
    private var featureCode = ""

    suspend fun login(account: String, passwordMd5: String, storedFeatureCode: String?): LoginResult {
        featureCode = storedFeatureCode ?: md5(UUID.randomUUID().toString())
        authInterceptor.featureCode = featureCode
        authInterceptor.sessionId = ""

        return withContext(Dispatchers.IO) {
            doLogin(account, passwordMd5)
        }
    }

    suspend fun getDevices(): List<CameraState> = withContext(Dispatchers.IO) {
        val url = "https://$apiUrl/v3/userdevices/v1/resources/pagelist" +
                "?groupId=-1&limit=30&offset=0&filter=SWITCH,STATUS"
        val request = Request.Builder().url(url).get().build()
        val body = execute(request)
        val response = json.decodeFromString<PageListResponse>(body)
        if (response.meta.code != 200) error("pagelist failed: ${response.meta}")

        response.deviceInfos.map { dev ->
            val serial = dev.deviceSerial
            val switches = response.switches[serial] ?: emptyList()
            val status = response.statuses[serial]
            val lightNotification = switches.firstOrNull { it.type == 301 }?.enable ?: false
            val sound = status?.alarmSoundMode?.let { it != 2 && it != -1 } ?: false
            val defence = (status?.globalStatus ?: 0) != 0
            CameraState(
                serial = serial,
                ezvizName = dev.name,
                lightNotificationOn = lightNotification,
                alarmSoundOn = sound,
                defenceOn = defence,
            )
        }
    }

    suspend fun toggleLightNotification(serial: String, enable: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            doToggleLightNotification(serial, if (enable) 1 else 0)
            true
        } catch (e: Exception) {
            if (e is SessionExpiredException) throw e
            false
        }
    }

    suspend fun toggleAlarmSound(serial: String, enable: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            doToggleAlarmSound(serial, enable)
            true
        } catch (e: Exception) {
            if (e is SessionExpiredException) throw e
            false
        }
    }

    suspend fun toggleDefence(serial: String, enable: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            doToggleDefence(serial, if (enable) 1 else 0)
            true
        } catch (e: Exception) {
            if (e is SessionExpiredException) throw e
            false
        }
    }

    fun restoreSession(
        storedApiUrl: String,
        storedSessionId: String,
        storedRfSessionId: String,
        storedFeatureCode: String,
    ) {
        apiUrl = storedApiUrl
        sessionId = storedSessionId
        rfSessionId = storedRfSessionId
        featureCode = storedFeatureCode
        authInterceptor.sessionId = storedSessionId
        authInterceptor.featureCode = storedFeatureCode
    }

    private fun doLogin(account: String, passwordMd5: String): LoginResult {
        val formBody = FormBody.Builder()
            .add("account", account)
            .add("password", passwordMd5)
            .add("featureCode", featureCode)
            .add("msgType", "0")
            .add("cuName", "SGFzc2lv")
            .build()

        val request = Request.Builder()
            .url("https://$apiUrl/v3/users/login/v5")
            .post(formBody)
            .build()

        val body = client.newCall(request).execute().use { resp ->
            resp.body?.string() ?: error("Empty login response")
        }
        val response = json.decodeFromString<LoginResponse>(body)

        return when (response.meta.code) {
            200 -> {
                val session = response.loginSession!!
                sessionId = session.sessionId
                rfSessionId = session.rfSessionId
                apiUrl = response.loginArea!!.apiDomain
                authInterceptor.sessionId = sessionId
                LoginResult.Success(
                    sessionId = sessionId,
                    rfSessionId = rfSessionId,
                    apiUrl = apiUrl,
                    featureCode = featureCode,
                )
            }
            1100 -> {
                apiUrl = response.loginArea!!.apiDomain
                doLogin(account, passwordMd5)
            }
            1013 -> LoginResult.Error("Incorrect email address")
            1014 -> LoginResult.Error("Incorrect password")
            1015 -> LoginResult.Error("Account is locked")
            else -> LoginResult.Error("Login failed: ${response.meta.message} (${response.meta.code})")
        }
    }

    private fun doToggleLightNotification(serial: String, enable: Int) {
        val url = "https://$apiUrl/v3/devices/$serial/0/$enable/301/switchStatus"
        val request = Request.Builder().url(url).put(FormBody.Builder().build()).build()
        val body = execute(request)
        val resp = json.decodeFromString<ApiResponse>(body)
        if (resp.meta.code != 200) error("light_notification failed: ${resp.meta}")
    }

    private fun doToggleAlarmSound(serial: String, enable: Boolean) {
        val formBody = FormBody.Builder()
            .add("enable", if (enable) "1" else "0")
            .add("soundType", if (enable) "1" else "2")
            .add("voiceId", "0")
            .add("deviceSerial", serial)
            .build()
        val url = "https://$apiUrl/v3/devices/$serial/alarm/sound"
        val request = Request.Builder().url(url).put(formBody).build()
        val body = execute(request)
        val resp = json.decodeFromString<ApiResponse>(body)
        if (resp.meta.code != 200) error("alarm_sound failed: ${resp.meta}")
    }

    private fun doToggleDefence(serial: String, enable: Int) {
        val formBody = FormBody.Builder()
            .add("type", "Global")
            .add("status", enable.toString())
            .add("actor", "V")
            .build()
        val url = "https://$apiUrl/v3/devices/$serial/1/changeDefenceStatusReq"
        val request = Request.Builder().url(url).put(formBody).build()
        val body = execute(request)
        val resp = json.decodeFromString<ApiResponse>(body)
        if (resp.meta.code != 200) error("defence failed: ${resp.meta}")
    }

    private fun execute(request: Request): String {
        val resp = client.newCall(request).execute()
        val body = resp.body?.string() ?: ""
        if (resp.code == 401 || body.contains("\"code\":401") || body.contains("\"code\":403")) {
            throw SessionExpiredException("Session expired")
        }
        return body
    }

    companion object {
        fun md5(input: String): String {
            val digest = MessageDigest.getInstance("MD5")
            return digest.digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }
}

sealed class LoginResult {
    data class Success(
        val sessionId: String,
        val rfSessionId: String,
        val apiUrl: String,
        val featureCode: String,
    ) : LoginResult()

    data class Error(val message: String) : LoginResult()
}

class SessionExpiredException(message: String) : Exception(message)
