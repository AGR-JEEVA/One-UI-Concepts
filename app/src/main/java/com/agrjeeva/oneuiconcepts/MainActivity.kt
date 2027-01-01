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
import android.widget.EditText
import android.widget.ImageView
import android.text.InputType
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    companion object {
        const val EXTRA_OPEN_CLOCK_STUDIO = "open_clock_studio"
        private const val TAB_WIDGETS = 0
        private const val TAB_THEMES = 1
        private const val TAB_ABOUT = 2
        private const val TAB_EDIT = 3
    }

    private var activeTab = TAB_WIDGETS
    private var editSection = "tasks"
    private var darkMode = false
    private var pageRoot: LinearLayout? = null
    private var pageScroll: ScrollView? = null

    private val ink = Color.rgb(27, 31, 42)
    private val muted = Color.rgb(105, 113, 128)
    private val accent = Color.rgb(79, 105, 218)
    private val purple = Color.rgb(135, 91, 232)
    private val teal = Color.rgb(0, 160, 157)
    private val blue = Color.rgb(50, 125, 207)
    private val green = Color.rgb(36, 151, 116)

    private val pageColor get() = if (darkMode) Color.rgb(12, 15, 24) else Color.rgb(244, 246, 251)
    private val cardColor get() = if (darkMode) Color.rgb(27, 32, 46) else Color.WHITE
    private val textColor get() = if (darkMode) Color.rgb(246, 247, 251) else ink
    private val subColor get() = if (darkMode) Color.rgb(170, 180, 198) else muted
    private val softColor get() = if (darkMode) Color.rgb(42, 49, 69) else Color.rgb(232, 236, 247)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkMode = (resources.configuration.uiMode and 0x30) == 0x20
        renderScreen()
        handleClockStudioIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleClockStudioIntent(intent)
    }

    private fun handleClockStudioIntent(source: Intent?) {
        if (source?.getBooleanExtra(EXTRA_OPEN_CLOCK_STUDIO, false) == true) {
            source.removeExtra(EXTRA_OPEN_CLOCK_STUDIO)
            activeTab = TAB_THEMES
            renderScreen()
            showClockInfo()
        }
    }

    private fun renderScreen() {
        val scroll = ScrollView(this).apply {
            setFillViewport(true)
            isVerticalScrollBarEnabled = false
            setBackgroundColor(pageColor)
            clipToPadding = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(14))
        }
        scroll.addView(root)
        pageRoot = root
        pageScroll = scroll

        when (activeTab) {
            TAB_WIDGETS -> buildWidgetsPage(root)
            TAB_THEMES -> buildThemesPage(root)
            TAB_EDIT -> buildEditorPage(root)
            else -> buildAboutPage(root)
        }

        root.addView(space(20))
        root.addView(buildBottomNavigation())
        setContentView(scroll)
    }

    private fun buildHeader(root: LinearLayout, eyebrow: String, heading: String, subtitle: String) {
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_brand_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "ONE UI CONCEPTS"
        }
        top.addView(logo, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginEnd = dp(13) })
        val words = column()
        words.addView(label(eyebrow.uppercase(Locale.getDefault()), 10f, accent, true))
        words.addView(label(heading, 25f, textColor, true))
        words.addView(label(subtitle, 13f, subColor))
        top.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(pill("BETA", if (darkMode) Color.rgb(49, 58, 91) else Color.rgb(228, 234, 255), if (darkMode) Color.rgb(174, 190, 255) else accent))
        root.addView(top)
    }

    private fun buildWidgetsPage(root: LinearLayout) {
        buildHeader(root, "ONE UI CONCEPTS", "Your widgets", "A calmer home-screen experience")
        root.addView(space(12))
        val today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
        val quickIntro = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(if (darkMode) Color.rgb(35, 43, 63) else Color.rgb(232, 237, 255), 18)
        }
        quickIntro.addView(label("✦", 19f, accent, true))
        quickIntro.addView(label("  $today  ·  3 widgets ready to personalise", 12f, if (darkMode) Color.rgb(205, 214, 255) else accent, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(quickIntro)
        root.addView(space(16))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(22))
            background = gradient(intArrayOf(Color.rgb(34, 57, 119), Color.rgb(83, 65, 165), Color.rgb(28, 126, 169)), 28)
            elevation = dp(3).toFloat()
            clipToOutline = true
        }
        val heroTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val heroWords = column()
        heroWords.addView(label("FEATURED WIDGET", 10f, Color.rgb(204, 220, 255), true))
        heroWords.addView(label("Bubble Clock", 22f, Color.WHITE, true))
        heroWords.addView(label("A playful take on time.", 13f, Color.rgb(226, 233, 255)))
        heroTop.addView(heroWords, LinearLayout.LayoutParams(0, -2, 1f))
        val prefs = getSharedPreferences("bubble_clock_settings", MODE_PRIVATE)
        val pattern = if (prefs.getBoolean("24_hour", false)) "HH:mm" else "hh:mm"
        val clock = LocalDateTime.now().format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
        val clockText = label(clock, 27f, Color.WHITE, true).apply {
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
            gravity = Gravity.CENTER
            background = rounded(Color.argb(45, 255, 255, 255), 18)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        heroTop.addView(clockText, LinearLayout.LayoutParams(dp(116), dp(82)))
        hero.addView(heroTop)
        hero.addView(space(16))
        val heroActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val customise = actionButton("Customise clock", Color.WHITE, Color.rgb(49, 65, 135))
        customise.setOnClickListener { activeTab = TAB_THEMES; renderScreen() }
        heroActions.addView(customise, LinearLayout.LayoutParams(0, dp(50), 1f))
        val preview = actionButton("Preview", Color.argb(42, 255, 255, 255), Color.WHITE)
        preview.setOnClickListener { showClockInfo() }
        heroActions.addView(preview, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginStart = dp(10) })
        hero.addView(heroActions)
        root.addView(hero)

        root.addView(space(24))
        val section = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        section.addView(label("Explore widgets", 20f, textColor, true), LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(label("3 available", 12f, subColor, true))
        root.addView(section)
        root.addView(space(12))

        root.addView(widgetTile("✓", "My Tasks", "Manage tasks, due dates and reminders", "OPEN", purple) {
            startActivity(Intent(this, TasksActivity::class.java))
        })
        root.addView(space(10))
        root.addView(widgetTile("12", "Bubble Clock", "Colourful digital clock display", "4 × 2", teal) {
            activeTab = TAB_THEMES
            renderScreen()
        })
        root.addView(space(10))
        root.addView(widgetTile("09", "Minimal Flip", "Tall condensed clock with a warm glass finish", "4 × 6", Color.rgb(168, 160, 145)) {
            launchWidgetPicker()
        })

        root.addView(space(20))
        val tip = infoCard("ADD TO HOME SCREEN", "Touch and hold an empty area on your home screen, open Widgets, then find ONE UI CONCEPTS.", "＋") {
            launchWidgetPicker()
        }
        root.addView(tip)
        root.addView(space(12))
        val refresh = actionButton("Refresh installed widgets", softColor, if (darkMode) Color.WHITE else accent)
        refresh.setOnClickListener { refreshWidgets() }
        root.addView(refresh)
    }

    private fun buildThemesPage(root: LinearLayout) {
        buildHeader(root, "PERSONALISE", "Make it yours", "A little more you, in every detail")
        root.addView(space(20))

        val prefs = getSharedPreferences("bubble_clock_settings", MODE_PRIVATE)
        val selected = prefs.getString("palette", "ocean") ?: "ocean"
        val palettes = listOf(
            Triple("Ocean", "ocean", intArrayOf(Color.rgb(0, 205, 201), Color.rgb(26, 93, 168))),
            Triple("Sunset", "sunset", intArrayOf(Color.rgb(255, 139, 113), Color.rgb(218, 72, 121))),
            Triple("Lavender", "lavender", intArrayOf(Color.rgb(190, 163, 255), Color.rgb(104, 113, 219))),
            Triple("Mint", "mint", intArrayOf(Color.rgb(124, 226, 187), Color.rgb(18, 147, 139))),
            Triple("Mono", "mono", intArrayOf(Color.rgb(224, 231, 242), Color.rgb(102, 116, 140)))
        )
        val chosenPalette = palettes.firstOrNull { it.second == selected } ?: palettes.first()

        val preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = gradient(chosenPalette.third, 26)
            elevation = dp(3).toFloat()
            clipToOutline = true
        }
        val previewHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val previewWords = column()
        previewWords.addView(label("LIVE PREVIEW", 10f, Color.argb(220, 255, 255, 255), true))
        previewWords.addView(label("Bubble Clock", 21f, Color.WHITE, true))
        previewWords.addView(label("Your selected colour style", 12f, Color.argb(220, 255, 255, 255)))
        previewHeader.addView(previewWords, LinearLayout.LayoutParams(0, -2, 1f))
        val timePattern = if (prefs.getBoolean("24_hour", false)) "HH:mm" else "hh:mm"
        val previewTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()))
        val timeBubble = label(previewTime, 24f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.argb(48, 255, 255, 255), 18)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
        }
        previewHeader.addView(timeBubble, LinearLayout.LayoutParams(dp(112), dp(72)))
        preview.addView(previewHeader)
        preview.addView(space(14))
        val previewFooter = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        previewFooter.addView(pill(chosenPalette.first.uppercase(Locale.getDefault()), Color.argb(48, 255, 255, 255), Color.WHITE))
        previewFooter.addView(label("  Applied to your clock widget", 11f, Color.argb(225, 255, 255, 255)))
        preview.addView(previewFooter)
        root.addView(preview)

        root.addView(space(22))
        val sectionTitle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        sectionTitle.addView(label("Colour palettes", 19f, textColor, true), LinearLayout.LayoutParams(0, -2, 1f))
        sectionTitle.addView(label("5 styles", 12f, subColor, true))
        root.addView(sectionTitle)
        root.addView(space(5))
        root.addView(label("Choose a look for your Bubble Clock widget.", 13f, subColor))
        root.addView(space(12))

        val paletteCard = card(cardColor, 22)
        palettes.forEachIndexed { index, item ->
            val isChosen = selected == item.second
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(8), dp(2), dp(8))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    prefs.edit().putString("palette", item.second).apply()
                    refreshClockWidget()
                    renderScreen()
                }
            }
            val swatch = View(this).apply {
                background = gradient(item.third, 13)
                elevation = dp(1).toFloat()
            }
            row.addView(swatch, LinearLayout.LayoutParams(dp(54), dp(48)))
            val words = column().apply { setPadding(dp(14), 0, 0, 0) }
            words.addView(label(item.first, 15f, textColor, true))
            words.addView(label(when (item.second) {
                "ocean" -> "Cool and refreshing"
                "sunset" -> "Warm and expressive"
                "lavender" -> "Soft and modern"
                "mint" -> "Fresh and balanced"
                else -> "Quiet and minimal"
            }, 11f, subColor))
            row.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
            val state = label(if (isChosen) "✓" else "›", if (isChosen) 18f else 23f,
                if (isChosen) teal else subColor, true).apply {
                gravity = Gravity.CENTER
                background = if (isChosen) rounded(if (darkMode) Color.rgb(42, 76, 76) else Color.rgb(224, 245, 239), 50) else null
            }
            row.addView(state, LinearLayout.LayoutParams(dp(38), dp(38)))
            paletteCard.addView(row)
            if (index < palettes.lastIndex) {
                val divider = View(this).apply { setBackgroundColor(if (darkMode) Color.rgb(48, 55, 70) else Color.rgb(237, 239, 245)) }
                paletteCard.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
            }
        }
        root.addView(paletteCard)
        root.addView(space(18))

        val timeCard = card(cardColor, 22)
        timeCard.addView(label("CLOCK DISPLAY", 11f, accent, true))
        timeCard.addView(space(7))
        timeCard.addView(label("Time format", 19f, textColor, true))
        timeCard.addView(label("Choose how time appears on your widget.", 13f, subColor))
        timeCard.addView(space(14))
        val is24 = prefs.getBoolean("24_hour", false)
        val now = LocalDateTime.now()
        val twelveExample = now.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))
        val twentyFourExample = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val twelve = actionButton("12-hour  ·  $twelveExample", if (!is24) accent else softColor, if (!is24) Color.WHITE else textColor)
        val twentyFour = actionButton("24-hour  ·  $twentyFourExample", if (is24) accent else softColor, if (is24) Color.WHITE else textColor)
        twelve.setOnClickListener { prefs.edit().putBoolean("24_hour", false).apply(); refreshClockWidget(); renderScreen() }
        twentyFour.setOnClickListener { prefs.edit().putBoolean("24_hour", true).apply(); refreshClockWidget(); renderScreen() }
        timeRow.addView(twelve, LinearLayout.LayoutParams(0, dp(50), 1f))
        timeRow.addView(twentyFour, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginStart = dp(9) })
        timeCard.addView(timeRow)
        root.addView(timeCard)
        root.addView(space(14))

        val refresh = actionButton("Refresh all widgets", softColor, if (darkMode) Color.WHITE else accent)
        refresh.setOnClickListener { refreshWidgets() }
        root.addView(refresh)
    }

    private fun buildEditorPage(root: LinearLayout) {
        buildHeader(root, "PERSONALISE", "Widget editor", "Fine-tune the content on your home screen")
        root.addView(space(18))

        val tasks = editSection == "tasks"
        val chooser = card(cardColor, 22)
        chooser.addView(label("CHOOSE A WIDGET", 11f, accent, true))
        chooser.addView(space(10))
        val choices = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tasksButton = actionButton("✓  My Tasks", if (tasks) accent else softColor, if (tasks) Color.WHITE else textColor)
        val spendingButton = actionButton("₹  Spending", if (!tasks) accent else softColor, if (!tasks) Color.WHITE else textColor)
        tasksButton.setOnClickListener { editSection = "tasks"; renderScreen() }
        spendingButton.setOnClickListener { editSection = "spending"; renderScreen() }
        choices.addView(tasksButton, LinearLayout.LayoutParams(0, dp(50), 1f))
        choices.addView(spendingButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginStart = dp(9) })
        chooser.addView(choices)
        root.addView(chooser)
        root.addView(space(14))

        val prefs = getSharedPreferences(if (tasks) "widget_tasks" else "widget_spending", MODE_PRIVATE)
        val panel = card(cardColor, 24)
        val intro = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val icon = label(if (tasks) "✓" else "₹", 21f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = gradient(if (tasks) intArrayOf(purple, blend(purple, Color.BLACK, 0.2f)) else intArrayOf(teal, blend(teal, Color.BLACK, 0.2f)), 15)
        }
        intro.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val introText = column().apply { setPadding(dp(12), 0, 0, 0) }
        introText.addView(label(if (tasks) "My Tasks" else "Spending", 18f, textColor, true))
        introText.addView(label(if (tasks) "Two quick checklist items" else "A simple manual summary", 12f, subColor))
        intro.addView(introText, LinearLayout.LayoutParams(0, -2, 1f))
        panel.addView(intro)
        panel.addView(space(16))
        val divider = View(this).apply { setBackgroundColor(if (darkMode) Color.rgb(48, 55, 70) else Color.rgb(237, 239, 245)) }
        panel.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
        panel.addView(space(15))
        panel.addView(label(if (tasks) "YOUR CHECKLIST" else "MONTHLY SUMMARY", 11f, accent, true))
        panel.addView(space(6))
        panel.addView(label(if (tasks) "Edit the two items shown on your widget." else "Set the amount and supporting label shown on your widget.", 13f, subColor))
        panel.addView(space(15))

        val firstValue = if (tasks) prefs.getString("task_one_text", "Review priorities") ?: "Review priorities" else prefs.getString("amount", "12450") ?: "12450"
        val secondValue = if (tasks) prefs.getString("task_two_text", "Plan the day") ?: "Plan the day" else prefs.getString("note", "Total spending · Personal") ?: "Total spending · Personal"
        val first = editorField(panel, if (tasks) "Task 1" else "Amount (₹)", firstValue, if (tasks) "e.g. Review priorities" else "e.g. 12450", if (tasks) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES else InputType.TYPE_CLASS_NUMBER)
        panel.addView(space(13))
        val second = editorField(panel, if (tasks) "Task 2" else "Subtitle", secondValue, if (tasks) "e.g. Plan the day" else "e.g. Monthly total", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        root.addView(panel)
        root.addView(space(14))

        val save = actionButton("Save changes", accent, Color.WHITE).apply {
            minHeight = dp(54)
            textSize = 14f
        }
        save.setOnClickListener {
            val a = first.text.toString().trim()
            val b = second.text.toString().trim()
            if (a.isBlank() || b.isBlank()) {
                android.widget.Toast.makeText(this, "Please fill in both fields.", android.widget.Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (tasks) {
                prefs.edit().putString("task_one_text", a).putString("task_two_text", b).apply()
                refreshProvider(TasksWidgetReceiver::class.java)
            } else {
                val digits = a.filter { it.isDigit() }
                if (digits.isEmpty()) {
                    android.widget.Toast.makeText(this, "Enter a valid amount in rupees.", android.widget.Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                prefs.edit().putString("amount", digits).putString("note", b).apply()
                refreshProvider(SpendingWidgetReceiver::class.java)
            }
            android.widget.Toast.makeText(this, "Widget content saved", android.widget.Toast.LENGTH_SHORT).show()
            activeTab = TAB_WIDGETS
            renderScreen()
        }
        root.addView(save)
        root.addView(space(9))
        val back = actionButton("Back to widgets", softColor, textColor)
        back.setOnClickListener { activeTab = TAB_WIDGETS; renderScreen() }
        root.addView(back)
        root.addView(space(14))
        root.addView(infoCard("TIP", if (tasks) "Tap a task on your home-screen widget to mark it complete. For reminders and due dates, open the full My Tasks app." else "This is a manual display amount; it is not connected to your bank or payment apps.", "i", null))
    }

    private fun editorField(parent: LinearLayout, title: String, value: String, hint: String, inputType: Int): EditText {
        val wrapper = column()
        wrapper.addView(label(title, 13f, textColor, true))
        wrapper.addView(space(6))
        val field = EditText(this).apply {
            setText(value)
            this.hint = hint
            this.inputType = inputType
            textSize = 16f
            setTextColor(textColor)
            setHintTextColor(subColor)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(softColor, 14)
            minHeight = dp(52)
            isSingleLine = true
        }
        wrapper.addView(field)
        parent.addView(wrapper)
        return field
    }

    private fun refreshProvider(provider: Class<out android.content.BroadcastReceiver>) {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, provider))
        if (ids.isNotEmpty()) sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            component = ComponentName(this@MainActivity, provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        })
    }

    private fun buildAboutPage(root: LinearLayout) {
        buildHeader(root, "ABOUT", "The little details", "A thoughtful companion for your Galaxy")
        root.addView(space(20))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(26), dp(22), dp(24))
            background = gradient(intArrayOf(Color.rgb(35, 58, 119), Color.rgb(78, 62, 153), Color.rgb(20, 116, 139)), 28)
            elevation = dp(3).toFloat()
            clipToOutline = true
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_brand_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "ONE UI CONCEPTS app logo"
        }
        brand.addView(logo, LinearLayout.LayoutParams(dp(88), dp(88)))
        brand.addView(space(12))
        brand.addView(label("ONE UI CONCEPTS", 20f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
        brand.addView(space(4))
        brand.addView(label("Small widgets. A calmer home screen.", 13f, Color.rgb(225, 235, 255)).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
        })
        brand.addView(space(14))
        brand.addView(pill("MADE FOR YOUR GALAXY", Color.argb(48, 255, 255, 255), Color.WHITE))
        root.addView(brand)

        root.addView(space(22))
        root.addView(label("The experience", 19f, textColor, true))
        root.addView(space(5))
        root.addView(label("Useful at a glance, personal by design.", 13f, subColor))
        root.addView(space(12))

        val features = card(cardColor, 22)
        val featureRows = listOf(
            Triple("✓", "My Tasks", "Keep priorities, due dates and reminders close at hand."),
            Triple("◷", "Bubble Clock", "A colourful clock with palettes and time-format choices."),
            Triple("✦", "Personalisation", "Choose a look that complements your home screen.")
        )
        featureRows.forEachIndexed { index, item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }
            val mark = label(item.first, 19f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = gradient(
                    if (index == 0) intArrayOf(purple, blend(purple, Color.BLACK, 0.2f))
                    else if (index == 1) intArrayOf(teal, blend(teal, Color.BLACK, 0.2f))
                    else intArrayOf(accent, blend(accent, Color.BLACK, 0.2f)), 13
                )
            }
            row.addView(mark, LinearLayout.LayoutParams(dp(44), dp(44)))
            val words = column().apply { setPadding(dp(13), 0, 0, 0) }
            words.addView(label(item.second, 15f, textColor, true))
            words.addView(label(item.third, 12f, subColor))
            row.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
            features.addView(row)
            if (index < featureRows.lastIndex) {
                val line = View(this).apply { setBackgroundColor(if (darkMode) Color.rgb(48, 55, 70) else Color.rgb(237, 239, 245)) }
                features.addView(line, LinearLayout.LayoutParams(-1, dp(1)))
            }
        }
        root.addView(features)

        root.addView(space(14))
        val privacy = infoCard("YOUR DATA, YOUR DEVICE",
            "Your task list is stored locally on this device. Reminders are delivered through Android notifications.",
            "⌑", null)
        root.addView(privacy)

        root.addView(space(14))
        val details = card(cardColor, 22)
        details.addView(label("APP DETAILS", 11f, accent, true))
        details.addView(space(10))
        val versionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        versionRow.addView(label("Version", 14f, subColor), LinearLayout.LayoutParams(0, -2, 1f))
        versionRow.addView(label("1.1", 14f, textColor, true))
        details.addView(versionRow)
        details.addView(space(9))
        val divider = View(this).apply { setBackgroundColor(if (darkMode) Color.rgb(48, 55, 70) else Color.rgb(237, 239, 245)) }
        details.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
        details.addView(space(9))
        val platformRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        platformRow.addView(label("Designed for", 14f, subColor), LinearLayout.LayoutParams(0, -2, 1f))
        platformRow.addView(label("Android · One UI", 14f, textColor, true))
        details.addView(platformRow)
        root.addView(details)

        root.addView(space(18))
        root.addView(label("ONE UI CONCEPTS", 12f, subColor, true).apply { gravity = Gravity.CENTER })
        root.addView(space(3))
        root.addView(label("Designed to make everyday moments simpler.", 11f, subColor).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER })
    }

    private fun buildBottomNavigation(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = rounded(cardColor, 24)
            elevation = dp(2).toFloat()
            clipToOutline = true
        }
        val entries = listOf(Triple("▦", "Widgets", TAB_WIDGETS), Triple("◉", "Themes", TAB_THEMES), Triple("✎", "Edit", TAB_EDIT), Triple("ⓘ", "About", TAB_ABOUT))
        entries.forEach { entry ->
            val chosen = activeTab == entry.third
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = if (chosen) rounded(if (darkMode) Color.rgb(49, 57, 86) else Color.rgb(231, 236, 255), 19) else null
                contentDescription = entry.second
                isClickable = true
                isFocusable = true
                setOnClickListener { activeTab = entry.third; renderScreen() }
            }
            item.addView(label(entry.first, 21f, if (chosen) (if (darkMode) Color.rgb(180, 194, 255) else accent) else subColor, true).apply { gravity = Gravity.CENTER })
            item.addView(label(entry.second, 11f, if (chosen) textColor else subColor, chosen).apply { gravity = Gravity.CENTER })
            bar.addView(item, LinearLayout.LayoutParams(0, dp(62), 1f))
        }
        return bar
    }

    private fun widgetTile(symbol: String, title: String, detail: String, size: String, tint: Int, action: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(cardColor, 22)
            elevation = dp(1).toFloat()
            clipToOutline = true
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val icon = TextView(this).apply {
            text = symbol
            textSize = if (symbol.length > 1) 17f else 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(intArrayOf(tint, blend(tint, Color.BLACK, 0.22f)), 15)
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val words = column().apply { setPadding(dp(13), 0, dp(6), 0) }
        words.addView(label(title, 16f, textColor, true))
        words.addView(label(detail, 12f, subColor))
        row.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
        val meta = column().apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
        meta.addView(pill(size, softColor, subColor))
        meta.addView(label("›", 23f, subColor).apply { gravity = Gravity.END })
        row.addView(meta)
        return row
    }

    private fun infoCard(title: String, detail: String, symbol: String, action: (() -> Unit)?): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(cardColor, 22)
            elevation = dp(1).toFloat()
            clipToOutline = true
            if (action != null) {
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            }
        }
        row.addView(label(symbol, 22f, accent, true), LinearLayout.LayoutParams(dp(38), -2))
        val words = column()
        words.addView(label(title, 11f, accent, true))
        words.addView(label(detail, 13f, textColor))
        row.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
        return row
    }

    private fun showClockInfo() {
        val prefs = getSharedPreferences("bubble_clock_settings", MODE_PRIVATE)
        val content = column().apply { setPadding(dp(18), dp(8), dp(18), dp(8)) }
        content.addView(label("Choose a colour palette and time format.", 14f, muted))
        content.addView(space(10))
        listOf("Ocean" to "ocean", "Sunset" to "sunset", "Lavender" to "lavender", "Mint" to "mint", "Monochrome" to "mono").forEach { item ->
            val button = actionButton(item.first, if (prefs.getString("palette", "ocean") == item.second) accent else Color.rgb(235, 238, 246),
                if (prefs.getString("palette", "ocean") == item.second) Color.WHITE else ink)
            button.setOnClickListener { prefs.edit().putString("palette", item.second).apply(); refreshClockWidget(); showClockInfo() }
            content.addView(button)
            content.addView(space(5))
        }
        val is24 = prefs.getBoolean("24_hour", false)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val twelve = actionButton("12-hour", if (!is24) accent else Color.rgb(235, 238, 246), if (!is24) Color.WHITE else ink)
        val twentyFour = actionButton("24-hour", if (is24) accent else Color.rgb(235, 238, 246), if (is24) Color.WHITE else ink)
        twelve.setOnClickListener { prefs.edit().putBoolean("24_hour", false).apply(); refreshClockWidget(); showClockInfo() }
        twentyFour.setOnClickListener { prefs.edit().putBoolean("24_hour", true).apply(); refreshClockWidget(); showClockInfo() }
        row.addView(twelve, LinearLayout.LayoutParams(0, dp(48), 1f))
        row.addView(twentyFour, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(8) })
        content.addView(space(8))
        content.addView(row)
        android.app.AlertDialog.Builder(this).setTitle("Clock Studio").setView(content).setPositiveButton("Done", null).show()
    }

    private fun launchWidgetPicker() {
        try {
            startActivity(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK))
        } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Add widgets from your home screen: touch and hold, then choose Widgets.", android.widget.Toast.LENGTH_LONG).show()
        }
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
        listOf(TasksWidgetReceiver::class.java,
            SpendingWidgetReceiver::class.java, BubbleClockWidgetReceiver::class.java).forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(this, provider))
            if (ids.isNotEmpty()) sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                component = ComponentName(this@MainActivity, provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
        android.widget.Toast.makeText(this, "Widget refresh requested", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun actionButton(text: String, bg: Int, fg: Int) = Button(this).apply {
        this.text = text
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(fg)
        isAllCaps = false
        background = rounded(bg, 15)
        stateListAnimator = null
        minHeight = dp(46)
        setPadding(dp(12), dp(6), dp(12), dp(6))
    }

    private fun pill(text: String, bg: Int, fg: Int) = TextView(this).apply {
        this.text = text
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(fg)
        gravity = Gravity.CENTER
        setPadding(dp(11), dp(7), dp(11), dp(7))
        background = rounded(bg, 50)
    }

    private fun card(color: Int, radius: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(20))
        background = rounded(color, radius)
        elevation = dp(1).toFloat()
        clipToOutline = true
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
    private fun gradient(colors: IntArray, radius: Int) = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
        cornerRadius = dp(radius).toFloat()
    }
    private fun blend(first: Int, second: Int, amount: Float): Int = Color.rgb(
        (Color.red(first) * (1f - amount) + Color.red(second) * amount).toInt(),
        (Color.green(first) * (1f - amount) + Color.green(second) * amount).toInt(),
        (Color.blue(first) * (1f - amount) + Color.blue(second) * amount).toInt()
    )
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
