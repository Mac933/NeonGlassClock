package com.mac933.neonglassclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.view.Gravity
import android.widget.RemoteViews

class NeonClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra("level", -1) ?: -1
        val scale = (intent?.getIntExtra("scale", 100) ?: 100).coerceAtLeast(1)
        val status = intent?.getIntExtra("status", 0) ?: 0
        val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else -1
        ids.forEach { update(context, manager, it, pct, status) }
    }

    private fun batteryColor(percent: Int): Int {
        val p = percent.coerceIn(0, 100)
        return if (p <= 50) Color.rgb(255, (220 * p / 50f).toInt(), 0)
        else Color.rgb((255 - 195 * (p - 50) / 50f).toInt(), 220, (90 * (p - 50) / 50f).toInt())
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int, pct: Int, status: Int) {
        val prefs = context.getSharedPreferences("widget_settings", Context.MODE_PRIVATE)
        val views = RemoteViews(context.packageName, R.layout.neon_clock_widget)
        val size = prefs.getInt("clock_size", 58).toFloat()
        val mode = prefs.getInt("color_mode", 0)
        val alignment = prefs.getInt("alignment", 1)
        val hoursColor = when (mode) { 1 -> Color.rgb(255, 65, 200); 2 -> Color.WHITE; else -> Color.rgb(210, 43, 255) }
        val minutesColor = when (mode) { 1 -> Color.rgb(75, 145, 255); 2 -> Color.WHITE; else -> Color.rgb(32, 217, 255) }
        views.setTextViewTextSize(R.id.time_hours, 2, size)
        views.setTextViewTextSize(R.id.time_colon, 2, size)
        views.setTextViewTextSize(R.id.time_minutes, 2, size)
        views.setTextColor(R.id.time_hours, hoursColor)
        views.setTextColor(R.id.time_minutes, minutesColor)
        views.setTextColor(R.id.time_colon, if (mode == 2) Color.LTGRAY else Color.rgb(183, 124, 255))
        views.setInt(R.id.time_row, "setGravity", when(alignment) { 0 -> Gravity.CENTER_VERTICAL or Gravity.LEFT; 2 -> Gravity.CENTER_VERTICAL or Gravity.RIGHT; else -> Gravity.CENTER })
        val caption = prefs.getString("caption", "") ?: ""
        views.setTextViewText(R.id.custom_caption, caption)
        views.setViewVisibility(R.id.custom_caption, if (caption.isBlank()) android.view.View.GONE else android.view.View.VISIBLE)
        views.setTextViewText(R.id.battery_percent, if (pct >= 0) "$pct%" else "--%")
        val charging = status == 2 || status == 5
        views.setTextViewText(R.id.battery_icon, if (charging) "⚡" else "▰")
        views.setTextColor(R.id.battery_icon, if (charging) Color.rgb(255, 205, 45) else batteryColor(pct.coerceAtLeast(0)))
        views.setTextViewText(R.id.charging_status, if (charging) "Charging" else "")
        views.setTextColor(R.id.charging_status, if (charging) Color.rgb(225, 255, 55) else Color.TRANSPARENT)
        val edit = PendingIntent.getActivity(context, id, Intent(context, EditorActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.time_row, edit)
        views.setOnClickPendingIntent(R.id.battery_icon, edit)
        views.setOnClickPendingIntent(R.id.battery_percent, edit)
        manager.updateAppWidget(id, views)
    }
}
