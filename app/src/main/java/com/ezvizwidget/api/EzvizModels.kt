package com.ezvizwidget.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginResponse(
    val meta: Meta,
    val loginSession: LoginSession? = null,
    val loginArea: LoginArea? = null,
    val loginUser: LoginUser? = null,
)

@Serializable
data class Meta(val code: Int, val message: String = "")

@Serializable
data class LoginSession(
    val sessionId: String,
    val rfSessionId: String,
)

@Serializable
data class LoginArea(val apiDomain: String)

@Serializable
data class LoginUser(val username: String)

@Serializable
data class PageListResponse(
    val meta: Meta,
    val deviceInfos: List<DeviceInfo> = emptyList(),
    @SerialName("SWITCH") val switches: Map<String, List<DeviceSwitch>> = emptyMap(),
    @SerialName("STATUS") val statuses: Map<String, DeviceStatus> = emptyMap(),
)

@Serializable
data class DeviceInfo(
    val deviceSerial: String,
    val name: String = "",
)

@Serializable
data class DeviceSwitch(
    val type: Int,
    val enable: Boolean,
)

@Serializable
data class DeviceStatus(
    val isEncrypt: Int = 0,
    val globalStatus: Int = 0,
    val alarmSoundMode: Int = -1,
)

@Serializable
data class ApiResponse(val meta: Meta)

data class CameraState(
    val serial: String,
    val ezvizName: String,
    val lightNotificationOn: Boolean,
    val alarmSoundOn: Boolean,
    val defenceOn: Boolean,
)
