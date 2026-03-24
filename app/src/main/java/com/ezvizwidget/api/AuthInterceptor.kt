package com.ezvizwidget.api

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {

    @Volatile
    var sessionId: String = ""

    @Volatile
    var featureCode: String = ""

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder().apply {
            header("sessionId", sessionId)
            header("featureCode", featureCode)
            header("clientType", "3")
            header("osVersion", "")
            header("clientVersion", "")
            header("netType", "WIFI")
            header("customno", "1000001")
            header("ssid", "")
            header("clientNo", "web_site")
            header("appId", "ys7")
            header("language", "en_GB")
            header("lang", "en")
            header("User-Agent", "okhttp/3.12.1")
        }.build()
        return chain.proceed(request)
    }
}
