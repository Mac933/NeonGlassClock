package com.mac933.neonglassclock

import android.app.PendingIntent
import android.app.AlarmManager
import android.os.SystemClock
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.BitmapFactory
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import java.io.File

class NeonClockWidget : AppWidgetProvider() {
    companion object {
        private const val ACTION_REFRESH_BATTERY = "com.mac933.neonglassclock.ACTION_REFRESH_BATTERY"
        private const val BATTERY_REFRESH_INTERVAL_MS = 60 * 1000L
        private const val BATTERY_REFRESH_REQUEST = 9401
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refreshWidgets(context, manager, ids)
        scheduleBatteryRefresh(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            context.getSharedPreferences("widget_settings_" + id, Context.MODE_PRIVATE).edit().clear().apply()
            File(context.filesDir, "battery_" + id + ".png").delete()
            File(context.filesDir, "design_reference_" + id + ".png").delete()
        }
        super.onDeleted(context, appWidgetIds)
        val manager = AppWidgetManager.getInstance(context)
        if (manager.getAppWidgetIds(ComponentName(context, NeonClockWidget::class.java)).isEmpty()) {
            cancelBatteryRefresh(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_POWER_CONNECTED || intent.action ==
            Intent.ACTION_POWER_DISCONNECTED || intent.action == ACTION_REFRESH_BATTERY) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NeonClockWidget::class.java))
            if (ids.isNotEmpty()) {
                refreshWidgets(context, manager, ids)
                scheduleBatteryRefresh(context)
            } else cancelBatteryRefresh(context)
        }
    }

    // Lightweight one-shot alarm; no foreground service or permanent process.
    // Android may defer it during Doze, but while awake it refreshes about every five minutes.
    private fun scheduleBatteryRefresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        if (manager.getAppWidgetIds(ComponentName(context, NeonClockWidget::class.java)).isEmpty()) {
            cancelBatteryRefresh(context)
            return
        }
        val intent = Intent(context, NeonClockWidget::class.java).setAction(ACTION_REFRESH_BATTERY)
        val pending = PendingIntent.getBroadcast(context, BATTERY_REFRESH_REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME,
            SystemClock.elapsedRealtime() + BATTERY_REFRESH_INTERVAL_MS, pending)
    }

    private fun cancelBatteryRefresh(context: Context) {
        val intent = Intent(context, NeonClockWidget::class.java).setAction(ACTION_REFRESH_BATTERY)
        val pending = PendingIntent.getBroadcast(context, BATTERY_REFRESH_REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }

    private fun prefsFor(context: Context, id: Int) =
        context.getSharedPreferences("widget_settings_$id", Context.MODE_PRIVATE)

    private fun refreshWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra("level", -1) ?: -1
        val scale = (battery?.getIntExtra("scale", 100) ?: 100).coerceAtLeast(1)
        val status = battery?.getIntExtra("status", 0) ?: 0
        val percent = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else -1
        ids.forEach { id ->
            val prefs = prefsFor(context, id)
            if (!prefs.contains("clock_size")) {
                val legacy = context.getSharedPreferences("widget_settings", Context.MODE_PRIVATE)
                prefs.edit()
                    .putInt("clock_size", legacy.getInt("clock_size", 58))
                    .putInt("color_mode", legacy.getInt("color_mode", 0))
                    .putInt("alignment", legacy.getInt("alignment", 1))
                    .putInt("offset_x", legacy.getInt("offset_x", 0))
                    .putInt("offset_y", legacy.getInt("offset_y", 0))
                    .putString("caption", legacy.getString("caption", ""))
                    .apply()
            }
            update(context, manager, id, percent, status)
        }
    }

    private fun batteryColor(percent: Int): Int {
        val p = percent.coerceIn(0, 100)
        return when {
            p < 25 -> Color.rgb(255, 45 + (p * 2), 35)
            p < 60 -> Color.rgb(255, 180 + (p - 25), 20)
            else -> Color.rgb((180 - (p - 60) * 4).coerceAtLeast(0), 235, 75 + ((p - 60) * 3).coerceAtMost(60))
        }
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int, percent: Int, status: Int) {
        val prefs = prefsFor(context, id)
        val views = RemoteViews(context.packageName, R.layout.neon_clock_widget)
        val size = prefs.getInt("clock_size", 58).coerceIn(30, 96).toFloat()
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
        views.setTextColor(R.id.time_colon, prefs.getInt("colon_color", if (mode == 2) Color.LTGRAY else Color.rgb(183, 124, 255)))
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
        views.setViewPadding(R.id.clock_group,
            if (offsetX > 0) xPx else 0, if (offsetY > 0) yPx else 0,
            if (offsetX < 0) xPx else 0, if (offsetY < 0) yPx else 0)

        val dateFormat = prefs.getString("date_format", "EEE, d MMM") ?: "EEE, d MMM"
        views.setCharSequence(R.id.date_text, "setFormat24Hour", dateFormat)
        views.setCharSequence(R.id.date_text, "setFormat12Hour", dateFormat)
        views.setTextColor(R.id.date_text, prefs.getInt("date_color", Color.rgb(211,139,255)))
        views.setTextViewTextSize(R.id.date_text, 2, prefs.getInt("date_size", 16).coerceIn(10,24).toFloat())

        val caption = prefs.getString("caption", "") ?: ""
        views.setTextViewText(R.id.custom_caption, caption)
        views.setViewVisibility(R.id.custom_caption, if (caption.isBlank()) View.GONE else View.VISIBLE)

        val opacity = prefs.getInt("glass_opacity", 92).coerceIn(0,100)
        val glassColor = prefs.getInt("glass_color", Color.rgb(13, 8, 29))
        val radius = prefs.getInt("glass_radius", 22).coerceIn(0,40).toFloat() * density
        val glass = WidgetArt.glass(480, 240, glassColor, opacity, radius * (480f / (context.resources.displayMetrics.widthPixels.coerceAtLeast(1))), prefs.getBoolean("glass_border", true))
        views.setImageViewBitmap(R.id.glass_background, glass)

        val batteryStyle = prefs.getInt("battery_style", 0).coerceIn(0,50)
        views.setTextViewText(R.id.battery_percent, if (percent >= 0) "$percent%" else "--%")
        views.setTextColor(R.id.battery_percent, if (batteryStyle == 50) Color.WHITE else prefs.getInt("battery_percent_color", Color.WHITE))
        views.setTextViewTextSize(R.id.battery_percent, 2, prefs.getInt("battery_percent_size", 22).coerceIn(12,30).toFloat())
        val charging = status == 2 || status == 5
        val customBatteryColor = prefs.getInt("battery_color_1", prefs.getInt("battery_color", batteryColor(percent.coerceAtLeast(0))))
        val batteryColor2 = prefs.getInt("battery_color_2", Color.rgb(183, 124, 255))
        val batteryColor3 = prefs.getInt("battery_color_3", Color.rgb(255, 70, 190))
        val batteryColorMode = prefs.getInt("battery_color_mode", 0).coerceIn(0, 4)
        val batterySize = prefs.getInt("battery_size", 48).coerceIn(20, 160)
        val batteryOffsetX = prefs.getInt("battery_offset_x", 0).coerceIn(-36, 36)
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val portraitReference = batteryStyle == 50 && !File(context.filesDir, "battery_" + id + ".png").exists()
            val imageWidth = if (portraitReference) batterySize * 2 / 3f else batterySize.toFloat()
            val imageHeight = if (portraitReference) batterySize.toFloat() else batterySize * 2 / 3f
            views.setViewLayoutWidth(R.id.battery_visual, imageWidth, android.util.TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(R.id.battery_visual, imageHeight, android.util.TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutWidth(R.id.battery_group, maxOf(68f, imageWidth + 12f), android.util.TypedValue.COMPLEX_UNIT_DIP)
        }
        views.setFloat(R.id.battery_group, "setTranslationX", batteryOffsetX * density)
        val customBattery = File(context.filesDir, "battery_" + id + ".png")
        val batteryBitmap = if (customBattery.exists()) {
            val imported = BitmapFactory.decodeFile(customBattery.absolutePath)
            if (imported == null) {
                WidgetArt.batteryColored(144, 96, percent.coerceAtLeast(0), batteryStyle, customBatteryColor, batteryColor2, batteryColor3, batteryColorMode, charging)
            } else if (prefs.getInt("battery_image_mode", 0) == 1) {
                WidgetArt.batteryFromMaskColored(imported, percent.coerceAtLeast(0), customBatteryColor, batteryColor2, batteryColor3, batteryColorMode, prefs.getInt("battery_fill_direction", 0))
            } else {
                imported
            }
        } else {
            WidgetArt.batteryColored(144, 96, percent.coerceAtLeast(0), batteryStyle, customBatteryColor, batteryColor2, batteryColor3, batteryColorMode, charging)
        }
        views.setImageViewBitmap(R.id.battery_visual, batteryBitmap)
        views.setTextViewText(R.id.battery_icon, "⚡")
        views.setViewVisibility(R.id.battery_icon, if (charging && batteryStyle != 50) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.charging_status, if (charging && batteryStyle != 50) "Charging" else "")
        views.setViewVisibility(R.id.charging_status, if (charging && batteryStyle != 50) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.reference_charging_text, if (charging) "Charging" else "Battery")
        // Reference design keeps the lower label and neon divider visible even when unplugged.
        views.setViewVisibility(R.id.reference_charging_row, if (batteryStyle == 50) View.VISIBLE else View.GONE)

        val edit = PendingIntent.getActivity(
            context, id, Intent(context, EditorActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Apply the same editor action to the root and visible content; some launchers
        // do not reliably dispatch clicks from nested RemoteViews containers.
        listOf(
            R.id.widget_root, R.id.widget_content, R.id.time_row, R.id.clock_group,
            R.id.time_hours, R.id.time_colon, R.id.time_minutes, R.id.date_text,
            R.id.battery_visual, R.id.battery_percent, R.id.reference_charging_row,
            R.id.reference_charging_text, R.id.custom_caption
        ).forEach { views.setOnClickPendingIntent(it, edit) }
        manager.updateAppWidget(id, views)
    }
}
