package com.agrjeeva.oneuiconcepts

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 48, 28, 28)
            setBackgroundColor(Color.rgb(245, 246, 250))
        }
        fun heading(text: String, size: Float, color: Int = Color.rgb(25, 29, 38)) =
            TextView(this).apply { this.text = text; textSize = size; setTextColor(color); setPadding(0, 12, 0, 12) }
        root.addView(heading("One UI Concepts", 30f))
        root.addView(heading("Your home-screen widgets", 17f, Color.DKGRAY))
        root.addView(heading("WEATHER", 13f, Color.rgb(25, 110, 210)))
        root.addView(heading("28°  •  Partly cloudy\nA clean, blue 4×2 weather card.", 17f))
        root.addView(heading("MY TASKS", 13f, Color.DKGRAY))
        root.addView(heading("Today • 2 remaining\n☐ Review priorities     ☐ Plan the day", 17f))
        root.addView(heading("SPENDING", 13f, Color.rgb(15, 135, 91)))
        root.addView(heading("This month • ₹12,450\nYour emerald spending overview widget.", 17f))
        root.addView(heading("PIXEL BUBBLE CLOCK", 13f, Color.rgb(35, 111, 205)))
        root.addView(heading("28° ☀️  •  Local time and date\nNew 4×2 blue bubble clock. Add it from the home-screen widget picker.", 17f))
        root.addView(heading("Widget data is currently demo content. Lock/unlock resizing is best-effort and depends on launcher refresh behaviour.", 13f, Color.GRAY))
        setContentView(root)
    }
}
