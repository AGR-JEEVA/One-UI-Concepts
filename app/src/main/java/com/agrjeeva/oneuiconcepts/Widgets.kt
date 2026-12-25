package com.agrjeeva.oneuiconcepts

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

private val white = ColorProvider(Color(0xFFFFFFFF))

class WeatherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            WeatherContent()
        }
    }
}

@Composable
private fun WeatherContent() {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ColorProvider(Color(0xFF2687E8)))
            .padding(16.dp),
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
        provideContent {
            TasksContent()
        }
    }
}

@Composable
private fun TasksContent() {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ColorProvider(Color(0xFF24262B)))
            .padding(16.dp),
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
        provideContent {
            SpendingContent()
        }
    }
}

@Composable
private fun SpendingContent() {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ColorProvider(Color(0xFF0E6B4D)))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("THIS MONTH", style = TextStyle(color = white, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        Text("₹12,450", style = TextStyle(color = white, fontSize = 30.sp, fontWeight = FontWeight.Bold))
        Text("Total spending  •  Demo data", style = TextStyle(color = white, fontSize = 13.sp))
        Text("Budget tracking coming next", style = TextStyle(color = white, fontSize = 10.sp))
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WeatherWidget()
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TasksWidget()
}

class SpendingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = SpendingWidget()
}
