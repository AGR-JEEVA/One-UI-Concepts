package com.agrjeeva.oneuiconcepts

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val white = ColorProvider(Color(0xFFFFFFFF))
private val navy = ColorProvider(Color(0xFF102B4E))

class WeatherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WeatherContent() }
    }
}

@androidx.compose.runtime.Composable
private fun WeatherContent() {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF2687E8))).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("WEATHER  •  DEMO", style = TextStyle(color = white, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        Text("28°", style = TextStyle(color = white, fontSize = 34.sp, fontWeight = FontWeight.Bold))
        Text("Partly cloudy  •  High 30° / Low 22°", style = TextStyle(color = white, fontSize = 13.sp))
        Text("Forecast preview • Connect live weather next", style = TextStyle(color = white, fontSize = 10.sp))
    }
}

class TasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { TasksContent() }
    }
}

@androidx.compose.runtime.Composable
private fun TasksContent() {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF24262B))).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("MY TASKS", style = TextStyle(color = white, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        Text("Today  •  2 remaining", style = TextStyle(color = white, fontSize = 20.sp, fontWeight = FontWeight.Bold))
        Text("□  Review priorities", style = TextStyle(color = white, fontSize = 14.sp))
        Text("□  Plan the day", style = TextStyle(color = white, fontSize = 14.sp))
        Text("Tap to open app • Demo tasks", style = TextStyle(color = white, fontSize = 10.sp))
    }
}

class SpendingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { SpendingContent() }
    }
}

@androidx.compose.runtime.Composable
private fun SpendingContent() {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFF0E6B4D))).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("THIS MONTH", style = TextStyle(color = white, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        Text("₹12,450", style = TextStyle(color = white, fontSize = 30.sp, fontWeight = FontWeight.Bold))
        Text("Total spending  •  Demo data", style = TextStyle(color = white, fontSize = 13.sp))
        Text("Budget tracking coming next", style = TextStyle(color = white, fontSize = 10.sp))
    }
}

class BubbleClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val compact = context.getSharedPreferences(BubbleClockState.PREFS, Context.MODE_PRIVATE)
            .getBoolean(BubbleClockState.COMPACT, false)
        val now = LocalDateTime.now()
        val time = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))

        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize()
                    .background(ImageProvider(R.drawable.bubble_clock_blob))
                    .padding(horizontal = if (compact) 8.dp else 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("☀️", style = TextStyle(fontSize = if (compact) 16.sp else 22.sp))
                        Spacer(GlanceModifier.width(5.dp))
                        Text("28°", style = TextStyle(color = navy, fontSize = if (compact) 14.sp else 18.sp, fontWeight = FontWeight.SemiBold))
                    }
                    Text(time, style = TextStyle(color = navy, fontSize = if (compact) 29.sp else 43.sp, fontWeight = FontWeight.Medium))
                    if (!compact) {
                        Text(date, style = TextStyle(color = navy, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                    }
                }
            }
        }
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = WeatherWidget() }
class TasksWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = TasksWidget() }
class SpendingWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = SpendingWidget() }
class BubbleClockWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = BubbleClockWidget() }
