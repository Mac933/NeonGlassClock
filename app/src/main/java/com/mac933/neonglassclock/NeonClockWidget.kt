package com.mac933.neonglassclock

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.RemoteViews

class NeonClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra("level", -1) ?: -1
        val scale = (batteryIntent?.getIntExtra("scale", 100) ?: 100).coerceAtLeast(1)
        val status = batteryIntent?.getIntExtra("status", 0) ?: 0
        val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else -1
        ids.forEach { update(context, manager, it, pct, status) }
    }

    private fun batteryColor(percent: Int): Int {
        val p = percent.coerceIn(0, 100)
        return if (p <= 50) {
            val t = p / 50f
            Color.rgb(255, (220 * t).toInt(), 0)
        } else {
            val t = (p - 50) / 50f
            Color.rgb((255 - 195 * t).toInt(), 220, (90 * t).toInt())
        }
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int, pct: Int, status: Int) {
        val views = RemoteViews(context.packageName, R.layout.neon_clock_widget)
        views.setTextViewText(R.id.battery_percent, if (pct >= 0) "$pct%" else "--%")
        views.setProgressBar(R.id.battery_bar, 100, pct.coerceAtLeast(0), false)
        if (pct >= 0) views.setColorStateList(R.id.battery_bar, "setProgressTintList", ColorStateList.valueOf(batteryColor(pct)))
        val charging = status == 2 || status == 5
        views.setTextViewText(R.id.charging_status, if (charging) "⚡" else "")
        views.setTextColor(R.id.charging_status, if (charging) Color.rgb(120, 245, 255) else Color.TRANSPARENT)
        manager.updateAppWidget(id, views)
    }
}
