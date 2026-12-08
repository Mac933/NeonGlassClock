package com.mac933.neonglassclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.io.File
import java.io.FileOutputStream

class EditorActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isStandalonePreview = false
    private var isWidgetConfiguration = false
    private val prefs by lazy {
        getSharedPreferences(
            if (isStandalonePreview) "editor_preview_settings" else "widget_settings_$widgetId",
            MODE_PRIVATE
        )
    }
    private fun batteryImageFile() = File(filesDir, if (isStandalonePreview) "battery_preview.png" else "battery_$widgetId.png")
    private fun designReferenceFile() = File(filesDir, if (isStandalonePreview) "design_reference_preview.png" else "design_reference_$widgetId.png")
    private var size = 58
    private var colorMode = 0
    private var alignment = 1
    private var offsetX = 0
    private var offsetY = 0
    private var glassOpacity = 92
    private var glassColor = Color.rgb(13, 8, 29)
    private var colonColor = Color.rgb(183, 124, 255)
    private var batteryStyle = 0
    private var batteryImageMode = 0
    private var batteryFillDirection = 0
    private var batterySize = 48
    private var batteryOffsetX = 0
    private var batteryColor1 = Color.rgb(32,217,255)
    private var batteryColor2 = Color.rgb(183,124,255)
    private var batteryColor3 = Color.rgb(255,70,190)
    private var batteryColorMode = 0
    private var glassBorder = true
    private var dateFormat = "EEE, d MMM"
    private var dateSize = 16
    private var dateColor = Color.rgb(211,139,255)
    private var batteryPercentColor = Color.WHITE
    private var selectedTheme = 0
    private lateinit var root: LinearLayout
    private lateinit var previewClock: TextView
    private lateinit var previewDate: TextView
    private lateinit var previewBatteryPercent: TextView
    private val previewHandler = Handler(Looper.getMainLooper())
    private val livePreviewUpdater = object : Runnable { override fun run() { if (!isFinishing) { updateLivePreview(); previewHandler.postDelayed(this, 1000L) } } }
    private lateinit var previewCaption: TextView
    private lateinit var previewBatteryViews: List<ImageView>
    private lateinit var previewBatteryGroup: View
    private lateinit var designReferencePreview: ImageView
    private lateinit var caption: EditText
    private lateinit var sizeLabel: TextView
    private lateinit var glassLabel: TextView
    private lateinit var xLabel: TextView
    private lateinit var yLabel: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun hoursColor() = when(colorMode) { 1 -> Color.rgb(255,65,200); 2 -> Color.WHITE; else -> Color.rgb(210,43,255) }
    private fun minutesColor() = when(colorMode) { 1 -> Color.rgb(75,145,255); 2 -> Color.WHITE; else -> Color.rgb(32,217,255) }

    private fun section(title: String) {
        root.addView(TextView(this).apply {
            text = title; textSize = 17f; setTextColor(Color.rgb(185,145,255))
            setPadding(0, dp(18), 0, dp(5)); typeface = Typeface.DEFAULT_BOLD
        })
    }
    private fun label(text: String): TextView = TextView(this).apply {
        this.text = text; textSize = 14f; setTextColor(Color.LTGRAY)
        setPadding(0, dp(5), 0, dp(2))
    }
    private fun addSlider(title: String, min: Int, max: Int, initial: Int, onValue: (Int)->Unit, valueLabel: (Int)->String = { it.toString() }) {
        val l = label("$title: ${valueLabel(initial)}")
        root.addView(l)
        root.addView(SeekBar(this).apply {
            this.max = max-min
            progress = (initial-min).coerceIn(0,max-min)
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val v=p+min; l.text="$title: ${valueLabel(v)}"; onValue(v); refreshPreview()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
    }
    private fun addSpinner(title: String, values: List<String>, selected: Int, onSelect: (Int)->Unit) {
        root.addView(label(title))
        val spinner=Spinner(this)
        spinner.adapter=ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, values)
        spinner.setSelection(selected.coerceIn(0,values.lastIndex))
        spinner.onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) { onSelect(position); refreshPreview() }
        }
        root.addView(spinner)
    }
    private fun addButton(text: String, action: ()->Unit) {
        root.addView(Button(this).apply { this.text=text; setOnClickListener { action() } })
    }

    private fun refreshPreview() {
        updateLivePreview()
        previewClock.textSize=size.toFloat()
        previewClock.gravity=when(alignment){0->Gravity.CENTER_VERTICAL or Gravity.LEFT;2->Gravity.CENTER_VERTICAL or Gravity.RIGHT;else->Gravity.CENTER}
        previewClock.translationX=dp(offsetX).toFloat()
        previewClock.translationY=dp(offsetY).toFloat()
        previewClock.setShadowLayer(10f,0f,0f,if(colorMode==2) Color.GRAY else Color.rgb(130,35,230))
        previewCaption.text=caption.text.toString().take(32)
        previewCaption.visibility=if(previewCaption.text.isBlank()) View.GONE else View.VISIBLE
        previewBatteryViews.forEach { image -> image.layoutParams=(image.layoutParams ?: LinearLayout.LayoutParams(dp(batterySize),dp(batterySize*2/3))).apply { width=dp(if(batteryStyle==50) batterySize*2/3 else batterySize);height=dp(if(batteryStyle==50) batterySize else batterySize*2/3) } }; if (::previewBatteryGroup.isInitialized) { previewBatteryGroup.translationX=dp(batteryOffsetX).toFloat(); previewBatteryGroup.translationY=dp(prefs.getInt("battery_offset_y",0)).toFloat() }
        sizeLabel.text="Размер часов: $size sp"
        glassLabel.text="Прозрачность стекла: $glassOpacity%"
    }

    private fun updateLivePreview() {
        if (!::previewClock.isInitialized) return
        val now = java.util.Calendar.getInstance()
        val time = java.text.SimpleDateFormat(if (android.text.format.DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm", java.util.Locale.getDefault()).format(now.time)
        val sample = android.text.SpannableString(time)
        val colon = time.indexOf(':')
        if (colon > 0) {
            sample.setSpan(android.text.style.ForegroundColorSpan(hoursColor()),0,colon,0)
            sample.setSpan(android.text.style.ForegroundColorSpan(colonColor),colon,colon+1,0)
            sample.setSpan(android.text.style.ForegroundColorSpan(minutesColor()),colon+1,time.length,0)
        }
        previewClock.text=sample
        if (::previewDate.isInitialized) previewDate.text=java.text.SimpleDateFormat(dateFormat,java.util.Locale.getDefault()).format(now.time)
        val battery = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra("level",-1) ?: -1
        val scale = (battery?.getIntExtra("scale",100) ?: 100).coerceAtLeast(1)
        val percent = if(level >= 0) (level*100/scale).coerceIn(0,100) else -1
        val status = battery?.getIntExtra("status",0) ?: 0
        val charging = status == 2 || status == 5
        if (::previewBatteryPercent.isInitialized) previewBatteryPercent.text=if(percent>=0) "${percent}%" else "--%"
        if (::previewBatteryViews.isInitialized && percent>=0) {
            val importedFile=batteryImageFile()
            if(importedFile.exists() && batteryImageMode==1) {
                val source=BitmapFactory.decodeFile(importedFile.absolutePath)
                if(source!=null) {
                    previewBatteryViews.forEach { it.setImageBitmap(WidgetArt.batteryFromMaskColored(source,percent,batteryColor1,batteryColor2,batteryColor3,batteryColorMode,batteryFillDirection)) }
                    source.recycle()
                }
            } else previewBatteryViews.forEach { it.setImageBitmap(WidgetArt.batteryColored(144,96,percent,batteryStyle,batteryColor1,batteryColor2,batteryColor3,batteryColorMode,charging)) }
        }
    }

    override fun onResume() { super.onResume(); previewHandler.removeCallbacks(livePreviewUpdater); previewHandler.post(livePreviewUpdater) }
    override fun onPause() { previewHandler.removeCallbacks(livePreviewUpdater); super.onPause() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val requestedWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        // Configuration mode is identified by the action, not by whether the ID is valid.
        // Some launchers are strict: always return the original widget ID, including on cancel.
        isWidgetConfiguration = intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
        isStandalonePreview = requestedWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID && !isWidgetConfiguration
        widgetId = if (isStandalonePreview) 0 else requestedWidgetId
        if (isWidgetConfiguration) {
            setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, requestedWidgetId))
            if (requestedWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                finish()
                return
            }
        }
        window.statusBarColor=Color.rgb(13,10,28)
        window.navigationBarColor=Color.rgb(13,10,28)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        size=prefs.getInt("clock_size",58); colorMode=prefs.getInt("color_mode",0)
        alignment=prefs.getInt("alignment",1); offsetX=prefs.getInt("offset_x",0); offsetY=prefs.getInt("offset_y",0)
        glassOpacity=prefs.getInt("glass_opacity",92)
        glassColor=prefs.getInt("glass_color",Color.rgb(13,8,29)); colonColor=prefs.getInt("colon_color",Color.rgb(183,124,255))
        batteryStyle=prefs.getInt("battery_style",0); batteryImageMode=prefs.getInt("battery_image_mode",0); batteryFillDirection=prefs.getInt("battery_fill_direction",0); batterySize=prefs.getInt("battery_size",48); batteryOffsetX=prefs.getInt("battery_offset_x",0); batteryColor1=prefs.getInt("battery_color_1",Color.rgb(32,217,255)); batteryColor2=prefs.getInt("battery_color_2",Color.rgb(183,124,255)); batteryColor3=prefs.getInt("battery_color_3",Color.rgb(255,70,190)); batteryColorMode=prefs.getInt("battery_color_mode",0); glassBorder=prefs.getBoolean("glass_border",true); dateFormat=prefs.getString("date_format","EEE, d MMM") ?: "EEE, d MMM"; dateSize=prefs.getInt("date_size",16); dateColor=prefs.getInt("date_color",Color.rgb(211,139,255)); batteryPercentColor=prefs.getInt("battery_percent_color",Color.WHITE); selectedTheme=prefs.getInt("selected_theme",0)

        val previewPanel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(14),dp(10),dp(14),dp(10))
            background=android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(25,15,48),Color.rgb(5,15,38),Color.rgb(8,28,48))
            ).apply { cornerRadius=dp(22).toFloat();setStroke(dp(1),Color.rgb(105,65,190)) }
            clipChildren=false;clipToPadding=false
        }
        val previewHeader = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        previewHeader.addView(TextView(this).apply {
            text="NEONGLASSCLOCK  •  ПРЕДПРОСМОТР"; textSize=11f
            setTextColor(Color.rgb(185,145,255)); typeface=Typeface.DEFAULT_BOLD; letterSpacing=.03f
        }, LinearLayout.LayoutParams(0, dp(36), 1f))
        previewPanel.addView(previewHeader)
        previewDate=TextView(this).apply { textSize=14f;setTextColor(dateColor);typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.CENTER_HORIZONTAL }
        previewPanel.addView(previewDate)
        val previewContentRow=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;clipChildren=false;clipToPadding=false }
        previewClock=TextView(this).apply { typeface=Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC);includeFontPadding=false;gravity=Gravity.CENTER;setPadding(dp(2),dp(2),dp(2),dp(2));setShadowLayer(8f,0f,0f,Color.rgb(105,35,220)) }
        previewContentRow.addView(previewClock,LinearLayout.LayoutParams(0,dp(62),1f))
        previewContentRow.addView(View(this).apply { setBackgroundColor(Color.rgb(80,65,150) ) },LinearLayout.LayoutParams(dp(1),dp(48)))
        val batteryPreviewColumn=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;clipChildren=false;clipToPadding=false }
        previewBatteryGroup=batteryPreviewColumn
        val batteryPreview=ImageView(this).apply { scaleType=ImageView.ScaleType.FIT_CENTER }
        previewBatteryViews=listOf(batteryPreview)
        batteryPreviewColumn.addView(batteryPreview,LinearLayout.LayoutParams(dp(batterySize),dp(batterySize*2/3)))
        previewBatteryPercent=TextView(this).apply { textSize=12f;setTextColor(batteryPercentColor);gravity=Gravity.CENTER;typeface=Typeface.DEFAULT_BOLD }
        batteryPreviewColumn.addView(previewBatteryPercent,LinearLayout.LayoutParams(-1,dp(20)))
        previewContentRow.addView(batteryPreviewColumn,LinearLayout.LayoutParams(dp(74),dp(78)))
        previewPanel.addView(previewContentRow,LinearLayout.LayoutParams(-1,dp(82)))
        previewCaption=TextView(this).apply { textSize=11f;gravity=Gravity.CENTER;setTextColor(Color.rgb(72,223,255)) }
        previewPanel.addView(previewCaption)
        root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(20),dp(18),dp(20),dp(24))
            setBackgroundColor(Color.rgb(13,10,28))
        }
        designReferencePreview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setBackgroundColor(Color.rgb(25, 20, 42))
            visibility = View.GONE
            contentDescription = "Загруженный образец дизайна"
        }

        section("ГОТОВЫЕ ТЕМЫ")
        root.addView(label("Выбери готовую цветовую композицию. После выбора можно отдельно менять часы, стекло и батарею."))
        addSpinner("Коллекция тем", listOf(
            "Neon Charge",
            "Cyber Frame",
            "Reactor Ring",
            "Glass Pulse",
            "Electric Lime",
            "Orbit Energy",
            "Pixel Storm",
            "Spectrum HUD",
            "Violet Circuit",
            "Arctic Core",
            "Solar Flare",
            "Toxic Matrix",
            "Deep Space",
            "Rose Chrome",
            "Quantum Blue",
            "Crimson Drive",
            "Aurora Glass",
            "Emerald Reactor",
            "Amber Signal",
            "Ice Shard",
            "Magenta Flux",
            "Cobalt Pulse",
            "Laser Grid",
            "Ghost White",
            "Plasma Gold",
            "Night Runner",
            "Holo Prism",
            "Cyber Mint",
            "Ruby Voltage",
            "Moonlight",
            "Digital Rain",
            "Retro Arcade",
            "Neon Tokyo",
            "Synthwave Sunset",
            "Dark Matter",
            "Stellar Orbit",
            "Glacier",
            "Phoenix",
            "Biohazard",
            "Electric Ocean",
            "Chrome Silver",
            "Ultraviolet",
            "Copper Circuit",
            "Lava Core",
            "Polar Lights",
            "Stealth Black",
            "Candy Neon",
            "Matrix Green",
            "Cosmic Pink",
            "NeonGlass Classic"
        ), selectedTheme) { selectedTheme=it; applyThemePreset(it) }

        section("ЧАСЫ")
        sizeLabel=label("");root.addView(sizeLabel)
        addSlider("Размер",30,96,size,{size=it},{ "$it sp" })
        addSlider("Смещение по X",-30,30,offsetX,{offsetX=it},{ "$it dp" })
        addSlider("Смещение по Y",-20,20,offsetY,{offsetY=it},{ "$it dp" })
        addSpinner("Выравнивание",listOf("Слева","По центру","Справа"),alignment){alignment=it}
        addSpinner("Цвет часов",listOf("Фиолетовый / голубой","Розовый / синий","Белый"),colorMode){colorMode=it}
        addSpinner("Цвет двоеточия",listOf("Лавандовый","Белый","Голубой","Розовый","Жёлтый"),
            listOf(Color.rgb(183,124,255),Color.WHITE,Color.CYAN,Color.MAGENTA,Color.YELLOW).indexOf(colonColor).coerceAtLeast(0)) {
            colonColor=when(it){1->Color.WHITE;2->Color.CYAN;3->Color.MAGENTA;4->Color.YELLOW;else->Color.rgb(183,124,255)}
        }

        section("СТЕКЛО")
        glassLabel=label("");root.addView(glassLabel)
        addSlider("Прозрачность",0,100,glassOpacity,{glassOpacity=it},{ "$it%" })
        addSpinner("Цвет стекла",listOf("Тёмно-фиолетовый","Чёрный","Синий","Изумрудный","Бордовый"),listOf(Color.rgb(13,8,29),Color.BLACK,Color.rgb(5,20,48),Color.rgb(5,35,30),Color.rgb(45,8,25)).indexOf(glassColor).coerceAtLeast(0)){
            glassColor=when(it){1->Color.BLACK;2->Color.rgb(5,20,48);3->Color.rgb(5,35,30);4->Color.rgb(45,8,25);else->Color.rgb(13,8,29)}
        }
        addSpinner("Обводка стекла",listOf("Включена","Выключена"),if(glassBorder)0 else 1){glassBorder=it==0}
        section("ДАТА")
        addSlider("Размер даты",10,24,dateSize,{dateSize=it},{ "$it sp" })
        addSpinner("Цвет даты",listOf("Лавандовый","Белый","Голубой","Жёлтый"),listOf(Color.rgb(211,139,255),Color.WHITE,Color.CYAN,Color.YELLOW).indexOf(dateColor).coerceAtLeast(0)){
            dateColor=when(it){1->Color.WHITE;2->Color.CYAN;3->Color.YELLOW;else->Color.rgb(211,139,255)}
        }
        addSpinner("Формат даты",listOf("Вс, 6 дек","06.12.2026","06/12/2026","Воскресенье • 6 декабря","6 DEC 2026","Dec 6, 2026"),
            listOf("EEE, d MMM","dd.MM.yyyy","dd/MM/yyyy","EEEE • d MMMM","d MMM yyyy","MMM d, yyyy").indexOf(dateFormat).coerceAtLeast(0)){
            dateFormat=listOf("EEE, d MMM","dd.MM.yyyy","dd/MM/yyyy","EEEE • d MMMM","d MMM yyyy","MMM d, yyyy")[it]
        }
        section("БАТАРЕЯ")
        addBatteryStylePicker()
        addSlider("Размер значка батареи",20,160,batterySize,{batterySize=it},{ "$it dp" })
        addSlider("Положение батареи по горизонтали", -36, 36, batteryOffsetX, { batteryOffsetX=it }, { if(it<0) "$it dp влево" else if(it>0) "+$it dp вправо" else "по центру" })
        addSpinner("Цвет заливки",listOf("Один цвет","Градиент: 2 цвета","Градиент: 3 цвета","Радужный","Диагональный градиент"),batteryColorMode){batteryColorMode=it}
        addButton("Цвет 1 — основной") { chooseBatteryColor(1) }
        addButton("Цвет 2 — второй оттенок") { chooseBatteryColor(2) }
        addButton("Цвет 3 — третий оттенок") { chooseBatteryColor(3) }
        addSpinner("Режим своего изображения",listOf("Показывать картинку как есть","Преобразовать силуэт в батарею"),batteryImageMode){batteryImageMode=it}
        addSpinner("Направление заполнения",listOf("Слева направо","Справа налево","Снизу вверх","Сверху вниз"),batteryFillDirection){batteryFillDirection=it}
        root.addView(label("Для автоматического заполнения лучше подходит PNG с прозрачным фоном и цельным светлым силуэтом батареи."))
        addSpinner("Цвет процентов",listOf("Белый","Голубой","Лавандовый","Зелёный","Жёлтый"),listOf(Color.WHITE,Color.CYAN,Color.rgb(183,124,255),Color.GREEN,Color.YELLOW).indexOf(batteryPercentColor).coerceAtLeast(0)){
            batteryPercentColor=when(it){1->Color.CYAN;2->Color.rgb(183,124,255);3->Color.GREEN;4->Color.YELLOW;else->Color.WHITE}
        }
        addSlider("Размер процентов",12,30,prefs.getInt("battery_percent_size",22),{prefs.edit().putInt("battery_percent_size",it).apply()},{ "$it sp" })
        addButton("Загрузить своё изображение батареи") { openImagePicker() }
        addButton("Удалить своё изображение батареи") { batteryImageFile().delete(); Toast.makeText(this,"Вернулся стандартный индикатор",Toast.LENGTH_SHORT).show(); applySettings() }

        section("ДИЗАЙН ПО КАРТИНКЕ")
        root.addView(label("Загрузи изображение часов, которые хочешь получить. Пока оно хранится как образец для следующего этапа автоматического восстановления дизайна."))
        root.addView(designReferencePreview, LinearLayout.LayoutParams(-1, dp(170)))
        addButton("ЗАГРУЗИТЬ ОБРАЗЕЦ ДИЗАЙНА") { openDesignImagePicker() }
        addButton("УДАЛИТЬ ОБРАЗЕЦ ДИЗАЙНА") {
            designReferenceFile().delete()
            designReferencePreview.setImageDrawable(null)
            designReferencePreview.visibility = View.GONE
            Toast.makeText(this, "Образец дизайна удалён", Toast.LENGTH_SHORT).show()
        }

        section("НАДПИСЬ")
        caption=EditText(this).apply {
            setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);hint="Например, SYSTEM ONLINE";setSingleLine(true)
            setText(prefs.getString("caption","") ?: "")
        }
        root.addView(caption)
        addButton("СБРОСИТЬ ОФОРМЛЕНИЕ"){resetSettings()}
        root.addView(label("Настройки сохраняются отдельно для этого экземпляра виджета."))
        refreshPreview()
        refreshDesignReferencePreview()
        val page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.rgb(13,10,28)) }
        page.addView(previewPanel,LinearLayout.LayoutParams(-1,dp(188)))
        page.addView(LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL
            gravity=Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(dp(16),dp(4),dp(16),dp(6))
            addView(Button(this@EditorActivity).apply {
                text="ПРИМЕНИТЬ ИЗМЕНЕНИЯ"; textSize=12f
                minHeight=dp(44); minimumHeight=dp(44)
                setPadding(dp(18),0,dp(18),0)
                contentDescription="Применить настройки виджета"
                setOnClickListener { applySettings() }
            },LinearLayout.LayoutParams(-2,dp(44)))
        },LinearLayout.LayoutParams(-1,dp(54)))
        page.addView(ScrollView(this).apply { isFillViewport=true;addView(root) },LinearLayout.LayoutParams(-1,0,1f))
        setContentView(page)
    }

    private fun applyThemePreset(index: Int) {
        // 50 complete visual presets. Each keeps live time/date/battery data,
        // while changing the widget's palette, glass, typography and battery treatment.
        val palettes = arrayOf(
            intArrayOf(Color.rgb(210,43,255), Color.rgb(32,217,255), Color.rgb(190,35,255), Color.rgb(3,8,25), Color.rgb(195,120,255), Color.rgb(48,255,0), Color.rgb(32,255,204)),
            intArrayOf(Color.rgb(255,65,200), Color.rgb(75,145,255), Color.CYAN, Color.rgb(4,12,35), Color.CYAN, Color.rgb(0,210,255), Color.rgb(120,50,255)),
            intArrayOf(Color.rgb(255,190,40), Color.rgb(255,70,30), Color.YELLOW, Color.rgb(28,10,24), Color.rgb(255,190,100), Color.rgb(255,205,20), Color.rgb(255,90,20)),
            intArrayOf(Color.WHITE, Color.rgb(150,210,255), Color.WHITE, Color.rgb(18,25,48), Color.WHITE, Color.rgb(80,210,255), Color.rgb(190,120,255)),
            intArrayOf(Color.rgb(100,255,80), Color.rgb(0,230,170), Color.rgb(180,255,80), Color.rgb(8,25,20), Color.rgb(190,255,120), Color.rgb(65,255,20), Color.rgb(0,255,170)),
            intArrayOf(Color.rgb(0,220,255), Color.rgb(255,60,210), Color.CYAN, Color.rgb(4,15,32), Color.CYAN, Color.rgb(0,220,255), Color.rgb(255,60,210)),
            intArrayOf(Color.rgb(255,40,190), Color.rgb(40,150,255), Color.MAGENTA, Color.rgb(18,5,30), Color.rgb(255,120,230), Color.rgb(255,40,190), Color.rgb(40,150,255)),
            intArrayOf(Color.rgb(255,50,90), Color.rgb(255,210,20), Color.rgb(255,180,40), Color.rgb(8,12,28), Color.rgb(130,220,255), Color.rgb(255,50,90), Color.rgb(255,210,20)),
            intArrayOf(Color.rgb(145,80,255), Color.rgb(60,230,255), Color.rgb(200,140,255), Color.rgb(12,8,35), Color.rgb(200,150,255), Color.rgb(145,80,255), Color.rgb(60,230,255)),
            intArrayOf(Color.rgb(80,200,255), Color.rgb(220,250,255), Color.CYAN, Color.rgb(5,20,40), Color.rgb(180,235,255), Color.rgb(80,200,255), Color.WHITE)
        )
        val p = palettes[index.coerceIn(0, 49) / 5]
        val variant = index % 5
        colorMode = when (variant) { 0 -> 0; 1 -> 1; 2 -> 2; 3 -> 1; else -> 0 }
        colonColor = p[2]
        glassColor = p[3]
        glassOpacity = when (variant) { 0 -> 96; 1 -> 88; 2 -> 78; 3 -> 92; else -> 84 }
        glassBorder = variant != 2
        dateColor = p[4]
        dateFormat = "EEE d"
        dateSize = if (variant == 3) 14 else 16
        size = when (variant) { 0 -> 66; 1 -> 60; 2 -> 70; 3 -> 56; else -> 64 }
        batteryStyle = when (variant) { 0 -> 50; 1 -> 2; 2 -> 5; 3 -> 8; else -> 10 }
        batterySize = if (batteryStyle == 50) 68 else 52 + variant * 4
        batteryColor1 = p[5]
        batteryColor2 = p[6]
        batteryColor3 = p[2]
        batteryColorMode = variant % 4
        batteryPercentColor = if (variant == 2) p[4] else Color.WHITE
        batteryImageMode = 0
        batteryOffsetX = 0
        prefs.edit().putInt("battery_percent_size", if (variant == 0) 22 else 18).apply()
        refreshPreview()
    }

    private fun addBatteryStylePicker() {
        val names=listOf("Classic","Capsule","Neon","Segments","Vertical","Ring","Outline","HUD","Glass","Solid","Orbit Ring","Arc Gauge","Dual Ring","Pulse Dial","Segment Dial","Mini Gauge","Chrono Ring","Halo","Equalizer","Stacked Bars","Vertical Meter","Audio Bars","Twin Columns","Micro Bars","Power Tower","LED Columns","Dot Matrix","Pixel Grid","Round Pixels","Diamond Pixels","Micro Dots","Digital Matrix","Pixel Wave","Dot Gauge","Hex Gauge","Hex Core","Angular Ring","Tech Hex","Hex Pulse","Crystal Gauge","Polygon","Prism","Liquid Wave","Wave Fill","Segment Capsule","Soft Capsule","Pulse Bar","Slim Bar","Energy Stream","Fluid Meter","Neon Charge — reference")
        root.addView(label("Выбери один из 50 готовых дизайнов батареи"))
        val spinner=Spinner(this)
        spinner.adapter=object:android.widget.BaseAdapter(){
            override fun getCount()=names.size
            override fun getItem(position:Int)=names[position]
            override fun getItemId(position:Int)=position.toLong()
            override fun getView(position:Int,convertView:View?,parent:android.view.ViewGroup?)=row(position)
            override fun getDropDownView(position:Int,convertView:View?,parent:android.view.ViewGroup?)=row(position)
            private fun row(position:Int):View{
                val item=LinearLayout(this@EditorActivity).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(8),dp(3),dp(8),dp(3));setBackgroundColor(if(position==batteryStyle)Color.rgb(49,37,76)else Color.rgb(20,16,36))}
                val image=ImageView(this@EditorActivity).apply{scaleType=ImageView.ScaleType.FIT_CENTER;setImageBitmap(WidgetArt.batteryColored(144,96,62,position,batteryColor1,batteryColor2,batteryColor3,batteryColorMode))}
                item.addView(image,LinearLayout.LayoutParams(dp(82),dp(44)))
                item.addView(TextView(this@EditorActivity).apply{text="${position+1}. ${names[position]}";textSize=14f;setTextColor(Color.WHITE);setPadding(dp(10),0,0,0)},LinearLayout.LayoutParams(0,dp(48),1f))
                return item
            }
        }
        spinner.setSelection(batteryStyle.coerceIn(0,names.lastIndex))
        spinner.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent:android.widget.AdapterView<*>?){}
            override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:View?,position:Int,id:Long){batteryStyle=position;batteryImageMode=0;refreshPreview()}
        }
        root.addView(spinner)
    }
    private fun chooseBatteryColor(slot:Int){
        val initial=when(slot){1->batteryColor1;2->batteryColor2;else->batteryColor3}
        val values=intArrayOf(Color.red(initial),Color.green(initial),Color.blue(initial))
        val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(12),dp(20),dp(8))}
        val swatch=View(this).apply{setBackgroundColor(initial)}
        panel.addView(swatch,LinearLayout.LayoutParams(-1,dp(40)))
        val bars=ArrayList<SeekBar>()
        listOf("Красный","Зелёный","Синий").forEachIndexed{index,title->
            panel.addView(label(title))
            val bar=SeekBar(this).apply{max=255;progress=values[index]}
            bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar?,p:Int,fromUser:Boolean){values[index]=p;swatch.setBackgroundColor(Color.rgb(values[0],values[1],values[2]))}
                override fun onStartTrackingTouch(s:SeekBar?){}
                override fun onStopTrackingTouch(s:SeekBar?){}
            })
            bars.add(bar);panel.addView(bar)
        }
        android.app.AlertDialog.Builder(this).setTitle("Настройка цвета RGB").setView(panel).setNegativeButton("Отмена",null).setPositiveButton("Готово"){_,_->
            val chosen=Color.rgb(values[0],values[1],values[2]);when(slot){1->batteryColor1=chosen;2->batteryColor2=chosen;else->batteryColor3=chosen};refreshPreview()
        }.show()
    }

    private fun normalizeBatteryImage(source: Bitmap): Bitmap {
        var minX = source.width
        var minY = source.height
        var maxX = -1
        var maxY = -1
        var hasTransparentPixels = false
        val row = IntArray(source.width)
        for (y in 0 until source.height) {
            source.getPixels(row, 0, source.width, 0, y, source.width, 1)
            for (x in row.indices) {
                val alpha = Color.alpha(row[x])
                if (alpha < 250) hasTransparentPixels = true
                if (alpha > 8) {
                    minX = minOf(minX, x); minY = minOf(minY, y)
                    maxX = maxOf(maxX, x); maxY = maxOf(maxY, y)
                }
            }
        }
        // For JPEGs with a black canvas, make only edge-connected dark pixels transparent.
        // Enclosed dark details remain intact.
        if (!hasTransparentPixels) {
            val width = source.width
            val height = source.height
            val total = width * height
            val visited = BooleanArray(total)
            val queue = IntArray(total)
            var head = 0
            var tail = 0
            fun background(pixel: Int): Boolean {
                val r = Color.red(pixel); val g = Color.green(pixel); val b = Color.blue(pixel)
                return maxOf(r, g, b) < 90 && maxOf(r, g, b) - minOf(r, g, b) < 65
            }
            fun seed(index: Int) {
                if (!visited[index] && background(source.getPixel(index % width, index / width))) {
                    visited[index] = true; queue[tail++] = index
                }
            }
            for (x in 0 until width) { seed(x); seed((height - 1) * width + x) }
            for (y in 0 until height) { seed(y * width); seed(y * width + width - 1) }
            while (head < tail) {
                val index = queue[head++]
                val x = index % width; val y = index / width
                val neighbors = intArrayOf(if (x > 0) index - 1 else -1, if (x + 1 < width) index + 1 else -1,
                    if (y > 0) index - width else -1, if (y + 1 < height) index + width else -1)
                neighbors.forEach { next ->
                    if (next >= 0 && !visited[next] && background(source.getPixel(next % width, next / width))) {
                        visited[next] = true; queue[tail++] = next
                    }
                }
            }
            for (index in 0 until total) if (visited[index]) source.setPixel(index % width, index / width, Color.TRANSPARENT)
        }
        var cropLeft = source.width; var cropTop = source.height; var cropRight = -1; var cropBottom = -1
        for (y in 0 until source.height) for (x in 0 until source.width) {
            if (Color.alpha(source.getPixel(x, y)) > 8) {
                cropLeft = minOf(cropLeft, x); cropTop = minOf(cropTop, y)
                cropRight = maxOf(cropRight, x); cropBottom = maxOf(cropBottom, y)
            }
        }
        val cropped = if (cropRight >= cropLeft && cropBottom >= cropTop)
            Bitmap.createBitmap(source, cropLeft, cropTop, cropRight - cropLeft + 1, cropBottom - cropTop + 1) else source
        val target = Bitmap.createBitmap(256, 128, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(target)
        val scale = minOf(244f / cropped.width, 116f / cropped.height)
        val drawW = cropped.width * scale
        val drawH = cropped.height * scale
        val x = (256f - drawW) / 2f
        val y = (128f - drawH) / 2f
        canvas.drawBitmap(cropped, null, android.graphics.RectF(x, y, x + drawW, y + drawH),
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
        if (cropped !== source) cropped.recycle()
        return target
    }

    private fun openImagePicker() {
        val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type="image/*";addCategory(Intent.CATEGORY_OPENABLE) }
        startActivityForResult(intent,77)
    }

    private fun openDesignImagePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(intent, 78)
    }

    private fun refreshDesignReferencePreview() {
        val file = designReferenceFile()
        if (!file.exists()) {
            designReferencePreview.setImageDrawable(null)
            designReferencePreview.visibility = View.GONE
            return
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
        if (bitmap == null) {
            file.delete()
            designReferencePreview.setImageDrawable(null)
            designReferencePreview.visibility = View.GONE
            Toast.makeText(this, "Файл образца не удалось прочитать", Toast.LENGTH_SHORT).show()
            return
        }
        designReferencePreview.setImageBitmap(bitmap)
        designReferencePreview.visibility = View.VISIBLE
    }

    private fun saveDesignReference(uri: android.net.Uri) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Не удалось определить размер изображения")
        }
        var sample = 1
        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: throw IllegalArgumentException("Не удалось открыть изображение")
        try {
            FileOutputStream(designReferenceFile()).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IllegalStateException("Не удалось сохранить изображение")
                }
            }
        } finally {
            bitmap.recycle()
        }
        refreshDesignReferencePreview()
        Toast.makeText(this, "Образец дизайна сохранён", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (resultCode != RESULT_OK || data?.data == null) return
        if (requestCode == 78) {
            try {
                saveDesignReference(data.data!!)
            } catch (e: Exception) {
                Toast.makeText(this, "Не удалось загрузить образец: undefined", Toast.LENGTH_LONG).show()
            }
            return
        }
        if (requestCode != 77) return
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(data.data!!).use { input -> BitmapFactory.decodeStream(input, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalArgumentException("Не удалось прочитать размеры изображения")
            val sample = maxOf(1, maxOf(bounds.outWidth / 1024, bounds.outHeight / 1024))
            val options = BitmapFactory.Options().apply { inSampleSize = sample; inMutable = true }
            val source = contentResolver.openInputStream(data.data!!).use { input ->
                BitmapFactory.decodeStream(input, null, options)
            } ?: throw IllegalArgumentException("Не удалось открыть изображение")
            val normalized = normalizeBatteryImage(source)
            FileOutputStream(batteryImageFile()).use { out -> normalized.compress(Bitmap.CompressFormat.PNG,100,out) }
            source.recycle()
            normalized.recycle()
            batteryImageMode = 1
            refreshPreview()
            applySettings()
            Toast.makeText(this,"Изображение батареи добавлено",Toast.LENGTH_SHORT).show()
        } catch(e:Exception) {
            Toast.makeText(this,"Не удалось загрузить изображение: ${e.message}",Toast.LENGTH_LONG).show()
        }
    }

    private fun applySettings() {
        prefs.edit()
            .putInt("clock_size",size).putInt("color_mode",colorMode).putInt("alignment",alignment)
            .putInt("offset_x",offsetX).putInt("offset_y",offsetY)
            .putInt("glass_opacity",glassOpacity).putInt("glass_color",glassColor)
            .putInt("colon_color",colonColor).putInt("selected_theme",selectedTheme).putInt("battery_style",batteryStyle).putInt("battery_image_mode",batteryImageMode).putInt("battery_fill_direction",batteryFillDirection).putInt("battery_size",batterySize).putInt("battery_offset_x",batteryOffsetX).putInt("battery_color_1",batteryColor1).putInt("battery_color_2",batteryColor2).putInt("battery_color_3",batteryColor3).putInt("battery_color_mode",batteryColorMode).putBoolean("glass_border",glassBorder)
            .putString("date_format",dateFormat).putInt("date_size",dateSize).putInt("date_color",dateColor).putInt("battery_percent_color",batteryPercentColor).putString("caption",caption.text.toString().take(32))
            .apply()
        if (isStandalonePreview) {
            Toast.makeText(this, "Настройки предпросмотра сохранены", Toast.LENGTH_SHORT).show()
            return
        }
        val update=Intent(this,NeonClockWidget::class.java).apply {
            action=AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(widgetId))
        }
        sendBroadcast(update)
        if (isWidgetConfiguration) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
            return
        }
        Toast.makeText(this,"Настройки применены",Toast.LENGTH_SHORT).show()
    }

    private fun resetSettings() {
        prefs.edit().clear().apply()
        batteryImageFile().delete()
        size=58;colorMode=0;alignment=1;offsetX=0;offsetY=0;glassOpacity=92
        glassColor=Color.rgb(13,8,29);colonColor=Color.rgb(183,124,255);batteryStyle=0;batteryImageMode=0;batteryFillDirection=0;batterySize=48;batteryOffsetX=0;batteryColor1=Color.rgb(32,217,255);batteryColor2=Color.rgb(183,124,255);batteryColor3=Color.rgb(255,70,190);batteryColorMode=0;glassBorder=true;dateFormat="EEE, d MMM";dateSize=16;dateColor=Color.rgb(211,139,255);batteryPercentColor=Color.WHITE
        caption.setText("")
        applySettings()
        recreate()
    }
}
