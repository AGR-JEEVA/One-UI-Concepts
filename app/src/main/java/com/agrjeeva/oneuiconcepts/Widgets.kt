package com.agrjeeva.oneuiconcepts

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun render(context: Context, manager: AppWidgetManager, ids: IntArray, title: String, main: String, detail: String, footer: String, background: Int) {
    ids.forEach { id ->
        val views = RemoteViews(context.packageName, R.layout.widget_card)
        views.setTextViewText(R.id.widget_title, title)
        views.setTextViewText(R.id.widget_main, main)
        views.setTextViewText(R.id.widget_detail, detail)
        views.setTextViewText(R.id.widget_footer, footer)
        views.setInt(R.id.widget_card_root, "setBackgroundColor", background)
        manager.updateAppWidget(id, views)
    }
}

class WeatherWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "WEATHER", "28°  ☀", "Partly cloudy  ·  H 30°  L 22°", "Weather preview", 0xFF287BC1.toInt())
}

class TasksWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "MY TASKS", "2 tasks remaining", "□  Review priorities\n□  Plan the day", "Today's overview", 0xFF30343B.toInt())
}

class SpendingWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        render(context, manager, ids, "THIS MONTH", "₹12,450", "Total spending  ·  Demo data", "Spending overview", 0xFF176B52.toInt())
}

class BubbleClockWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val now = LocalDateTime.now()
        val time = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        render(context, manager, ids, "BUBBLE CLOCK", time, "☀  28°", date, 0xFFBFE0FF.toInt())
    }
}
