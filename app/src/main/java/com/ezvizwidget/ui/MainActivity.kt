package com.ezvizwidget.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.ezvizwidget.EzvizApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            EzvizWidgetTheme {
                val app = EzvizApp.instance
                var isLoggedIn by remember { mutableStateOf(app.credentialStore.isLoggedIn) }

                if (isLoggedIn) {
                    CameraListScreen()
                } else {
                    LoginScreen(onLoginSuccess = { isLoggedIn = true })
                }
            }
        }
    }
}
