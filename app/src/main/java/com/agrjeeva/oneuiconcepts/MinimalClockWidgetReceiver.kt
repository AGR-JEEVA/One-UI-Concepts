package com.agrjeeva.oneuiconcepts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.sqrt

/**
 * Minimal clock with a transparent widget surface and tall, clean white numerals.
 */
class MinimalClockWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("minimal_clock_settings", Context.MODE_PRIVATE)
        val use24Hour = prefs.getBoolean("24_hour", true)
        val time = LocalDateTime.now().format(
            DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "hh:mm", Locale.getDefault())
        )
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_minimal_clock)
            val options = manager.getAppWidgetOptions(id)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280).coerceAtLeast(80)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 140).coerceAtLeast(60)
            views.setImageViewBitmap(
                R.id.minimal_clock_time,
                createClockText(time, widthDp, heightDp, context.resources.displayMetrics.density)
            )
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
        }
    }

    private fun createClockText(time: String, widthDp: Int, heightDp: Int, density: Float): Bitmap {
        // Keep the bitmap comfortably below Binder's transaction budget. The previous
        // 6x full-size ARGB bitmap could exceed the limit and leave the launcher widget blank.
        val requestedWidth = (widthDp * density * 3f).toInt().coerceAtLeast(1)
        val requestedHeight = (heightDp * density * 3f).toInt().coerceAtLeast(1)
        val maxPixels = 180_000f
        val requestedPixels = requestedWidth.toFloat() * requestedHeight.toFloat()
        val reduction = if (requestedPixels > maxPixels) sqrt(maxPixels / requestedPixels) else 1f
        val width = (requestedWidth * reduction).toInt().coerceAtLeast(1)
        val height = (requestedHeight * reduction).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val typeface = if (android.os.Build.VERSION.SDK_INT >= 28) {
            Typeface.create(Typeface.create("sans-serif-condensed", Typeface.NORMAL), 300, false)
        } else {
            Typeface.create("sans-serif-condensed-light", Typeface.NORMAL)
        }

        val textSize = height * 0.67f
        val paint = Paint(
            Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or
                Paint.LINEAR_TEXT_FLAG or Paint.FILTER_BITMAP_FLAG
        ).apply {
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.LEFT
            color = Color.WHITE
            style = Paint.Style.FILL
            hinting = Paint.HINTING_ON
        }

        val colonScale = 1.28f
        val advances = FloatArray(time.length) { index ->
            val charWidth = paint.measureText(time, index, index + 1)
            if (time[index] == ':') charWidth * colonScale else charWidth
        }
        val totalWidth = advances.sum().coerceAtLeast(1f)
        val horizontalScale = minOf(1f, width * 0.90f / totalWidth)

        val bounds = android.graphics.Rect()
        paint.getTextBounds(time, 0, time.length, bounds)
        val baseline = height / 2f - (bounds.top + bounds.bottom) / 2f

        canvas.save()
        canvas.scale(horizontalScale, 1f, width / 2f, height / 2f)
        var cursor = width / 2f - totalWidth / 2f
        time.forEach { character ->
            val charWidth = paint.measureText(character.toString())
            if (character == ':') {
                canvas.save()
                canvas.scale(colonScale, 1f, cursor, baseline)
                canvas.drawText(character.toString(), cursor, baseline, paint)
                canvas.restore()
                cursor += charWidth * colonScale
            } else {
                canvas.drawText(character.toString(), cursor, baseline, paint)
                cursor += charWidth
            }
        }
        canvas.restore()
        return bitmap
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions)
        onUpdate(context, manager, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_TIME_TICK ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_DATE_CHANGED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MinimalClockWidgetReceiver::class.java)
            )
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        }
    }
}
