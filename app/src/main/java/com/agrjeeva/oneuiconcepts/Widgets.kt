package com.agrjeeva.oneuiconcepts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TASK_PREFS = "widget_tasks"
private const val TASK_ONE_DONE = "task_one_done"
private const val TASK_TWO_DONE = "task_two_done"
private const val ACTION_TOGGLE_TASK = "com.agrjeeva.oneuiconcepts.TOGGLE_TASK"
private const val EXTRA_TASK_INDEX = "task_index"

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

private fun renderTasks(context: Context, manager: AppWidgetManager, ids: IntArray) {
    val prefs = context.getSharedPreferences(TASK_PREFS, Context.MODE_PRIVATE)
    val oneDone = prefs.getBoolean(TASK_ONE_DONE, false)
    val twoDone = prefs.getBoolean(TASK_TWO_DONE, false)
    val remaining = (if (oneDone) 0 else 1) + (if (twoDone) 0 else 1)
    val dark = (context.resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
    val titleColor = context.getColor(R.color.widget_tasks_text)
    val secondaryColor = context.getColor(R.color.widget_tasks_secondary)

    ids.forEach { id ->
        val views = RemoteViews(context.packageName, R.layout.widget_card)
        views.setTextViewText(R.id.widget_title, "MY TASKS")
        views.setTextViewText(R.id.widget_main, "$remaining tasks remaining")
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

class BubbleClockWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val now = LocalDateTime.now()
        val time = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        render(context, manager, ids, "BUBBLE CLOCK", time, "☀  28°", date,
            R.drawable.widget_clock_bg, R.color.widget_clock_text,
            R.color.widget_clock_secondary)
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
