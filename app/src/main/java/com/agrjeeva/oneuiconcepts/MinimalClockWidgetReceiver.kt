package com.agrjeeva.oneuiconcepts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Style 02: Minimal Flip.
 * Kept separate from BubbleClockWidgetReceiver and its preferences/rendering.
 */
class MinimalClockWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("minimal_clock_settings", Context.MODE_PRIVATE)
        val use24Hour = prefs.getBoolean("24_hour", true)
        val now = LocalDateTime.now()
        val time = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "hh:mm", Locale.getDefault()))
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_minimal_clock)
            val styledTime = SpannableString(time).apply {
                val colonIndex = indexOf(':')
                if (colonIndex >= 0) setSpan(RelativeSizeSpan(1.22f), colonIndex, colonIndex + 1, SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            views.setTextViewText(R.id.minimal_clock_time, styledTime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setViewAlpha(R.id.minimal_clock_time, 0f)
            }
            
            val open = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_CLOCK_STUDIO, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context, id + 9200, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.minimal_clock_root, pending)
            manager.updateAppWidget(id, views)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val handler = Handler(Looper.getMainLooper())
                listOf(0.35f, 0.7f, 1f).forEachIndexed { frame, alpha ->
                    handler.postDelayed({
                        val frameViews = RemoteViews(context.packageName, R.layout.widget_minimal_clock)
                        frameViews.setTextViewText(R.id.minimal_clock_time, styledTime)
                        frameViews.setViewAlpha(R.id.minimal_clock_time, alpha)
                        frameViews.setOnClickPendingIntent(R.id.minimal_clock_root, pending)
                        manager.updateAppWidget(id, frameViews)
                    }, (frame + 1) * 55L)
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_TIME_TICK ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_DATE_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MinimalClockWidgetReceiver::class.java))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        }
    }
}