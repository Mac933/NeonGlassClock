package com.mac933.neonglassclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews

class NeonClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refreshWidgets(context, manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_POWER_CONNECTED ||
            intent.action == Intent.ACTION_POWER_DISCONNECTED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, NeonClockWidget::class.java))
            refreshWidgets(context, manager, ids)
        }
    }

    private fun refreshWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra("level", -1) ?: -1
        val scale = (battery?.getIntExtra("scale", 100) ?: 100).coerceAtLeast(1)
        val status = battery?.getIntExtra("status", 0) ?: 0
        val percent = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else -1
        ids.forEach { update(context, manager, it, percent, status) }
    }

    private fun batteryColor(percent: Int): Int {
        val p = percent.coerceIn(0, 100)
        return if (p <= 50) {
            Color.rgb(255, (220 * p / 50f).toInt(), 0)
        } else {
            Color.rgb((255 - 195 * (p - 50) / 50f).toInt(), 220, (90 * (p - 50) / 50f).toInt())
        }
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int, percent: Int, status: Int) {
        val prefs = context.getSharedPreferences("widget_settings", Context.MODE_PRIVATE)
        val views = RemoteViews(context.packageName, R.layout.neon_clock_widget)
        val size = prefs.getInt("clock_size", 58).coerceIn(34, 88).toFloat()
        val mode = prefs.getInt("color_mode", 0)
        val alignment = prefs.getInt("alignment", 1)
        val hoursColor = when (mode) {
            1 -> Color.rgb(255, 65, 200)
            2 -> Color.WHITE
            else -> Color.rgb(210, 43, 255)
        }
        val minutesColor = when (mode) {
            1 -> Color.rgb(75, 145, 255)
            2 -> Color.WHITE
            else -> Color.rgb(32, 217, 255)
        }
        views.setTextViewTextSize(R.id.time_hours, 2, size)
        views.setTextViewTextSize(R.id.time_colon, 2, size)
        views.setTextViewTextSize(R.id.time_minutes, 2, size)
        views.setTextColor(R.id.time_hours, hoursColor)
        views.setTextColor(R.id.time_minutes, minutesColor)
        views.setTextColor(R.id.time_colon, if (mode == 2) Color.LTGRAY else Color.rgb(183, 124, 255))
        val gravity = when (alignment) {
            0 -> Gravity.CENTER_VERTICAL or Gravity.LEFT
            2 -> Gravity.CENTER_VERTICAL or Gravity.RIGHT
            else -> Gravity.CENTER
        }
        views.setInt(R.id.clock_group, "setGravity", gravity)
        val offsetX = prefs.getInt("offset_x", 0).coerceIn(-30, 30)
        val offsetY = prefs.getInt("offset_y", 0).coerceIn(-20, 20)
        val density = context.resources.displayMetrics.density
        val xPx = (kotlin.math.abs(offsetX) * density).toInt()
        val yPx = (kotlin.math.abs(offsetY) * density).toInt()
        views.setViewPadding(
            R.id.clock_group,
            if (offsetX > 0) xPx else 0,
            if (offsetY > 0) yPx else 0,
            if (offsetX < 0) xPx else 0,
            if (offsetY < 0) yPx else 0
        )

        val caption = prefs.getString("caption", "") ?: ""
        views.setTextViewText(R.id.custom_caption, caption)
        views.setViewVisibility(R.id.custom_caption, if (caption.isBlank()) View.GONE else View.VISIBLE)

        views.setTextViewText(R.id.battery_percent, if (percent >= 0) "$percent%" else "--%")
        val charging = status == 2 || status == 5
        views.setTextViewText(R.id.battery_icon, if (charging) "⚡" else "▰")
        views.setTextColor(R.id.battery_icon, if (charging) Color.rgb(255, 205, 45) else batteryColor(percent.coerceAtLeast(0)))
        views.setProgressBar(R.id.battery_progress, 100, percent.coerceAtLeast(0), false)
        if (Build.VERSION.SDK_INT >= 31) {
            views.setColorStateList(
                R.id.battery_progress,
                "setProgressTintList",
                ColorStateList.valueOf(batteryColor(percent.coerceAtLeast(0)))
            )
        }
        views.setTextViewText(R.id.charging_status, if (charging) "Charging" else "")
        views.setViewVisibility(R.id.charging_status, if (charging) View.VISIBLE else View.GONE)

        val edit = PendingIntent.getActivity(
            context, id, Intent(context, EditorActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.time_row, edit)
        views.setOnClickPendingIntent(R.id.battery_icon, edit)
        views.setOnClickPendingIntent(R.id.battery_percent, edit)
        manager.updateAppWidget(id, views)
    }
}
