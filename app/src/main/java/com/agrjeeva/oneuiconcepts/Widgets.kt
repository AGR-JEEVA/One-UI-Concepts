package com.agrjeeva.oneuiconcepts

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
        views.setInt(R.id.widget_card_root, "setBackgroundResource", background)
        views.setTextColor(R.id.widget_title, primary)
        views.setTextColor(R.id.widget_main, primary)
        views.setTextColor(R.id.widget_detail, secondary)
        views.setTextColor(R.id.widget_footer, secondary)
        manager.updateAppWidget(id, views)
    }
}

abstract class AdaptiveWidgetProvider : AppWidgetProvider() {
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
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "WEATHER", "28°  ☀", "Partly cloudy  ·  H 30°  L 22°",
            "Weather preview", R.drawable.widget_weather_bg, R.color.widget_text_primary,
            R.color.widget_text_secondary)
}

class TasksWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "MY TASKS", "2 tasks remaining",
            "□  Review priorities\n□  Plan the day", "Today's overview",
            R.drawable.widget_tasks_bg, R.color.widget_tasks_text,
            R.color.widget_tasks_secondary)
}

class SpendingWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "THIS MONTH", "₹12,450",
            "Total spending  ·  Demo data", "Spending overview",
            R.drawable.widget_spending_bg, R.color.widget_text_primary,
            R.color.widget_text_secondary)
}

class BubbleClockWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val now = LocalDateTime.now()
        val time = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        render(context, manager, ids, "BUBBLE CLOCK", time, "☀  28°", date,
            R.drawable.widget_clock_bg, R.color.widget_clock_text,
            R.color.widget_clock_secondary)
    }
}
