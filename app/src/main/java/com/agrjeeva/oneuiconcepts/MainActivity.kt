package com.agrjeeva.oneuiconcepts

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    companion object {
        const val EXTRA_OPEN_CLOCK_STUDIO = "open_clock_studio"
    }

    private val ink = Color.rgb(27, 31, 42)
    private val muted = Color.rgb(103, 111, 126)
    private val surface = Color.rgb(255, 255, 255)
    private val page = Color.rgb(244, 246, 250)
    private val accent = Color.rgb(68, 91, 173)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = (resources.configuration.uiMode and 0x30) == 0x20
        val pageColor = if (dark) Color.rgb(18, 20, 27) else page
        val cardColor = if (dark) Color.rgb(34, 38, 49) else surface
        val textColor = if (dark) Color.rgb(245, 246, 250) else ink
        val subColor = if (dark) Color.rgb(181, 188, 201) else muted

        val scroll = ScrollView(this).apply {
            setFillViewport(true)
            setBackgroundColor(pageColor)
            clipToPadding = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(30))
        }
        scroll.addView(root)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val appMark = ImageView(this).apply {
            setImageResource(R.drawable.ic_brand_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "ONE UI CONCEPTS app icon"
        }
        top.addView(appMark, LinearLayout.LayoutParams(dp(58), dp(58)).apply { marginEnd = dp(14) })
        val brand = column()
        brand.addView(label("ONE UI CONCEPTS", 11f, accent, true))
        brand.addView(label("Your widgets", 28f, textColor, true))
        brand.addView(label("A calmer home-screen experience", 14f, subColor))
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(pill("BETA", if (dark) Color.rgb(61, 67, 91) else Color.rgb(229, 233, 250), accent))
        root.addView(top)
        root.addView(space(22))

        val clockCard = card(if (dark) Color.rgb(43, 53, 83) else Color.rgb(222, 229, 250), 22)
        clockCard.addView(label("CLOCK STUDIO", 11f, if (dark) Color.rgb(211, 220, 255) else Color.rgb(69, 83, 143), true))
        clockCard.addView(space(10))
        val clockPrefs = getSharedPreferences("bubble_clock_settings", MODE_PRIVATE)
        val is24Hour = clockPrefs.getBoolean("24_hour", false)
        val timePattern = if (is24Hour) "HH\nmm" else "hh\nmm"
        val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()))
        val clockPreview = label(time, 40f, if (dark) Color.WHITE else Color.rgb(30, 43, 78), true)
        clockPreview.typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
        clockPreview.letterSpacing = -0.025f
        clockCard.addView(clockPreview)
        clockCard.addView(label(LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), 14f,
            if (dark) Color.rgb(225, 230, 246) else Color.rgb(67, 78, 111)))
        clockCard.addView(space(16))
        clockCard.addView(label("Pixel-inspired digital bubble clock", 14f,
            if (dark) Color.rgb(225, 230, 246) else Color.rgb(67, 78, 111)))
        clockCard.addView(space(12))
        val clockButton = actionButton("Open Clock Studio", accent, Color.WHITE)
        clockButton.setOnClickListener { showClockInfo() }
        clockCard.addView(clockButton)
        root.addView(clockCard)

        root.addView(space(22))
        root.addView(label("YOUR WIDGETS", 12f, subColor, true))
        root.addView(space(10))
        root.addView(widgetCard(cardColor, textColor, subColor, "☀", "Weather", "Chennai · Live conditions", "Temperature and today's forecast", Color.rgb(48, 119, 183)))
        root.addView(space(10))
        root.addView(widgetCard(cardColor, textColor, subColor, "✓", "My Tasks", "Interactive checklist", "Tap a task on your home screen to complete it", Color.rgb(75, 91, 119)))
        root.addView(space(10))
        root.addView(widgetCard(cardColor, textColor, subColor, "₹", "Spending", "Monthly overview", "Demo figures · Personal data connection not configured", Color.rgb(28, 117, 87)))

        root.addView(space(22))
        val quick = card(cardColor, 18)
        quick.addView(label("MAKE IT YOURS", 12f, subColor, true))
        quick.addView(space(6))
        quick.addView(label("Add widgets to your home screen", 19f, textColor, true))
        quick.addView(label("Touch and hold an empty area on your Samsung home screen, choose Widgets, then select One UI Concepts.", 14f, subColor))
        quick.addView(space(12))
        val refresh = actionButton("Refresh widget previews", if (dark) Color.rgb(67, 79, 123) else Color.rgb(232, 236, 250), if (dark) Color.WHITE else accent)
        refresh.setOnClickListener { refreshWidgets() }
        quick.addView(refresh)
        root.addView(quick)
        root.addView(space(18))
        root.addView(label("Designed for Samsung One UI · Version 1.1", 12f, subColor).apply { gravity = Gravity.CENTER })
        setContentView(scroll)
        if (intent.getBooleanExtra(EXTRA_OPEN_CLOCK_STUDIO, false)) {
            intent.removeExtra(EXTRA_OPEN_CLOCK_STUDIO)
            showClockInfo()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_CLOCK_STUDIO, false)) {
            intent.removeExtra(EXTRA_OPEN_CLOCK_STUDIO)
            showClockInfo()
        }
    }

    private fun showClockInfo() {
        val prefs = getSharedPreferences("bubble_clock_settings", MODE_PRIVATE)
        val dialogContent = column().apply { setPadding(dp(20), dp(8), dp(20), dp(8)) }
        dialogContent.addView(label("DIGIT COLOUR", 12f, muted, true))
        dialogContent.addView(space(8))
        val paletteNames = listOf("Ocean", "Sunset", "Lavender", "Mint", "Monochrome")
        val paletteKeys = listOf("ocean", "sunset", "lavender", "mint", "mono")
        paletteNames.forEachIndexed { index, name ->
            val selected = prefs.getString("palette", "ocean") == paletteKeys[index]
            val button = actionButton(name, if (selected) accent else Color.rgb(235, 238, 246),
                if (selected) Color.WHITE else ink)
            button.setOnClickListener {
                prefs.edit().putString("palette", paletteKeys[index]).apply()
                refreshClockWidget()
                showClockInfo()
            }
            dialogContent.addView(button)
            dialogContent.addView(space(5))
        }
        dialogContent.addView(space(6))
        dialogContent.addView(label("TIME FORMAT", 12f, muted, true))
        dialogContent.addView(space(6))
        val formatRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val is24 = prefs.getBoolean("24_hour", false)
        val twelve = actionButton("12-hour", if (!is24) accent else Color.rgb(235, 238, 246), if (!is24) Color.WHITE else ink)
        val twentyFour = actionButton("24-hour", if (is24) accent else Color.rgb(235, 238, 246), if (is24) Color.WHITE else ink)
        twelve.setOnClickListener { prefs.edit().putBoolean("24_hour", false).apply(); refreshClockWidget(); showClockInfo() }
        twentyFour.setOnClickListener { prefs.edit().putBoolean("24_hour", true).apply(); refreshClockWidget(); showClockInfo() }
        formatRow.addView(twelve, LinearLayout.LayoutParams(0, dp(48), 1f))
        formatRow.addView(twentyFour, LinearLayout.LayoutParams(0, dp(48), 1f))
        dialogContent.addView(formatRow)
        android.app.AlertDialog.Builder(this)
            .setTitle("Clock Studio")
            .setView(dialogContent)
            .setPositiveButton("Done", null)
            .show()
    }

    private fun refreshClockWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, BubbleClockWidgetReceiver::class.java))
        if (ids.isNotEmpty()) sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            component = ComponentName(this@MainActivity, BubbleClockWidgetReceiver::class.java)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        })
        android.widget.Toast.makeText(this, "Clock appearance updated", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun refreshWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val providers = listOf(
            WeatherWidgetReceiver::class.java,
            TasksWidgetReceiver::class.java,
            SpendingWidgetReceiver::class.java,
            BubbleClockWidgetReceiver::class.java
        )
        providers.forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(this, provider))
            if (ids.isNotEmpty()) sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                component = ComponentName(this@MainActivity, provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
        android.widget.Toast.makeText(this, "Widget refresh requested", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun widgetCard(bg: Int, fg: Int, secondary: Int, symbol: String, title: String,
                           status: String, description: String, accentColor: Int): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(bg, 20)
        }
        val icon = TextView(this).apply {
            text = symbol
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 15)
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(46), dp(46)))
        val content = column().apply { setPadding(dp(13), 0, 0, 0) }
        content.addView(label(title, 17f, fg, true))
        content.addView(label(status, 13f, accentColor, true))
        content.addView(label(description, 12f, secondary))
        row.addView(content, LinearLayout.LayoutParams(0, -2, 1f))
        return row
    }

    private fun actionButton(text: String, bg: Int, fg: Int) = Button(this).apply {
        this.text = text
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(fg)
        isAllCaps = false
        background = rounded(bg, 16)
        stateListAnimator = null
        minHeight = dp(48)
        setPadding(dp(18), dp(8), dp(18), dp(8))
    }

    private fun pill(text: String, bg: Int, fg: Int) = TextView(this).apply {
        this.text = text
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(fg)
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(7), dp(12), dp(7))
        background = rounded(bg, 50)
    }

    private fun card(color: Int, radius: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(20))
        background = rounded(color, radius)
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(dp(2).toFloat(), 1f)
    }
    private fun space(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(height)) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
