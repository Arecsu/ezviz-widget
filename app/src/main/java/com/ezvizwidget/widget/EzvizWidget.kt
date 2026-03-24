package com.ezvizwidget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.ezvizwidget.EzvizApp
import com.ezvizwidget.R

class EzvizWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            WidgetContent()
        }
    }

    @Composable
    private fun WidgetContent() {
        val prefs = currentState<Preferences>()
        val cameraName = prefs[stringPreferencesKey("cameraName")] ?: "Camera"
        val serial = prefs[stringPreferencesKey("serial")] ?: ""
        val defenceOn = prefs[booleanPreferencesKey("defenceOn")] ?: false
        val soundOn = prefs[booleanPreferencesKey("soundOn")] ?: false
        val lightOn = prefs[booleanPreferencesKey("lightOn")] ?: false

        val surfaceColor = ColorProvider(
            day = Color(0xFFF5F5F5),
            night = Color(0xFF1E1E1E),
        )
        val headerTextColor = ColorProvider(
            day = Color(0xFF212121),
            night = Color(0xFFE0E0E0),
        )
        val refreshIconColor = ColorProvider(
            day = Color(0xFF757575),
            night = Color(0xFF9E9E9E),
        )

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(16.dp)
                .background(surfaceColor)
                .padding(12.dp),
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                // Header row: camera name + refresh
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = cameraName,
                        style = TextStyle(
                            color = headerTextColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Image(
                        provider = ImageProvider(R.drawable.ic_refresh),
                        contentDescription = null,
                        modifier = GlanceModifier
                            .size(18.dp)
                            .clickable(
                                actionRunCallback<RefreshAction>(
                                    actionParametersOf(
                                        ActionParameters.Key<String>("serial") to serial,
                                    )
                                )
                            ),
                        colorFilter = ColorFilter.tint(refreshIconColor),
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Three feature columns
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FeatureColumn(
                        isOn = defenceOn,
                        iconRes = R.drawable.ic_shield,
                        label = if (defenceOn) "Armed" else "Disarmed",
                        onColor = Color(0xFF1565C0),
                        onColorNight = Color(0xFF1976D2),
                        serial = serial,
                        featureType = "defence",
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    FeatureColumn(
                        isOn = soundOn,
                        iconRes = R.drawable.ic_volume,
                        label = if (soundOn) "Sound" else "Sound",
                        onColor = Color(0xFFE65100),
                        onColorNight = Color(0xFFEF6C00),
                        serial = serial,
                        featureType = "sound",
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    FeatureColumn(
                        isOn = lightOn,
                        iconRes = R.drawable.ic_lightbulb,
                        label = if (lightOn) "Light" else "Light",
                        onColor = Color(0xFFF9A825),
                        onColorNight = Color(0xFFFBC02D),
                        serial = serial,
                        featureType = "light",
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
        }
    }

    @Composable
    private fun FeatureColumn(
        isOn: Boolean,
        iconRes: Int,
        label: String,
        onColor: Color,
        onColorNight: Color,
        serial: String,
        featureType: String,
        modifier: GlanceModifier,
    ) {
        val bgColor = if (isOn) {
            ColorProvider(day = onColor, night = onColorNight)
        } else {
            ColorProvider(day = Color(0xFFE0E0E0), night = Color(0xFF3A3A3A))
        }

        val iconTint = if (isOn) {
            ColorProvider(day = Color.White, night = Color.White)
        } else {
            ColorProvider(day = Color(0xFF757575), night = Color(0xFF9E9E9E))
        }

        val labelColor = if (isOn) {
            ColorProvider(day = Color.White, night = Color.White)
        } else {
            ColorProvider(day = Color(0xFF616161), night = Color(0xFFBDBDBD))
        }

        Box(
            modifier = modifier
                .fillMaxHeight()
                .cornerRadius(12.dp)
                .background(bgColor)
                .clickable(
                    actionRunCallback<ToggleAction>(
                        actionParametersOf(
                            ActionParameters.Key<String>("serial") to serial,
                            ActionParameters.Key<String>("featureType") to featureType,
                        )
                    )
                )
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = GlanceModifier.fillMaxWidth(),
            ) {
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = label,
                    modifier = GlanceModifier.size(22.dp),
                    colorFilter = ColorFilter.tint(iconTint),
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = label,
                    style = TextStyle(
                        color = labelColor,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

class ToggleAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val serial = parameters[ActionParameters.Key<String>("serial")] ?: return
        val featureType = parameters[ActionParameters.Key<String>("featureType")] ?: return

        val prefKey = when (featureType) {
            "defence" -> booleanPreferencesKey("defenceOn")
            "sound" -> booleanPreferencesKey("soundOn")
            "light" -> booleanPreferencesKey("lightOn")
            else -> return
        }

        // Optimistic flip
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[prefKey] ?: false
            prefs[prefKey] = !current
        }
        EzvizWidget().update(context, glanceId)

        val glancePrefs = getAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, glanceId)
        val enable = glancePrefs[prefKey] ?: false
        val widgetId = glanceId.hashCode()

        ToggleWorker.enqueue(context, serial, featureType, enable, widgetId)
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val serial = parameters[ActionParameters.Key<String>("serial")] ?: return
        val app = EzvizApp.instance

        try {
            val devices = app.apiClient.getDevices()
            val device = devices.firstOrNull { it.serial == serial } ?: return
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[booleanPreferencesKey("defenceOn")] = device.defenceOn
                prefs[booleanPreferencesKey("soundOn")] = device.alarmSoundOn
                prefs[booleanPreferencesKey("lightOn")] = device.lightNotificationOn
            }
            EzvizWidget().update(context, glanceId)
        } catch (_: Exception) {}
    }
}
