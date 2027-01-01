package com.agrjeeva.oneuiconcepts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TASK_PREFS = "widget_tasks"
private const val TASK_ONE_DONE = "task_one_done"
private const val TASK_TWO_DONE = "task_two_done"
private const val ACTION_TOGGLE_TASK = "com.agrjeeva.oneuiconcepts.TOGGLE_TASK"
private const val EXTRA_TASK_INDEX = "task_index"
private const val CLOCK_PREFS = "bubble_clock_settings"
private const val CLOCK_PALETTE = "palette"
private const val CLOCK_24H = "24_hour"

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
        views.setViewVisibility(R.id.task_three, android.view.View.GONE)
        views.setViewVisibility(R.id.task_four, android.view.View.GONE)
        views.setViewVisibility(R.id.spending_stats, android.view.View.GONE)
        views.setViewVisibility(R.id.spending_insight_row, android.view.View.GONE)
        views.setViewVisibility(R.id.spending_progress, android.view.View.GONE)
        views.setViewVisibility(R.id.spending_add, android.view.View.GONE)
        views.setInt(R.id.widget_card_root, "setBackgroundResource", background)
        views.setTextColor(R.id.widget_title, primary)
        views.setTextColor(R.id.widget_main, primary)
        views.setTextColor(R.id.widget_detail, secondary)
        views.setTextColor(R.id.widget_footer, secondary)
        manager.updateAppWidget(id, views)
    }
}

private fun renderTasks(context: Context, manager: AppWidgetManager, ids: IntArray) {
    val prefs=context.getSharedPreferences(TASK_PREFS,Context.MODE_PRIVATE)
    var tasks=try{org.json.JSONArray(prefs.getString("tasks_json","[]")?:"[]")}catch(_:Exception){org.json.JSONArray()}
    if(tasks.length()==0 && !prefs.getBoolean("tasks_migrated",false)){
        tasks.put(org.json.JSONObject().put("title",prefs.getString("task_one_text","Review priorities")).put("done",prefs.getBoolean(TASK_ONE_DONE,false)).put("priority","High").put("due",0L))
        tasks.put(org.json.JSONObject().put("title",prefs.getString("task_two_text","Plan the day")).put("done",prefs.getBoolean(TASK_TWO_DONE,false)).put("priority","Medium").put("due",0L))
        prefs.edit().putString("tasks_json",tasks.toString()).putBoolean("tasks_migrated",true).apply()
    }
    val total=tasks.length()
    var completed=0
    for(i in 0 until total) if(tasks.optJSONObject(i)?.optBoolean("done",false)==true) completed++
    val ordered=(0 until total).mapNotNull{i->tasks.optJSONObject(i)?.let{i to it}}.sortedWith(compareBy<Pair<Int,org.json.JSONObject>>{it.second.optBoolean("done",false)}.thenBy{when(it.second.optString("priority")){"High"->0;"Medium"->1;else->2}}.thenBy{it.second.optLong("due",Long.MAX_VALUE)})
    ids.forEach{id->
        val views=RemoteViews(context.packageName,R.layout.widget_card)
        views.setTextViewText(R.id.widget_title,"MY TASKS  ·  DAILY OVERVIEW")
        views.setTextViewText(R.id.widget_main,if(total==0)"Ready when you are" else "$completed of $total completed")
        val dayStart=java.util.Calendar.getInstance().apply{set(java.util.Calendar.HOUR_OF_DAY,0);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0)}.timeInMillis
        val dayEnd=dayStart+24L*60L*60L*1000L
        var dueToday=0;var overdue=0;var upcoming=0
        for(i in 0 until total){val task=tasks.optJSONObject(i)?:continue;val due=task.optLong("due",0L);if(task.optBoolean("done",false)||due==0L)continue;when{due<dayStart->overdue++;due<dayEnd->dueToday++;else->upcoming++}}
        views.setViewVisibility(R.id.task_summary_row,if(prefs.getBoolean("show_counters",true))android.view.View.VISIBLE else android.view.View.GONE)
        views.setTextViewText(R.id.task_today,"TODAY\n$dueToday")
        views.setTextViewText(R.id.task_upcoming,"UPCOMING\n$upcoming")
        views.setTextViewText(R.id.task_overdue,"OVERDUE\n$overdue")
        views.setTextColor(R.id.task_today,android.graphics.Color.WHITE)
        views.setTextColor(R.id.task_upcoming,android.graphics.Color.WHITE)
        views.setTextColor(R.id.task_overdue,if(overdue>0)android.graphics.Color.rgb(190,92,72) else android.graphics.Color.WHITE)
        views.setViewVisibility(R.id.widget_detail,android.view.View.GONE)
        views.setTextViewText(R.id.task_progress_label,if(total==0)"0% complete" else "${completed*100/total}% complete")
        views.setViewVisibility(R.id.task_progress_label,if(prefs.getBoolean("show_progress",true))android.view.View.VISIBLE else android.view.View.GONE)
        val allDone=total>0 && completed==total
        val productivityMessage=when {
            allDone -> "✓  All tasks complete. Enjoy the moment."
            overdue>0 -> "$overdue overdue task"+if(overdue==1) " needs attention" else "s need attention"
            dueToday>0 -> "$dueToday task"+if(dueToday==1) " due today" else "s due today"
            total==0 -> "A fresh start. Add your first task."
            else -> "You're making progress. Keep it going."
        }
        views.setTextViewText(R.id.task_productivity_message,productivityMessage)
        views.setTextColor(R.id.task_productivity_message,if(allDone)android.graphics.Color.rgb(35,139,120) else if(overdue>0)android.graphics.Color.rgb(190,92,72) else context.getColor(R.color.widget_tasks_secondary))
        views.setViewVisibility(R.id.task_productivity_message,if(prefs.getBoolean("show_message",true))android.view.View.VISIBLE else android.view.View.GONE)
        views.setViewVisibility(R.id.task_section_label,android.view.View.VISIBLE)
        views.setTextViewText(R.id.task_section_label,"YOUR PRIORITIES")
        views.setTextColor(R.id.task_section_label,context.getColor(R.color.widget_tasks_secondary))
        views.setViewVisibility(R.id.widget_detail,android.view.View.VISIBLE)
        views.setTextColor(R.id.widget_detail,if(overdue>0)android.graphics.Color.rgb(190,92,72) else context.getColor(R.color.widget_tasks_secondary))
        views.setTextViewText(R.id.widget_footer,if(allDone)"Tap to plan your next day  ·  Open to manage" else if(total==0)"Tap to add your first task" else "Tap a task to complete  ·  Open to manage")
        views.setViewVisibility(R.id.task_progress,if(prefs.getBoolean("show_progress",true))android.view.View.VISIBLE else android.view.View.GONE)
        views.setProgressBar(R.id.task_progress,100,if(total==0) 0 else completed*100/total,false)
        views.setViewVisibility(R.id.task_one,android.view.View.GONE);views.setViewVisibility(R.id.task_two,android.view.View.GONE);views.setViewVisibility(R.id.task_three,android.view.View.GONE);views.setViewVisibility(R.id.task_four,android.view.View.GONE)
        views.setViewVisibility(R.id.task_add,android.view.View.VISIBLE)
        views.setInt(R.id.task_add,"setBackgroundResource",R.drawable.widget_task_add_bg)
        views.setTextColor(R.id.task_add,android.graphics.Color.WHITE)
        views.setTextViewText(R.id.task_add,"＋  Add a task")
        views.setTextColor(R.id.widget_title,android.graphics.Color.WHITE)
        views.setTextColor(R.id.widget_main,android.graphics.Color.WHITE)
        views.setTextColor(R.id.task_progress_label,android.graphics.Color.rgb(225,234,242))
        views.setTextColor(R.id.task_productivity_message,if(allDone)android.graphics.Color.rgb(101,226,190) else if(overdue>0)android.graphics.Color.rgb(255,153,140) else android.graphics.Color.rgb(225,234,242))
        views.setTextColor(R.id.task_section_label,android.graphics.Color.rgb(225,234,242))
        views.setTextColor(R.id.widget_footer,android.graphics.Color.rgb(205,218,230))
        views.setTextColor(R.id.widget_detail,android.graphics.Color.rgb(225,234,242))
        val density=context.resources.displayMetrics.density
        views.setInt(R.id.widget_card_root,"setGravity",android.view.Gravity.TOP or android.view.Gravity.START)
        views.setViewPadding(R.id.widget_card_root,(16*density).toInt(),(16*density).toInt(),(16*density).toInt(),(12*density).toInt())
        val widgetTheme=prefs.getString("widget_theme","midnight")?:"midnight"
        val completionStyle=prefs.getString("completion_style","aurora")?:"aurora"
        val backgroundRes=if(allDone && completionStyle!="minimal") when(completionStyle) {
            "aurora" -> when(widgetTheme){"graphite"->R.drawable.widget_tasks_graphite_aurora_bg;"amoled"->R.drawable.widget_tasks_amoled_aurora_bg;else->R.drawable.widget_tasks_aurora_bg}
            else -> when(widgetTheme){"graphite"->R.drawable.widget_tasks_graphite_success_bg;"amoled"->R.drawable.widget_tasks_amoled_success_bg;else->R.drawable.widget_tasks_success_bg}
        } else when(widgetTheme){"graphite"->R.drawable.widget_tasks_graphite_bg;"amoled"->R.drawable.widget_tasks_amoled_bg;else->R.drawable.widget_tasks_bg}
        views.setInt(R.id.widget_card_root,"setBackgroundResource",backgroundRes)
        val accentColor=when(prefs.getString("widget_accent","teal")){"blue"->android.graphics.Color.rgb(104,170,255);"violet"->android.graphics.Color.rgb(190,145,255);"amber"->android.graphics.Color.rgb(255,190,100);else->android.graphics.Color.rgb(101,214,181)}
        val checkStyle=prefs.getString("widget_check_style","rounded")?:"rounded"
        val checkBackground=when(checkStyle){"circle"->R.drawable.widget_task_check_circle;"filled"->R.drawable.widget_task_check_filled;else->R.drawable.widget_task_check_bg}
        val radiusBackground=when(prefs.getInt("widget_radius",20)){12->R.drawable.widget_task_row_round12;28->R.drawable.widget_task_row_round28;else->R.drawable.widget_task_row_round20}
        val taskViews=listOf(R.id.task_one,R.id.task_two,R.id.task_three,R.id.task_four)
        val checkViews=listOf(R.id.task_one_check,R.id.task_two_check,R.id.task_three_check,R.id.task_four_check)
        val priorityViews=listOf(R.id.task_one_priority,R.id.task_two_priority,R.id.task_three_priority,R.id.task_four_priority)
        val textViews=listOf(R.id.task_one_text,R.id.task_two_text,R.id.task_three_text,R.id.task_four_text)
        val displayedCount=ordered.size.coerceAtMost(prefs.getInt("widget_rows",4).coerceIn(2,4))
        val compactLayout=displayedCount>=4
        if(compactLayout){
            // Four tasks use a denser card rhythm, but retain dashboard structure and a quick-add action.
            views.setViewVisibility(R.id.task_productivity_message,android.view.View.GONE)
            views.setViewVisibility(R.id.widget_detail,android.view.View.GONE)
            views.setViewVisibility(R.id.task_section_label,android.view.View.VISIBLE)
            views.setViewVisibility(R.id.task_add,android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_footer,android.view.View.VISIBLE)
            views.setViewPadding(R.id.task_one,(12*density).toInt(),(6*density).toInt(),(12*density).toInt(),(6*density).toInt())
            views.setViewPadding(R.id.task_two,(12*density).toInt(),(6*density).toInt(),(12*density).toInt(),(6*density).toInt())
            views.setViewPadding(R.id.task_three,(12*density).toInt(),(6*density).toInt(),(12*density).toInt(),(6*density).toInt())
            views.setViewPadding(R.id.task_four,(12*density).toInt(),(6*density).toInt(),(12*density).toInt(),(6*density).toInt())
            textViews.forEach{views.setTextViewTextSize(it,android.util.TypedValue.COMPLEX_UNIT_SP,14f)}
            views.setTextViewTextSize(R.id.widget_main,android.util.TypedValue.COMPLEX_UNIT_SP,20f)
        } else {
            // Two and three tasks keep the spacious layout with encouragement and full actions.
            views.setViewVisibility(R.id.task_productivity_message,if(prefs.getBoolean("show_message",true))android.view.View.VISIBLE else android.view.View.GONE)
            views.setViewVisibility(R.id.widget_detail,android.view.View.VISIBLE)
            views.setViewVisibility(R.id.task_add,android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_footer,android.view.View.VISIBLE)
            views.setViewVisibility(R.id.task_section_label,android.view.View.VISIBLE)
            textViews.forEach{views.setTextViewTextSize(it,android.util.TypedValue.COMPLEX_UNIT_SP,15f)}
        }
        // Re-apply the quick-add label after responsive visibility/layout changes.
        views.setTextViewText(R.id.task_add,"＋  Add a task")
        views.setTextColor(R.id.task_add,android.graphics.Color.WHITE)
        views.setTextViewTextSize(R.id.task_add,android.util.TypedValue.COMPLEX_UNIT_SP,13f)
        views.setInt(R.id.task_add,"setGravity",android.view.Gravity.CENTER)
        views.setViewPadding(R.id.task_add,(16*density).toInt(),(10*density).toInt(),(16*density).toInt(),(10*density).toInt())
        ordered.take(displayedCount).forEachIndexed{slot,pair->
            val (index,o)=pair;val viewId=taskViews[slot]
            val checkId=checkViews[slot];val textId=textViews[slot];val priorityId=priorityViews[slot]
            val title=o.optString("title","Untitled task")
            val done=o.optBoolean("done",false)
            val priority=o.optString("priority","Medium")
            val due=o.optLong("due",0L)
            val dueLabel=if(due>0L) "  ·  "+java.text.SimpleDateFormat("d MMM",Locale.getDefault()).format(java.util.Date(due)) else ""
            views.setTextViewText(checkId,if(done)"✓" else "")
            views.setTextViewText(textId,title+"\n"+priority+" priority"+dueLabel)
            val priorityColor=when(priority) {
                "High" -> android.graphics.Color.rgb(255,143,132)
                "Medium" -> android.graphics.Color.rgb(130,180,245)
                else -> android.graphics.Color.rgb(101,214,181)
            }
            views.setTextColor(textId,if(done)android.graphics.Color.rgb(182,199,210) else android.graphics.Color.WHITE)
            views.setTextColor(checkId,if(done)accentColor else priorityColor)
            views.setInt(checkId,"setBackgroundResource",checkBackground)
            views.setInt(priorityId,"setBackgroundColor",if(done)accentColor else priorityColor)
            views.setInt(viewId,"setBackgroundResource",radiusBackground)
            views.setViewVisibility(viewId,android.view.View.VISIBLE)
            val toggle=Intent(context,TasksWidgetReceiver::class.java).apply{action=ACTION_TOGGLE_TASK;putExtra(EXTRA_TASK_INDEX,index)}
            views.setOnClickPendingIntent(viewId,PendingIntent.getBroadcast(context,id*100+index+1,toggle,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
        val open=PendingIntent.getActivity(context,id+8000,Intent(context,TasksActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.widget_card_root,open)
        val addIntent=Intent(context,TasksActivity::class.java).putExtra("quick_add_task",true)
        val addPending=PendingIntent.getActivity(context,id+8100,addIntent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.task_add,addPending)
        val todayIntent=Intent(context,TasksActivity::class.java).putExtra("task_filter","today")
        val upcomingIntent=Intent(context,TasksActivity::class.java).putExtra("task_filter","upcoming")
        val overdueIntent=Intent(context,TasksActivity::class.java).putExtra("task_filter","overdue")
        views.setOnClickPendingIntent(R.id.task_today,PendingIntent.getActivity(context,id+8201,todayIntent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        views.setOnClickPendingIntent(R.id.task_upcoming,PendingIntent.getActivity(context,id+8202,upcomingIntent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        views.setOnClickPendingIntent(R.id.task_overdue,PendingIntent.getActivity(context,id+8203,overdueIntent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        manager.updateAppWidget(id,views)
    }
}

abstract class AdaptiveWidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        onUpdate(context, manager, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        }
    }
}

class TasksWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        renderTasks(context, manager, ids)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TASK) {
            val index = intent.getIntExtra(EXTRA_TASK_INDEX, 0)
            val prefs = context.getSharedPreferences(TASK_PREFS, Context.MODE_PRIVATE)
            val tasks=try{org.json.JSONArray(prefs.getString("tasks_json","[]")?:"[]")}catch(_:Exception){org.json.JSONArray()}
            if(index in 0 until tasks.length()) tasks.optJSONObject(index)?.let{it.put("done",!it.optBoolean("done",false))}
            prefs.edit().putString("tasks_json",tasks.toString()).apply()
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TasksWidgetReceiver::class.java))
            if (ids.isNotEmpty()) renderTasks(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }
}

private fun spendingDonut(context: Context, values: List<Long>): Bitmap {
    val size=(52f*context.resources.displayMetrics.density).toInt().coerceAtLeast(52)
    val bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bitmap)
    val colors=intArrayOf(0xFF65C7A5.toInt(),0xFF7EA6E8.toInt(),0xFFC19AE8.toInt(),0xFFE4B66D.toInt(),0xFF8E9AA9.toInt())
    val total=values.sum().coerceAtLeast(1L).toFloat()
    val stroke=size*0.19f
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { style=Paint.Style.STROKE; strokeWidth=stroke; strokeCap=Paint.Cap.BUTT }
    val inset=stroke/2f+1f
    val bounds=android.graphics.RectF(inset,inset,size-inset,size-inset)
    var angle=-90f
    values.forEachIndexed { index,value ->
        if(value>0L) {
            val sweep=(value.toFloat()/total)*360f
            paint.color=colors[index.coerceAtMost(colors.lastIndex)]
            canvas.drawArc(bounds,angle,sweep,false,paint)
            angle+=sweep
        }
    }
    return bitmap
}

class SpendingWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("widget_spending", Context.MODE_PRIVATE)
        val budget = prefs.getString("budget", "30000")?.toLongOrNull() ?: 30000L
        val transactions = try { org.json.JSONArray(prefs.getString("transactions", "[]") ?: "[]") } catch (_: Exception) { org.json.JSONArray() }
        val now = System.currentTimeMillis()
        val calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.DAY_OF_MONTH, 1); calendar.set(java.util.Calendar.HOUR_OF_DAY, 0); calendar.set(java.util.Calendar.MINUTE, 0); calendar.set(java.util.Calendar.SECOND, 0); calendar.set(java.util.Calendar.MILLISECOND, 0)
        val monthStart = calendar.timeInMillis
        var spent = 0L
        val categoryTotals = linkedMapOf("Food" to 0L, "Travel" to 0L, "Shopping" to 0L, "Bills" to 0L, "Other" to 0L)
        var week = 0L; var previousWeek = 0L
        for (i in 0 until transactions.length()) {
            val item = transactions.optJSONObject(i) ?: continue
            val amount = item.optLong("amount", 0L)
            val stamp = item.optLong("timestamp", 0L)
            if (stamp == 0L || (stamp >= monthStart && stamp <= now)) {
                spent += amount
                val cat = item.optString("category", "Other")
                categoryTotals[cat] = (categoryTotals[cat] ?: 0L) + amount
            }
            if (stamp >= now - 7L * 86400000L && stamp <= now) week += amount
            else if (stamp >= now - 14L * 86400000L && stamp < now - 7L * 86400000L) previousWeek += amount
        }
        val top = categoryTotals.maxByOrNull { it.value }?.takeIf { it.value > 0L }
        val trend = when { week > previousWeek -> "7d ↑"; week < previousWeek -> "7d ↓"; else -> "7d →" }
        val remaining = (budget - spent).coerceAtLeast(0L)
        val pct = if (budget > 0L) ((spent * 100L) / budget).toInt().coerceAtMost(100) else 0
        val formatter = java.text.NumberFormat.getNumberInstance(Locale("en", "IN"))
        val main = "₹" + formatter.format(spent)
        val stats = "Left ₹" + formatter.format(remaining) + "  ·  Budget ₹" + formatter.format(budget)
        val insight = (top?.let { it.key + " · ₹" + formatter.format(it.value) } ?: "No category spend yet") + "  ·  " + trend
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            views.setTextViewText(R.id.widget_title, "SPENDING THIS MONTH")
            views.setTextViewText(R.id.widget_main, main)
            views.setTextViewText(R.id.widget_detail, "Spent so far")
            views.setTextViewText(R.id.spending_stats, stats)
            views.setImageViewBitmap(R.id.spending_chart, spendingDonut(context, categoryTotals.values.toList()))
            views.setProgressBar(R.id.spending_progress, 100, pct, false)
            views.setTextViewText(R.id.widget_footer, insight)
            views.setViewVisibility(R.id.widget_title, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_main, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_detail, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_footer, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.task_one, android.view.View.GONE)
            views.setViewVisibility(R.id.task_two, android.view.View.GONE)
            views.setViewVisibility(R.id.bubble_clock_art, android.view.View.GONE)
            views.setViewVisibility(R.id.spending_stats, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.spending_insight_row, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.spending_progress, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.spending_add, android.view.View.VISIBLE)
            // Use literal colours so launcher wallpaper palettes cannot recolour this card.
            views.setInt(R.id.widget_card_root, "setBackgroundColor", android.graphics.Color.rgb(25, 28, 34))
            views.setTextColor(R.id.widget_title, android.graphics.Color.rgb(246, 248, 251))
            views.setTextColor(R.id.widget_main, android.graphics.Color.rgb(246, 248, 251))
            views.setTextColor(R.id.widget_detail, android.graphics.Color.rgb(190, 198, 208))
            views.setTextColor(R.id.spending_stats, android.graphics.Color.rgb(190, 198, 208))
            views.setTextColor(R.id.widget_footer, android.graphics.Color.rgb(190, 198, 208))
            views.setTextColor(R.id.spending_add, android.graphics.Color.rgb(246, 248, 251))
            val open = Intent(context, SpendingActivity::class.java)
            val pending = PendingIntent.getActivity(context, id + 7000, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val add = Intent(context, SpendingActivity::class.java).putExtra(SpendingActivity.EXTRA_OPEN_ADD_EXPENSE, true)
            val addPending = PendingIntent.getActivity(context, id + 7100, add,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_card_root, pending)
            views.setOnClickPendingIntent(R.id.spending_add, addPending)
            manager.updateAppWidget(id, views)
        }
    }
}

private data class ClockPalette(val fills: IntArray, val outline: Int)

private fun clockPalette(name: String): ClockPalette = when (name) {
    "sunset" -> ClockPalette(intArrayOf(0xFFFFB36B.toInt(), 0xFFFF7895.toInt(), 0xFFFFD18A.toInt(), 0xFFFF8D6E.toInt()), 0xFF572B42.toInt())
    "lavender" -> ClockPalette(intArrayOf(0xFFC5B8FF.toInt(), 0xFF8C9EFF.toInt(), 0xFFE0C8FF.toInt(), 0xFFA9B8FF.toInt()), 0xFF34345F.toInt())
    "mint" -> ClockPalette(intArrayOf(0xFF9AF0CF.toInt(), 0xFF55CBB5.toInt(), 0xFFB9F3D8.toInt(), 0xFF72D9C2.toInt()), 0xFF174D4B.toInt())
    "mono" -> ClockPalette(intArrayOf(0xFFFFFFFF.toInt(), 0xFFD8DDE8.toInt(), 0xFFF2F4F8.toInt(), 0xFFBBC4D3.toInt()), 0xFF3A4251.toInt())
    else -> ClockPalette(intArrayOf(0xFF087C7C.toInt(), 0xFF00D9D5.toInt(), 0xFFB4D0FF.toInt(), 0xFF087C8B.toInt()), 0xFF063F49.toInt())
}

private fun bubbleDigitPath(digit: Char): Path {
    val p = Path()
    when (digit) {
        '0' -> { p.moveTo(48f, 7f); p.cubicTo(18f, 5f, 7f, 27f, 9f, 69f); p.cubicTo(10f, 111f, 22f, 134f, 51f, 132f); p.cubicTo(81f, 131f, 94f, 108f, 91f, 68f); p.cubicTo(89f, 27f, 77f, 9f, 48f, 7f); p.close() }
        '1' -> { p.moveTo(23f, 39f); p.cubicTo(37f, 31f, 48f, 20f, 59f, 8f); p.cubicTo(64f, 3f, 73f, 7f, 73f, 15f); p.lineTo(73f, 116f); p.cubicTo(73f, 128f, 66f, 134f, 57f, 134f); p.cubicTo(47f, 134f, 40f, 128f, 40f, 117f); p.lineTo(40f, 48f); p.cubicTo(34f, 53f, 27f, 57f, 20f, 58f); p.cubicTo(11f, 59f, 6f, 53f, 8f, 45f); p.cubicTo(10f, 40f, 16f, 37f, 23f, 39f); p.close() }
        '2' -> { p.moveTo(15f, 34f); p.cubicTo(17f, 10f, 39f, 1f, 62f, 7f); p.cubicTo(88f, 13f, 98f, 39f, 83f, 61f); p.cubicTo(72f, 78f, 43f, 103f, 17f, 124f); p.cubicTo(14f, 127f, 16f, 132f, 22f, 132f); p.lineTo(87f, 132f) }
        '3' -> { p.moveTo(17f, 23f); p.cubicTo(32f, 5f, 66f, 2f, 82f, 22f); p.cubicTo(99f, 44f, 80f, 64f, 53f, 68f); p.cubicTo(80f, 68f, 99f, 86f, 91f, 111f); p.cubicTo(82f, 139f, 42f, 145f, 15f, 119f) }
        '4' -> { p.moveTo(66f, 128f); p.cubicTo(66f, 104f, 66f, 78f, 66f, 14f); p.cubicTo(66f, 8f, 59f, 5f, 55f, 11f); p.cubicTo(42f, 30f, 23f, 58f, 12f, 78f); p.cubicTo(8f, 86f, 13f, 94f, 22f, 94f); p.lineTo(91f, 94f) }
        '5' -> { p.moveTo(82f, 10f); p.lineTo(30f, 10f); p.lineTo(24f, 58f); p.cubicTo(40f, 46f, 70f, 48f, 84f, 68f); p.cubicTo(106f, 102f, 78f, 136f, 42f, 130f); p.cubicTo(28f, 128f, 18f, 122f, 12f, 114f) }
        '6' -> { p.moveTo(77f, 12f); p.cubicTo(49f, 1f, 20f, 23f, 13f, 58f); p.cubicTo(5f, 94f, 17f, 128f, 49f, 133f); p.cubicTo(78f, 138f, 97f, 116f, 92f, 88f); p.cubicTo(88f, 62f, 65f, 51f, 44f, 63f); p.cubicTo(25f, 74f, 20f, 96f, 32f, 112f); p.cubicTo(44f, 126f, 67f, 121f, 72f, 105f) }
        '7' -> { p.moveTo(18f, 14f); p.cubicTo(37f, 13f, 64f, 13f, 84f, 14f); p.cubicTo(91f, 14f, 94f, 20f, 91f, 27f); p.cubicTo(77f, 60f, 59f, 101f, 44f, 130f) }
        '8' -> { p.moveTo(50f, 68f); p.cubicTo(24f, 68f, 10f, 51f, 14f, 29f); p.cubicTo(18f, 5f, 43f, 1f, 57f, 7f); p.cubicTo(80f, 15f, 89f, 39f, 77f, 56f); p.cubicTo(71f, 65f, 61f, 68f, 50f, 68f); p.cubicTo(23f, 68f, 9f, 88f, 14f, 111f); p.cubicTo(19f, 137f, 48f, 145f, 68f, 132f); p.cubicTo(91f, 117f, 92f, 88f, 73f, 75f); p.cubicTo(66f, 70f, 58f, 68f, 50f, 68f) }
        '9' -> { p.moveTo(82f, 65f); p.cubicTo(69f, 85f, 41f, 88f, 22f, 69f); p.cubicTo(1f, 48f, 12f, 10f, 46f, 7f); p.cubicTo(80f, 4f, 96f, 32f, 91f, 68f); p.cubicTo(87f, 103f, 70f, 127f, 35f, 133f); p.cubicTo(27f, 134f, 22f, 128f, 24f, 121f) }
    }
    return p
}

private fun bubbleDigitHighlightPath(digit: Char): Path {
    val p = Path()
    when (digit) {
        '0' -> { p.moveTo(17f, 42f); p.cubicTo(19f, 20f, 32f, 12f, 49f, 13f) }
        '1' -> { p.moveTo(17f, 43f); p.cubicTo(30f, 37f, 43f, 23f, 56f, 12f) }
        '2' -> { p.moveTo(22f, 32f); p.cubicTo(26f, 15f, 43f, 10f, 58f, 16f) }
        '3' -> { p.moveTo(22f, 24f); p.cubicTo(37f, 11f, 61f, 10f, 73f, 24f) }
        '4' -> { p.moveTo(57f, 19f); p.cubicTo(45f, 38f, 29f, 62f, 20f, 79f) }
        '5' -> { p.moveTo(75f, 17f); p.lineTo(36f, 17f); p.lineTo(31f, 49f) }
        '6' -> { p.moveTo(69f, 17f); p.cubicTo(46f, 10f, 27f, 29f, 20f, 55f) }
        '7' -> { p.moveTo(20f, 19f); p.lineTo(77f, 19f) }
        '8' -> { p.moveTo(25f, 29f); p.cubicTo(29f, 13f, 47f, 10f, 62f, 16f) }
        '9' -> { p.moveTo(69f, 22f); p.cubicTo(56f, 11f, 36f, 13f, 25f, 27f) }
    }
    return p
}

private object BubbleClockBitmapCache {
    // Keep only a small number of rendered sizes to avoid repeated Canvas work
    // while bounding memory use across launcher resize operations.
    private val cache = android.util.LruCache<String, Bitmap>(4)

    @Synchronized fun get(key: String): Bitmap? = cache.get(key)
    @Synchronized fun put(key: String, bitmap: Bitmap) { cache.put(key, bitmap) }
}

private fun bubbleClockBitmap(context: Context, digits: String, widthPx: Int, heightPx: Int): Bitmap {
    val prefs = context.getSharedPreferences(CLOCK_PREFS, Context.MODE_PRIVATE)
    val paletteName = prefs.getString(CLOCK_PALETTE, "ocean") ?: "ocean"
    val width = widthPx.coerceIn(160, 1600)
    val height = heightPx.coerceIn(120, 1200)
    val cacheKey = "$digits|$width|$height|$paletteName"
    BubbleClockBitmapCache.get(cacheKey)?.let { return it }
    val palette = clockPalette(paletteName)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Scale the artwork proportionally to the available widget area, then centre it.
    val baseWidth = 640f
    val baseHeight = 440f
    val scale = minOf(width / baseWidth, height / baseHeight)
    val artWidth = baseWidth * scale
    val artHeight = baseHeight * scale
    val offsetX = (width - artWidth) / 2f
    val offsetY = (height - artHeight) / 2f
    canvas.save()
    canvas.translate(offsetX, offsetY)
    canvas.scale(scale, scale)

    val positions = arrayOf(
        Pair(170f, 62f), Pair(330f, 62f),
        Pair(170f, 202f), Pair(330f, 202f)
    )
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 84f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = android.graphics.Color.BLACK
        alpha = 42
    }
    val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 78f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = palette.outline
    }
    val fills = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 62f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = android.graphics.Color.WHITE
        alpha = 96
    }
    digits.take(4).forEachIndexed { index, digit ->
        val (x, y) = positions[index]
        val path = bubbleDigitPath(digit).apply {
            transform(android.graphics.Matrix().apply {
                setScale(1.30f, 1.25f)
                postTranslate(x, y)
            })
        }
        // A restrained offset shadow gives each numeral a soft, raised edge.
        canvas.save()
        canvas.translate(0f, 4f)
        canvas.drawPath(path, shadow)
        canvas.restore()
        canvas.drawPath(path, outline)

        val base = palette.fills[index]
        fun tone(factor: Float): Int = android.graphics.Color.rgb(
            (android.graphics.Color.red(base) * factor).toInt().coerceIn(0, 255),
            (android.graphics.Color.green(base) * factor).toInt().coerceIn(0, 255),
            (android.graphics.Color.blue(base) * factor).toInt().coerceIn(0, 255)
        )
        fills.shader = android.graphics.LinearGradient(
            x, y, x + 95f, y + 145f,
            intArrayOf(tone(1.24f), base, tone(0.76f)),
            floatArrayOf(0f, 0.54f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fills)
        fills.shader = null

        // Keep the signature glossy bubble highlight, slightly clearer at widget size.
        val highlightPath = bubbleDigitHighlightPath(digit).apply {
            transform(android.graphics.Matrix().apply {
                setScale(1.30f, 1.25f)
                postTranslate(x, y)
            })
        }
        canvas.drawPath(highlightPath, highlight)
    }
    canvas.restore()
    BubbleClockBitmapCache.put(cacheKey, bitmap)
    return bitmap
}
class BubbleClockWidgetReceiver : AdaptiveWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val now = LocalDateTime.now()
        val prefs = context.getSharedPreferences(CLOCK_PREFS, Context.MODE_PRIVATE)
        val is24Hour = prefs.getBoolean(CLOCK_24H, false)
        val digits = if (is24Hour) now.format(DateTimeFormatter.ofPattern("HHmm", Locale.getDefault()))
            else now.format(DateTimeFormatter.ofPattern("hhmm", Locale.getDefault()))
        val date = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            // Keep the widget fully transparent: only the custom digit artwork is rendered.
            views.setInt(R.id.widget_card_root, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
            views.setViewPadding(R.id.widget_card_root, 0, 0, 0, 0)
            views.setViewVisibility(R.id.widget_title, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_main, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_detail, android.view.View.GONE)
            views.setViewVisibility(R.id.task_one, android.view.View.GONE)
            views.setViewVisibility(R.id.task_two, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_footer, android.view.View.GONE)
            views.setViewVisibility(R.id.bubble_clock_art, android.view.View.VISIBLE)
            val options = manager.getAppWidgetOptions(id)
            val density = context.resources.displayMetrics.density
            // Samsung launchers may report the resized cell bounds in MAX dimensions.
            // Prefer those bounds so the artwork fills the selected widget area.
            val widthDp = options.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            ).coerceAtLeast(160)
            val heightDp = options.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            ).coerceAtLeast(72)
            val widthPx = (widthDp * density).toInt()
            val heightPx = (heightDp * density).toInt()
            views.setImageViewBitmap(R.id.bubble_clock_art, bubbleClockBitmap(context, digits, widthPx, heightPx))

            // Tapping the transparent clock opens this app directly in Clock Studio.
            // Prefer Samsung's native Clock package on Galaxy devices.
            val samsungClockIntent = context.packageManager.getLaunchIntentForPackage(
                "com.sec.android.app.clockpackage"
            )?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val alarmClockIntent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openClockIntent = when {
                samsungClockIntent != null -> samsungClockIntent
                alarmClockIntent.resolveActivity(context.packageManager) != null -> alarmClockIntent
                else -> Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_CLOCK_STUDIO, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
            val openClockPendingIntent = PendingIntent.getActivity(
                context,
                id,
                openClockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_card_root, openClockPendingIntent)
            manager.updateAppWidget(id, views)
        }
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

