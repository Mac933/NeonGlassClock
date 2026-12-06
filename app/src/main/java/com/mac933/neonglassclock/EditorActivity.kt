package com.mac933.neonglassclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.*

class EditorActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("widget_settings", MODE_PRIVATE) }
    private var size = 58
    private var colorMode = 0
    private var alignment = 1
    private var offsetX = 0
    private var offsetY = 0
    private lateinit var caption: EditText
    private lateinit var sizeLabel: TextView
    private lateinit var xLabel: TextView
    private lateinit var yLabel: TextView
    private lateinit var previewClock: TextView
    private lateinit var previewCaption: TextView

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun hoursColor(): Int = when (colorMode) {
        1 -> Color.rgb(255, 65, 200)
        2 -> Color.WHITE
        else -> Color.rgb(210, 43, 255)
    }

    private fun minutesColor(): Int = when (colorMode) {
        1 -> Color.rgb(75, 145, 255)
        2 -> Color.WHITE
        else -> Color.rgb(32, 217, 255)
    }

    private fun refreshPreview() {
        val sample = SpannableString("08:45")
        sample.setSpan(ForegroundColorSpan(hoursColor()), 0, 2, 0)
        sample.setSpan(ForegroundColorSpan(if (colorMode == 2) Color.LTGRAY else Color.rgb(183, 124, 255)), 2, 3, 0)
        sample.setSpan(ForegroundColorSpan(minutesColor()), 3, 5, 0)
        previewClock.text = sample
        previewClock.textSize = size.toFloat()
        previewClock.gravity = when (alignment) {
            0 -> Gravity.CENTER_VERTICAL or Gravity.LEFT
            2 -> Gravity.CENTER_VERTICAL or Gravity.RIGHT
            else -> Gravity.CENTER
        }
        previewClock.translationX = dp(offsetX).toFloat()
        previewClock.translationY = dp(offsetY).toFloat()
        previewClock.setShadowLayer(12f, 0f, 0f, if (colorMode == 2) Color.GRAY else Color.rgb(120, 35, 220))
        val text = caption.text.toString().take(32)
        previewCaption.text = text
        previewCaption.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        sizeLabel.text = "$size sp"
        xLabel.text = "По горизонтали: $offsetX dp"
        yLabel.text = "По вертикали: $offsetY dp"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        size = prefs.getInt("clock_size", 58).coerceIn(34, 88)
        colorMode = prefs.getInt("color_mode", 0).coerceIn(0, 2)
        alignment = prefs.getInt("alignment", 1).coerceIn(0, 2)
        offsetX = prefs.getInt("offset_x", 0).coerceIn(-30, 30)
        offsetY = prefs.getInt("offset_y", 0).coerceIn(-20, 20)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
            setBackgroundColor(Color.rgb(13, 10, 28))
        }
        root.addView(TextView(this).apply {
            text = "NeonGlassClock • Editor"
            textSize = 24f
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Предпросмотр"
            setTextColor(Color.LTGRAY)
            textSize = 14f
        })
        previewClock = TextView(this).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD_ITALIC)
            includeFontPadding = false
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        root.addView(previewClock, LinearLayout.LayoutParams(-1, dp(88)))
        previewCaption = TextView(this).apply {
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(72, 223, 255))
        }
        root.addView(previewCaption)

        root.addView(TextView(this).apply {
            text = "Размер часов"
            setTextColor(Color.LTGRAY)
            textSize = 16f
        })
        sizeLabel = TextView(this).apply { setTextColor(Color.CYAN); textSize = 16f }
        root.addView(sizeLabel)
        root.addView(SeekBar(this).apply {
            max = 54
            progress = size - 34
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { size = p + 34; refreshPreview() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })

        root.addView(TextView(this).apply { text = "Цветовая схема"; setTextColor(Color.LTGRAY); textSize = 16f })
        val colors = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        listOf("Неон: фиолетовый / голубой", "Розовый / синий", "Белый минимал").forEachIndexed { i, label ->
            colors.addView(RadioButton(this).apply { text = label; setTextColor(Color.WHITE); id = 100 + i })
        }
        colors.check(100 + colorMode)
        colors.setOnCheckedChangeListener { _, checked ->
            if (checked >= 100) { colorMode = (checked - 100).coerceIn(0, 2); refreshPreview() }
        }
        root.addView(colors)

        root.addView(TextView(this).apply { text = "Положение часов"; setTextColor(Color.LTGRAY); textSize = 16f })
        val aligns = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        listOf("Слева", "Центр", "Справа").forEachIndexed { i, label ->
            aligns.addView(RadioButton(this).apply { text = label; setTextColor(Color.WHITE); id = 200 + i })
        }
        aligns.check(200 + alignment)
        aligns.setOnCheckedChangeListener { _, checked ->
            if (checked >= 200) { alignment = (checked - 200).coerceIn(0, 2); refreshPreview() }
        }
        root.addView(aligns)

        xLabel = TextView(this).apply { setTextColor(Color.LTGRAY); textSize = 14f }
        root.addView(xLabel)
        root.addView(SeekBar(this).apply {
            max = 60
            progress = offsetX + 30
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { offsetX = p - 30; refreshPreview() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
        yLabel = TextView(this).apply { setTextColor(Color.LTGRAY); textSize = 14f }
        root.addView(yLabel)
        root.addView(SeekBar(this).apply {
            max = 40
            progress = offsetY + 20
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { offsetY = p - 20; refreshPreview() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })

        root.addView(TextView(this).apply { text = "Своя надпись (необязательно)"; setTextColor(Color.LTGRAY); textSize = 16f })
        caption = EditText(this).apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            hint = "Например, SYSTEM ONLINE"
            setSingleLine(true)
            setText(prefs.getString("caption", "") ?: "")
        }
        caption.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshPreview() }
            override fun afterTextChanged(s: Editable?) {}
        })
        root.addView(caption)

        root.addView(Button(this).apply {
            text = "Применить настройки"
            setOnClickListener {
                prefs.edit()
                    .putInt("clock_size", size)
                    .putInt("color_mode", colorMode)
                    .putInt("alignment", alignment)
                    .putInt("offset_x", offsetX)
                    .putInt("offset_y", offsetY)
                    .putString("caption", caption.text.toString().take(32))
                    .apply()
                sendBroadcast(Intent(this@EditorActivity, NeonClockWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(
                        AppWidgetManager.EXTRA_APPWIDGET_IDS,
                        AppWidgetManager.getInstance(this@EditorActivity).getAppWidgetIds(
                            android.content.ComponentName(this@EditorActivity, NeonClockWidget::class.java)
                        )
                    )
                })
                Toast.makeText(this@EditorActivity, "Настройки применены", Toast.LENGTH_SHORT).show()
            }
        })

        refreshPreview()
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
