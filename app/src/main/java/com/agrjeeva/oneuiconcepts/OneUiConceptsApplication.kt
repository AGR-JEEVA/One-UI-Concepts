package com.agrjeeva.oneuiconcepts

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal object BubbleClockState {
    const val PREFS = "bubble_clock_state"
    const val COMPACT = "compact"
}

class OneUiConceptsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val compact = intent.action == Intent.ACTION_SCREEN_OFF
                context.getSharedPreferences(BubbleClockState.PREFS, Context.MODE_PRIVATE)
                    .edit().putBoolean(BubbleClockState.COMPACT, compact).apply()
                val pending = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    try {
                        BubbleClockWidget().updateAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }
    }
}
