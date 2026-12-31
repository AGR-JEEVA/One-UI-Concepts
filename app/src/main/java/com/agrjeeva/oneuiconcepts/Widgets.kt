package com.agrjeeva.oneuiconcepts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.concurrent.thread

private const val TASK_PREFS = "widget_tasks"
private const val TASK_ONE_DONE = "task_one_done"
private const val TASK_TWO_DONE = "task_two_done"
private const val ACTION_TOGGLE_TASK = "com.agrjeeva.oneuiconcepts.TOGGLE_TASK"
private const val EXTRA_TASK_INDEX = "task_index"
private const val WEATHER_PREFS = "chennai_weather"
private const val WEATHER_TEMP = "temperature"
private const val WEATHER_CODE = "weather_code"
private const val WEATHER_HIGH = "high"
private const val WEATHER_LOW = "low"
private const val WEATHER_UPDATED = "updated"
private const val CLOCK_PREFS = "bubble_clock_settings"
private const val CLOCK_PALETTE = "palette"
private const val CLOCK_24H = "24_hour"

private data class WeatherSnapshot(
    val temperature: Int,
    val code: Int,
    val high: Int,
    val low: Int
)

private fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear sky"
    1, 2 -> "Mainly clear"
    3 -> "Cloudy"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95, 96, 99 -> "Thunderstorm"
    else -> "Current conditions"
}

private fun weatherEmoji(code: Int): String = when (code) {
    0, 1 -> "☀"
    2 -> "⛅"
    3, 45, 48 -> "☁"
    in 51..67, in 80..82 -> "🌧"
    in 71..77, 85, 86 -> "❄"
    in 95..99 -> "⛈"
    else -> "🌤"
}

private fun fetchChennaiWeather(): WeatherSnapshot {
    val url = URL(
        "https://api.open-meteo.com/v1/forecast" +
            "?latitude=13.0827&longitude=80.2707" +
            "&current=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&timezone=Asia%2FKolkata&forecast_days=1"
    )
    val connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10000
        readTimeout = 10000
        setRequestProperty("Accept", "application/json")
    }
    try {
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(response)
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        return WeatherSnapshot(
            current.getDouble("temperature_2m").toInt(),
            current.getInt("weather_code"),
            daily.getJSONArray("temperature_2m_max").getDouble(0).toInt(),
            daily.getJSONArray("temperature_2m_min").getDouble(0).toInt()
        )
    } finally {
        connection.disconnect()
    }
}

private fun saveWeather(context: Context, weather: WeatherSnapshot) {
    context.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE).edit()
        .putInt(WEATHER_TEMP, weather.temperature)
        .putInt(WEATHER_CODE, weather.code)
        .putInt(WEATHER_HIGH, weather.high)
        .putInt(WEATHER_LOW, weather.low)
        .putLong(WEATHER_UPDATED, System.currentTimeMillis())
        .apply()
}

private fun cachedWeather(context: Context): WeatherSnapshot? {
    val prefs = context.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)
    if (!prefs.contains(WEATHER_TEMP)) return null
    return WeatherSnapshot(
        prefs.getInt(WEATHER_TEMP, 0),
        prefs.getInt(WEATHER_CODE, -1),
        prefs.getInt(WEATHER_HIGH, 0),
        prefs.getInt(WEATHER_LOW, 0)
    )
}

private fun render(
    context: Context,
    manager: AppWidgetManager,
    ids: IntArray,
    title: String,
    main: String,
    detail: String,
    footer: String,
    background: Int,
    primaryColor: Int,
    secondaryColor: Int
) {
    val primary = context.getColor(primaryColor)
    val secondary = context.getColor(secondaryColor)
    ids.forEach { id ->
        val views = RemoteViews(context.packageName, R.layout.widget_card)
        views.setTextViewText(R.id.widget_title, title)
        views.setTextViewText(R.id.widget_main, main)
        views.setTextViewText(R.id.widget_detail, detail)
        views.setTextViewText(R.id.widget_footer, footer)
        views.setViewVisibility(R.id.widget_detail, android.view.View.VISIBLE)
        views.setViewVisibility(R.id.task_one, android.view.View.GONE)
        views.setViewVisibility(R.id.task_two, android.view.View.GONE)
        views.setInt(R.id.widget_card_root, "setBackgroundResource", background)
        views.setTextColor(R.id.widget_title, primary)
        views.setTextColor(R.id.widget_main, primary)
        views.setTextColor(R.id.widget_detail, secondary)
        views.setTextColor(R.id.widget_footer, secondary)
        manager.updateAppWidget(id, views)
    }
}

private fun renderWeather(context: Context, manager: AppWidgetManager, ids: IntArray) {
    val weather = cachedWeather(context)
    if (weather == null) {
        render(context, manager, ids, "WEATHER · CHENNAI", "--°", "Fetching current conditions…",
            "Weather by Open-Meteo", R.drawable.widget_weather_bg, R.color.widget_text_primary,
            R.color.widget_text_secondary)
        return
    }
    val prefs = context.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)
    val updatedAt = prefs.getLong(WEATHER_UPDATED, 0L)
    val freshness = if (updatedAt > 0L) {
        "Updated " + java.text.SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(java.util.Date(updatedAt))
    } else "Weather forecast"
    render(context, manager, ids, "WEATHER · CHENNAI",
        "${weather.temperature}°  ${weatherEmoji(weather.code)}",
        "${weatherDescription(weather.code)}  ·  H ${weather.high}°  L ${weather.low}°",
        "$freshness  ·  Open-Meteo", R.drawable.widget_weather_bg,
        R.color.widget_text_primary, R.color.widget_text_secondary)
}

private fun refreshChennaiWeather(
    context: Context,
    manager: AppWidgetManager,
    ids: IntArray,
    pendingResult: android.content.BroadcastReceiver.PendingResult
) {
    renderWeather(context, manager, ids)
    thread(name = "ChennaiWeatherRefresh") {
        try {
            val fresh = fetchChennaiWeather()
            saveWeather(context, fresh)
            val currentIds = manager.getAppWidgetIds(ComponentName(context, WeatherWidgetReceiver::class.java))
            if (currentIds.isNotEmpty()) renderWeather(context, manager, currentIds)
        } catch (_: Exception) {
            // Keep the last successful observation visible when the network is unavailable.
        } finally {
            pendingResult.finish()
        }
    }
}

private fun renderTasks(context: Context, manager: AppWidgetManager, ids: IntArray) {
    val prefs = context.getSharedPreferences(TASK_PREFS, Context.MODE_PRIVATE)
    val oneDone = prefs.getBoolean(TASK_ONE_DONE, false)
    val twoDone = prefs.getBoolean(TASK_TWO_DONE, false)
    val remaining = (if (oneDone) 0 else 1) + (if (twoDone) 0 else 1)
    val titleColor = context.getColor(R.color.widget_tasks_text)
    val secondaryColor = context.getColor(R.color.widget_tasks_secondary)

    ids.forEach { id ->
        val views = RemoteViews(context.packageName, R.layout.widget_card)
        views.setTextViewText(R.id.widget_title, "MY TASKS")
        views.setTextViewText(R.id.widget_main, when (remaining) {
            0 -> "All tasks completed!"
            1 -> "1 task remaining"
            else -> "$remaining tasks remaining"
        })
        views.setTextViewText(R.id.widget_footer, "Today's overview")
        views.setViewVisibility(R.id.widget_detail, android.view.View.GONE)
        views.setViewVisibility(R.id.task_one, android.view.View.VISIBLE)
        views.setViewVisibility(R.id.task_two, android.view.View.VISIBLE)
        views.setTextViewText(R.id.task_one, (if (oneDone) "☑  " else "□  ") + "Review priorities")
        views.setTextViewText(R.id.task_two, (if (twoDone) "☑  " else "□  ") + "Plan the day")
        views.setTextColor(R.id.widget_title, titleColor)
        views.setTextColor(R.id.widget_main, titleColor)
        views.setTextColor(R.id.task_one, secondaryColor)
        views.setTextColor(R.id.task_two, secondaryColor)
        views.setTextColor(R.id.widget_footer, secondaryColor)
        views.setInt(R.id.widget_card_root, "setBackgroundResource", R.drawable.widget_tasks_bg)

        val oneIntent = Intent(context, TasksWidgetReceiver::class.java).apply {
            action = ACTION_TOGGLE_TASK
            putExtra(EXTRA_TASK_INDEX, 1)
        }
        val twoIntent = Intent(context, TasksWidgetReceiver::class.java).apply {
            action = ACTION_TOGGLE_TASK
            putExtra(EXTRA_TASK_INDEX, 2)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.task_one,
            PendingIntent.getBroadcast(context, id * 10 + 1, oneIntent, flags))
        views.setOnClickPendingIntent(R.id.task_two,
            PendingIntent.getBroadcast(context, id * 10 + 2, twoIntent, flags))
        manager.updateAppWidget(id, views)
    }
}

abstract class AdaptiveWidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        onUpdate(context, manager, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        }
    }
}

class WeatherWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refreshChennaiWeather(context, manager, ids, goAsync())
    }
}

class TasksWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        renderTasks(context, manager, ids)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TASK) {
            val index = intent.getIntExtra(EXTRA_TASK_INDEX, 0)
            val prefs = context.getSharedPreferences(TASK_PREFS, Context.MODE_PRIVATE)
            when (index) {
                1 -> prefs.edit().putBoolean(TASK_ONE_DONE, !prefs.getBoolean(TASK_ONE_DONE, false)).apply()
                2 -> prefs.edit().putBoolean(TASK_TWO_DONE, !prefs.getBoolean(TASK_TWO_DONE, false)).apply()
            }
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TasksWidgetReceiver::class.java))
            if (ids.isNotEmpty()) renderTasks(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }
}

class SpendingWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "THIS MONTH", "₹12,450",
            "Total spending  ·  Demo data", "Spending overview",
            R.drawable.widget_spending_bg, R.color.widget_text_primary,
            R.color.widget_text_secondary)
}

private data class ClockPalette(val fills: IntArray, val outline: Int)

private fun clockPalette(name: String): ClockPalette = when (name) {
    "sunset" -> ClockPalette(intArrayOf(0xFFFFB36B.toInt(), 0xFFFF7895.toInt(), 0xFFFFD18A.toInt(), 0xFFFF8D6E.toInt()), 0xFF572B42.toInt())
    "lavender" -> ClockPalette(intArrayOf(0xFFC5B8FF.toInt(), 0xFF8C9EFF.toInt(), 0xFFE0C8FF.toInt(), 0xFFA9B8FF.toInt()), 0xFF34345F.toInt())
    "mint" -> ClockPalette(intArrayOf(0xFF9AF0CF.toInt(), 0xFF55CBB5.toInt(), 0xFFB9F3D8.toInt(), 0xFF72D9C2.toInt()), 0xFF174D4B.toInt())
    "mono" -> ClockPalette(intArrayOf(0xFFFFFFFF.toInt(), 0xFFD8DDE8.toInt(), 0xFFF2F4F8.toInt(), 0xFFBBC4D3.toInt()), 0xFF3A4251.toInt())
    else -> ClockPalette(intArrayOf(0xFF087C7C.toInt(), 0xFF00D9D5.toInt(), 0xFFB4D0FF.toInt(), 0xFF087C8B.toInt()), 0xFF063F49.toInt())
}

private fun bubbleDigitPath(digit: Char): Path {
    val p = Path()
    when (digit) {
        '0' -> { p.moveTo(48f, 7f); p.cubicTo(18f, 5f, 7f, 27f, 9f, 69f); p.cubicTo(10f, 111f, 22f, 134f, 51f, 132f); p.cubicTo(81f, 131f, 94f, 108f, 91f, 68f); p.cubicTo(89f, 27f, 77f, 9f, 48f, 7f); p.close() }
        '1' -> { p.moveTo(23f, 39f); p.cubicTo(37f, 31f, 48f, 20f, 59f, 8f); p.cubicTo(64f, 3f, 73f, 7f, 73f, 15f); p.lineTo(73f, 116f); p.cubicTo(73f, 128f, 66f, 134f, 57f, 134f); p.cubicTo(47f, 134f, 40f, 128f, 40f, 117f); p.lineTo(40f, 48f); p.cubicTo(34f, 53f, 27f, 57f, 20f, 58f); p.cubicTo(11f, 59f, 6f, 53f, 8f, 45f); p.cubicTo(10f, 40f, 16f, 37f, 23f, 39f); p.close() }
        '2' -> { p.moveTo(15f, 34f); p.cubicTo(17f, 10f, 39f, 1f, 62f, 7f); p.cubicTo(88f, 13f, 98f, 39f, 83f, 61f); p.cubicTo(72f, 78f, 43f, 103f, 17f, 124f); p.cubicTo(14f, 127f, 16f, 132f, 22f, 132f); p.lineTo(87f, 132f) }
        '3' -> { p.moveTo(17f, 23f); p.cubicTo(32f, 5f, 66f, 2f, 82f, 22f); p.cubicTo(99f, 44f, 80f, 64f, 53f, 68f); p.cubicTo(80f, 68f, 99f, 86f, 91f, 111f); p.cubicTo(82f, 139f, 42f, 145f, 15f, 119f) }
        '4' -> { p.moveTo(66f, 128f); p.cubicTo(66f, 104f, 66f, 78f, 66f, 14f); p.cubicTo(66f, 8f, 59f, 5f, 55f, 11f); p.cubicTo(42f, 30f, 23f, 58f, 12f, 78f); p.cubicTo(8f, 86f, 13f, 94f, 22f, 94f); p.lineTo(91f, 94f) }
        '5' -> { p.moveTo(82f, 10f); p.lineTo(30f, 10f); p.lineTo(24f, 58f); p.cubicTo(40f, 46f, 70f, 48f, 84f, 68f); p.cubicTo(106f, 102f, 78f, 136f, 42f, 130f); p.cubicTo(28f, 128f, 18f, 122f, 12f, 114f) }
        '6' -> { p.moveTo(77f, 12f); p.cubicTo(49f, 1f, 20f, 23f, 13f, 58f); p.cubicTo(5f, 94f, 17f, 128f, 49f, 133f); p.cubicTo(78f, 138f, 97f, 116f, 92f, 88f); p.cubicTo(88f, 62f, 65f, 51f, 44f, 63f); p.cubicTo(25f, 74f, 20f, 96f, 32f, 112f); p.cubicTo(44f, 126f, 67f, 121f, 72f, 105f) }
        '7' -> { p.moveTo(18f, 14f); p.cubicTo(37f, 13f, 64f, 13f, 84f, 14f); p.cubicTo(91f, 14f, 94f, 20f, 91f, 27f); p.cubicTo(77f, 60f, 59f, 101f, 44f, 130f) }
        '8' -> { p.moveTo(50f, 68f); p.cubicTo(24f, 68f, 10f, 51f, 14f, 29f); p.cubicTo(18f, 5f, 43f, 1f, 57f, 7f); p.cubicTo(80f, 15f, 89f, 39f, 77f, 56f); p.cubicTo(71f, 65f, 61f, 68f, 50f, 68f); p.cubicTo(23f, 68f, 9f, 88f, 14f, 111f); p.cubicTo(19f, 137f, 48f, 145f, 68f, 132f); p.cubicTo(91f, 117f, 92f, 88f, 73f, 75f); p.cubicTo(66f, 70f, 58f, 68f, 50f, 68f) }
        '9' -> { p.moveTo(82f, 65f); p.cubicTo(69f, 85f, 41f, 88f, 22f, 69f); p.cubicTo(1f, 48f, 12f, 10f, 46f, 7f); p.cubicTo(80f, 4f, 96f, 32f, 91f, 68f); p.cubicTo(87f, 103f, 70f, 127f, 35f, 133f); p.cubicTo(27f, 134f, 22f, 128f, 24f, 121f) }
    }
    return p
}

private fun bubbleDigitHighlightPath(digit: Char): Path {
    val p = Path()
    when (digit) {
        '0' -> { p.moveTo(17f, 42f); p.cubicTo(19f, 20f, 32f, 12f, 49f, 13f) }
        '1' -> { p.moveTo(17f, 43f); p.cubicTo(30f, 37f, 43f, 23f, 56f, 12f) }
        '2' -> { p.moveTo(22f, 32f); p.cubicTo(26f, 15f, 43f, 10f, 58f, 16f) }
        '3' -> { p.moveTo(22f, 24f); p.cubicTo(37f, 11f, 61f, 10f, 73f, 24f) }
        '4' -> { p.moveTo(57f, 19f); p.cubicTo(45f, 38f, 29f, 62f, 20f, 79f) }
        '5' -> { p.moveTo(75f, 17f); p.lineTo(36f, 17f); p.lineTo(31f, 49f) }
        '6' -> { p.moveTo(69f, 17f); p.cubicTo(46f, 10f, 27f, 29f, 20f, 55f) }
        '7' -> { p.moveTo(20f, 19f); p.lineTo(77f, 19f) }
        '8' -> { p.moveTo(25f, 29f); p.cubicTo(29f, 13f, 47f, 10f, 62f, 16f) }
        '9' -> { p.moveTo(69f, 22f); p.cubicTo(56f, 11f, 36f, 13f, 25f, 27f) }
    }
    return p
}

private fun bubbleClockBitmap(context: Context, digits: String, widthPx: Int, heightPx: Int): Bitmap {
    val prefs = context.getSharedPreferences(CLOCK_PREFS, Context.MODE_PRIVATE)
    val palette = clockPalette(prefs.getString(CLOCK_PALETTE, "ocean") ?: "ocean")
    val width = widthPx.coerceIn(160, 1600)
    val height = heightPx.coerceIn(120, 1200)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Scale the artwork proportionally to the available widget area, then centre it.
    val baseWidth = 640f
    val baseHeight = 440f
    val scale = minOf(width / baseWidth, height / baseHeight)
    val artWidth = baseWidth * scale
    val artHeight = baseHeight * scale
    val offsetX = (width - artWidth) / 2f
    val offsetY = (height - artHeight) / 2f
    canvas.save()
    canvas.translate(offsetX, offsetY)
    canvas.scale(scale, scale)

    val positions = arrayOf(
        Pair(170f, 62f), Pair(330f, 62f),
        Pair(170f, 202f), Pair(330f, 202f)
    )
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 84f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = android.graphics.Color.BLACK
        alpha = 42
    }
    val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 78f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = palette.outline
    }
    val fills = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 62f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = android.graphics.Color.WHITE
        alpha = 96
    }
    digits.take(4).forEachIndexed { index, digit ->
        val (x, y) = positions[index]
        val path = bubbleDigitPath(digit).apply {
            transform(android.graphics.Matrix().apply {
                setScale(1.30f, 1.25f)
                postTranslate(x, y)
            })
        }
        // A restrained offset shadow gives each numeral a soft, raised edge.
        canvas.save()
        canvas.translate(0f, 4f)
        canvas.drawPath(path, shadow)
        canvas.restore()
        canvas.drawPath(path, outline)

        val base = palette.fills[index]
        fun tone(factor: Float): Int = android.graphics.Color.rgb(
            (android.graphics.Color.red(base) * factor).toInt().coerceIn(0, 255),
            (android.graphics.Color.green(base) * factor).toInt().coerceIn(0, 255),
            (android.graphics.Color.blue(base) * factor).toInt().coerceIn(0, 255)
        )
        fills.shader = android.graphics.LinearGradient(
            x, y, x + 95f, y + 145f,
            intArrayOf(tone(1.24f), base, tone(0.76f)),
            floatArrayOf(0f, 0.54f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fills)
        fills.shader = null

        // Keep the signature glossy bubble highlight, slightly clearer at widget size.
        val highlightPath = bubbleDigitHighlightPath(digit).apply {
            transform(android.graphics.Matrix().apply {
                setScale(1.30f, 1.25f)
                postTranslate(x, y)
            })
        }
        canvas.drawPath(highlightPath, highlight)
    }
    canvas.restore()
    return bitmap
}
class BubbleClockWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val now = LocalDateTime.now()
        val prefs = context.getSharedPreferences(CLOCK_PREFS, Context.MODE_PRIVATE)
        val is24Hour = prefs.getBoolean(CLOCK_24H, false)
        val digits = if (is24Hour) now.format(DateTimeFormatter.ofPattern("HHmm", Locale.getDefault()))
            else now.format(DateTimeFormatter.ofPattern("hhmm", Locale.getDefault()))
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            // Keep the widget fully transparent: only the custom digit artwork is rendered.
            views.setInt(R.id.widget_card_root, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
            views.setViewPadding(R.id.widget_card_root, 0, 0, 0, 0)
            views.setViewVisibility(R.id.widget_title, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_main, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_detail, android.view.View.GONE)
            views.setViewVisibility(R.id.task_one, android.view.View.GONE)
            views.setViewVisibility(R.id.task_two, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_footer, android.view.View.GONE)
            views.setViewVisibility(R.id.bubble_clock_art, android.view.View.VISIBLE)
            val options = manager.getAppWidgetOptions(id)
            val density = context.resources.displayMetrics.density
            // Samsung launchers may report the resized cell bounds in MAX dimensions.
            // Prefer those bounds so the artwork fills the selected widget area.
            val widthDp = options.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            ).coerceAtLeast(160)
            val heightDp = options.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            ).coerceAtLeast(72)
            val widthPx = (widthDp * density).toInt()
            val heightPx = (heightDp * density).toInt()
            views.setImageViewBitmap(R.id.bubble_clock_art, bubbleClockBitmap(context, digits, widthPx, heightPx))

            // Tapping the transparent clock opens this app directly in Clock Studio.
            // Prefer Samsung's native Clock package on Galaxy devices.
            val samsungClockIntent = context.packageManager.getLaunchIntentForPackage(
                "com.sec.android.app.clockpackage"
            )?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val alarmClockIntent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openClockIntent = when {
                samsungClockIntent != null -> samsungClockIntent
                alarmClockIntent.resolveActivity(context.packageManager) != null -> alarmClockIntent
                else -> Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_CLOCK_STUDIO, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
            val openClockPendingIntent = PendingIntent.getActivity(
                context,
                id,
                openClockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_card_root, openClockPendingIntent)
            manager.updateAppWidget(id, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_TIME_TICK ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BubbleClockWidgetReceiver::class.java))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        }
    }
}
