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
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Minimal clock with transparent widget surface and liquid-glass numerals.
 */
class MinimalClockWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("minimal_clock_settings", Context.MODE_PRIVATE)
        val use24Hour = prefs.getBoolean("24_hour", true)
        val now = LocalDateTime.now()
        val time = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "hh:mm", Locale.getDefault()))
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_minimal_clock)
            val options = manager.getAppWidgetOptions(id)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280).coerceAtLeast(180)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 280).coerceAtLeast(180)
            views.setImageViewBitmap(R.id.minimal_clock_time, createLiquidGlassText(time, widthDp, heightDp, context.resources.displayMetrics.density))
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

    private fun createLiquidGlassText(time: String, widthDp: Int, heightDp: Int, density: Float): Bitmap {
        // Render at 3x physical widget resolution for crisp edges on high-density screens.
        val width = (widthDp * density * 3f).toInt().coerceIn(900, 2400)
        val height = (heightDp * density * 3f).toInt().coerceIn(900, 2400)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Use Android's condensed light system face for the tall, narrow SF-style clock proportions.
        val typeface = if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.create("sans-serif", Typeface.NORMAL), 100, false) else Typeface.create("sans-serif-thin", Typeface.NORMAL)
        val textSize = minOf(height * 0.58f, width * 0.205f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            shader = LinearGradient(
                0f, 150f, 0f, 850f,
                intArrayOf(
                    Color.argb(238, 255, 255, 255),
                    Color.argb(205, 232, 247, 255),
                    Color.argb(248, 255, 255, 255),
                    Color.argb(190, 205, 231, 245)
                ),
                floatArrayOf(0f, 0.38f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
            setShadowLayer(5f, 0f, 3f, Color.argb(85, 35, 65, 90))
        }
        val bounds = android.graphics.Rect()
        textPaint.getTextBounds(time, 0, time.length, bounds)
        canvas.save()
        val baseline = height / 2f - (bounds.top + bounds.bottom) / 2f
        // Keep the glass treatment on the glyphs themselves: a clean thin fill,
        // restrained refractive edge and tiny specular highlight (no broad glow).
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = Color.argb(85, 105, 157, 198)
        }
        canvas.drawText(time, width / 2f, baseline, edgePaint)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            shader = LinearGradient(
                0f, baseline - textSize * 0.7f, 0f, baseline + textSize * 0.7f,
                intArrayOf(
                    Color.argb(238, 255, 255, 255),
                    Color.argb(218, 231, 245, 255),
                    Color.argb(248, 255, 255, 255),
                    Color.argb(218, 220, 239, 250)
                ),
                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            setShadowLayer(1.8f, 0f, 1.2f, Color.argb(45, 25, 55, 82))
        }
        canvas.drawText(time, width / 2f, baseline, fillPaint)

        // Hairline upper rim: glass highlight without making the numerals look bold.
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 0.65f
            color = Color.argb(115, 255, 255, 255)
        }
        canvas.save()
        canvas.translate(-0.45f, -0.65f)
        canvas.drawText(time, width / 2f, baseline, highlightPaint)
        canvas.restore()

        canvas.restore()
        return bitmap
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions)
        onUpdate(context, manager, intArrayOf(appWidgetId))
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