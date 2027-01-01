package com.agrjeeva.oneuiconcepts
import android.Manifest
import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class TasksActivity : Activity() {
 private val prefs by lazy { getSharedPreferences("widget_tasks",MODE_PRIVATE) }
 private val tasks get()=try{JSONArray(prefs.getString("tasks_json","[]")?:"[]")}catch(_:Exception){JSONArray()}
 private val priorities=listOf("High","Medium","Low")
 private val bg=Color.rgb(18,22,30);private val card=Color.rgb(31,37,47);private val fg=Color.rgb(245,247,250);private val muted=Color.rgb(169,179,192);private val accent=Color.rgb(112,207,174)
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),91);render();if(intent.getBooleanExtra("quick_add_task",false))editTask(-1)}
 private fun render(){
  val scroll=ScrollView(this).apply{setBackgroundColor(bg)};val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,24,20,28)};scroll.addView(root)
  root.addView(label("MY TASKS",11f,accent,true));root.addView(label(intent.getStringExtra("task_filter")?.replaceFirstChar{it.uppercase()}?.plus(" tasks")?: "Your task list",29f,fg,true));root.addView(label("Plan, prioritise and stay on track.",14f,muted));root.addView(space(16))
  val a=tasks;var done=0;for(i in 0 until a.length())if(a.optJSONObject(i)?.optBoolean("done",false)==true)done++
  val summary=panel();summary.addView(label("COMPLETION",11f,muted,true));summary.addView(label(done.toString()+" of "+a.length()+" tasks completed",20f,fg,true))
  val bar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=if(a.length()==0)0 else done*100/a.length();progressTintList=android.content.res.ColorStateList.valueOf(accent)}
  summary.addView(bar,LinearLayout.LayoutParams(-1,8));root.addView(summary);root.addView(space(14))
  root.addView(Button(this).apply{text="✦  Customise widget";setOnClickListener{showWidgetSettings()}})
  root.addView(space(8))
  root.addView(Button(this).apply{text="+  Add task";setOnClickListener{editTask(-1)}});root.addView(space(10))
  val ordered=(0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{i to it}}.sortedWith(compareBy<Pair<Int,JSONObject>>{it.second.optBoolean("done",false)}.thenBy{when(it.second.optString("priority")){"High"->0;"Medium"->1;else->2}}.thenBy{it.second.optLong("due",Long.MAX_VALUE)})
  val filter=intent.getStringExtra("task_filter")
  val start=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
  val end=start+24L*60L*60L*1000L
  val visible=ordered.filter{(_,o)->val due=o.optLong("due",0L);!o.optBoolean("done",false)&&when(filter){"today"->due>=start&&due<end;"upcoming"->due>=end;"overdue"->due>0L&&due<start;else->true}}
  if(visible.isEmpty())root.addView(label(if(filter==null)"No tasks yet. Add your first task." else "No "+filter+" tasks. You're all caught up.",14f,muted))
  visible.forEach{(index,o)->val p=panel();val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
   row.addView(CheckBox(this).apply{isChecked=o.optBoolean("done",false);setOnCheckedChangeListener{_,v->val x=tasks;x.optJSONObject(index)?.put("done",v);save(x)}})
   val words=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};words.addView(label(o.optString("title","Untitled task"),16f,fg,true))
   val due=o.optLong("due",0L);val date=if(due==0L)"No due date" else SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(Date(due))
   words.addView(label(date+"  ·  "+o.optString("priority","Medium")+" priority",12f,muted));row.addView(words,LinearLayout.LayoutParams(0,-2,1f))
   row.addView(TextView(this).apply{text="Edit";setTextColor(accent);setPadding(12,12,4,12);setOnClickListener{editTask(index)}});p.addView(row);p.setOnLongClickListener{confirmDelete(index);true};root.addView(p);root.addView(space(8))
  }
  root.addView(label("Tap Edit to change a task. Long-press a task card to delete it.",12f,muted));setContentView(scroll)
 }
 private fun showWidgetSettings(){
  val currentTheme=prefs.getString("widget_theme","midnight")?:"midnight"
  val currentRows=prefs.getInt("widget_rows",4)
  val currentAccent=prefs.getString("widget_accent","teal")?:"teal"
  val currentCheck=prefs.getString("widget_check_style","rounded")?:"rounded"
  val currentRadius=prefs.getInt("widget_radius",20)
  val currentCelebration=prefs.getString("completion_style","subtle")?:"subtle"
  val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,14,22,10);background=android.graphics.drawable.GradientDrawable().apply{setColor(Color.rgb(31,39,51));cornerRadius=22f}}
  box.addView(label("BACKGROUND STYLE",11f,muted,true))
  val themes=RadioGroup(this).apply{orientation=RadioGroup.VERTICAL}
  val themeOptions=listOf("midnight" to "Midnight · deep blue","graphite" to "Graphite · soft charcoal","amoled" to "AMOLED · true black")
  themeOptions.forEach{(value,title)->themes.addView(RadioButton(this).apply{text=title;tag=value;setTextColor(fg);id=View.generateViewId();isChecked=value==currentTheme})}
  box.addView(themes)
  box.addView(space(10))
  box.addView(label("TASKS SHOWN",11f,muted,true))
  val rowGroup=RadioGroup(this).apply{orientation=RadioGroup.HORIZONTAL}
  listOf(2,3,4).forEach{n->rowGroup.addView(RadioButton(this).apply{text="$n";tag=n;id=View.generateViewId();setTextColor(fg);isChecked=n==currentRows})}
  box.addView(rowGroup)
  box.addView(space(8))
  box.addView(label("ACCENT COLOUR",11f,muted,true))
  val accents=RadioGroup(this).apply{orientation=RadioGroup.HORIZONTAL}
  listOf("teal" to "Teal","blue" to "Blue","violet" to "Violet","amber" to "Amber").forEach{(value,title)->accents.addView(RadioButton(this).apply{text=title;tag=value;setTextColor(fg);id=View.generateViewId();isChecked=value==currentAccent})}
  box.addView(accents)
  box.addView(space(8))
  box.addView(label("CHECKBOX STYLE",11f,muted,true))
  val checks=RadioGroup(this).apply{orientation=RadioGroup.HORIZONTAL}
  listOf("rounded" to "Rounded","circle" to "Circle","filled" to "Filled").forEach{(value,title)->checks.addView(RadioButton(this).apply{text=title;tag=value;setTextColor(fg);id=View.generateViewId();isChecked=value==currentCheck})}
  box.addView(checks)
  box.addView(space(8))
  box.addView(label("TASK CARD CORNERS",11f,muted,true))
  val radii=RadioGroup(this).apply{orientation=RadioGroup.HORIZONTAL}
  listOf("12" to "Soft","20" to "Round","28" to "Pill").forEach{(value,title)->radii.addView(RadioButton(this).apply{text=title;tag=value.toString();setTextColor(fg);id=View.generateViewId();isChecked=value.toString()==currentRadius.toString()})}
  box.addView(radii)
  box.addView(space(8))
  box.addView(label("COMPLETION APPEARANCE",11f,muted,true))
  val celebrations=RadioGroup(this).apply{orientation=RadioGroup.VERTICAL}
  listOf("subtle" to "Subtle teal glow","minimal" to "Minimal · normal background","aurora" to "Aurora · emerald finish").forEach{(value,title)->celebrations.addView(RadioButton(this).apply{text=title;tag=value;setTextColor(fg);id=View.generateViewId();isChecked=value==currentCelebration})}
  box.addView(celebrations)
  box.addView(space(8))
  val progress=Switch(this).apply{text="Show completion progress";setTextColor(fg);isChecked=prefs.getBoolean("show_progress",true)}
  val counters=Switch(this).apply{text="Show Today / Upcoming / Overdue";setTextColor(fg);isChecked=prefs.getBoolean("show_counters",true)}
  val message=Switch(this).apply{text="Show daily encouragement";setTextColor(fg);isChecked=prefs.getBoolean("show_message",true)}
  box.addView(progress);box.addView(counters);box.addView(message)
  val dialog=AlertDialog.Builder(this).setTitle("Widget customisation").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->
   val theme=themes.findViewById<RadioButton>(themes.checkedRadioButtonId)?.tag?.toString()?:currentTheme
   val rows=rowGroup.findViewById<RadioButton>(rowGroup.checkedRadioButtonId)?.tag as? Int ?:currentRows
   val accent=accents.findViewById<RadioButton>(accents.checkedRadioButtonId)?.tag?.toString()?:currentAccent
   val check=checks.findViewById<RadioButton>(checks.checkedRadioButtonId)?.tag?.toString()?:currentCheck
   val radius=radii.findViewById<RadioButton>(radii.checkedRadioButtonId)?.tag?.toString()?.toIntOrNull()?:currentRadius
   val celebration=celebrations.findViewById<RadioButton>(celebrations.checkedRadioButtonId)?.tag?.toString()?:currentCelebration
   prefs.edit().putString("widget_theme",theme).putInt("widget_rows",rows).putString("widget_accent",accent).putString("widget_check_style",check).putInt("widget_radius",radius).putString("completion_style",celebration).putBoolean("show_progress",progress.isChecked).putBoolean("show_counters",counters.isChecked).putBoolean("show_message",message.isChecked).apply()
   val manager=AppWidgetManager.getInstance(this);val ids=manager.getAppWidgetIds(ComponentName(this,TasksWidgetReceiver::class.java))
   if(ids.isNotEmpty())sendBroadcast(Intent(this,TasksWidgetReceiver::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids))
   Toast.makeText(this,"Widget appearance updated",Toast.LENGTH_SHORT).show()
  }.show()
 }
 private fun editTask(index:Int){
  val a=tasks;val old=if(index>=0)a.optJSONObject(index)else null;val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(20,8,20,0)}
  val title=EditText(this).apply{hint="Task name";setText(old?.optString("title")?:"");setSingleLine(true)};box.addView(title)
  var due=old?.optLong("due",0L)?:0L
  box.addView(Button(this).apply{text=if(due==0L)"Choose due date" else SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(Date(due));setOnClickListener{val cal=Calendar.getInstance().apply{if(due>0)timeInMillis=due};DatePickerDialog(this@TasksActivity,{_,y,m,d->cal.set(y,m,d,9,0,0);due=cal.timeInMillis;text=SimpleDateFormat("d MMM yyyy",Locale.getDefault()).format(Date(due))},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).show()}})
  var priority=old?.optString("priority","Medium")?:"Medium"
  box.addView(Button(this).apply{text="Priority: "+priority;setOnClickListener{AlertDialog.Builder(this@TasksActivity).setTitle("Priority").setSingleChoiceItems(priorities.toTypedArray(),priorities.indexOf(priority)){dialog,w->priority=priorities[w];text="Priority: "+priority;dialog.dismiss()}.show()}})
  AlertDialog.Builder(this).setTitle(if(old==null)"New task"else"Edit task").setView(box).setPositiveButton("Save"){_,_->val name=title.text.toString().trim();if(name.isBlank()){Toast.makeText(this,"Enter a task name",Toast.LENGTH_SHORT).show();return@setPositiveButton}
   val item=JSONObject().put("title",name).put("due",due).put("priority",priority).put("done",old?.optBoolean("done",false)?:false);if(old==null)a.put(item)else a.put(index,item);save(a);if(due>System.currentTimeMillis()&&!item.optBoolean("done"))scheduleReminder(item)
  }.setNegativeButton("Cancel",null).show()
 }
 private fun scheduleReminder(o:JSONObject){val due=o.optLong("due",0L);if(due<=System.currentTimeMillis())return;val id=(o.optString("title").hashCode() xor due.hashCode()).let{if(it==Int.MIN_VALUE)0 else kotlin.math.abs(it)};val i=Intent(this,TaskReminderReceiver::class.java).putExtra("title",o.optString("title"));val pi=PendingIntent.getBroadcast(this,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);(getSystemService(ALARM_SERVICE)as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,due,pi)}
 private fun save(a:JSONArray){prefs.edit().putString("tasks_json",a.toString()).apply();val m=AppWidgetManager.getInstance(this);val ids=m.getAppWidgetIds(ComponentName(this,TasksWidgetReceiver::class.java));if(ids.isNotEmpty())sendBroadcast(Intent(this,TasksWidgetReceiver::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids));render()}
 private fun confirmDelete(index:Int){AlertDialog.Builder(this).setTitle("Delete task?").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->val a=tasks;val n=JSONArray();for(i in 0 until a.length())if(i!=index)n.put(a.opt(i));save(n)}.show()}
 private fun panel()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,14,16,14);background=android.graphics.drawable.GradientDrawable().apply{setColor(card);cornerRadius=22f}}
 private fun label(s:String,size:Float,color:Int,bold:Boolean=false)=TextView(this).apply{text=s;textSize=size;setTextColor(color);if(bold)setTypeface(null,android.graphics.Typeface.BOLD);setPadding(0,3,0,3)}
 private fun space(h:Int)=View(this).apply{layoutParams=LinearLayout.LayoutParams(1,h)}
}
class TaskReminderReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){val manager=context.getSystemService(Context.NOTIFICATION_SERVICE)as NotificationManager;val channel="task_reminders";if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel(channel,"Task reminders",NotificationManager.IMPORTANCE_DEFAULT));val title=intent.getStringExtra("title")?:"Task reminder";val open=PendingIntent.getActivity(context,0,Intent(context,TasksActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(context,channel)else Notification.Builder(context);manager.notify(title.hashCode(),n.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Task reminder").setContentText(title).setContentIntent(open).setAutoCancel(true).build())}}
