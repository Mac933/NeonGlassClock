package com.mac933.neonglassclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class EditorActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("widget_settings", MODE_PRIVATE) }
    private var size = 58
    private var colorMode = 0
    private var alignment = 1
    private lateinit var caption: EditText
    private lateinit var sizeLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        size = prefs.getInt("clock_size", 58)
        colorMode = prefs.getInt("color_mode", 0)
        alignment = prefs.getInt("alignment", 1)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(13, 10, 28))
        }
        root.addView(TextView(this).apply {
            text = "NeonGlassClock • Editor"
            textSize = 24f; setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Размер часов"; setTextColor(Color.LTGRAY); textSize = 16f
        })
        sizeLabel = TextView(this).apply { setTextColor(Color.CYAN); textSize = 18f }
        root.addView(sizeLabel)
        root.addView(SeekBar(this).apply {
            max = 54; progress = size - 34
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { size = p + 34; sizeLabel.text = "$size sp" }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
        sizeLabel.text = "$size sp"
        root.addView(TextView(this).apply { text = "Цветовая схема"; setTextColor(Color.LTGRAY); textSize = 16f })
        val colors = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        listOf("Неон: фиолетовый / голубой", "Розовый / синий", "Белый минимал").forEachIndexed { i, label ->
            colors.addView(RadioButton(this).apply {
                text = label; setTextColor(Color.WHITE); id = 100+i; isChecked = colorMode == i
            })
        }
        colors.setOnCheckedChangeListener { _, checked -> colorMode = checked - 100 }
        root.addView(colors)
        root.addView(TextView(this).apply { text = "Выравнивание часов"; setTextColor(Color.LTGRAY); textSize = 16f })
        val aligns = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        listOf("Слева", "По центру", "Справа").forEachIndexed { i, label ->
            aligns.addView(RadioButton(this).apply { text=label; setTextColor(Color.WHITE); id=200+i; isChecked=alignment==i })
        }
        aligns.setOnCheckedChangeListener { _, checked -> alignment = checked - 200 }
        root.addView(aligns)
        root.addView(TextView(this).apply { text = "Своя надпись (необязательно)"; setTextColor(Color.LTGRAY); textSize = 16f })
        caption = EditText(this).apply {
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); hint = "Например, SYSTEM ONLINE"
            setText(prefs.getString("caption", "") ?: "")
        }
        root.addView(caption)
        root.addView(Button(this).apply {
            text = "Применить настройки"
            setOnClickListener {
                prefs.edit().putInt("clock_size", size).putInt("color_mode", colorMode)
                    .putInt("alignment", alignment).putString("caption", caption.text.toString().take(32)).apply()
                sendBroadcast(Intent(this@EditorActivity, NeonClockWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,
                        AppWidgetManager.getInstance(this@EditorActivity).getAppWidgetIds(
                            android.content.ComponentName(this@EditorActivity, NeonClockWidget::class.java)))
                })
                Toast.makeText(this@EditorActivity, "Настройки применены", Toast.LENGTH_SHORT).show()
            }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
