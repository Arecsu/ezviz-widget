package com.ezvizwidget.widget

import androidx.glance.appwidget.GlanceAppWidgetReceiver

class EzvizWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = EzvizWidget()
}
