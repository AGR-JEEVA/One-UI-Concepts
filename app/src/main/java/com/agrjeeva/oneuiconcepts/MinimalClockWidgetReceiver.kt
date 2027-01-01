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
            views.setImageViewBitmap(R.id.minimal_clock_time, createLiquidGlassText(time))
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

    private fun createLiquidGlassText(time: String): Bitmap {
        // A transparent bitmap lets the glass treatment live on the glyphs only.
        val width = 700
        val height = 1000
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Use Android's condensed light system face for the tall, narrow SF-style clock proportions.
        val typeface = Typeface.create("sans-serif-condensed-light", Typeface.NORMAL)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            textSize = 390f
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
        val horizontalScale = 0.84f
        val verticalScale = 1.55f
        canvas.save()
        canvas.scale(horizontalScale, verticalScale, width / 2f, height / 2f)
        val baseline = height / 2f - (bounds.top + bounds.bottom) / 2f
        // A very soft halo is clipped to the glyph outline; no panel is drawn.
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 390f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = Color.argb(35, 210, 238, 255)
            setShadowLayer(8f, 0f, 0f, Color.argb(75, 190, 225, 255))
        }
        canvas.drawText(time, width / 2f, baseline, glowPaint)

        // A fine cool inner contour makes the digits read as rounded glass.
        val contourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 390f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = Color.argb(72, 105, 157, 198)
        }
        canvas.drawText(time, width / 2f, baseline, contourPaint)

        // A restrained cool shadow adds depth without creating a panel behind the clock.
        val depthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 390f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            color = Color.argb(48, 18, 42, 68)
            setShadowLayer(3f, 1.5f, 2.5f, Color.argb(55, 20, 45, 72))
        }
        canvas.drawText(time, width / 2f, baseline, depthPaint)

        // Translucent cool-white fill, like a softly refracting glass surface.
        canvas.drawText(time, width / 2f, baseline, textPaint)

        // Fine upper-left specular rim and a faint lower edge create the glass highlight.
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 390f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 1.35f
            color = Color.argb(145, 255, 255, 255)
        }
        canvas.save()
        canvas.translate(-0.8f, -1.1f)
        canvas.drawText(time, width / 2f, baseline, highlightPaint)
        canvas.restore()

        val lowerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 390f
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            color = Color.argb(65, 120, 175, 210)
        }
        canvas.save()
        canvas.translate(0.7f, 1.0f)
        canvas.drawText(time, width / 2f, baseline, lowerRimPaint)
        canvas.restore()
        canvas.restore()
        return bitmap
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