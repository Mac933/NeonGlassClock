package com.mac933.neonglassclock

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.widget.RemoteViews

class NeonClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra("level", -1) ?: -1
        val scale = (batteryIntent?.getIntExtra("scale", 100) ?: 100).coerceAtLeast(1)
        val status = batteryIntent?.getIntExtra("status", 0) ?: 0
        val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else -1
        ids.forEach { update(context, manager, it, Pair(pct, status)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NeonClockWidget::class.java))
            onUpdate(context, manager, ids)
        }
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int, battery: Pair<Int, Int>) {
        val views = RemoteViews(context.packageName, R.layout.neon_clock_widget)
        val pct = battery.first
        val status = battery.second
        views.setTextViewText(R.id.battery_percent, if (pct >= 0) "$pct%" else "--%")
        views.setProgressBar(R.id.battery_bar, 100, pct.coerceAtLeast(0), false)
        val charging = status == 2 || status == 5
        views.setTextViewText(R.id.charging_status, if (charging) "⚡" else "·")
        views.setTextColor(R.id.charging_status, if (charging) Color.rgb(120, 245, 255) else Color.rgb(90, 90, 100))
        manager.updateAppWidget(id, views)
    }
}
